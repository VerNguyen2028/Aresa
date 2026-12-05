package com.aresa.adapter.outbound.recruitment;

import com.aresa.core.port.out.NetworkContacts;
import com.aresa.exception.ForbiddenException;
import com.fasterxml.jackson.databind.JsonNode;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Component
class NetworkContactClient implements NetworkContacts {
    private final RestClient pro;
    private final RestClient net;

    NetworkContactClient(@Value("${PRO_API_URL:http://127.0.0.1:8081}") String profiles,
            @Value("${NET_API_URL:http://127.0.0.1:8092}") String network) {
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        var requests = new JdkClientHttpRequestFactory(http);
        requests.setReadTimeout(Duration.ofSeconds(3));
        pro = RestClient.builder().baseUrl(profiles).requestFactory(requests).build();
        net = RestClient.builder().baseUrl(network).requestFactory(requests).build();
    }

    @Override
    public Names resolveDirectoryContact(UUID senderId, UUID targetId, String token) {
        try {
            var listing = pro.get().uri("/api/v1/candidate-directory/{id}", targetId)
                    .headers(headers -> headers.setBearerAuth(token)).retrieve().body(JsonNode.class);
            if (listing == null || !targetId.toString().equals(listing.path("data").path("accountId").asText()))
                throw new ForbiddenException("Ứng viên không mở liên hệ qua danh bạ.");
            var target = listing.path("data").path("name").asText("Ứng viên");
            String sender = "Người dùng Aresa";
            try {
                var profile = pro.get().uri("/api/v1/profiles/{id}", senderId)
                        .headers(headers -> headers.setBearerAuth(token)).retrieve().body(JsonNode.class);
                if (profile != null) sender = profile.path("data").path("displayName").asText(sender);
            } catch (RestClientResponseException missing) {
                if (missing.getStatusCode().value() != 404) throw missing;
            }
            return new Names(sender, target);
        } catch (RestClientResponseException error) {
            if (error.getStatusCode().value() == 404)
                throw new ForbiddenException("Ứng viên không mở liên hệ qua danh bạ.");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Chưa kiểm tra được hồ sơ ứng viên.");
        } catch (RestClientException error) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Chưa kiểm tra được hồ sơ ứng viên.");
        }
    }

    @Override
    public void requireNotBlocked(UUID senderId, UUID targetId) {
        try {
            var response = net.get().uri("/api/v1/network/{id}/relationship", targetId)
                    .header("X-User-Id", senderId.toString()).retrieve().body(JsonNode.class);
            var blocked = response == null ? null : response.path("data").path("blocked");
            if (blocked == null || !blocked.isBoolean())
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Chưa xác minh được quan hệ mạng lưới.");
            if (blocked.asBoolean()) throw new ForbiddenException("Không thể nhắn tin cho tài khoản này.");
        } catch (RestClientException error) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Chưa xác minh được quan hệ mạng lưới.");
        }
    }
}
