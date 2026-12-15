package com.aresa.adapter.outbound.recruitment;

import java.time.Duration;
import java.util.UUID;

import com.aresa.core.port.out.RecruitmentApplications;
import com.aresa.exception.ForbiddenException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
class RecClient implements RecruitmentApplications {
    private final RestClient client;

    RecClient(@Value("${REC_API_URL:http://127.0.0.1:8083}") String baseUrl) {
        var http = java.net.http.HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(5));
        client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @Override
    public Application forRecruiter(UUID applicationId, String token) {
        try {
            var data = client.get().uri("/api/v1/applications/{id}", applicationId)
                    .headers(headers -> headers.setBearerAuth(token))
                    .retrieve()
                    .onStatus(status -> status.value() == 401 || status.value() == 403 || status.value() == 404,
                            (request, response) -> { throw new ForbiddenException("Bạn không có quyền nhắn tin từ hồ sơ này."); })
                    .body(RecApplication.class);
            return application(applicationId, data);
        } catch (RestClientException error) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Tạm thời không kiểm tra được hồ sơ ứng tuyển.");
        }
    }

    @Override
    public InterviewContact forCandidate(UUID applicationId, String token) {
        try {
            var data = client.get().uri("/api/v1/applications/{id}/interview-contact", applicationId)
                    .headers(headers -> headers.setBearerAuth(token))
                    .retrieve()
                    .onStatus(status -> status.value() == 401 || status.value() == 403 || status.value() == 404,
                            (request, response) -> { throw new ForbiddenException("Bạn không có quyền nhắn tin từ hồ sơ này."); })
                    .onStatus(status -> status.value() == 409,
                            (request, response) -> { throw new ForbiddenException("Hồ sơ chưa ở bước phỏng vấn."); })
                    .body(RecContact.class);
            if (data == null || data.recruiterId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Không xác định được nhà tuyển dụng.");
            }
            return new InterviewContact(data.recruiterId(), application(applicationId, data.application()));
        } catch (RestClientException error) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Tạm thời không kiểm tra được hồ sơ ứng tuyển.");
        }
    }

    private static Application application(UUID applicationId, RecApplication data) {
        if (data == null || !applicationId.equals(data.id()) || data.candidateUserId() == null || data.companyId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Dữ liệu hồ sơ ứng tuyển không hợp lệ.");
        }
        var answers = data.answers();
        var snapshot = data.jobSnapshot();
        String name = answers == null ? "Ứng viên" : label(
                answers.path("applicationDetails"), "fullName", label(answers, "Họ và tên", "Ứng viên"));
        return new Application(applicationId, data.candidateUserId(), data.companyId(),
                name, label(snapshot, "companyName", "Doanh nghiệp"), label(snapshot, "title", "Tin tuyển dụng"));
    }

    private static String label(JsonNode data, String field, String fallback) {
        if (data == null) return fallback;
        var value = data.path(field);
        return value.isTextual() && !value.asText().isBlank()
                ? value.asText().strip().codePoints().limit(255)
                    .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString()
                : fallback;
    }

    private record RecContact(UUID recruiterId, RecApplication application) {}

    private record RecApplication(UUID id, UUID companyId, UUID candidateUserId,
                                  JsonNode answers, JsonNode jobSnapshot) {}
}
