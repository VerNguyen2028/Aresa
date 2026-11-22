package com.aresa.rec.adapter.out.org;

import com.aresa.rec.application.port.out.RecruitmentAccess;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.aresa.rec.exception.BusinessException;
import com.aresa.rec.security.Actor;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;

@Component
public class OrgClient implements RecruitmentAccess {
    private final RestClient client;

    public OrgClient(@Value("${app.org.base-url:http://127.0.0.1:8082}") String baseUrl) {
        var transport = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        var requests = new JdkClientHttpRequestFactory(transport);
        requests.setReadTimeout(Duration.ofSeconds(3));
        client = RestClient.builder().baseUrl(baseUrl).requestFactory(requests).build();
    }

    public CompanyAccess requireRecruiter(UUID companyId, Actor actor) {
        if (!actor.isCompany() && !actor.isAdmin()) {
            throw new BusinessException(403, "Chỉ nhà tuyển dụng được thao tác tuyển dụng.");
        }
        return access(companyId, "/recruitment-access", actor.bearerToken());
    }

    public CompanyAccess requirePublicRecruiting(UUID companyId) {
        return access(companyId, "", null);
    }

    private CompanyAccess access(UUID companyId, String suffix, String bearerToken) {
        try {
            var request = client.get().uri("/api/v1/companies/{id}" + suffix, companyId);
            if (bearerToken != null) request.headers(headers -> headers.setBearerAuth(bearerToken));
            OrgCompany access = request.retrieve().body(OrgCompany.class);
            if (access == null || !companyId.equals(access.companyId())) {
                throw new BusinessException(503, "ORG trả dữ liệu doanh nghiệp không hợp lệ.");
            }
            if (!access.verified() || !access.canRecruit()) {
                throw new BusinessException(403, "Doanh nghiệp chưa được duyệt xác minh hoặc đã ngừng hoạt động.");
            }
            return new CompanyAccess(access.companyId(), access.name(), access.verified(), access.canRecruit());
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 401 || exception.getStatusCode().value() == 403
                    || exception.getStatusCode().value() == 404) {
                throw new BusinessException(403, "Không có quyền tuyển dụng cho doanh nghiệp này.");
            }
            throw unavailable();
        } catch (RestClientException exception) {
            throw unavailable();
        }
    }

    private static BusinessException unavailable() {
        return new BusinessException(503, "Không thể xác nhận quyền doanh nghiệp với ORG. Hãy thử lại sau.");
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record OrgCompany(UUID companyId, String name, boolean verified, boolean canRecruit) {}
}
