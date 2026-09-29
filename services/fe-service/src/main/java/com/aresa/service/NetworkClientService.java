package com.aresa.service;

import com.aresa.common.ApiResponse;
import com.aresa.dto.RelationshipResponse;
import com.aresa.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import java.time.Duration;
import java.util.Objects;

@Service
public class NetworkClientService {
    private final RestClient client;

    public NetworkClientService(
            @Value("${app.services.net-url:http://localhost:8080}") String url,
            @Value("${app.services.net-connect-timeout-ms:1000}") int connectTimeout,
            @Value("${app.services.net-read-timeout-ms:2000}") int readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Objects.requireNonNull(Duration.ofMillis(connectTimeout)));
        factory.setReadTimeout(Objects.requireNonNull(Duration.ofMillis(readTimeout)));
        this.client = RestClient.builder()
                .baseUrl(Objects.requireNonNull(url))
                .requestFactory(factory)
                .build();
    }

    public RelationshipResponse getRelationship(String currentUserId, String targetUserId) {
        Objects.requireNonNull(currentUserId);
        Objects.requireNonNull(targetUserId);
        try {
            ApiResponse<RelationshipResponse> response = client.get()
                    .uri("/api/v1/network/{userId}/relationship", targetUserId)
                    // Chỉ an toàn khi NET nằm sau Gateway nội bộ xác thực header.
                    .header("X-User-Id", currentUserId)
                    .retrieve()
                    .body(new ParameterizedTypeReference<ApiResponse<RelationshipResponse>>() {});
            if (response == null || response.getData() == null
                    || !targetUserId.equals(response.getData().targetUserId())) {
                throw new ServiceUnavailableException("NET trả về dữ liệu quan hệ không hợp lệ");
            }
            return response.getData();
        } catch (RestClientException ex) {
            throw new ServiceUnavailableException("Không thể xác minh quan hệ từ NET", ex);
        }
    }
}
