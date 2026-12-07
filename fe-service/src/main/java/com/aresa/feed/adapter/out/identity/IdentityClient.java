package com.aresa.feed.adapter.out.identity;

import com.aresa.feed.application.port.out.FeedIdentity;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
public class IdentityClient implements FeedIdentity {
    private final RestClient pro;
    private final RestClient org;
    private final JsonMapper mapper;

    public IdentityClient(@Value("${app.pro.url:http://pro-service:8081}") String proUrl,
                          @Value("${app.org.url}") String orgUrl,
                          JsonMapper mapper) {
        var transport = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2)).build());
        transport.setReadTimeout(Duration.ofSeconds(4));
        this.pro = RestClient.builder().baseUrl(proUrl).requestFactory(transport).build();
        this.org = RestClient.builder().baseUrl(orgUrl).requestFactory(transport).build();
        this.mapper = mapper;
    }

    @Override
    public String accountName(UUID actor, String token) {
        try {
            var response = pro.get().uri("/api/v1/profiles/{id}", actor)
                    .headers(headers -> headers.setBearerAuth(token))
                    .retrieve().body(JsonNode.class);
            if (response != null) {
                String displayName = response.path("data").path("displayName").asText("");
                if (!displayName.isBlank()) {
                    return displayName.strip();
                }
            }
        } catch (RestClientException ignored) {
            // Fall back to verified internal JWT claims when profile has not been initialized yet.
        }
        String claimName = extractNameFromJwt(token);
        return claimName != null ? claimName : "Thành viên Aresa";
    }

    private String extractNameFromJwt(String token) {
        if (token == null || token.isBlank()) return null;
        String[] parts = token.split("\\.");
        if (parts.length < 2) return null;
        try {
            byte[] decoded = Base64.getUrlDecoder().decode(parts[1]);
            JsonNode claims = mapper.readTree(new String(decoded, StandardCharsets.UTF_8));
            String name = claims.path("name").asText("");
            if (!name.isBlank()) return name.strip();
            String email = claims.path("email").asText("");
            if (!email.isBlank()) {
                int at = email.indexOf('@');
                return (at > 0 ? email.substring(0, at) : email).strip();
            }
        } catch (RuntimeException ignored) {
            // Ignore malformed JWT payloads; Resource Server already authenticated the token.
        }
        return null;
    }

    @Override
    public String verifiedCompanyName(UUID company, String token) {
        try {
            var access = org.get().uri("/api/v1/companies/{id}/recruitment-access", company)
                    .headers(headers -> headers.setBearerAuth(token))
                    .retrieve().body(Company.class);
            if (access == null || !company.equals(access.companyId()) || !access.canRecruit()) {
                throw companyForbidden();
            }
            return access.name();
        } catch (RestClientResponseException error) {
            if (error.getStatusCode().is4xxClientError()) throw companyForbidden();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "ORG tạm thời không khả dụng.");
        } catch (RestClientException error) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "ORG tạm thời không khả dụng.");
        }
    }

    private static ResponseStatusException companyForbidden() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Bạn cần quyền quản lý doanh nghiệp đã xác minh để đăng bài.");
    }

    public record Session(UUID accountId, String displayName) {}
    public record Company(UUID companyId, String name, boolean canRecruit) {}
}
