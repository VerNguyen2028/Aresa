package com.aresa.feed.adapter.out.identity;

import com.aresa.feed.application.port.out.FeedIdentity;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class IdentityClient implements FeedIdentity {
    private final RestClient iam;
    private final RestClient org;
    private final String cookie;

    public IdentityClient(@Value("${app.iam.url}") String iamUrl, @Value("${app.org.url}") String orgUrl,
                          @Value("${app.iam.cookie}") String cookie) {
        var transport = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2)).build());
        transport.setReadTimeout(Duration.ofSeconds(4));
        this.iam = RestClient.builder().baseUrl(iamUrl).requestFactory(transport).build();
        this.org = RestClient.builder().baseUrl(orgUrl).requestFactory(transport).build();
        this.cookie = cookie;
    }

    @Override
    public String accountName(UUID actor, String token) {
        try {
            var session = iam.get().uri("/api/v1/auth/session")
                    .header(HttpHeaders.COOKIE, cookie + "=" + token)
                    .retrieve().body(Session.class);
            if (session == null || !actor.equals(session.accountId())) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập không hợp lệ.");
            }
            return session.displayName() == null || session.displayName().isBlank()
                    ? "Thành viên Aresa" : session.displayName();
        } catch (RestClientResponseException error) {
            if (error.getStatusCode().is4xxClientError()) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập đã hết hiệu lực.");
            }
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "IAM tạm thời không khả dụng.");
        } catch (RestClientException error) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "IAM tạm thời không khả dụng.");
        }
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
