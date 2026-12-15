package com.aresa.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class GovSessionFilter extends OncePerRequestFilter {
    public static final String ACTOR = "govActor";
    private final RestClient iam;
    private final String cookieName;

    public GovSessionFilter(@Value("${iam.service.base-url}") String iamUrl,
            @Value("${IAM_AUTH_COOKIE_NAME:ARESA_AUTH}") String cookieName) {
        var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.iam = RestClient.builder().baseUrl(iamUrl).requestFactory(factory).build();
        this.cookieName = cookieName;
    }

    private record Session(UUID accountId, Set<String> roles) {}

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getServletPath().startsWith("/api/v1/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String auth = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (auth == null || auth.length() > 8192 || !auth.matches("Bearer [A-Za-z0-9._~-]+")) {
            reject(response, 401, "Cần đăng nhập.");
            return;
        }
        Session session;
        try {
            session = iam.get().uri("/api/v1/auth/session")
                    .header(HttpHeaders.COOKIE, cookieName + "=" + auth.substring(7))
                    .retrieve().body(Session.class);
        } catch (RestClientResponseException error) {
            int status = error.getStatusCode().value();
            reject(response, status == 401 || status == 403 ? 401 : 503, "Không xác minh được phiên IAM.");
            return;
        } catch (RuntimeException error) {
            reject(response, 503, "Không kết nối được IAM.");
            return;
        }
        if (session == null || session.accountId() == null || session.roles() == null) {
            reject(response, 401, "Phiên IAM không hợp lệ.");
            return;
        }
        boolean admin = session.roles().stream().anyMatch("ADMIN"::equalsIgnoreCase);
        boolean submit = "POST".equals(request.getMethod()) && "/api/v1/reports".equals(request.getServletPath());
        if (!submit && !admin) {
            reject(response, 403, "Chỉ quản trị viên được truy cập.");
            return;
        }
        request.setAttribute(ACTOR, session.accountId());
        chain.doFilter(request, response);
    }

    private static void reject(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"message\":\"" + message + "\"}");
    }
}
