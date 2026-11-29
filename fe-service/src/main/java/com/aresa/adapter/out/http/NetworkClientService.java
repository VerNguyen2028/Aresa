package com.aresa.adapter.out.http;

import com.aresa.dto.NetEnvelope;
import com.aresa.dto.RelationshipResponse;
import com.aresa.dto.BatchRelationshipRequest;
import com.aresa.dto.BatchRelationshipResponse;
import com.aresa.domain.exception.ServiceUnavailableException;
import com.aresa.application.port.out.RelationshipClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import java.time.Duration;
import java.util.function.Supplier;
import java.util.Objects;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.HashMap;
import java.util.List;

@Service
public class NetworkClientService implements RelationshipClient {
    private final RestClient client;

    public NetworkClientService(
            @Value("${app.services.net-url:http://localhost:8080}") String url,
            @Value("${app.services.net-connect-timeout-ms:200}") int connectTimeout,
            @Value("${app.services.net-read-timeout-ms:300}") int readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Objects.requireNonNull(Duration.ofMillis(connectTimeout)));
        factory.setReadTimeout(Objects.requireNonNull(Duration.ofMillis(readTimeout)));
        this.client = RestClient.builder()
                .baseUrl(Objects.requireNonNull(url))
                .requestFactory(factory)
                .build();
    }

    // Package-private seam for Spring mock HTTP tests; production uses constructor above.
    NetworkClientService(RestClient client) {
        this.client = Objects.requireNonNull(client);
    }

    public RelationshipResponse getRelationship(String currentUserId, String targetUserId) {
        Objects.requireNonNull(currentUserId);
        Objects.requireNonNull(targetUserId);
        try {
            NetEnvelope<RelationshipResponse> response = withRetry(() -> client.get()
                    .uri("/api/v1/network/{userId}/relationship", targetUserId)
                    // Chỉ an toàn khi NET nằm sau Gateway nội bộ xác thực header.
                    .header("X-User-Id", currentUserId)
                    .retrieve()
                    .body(new ParameterizedTypeReference<NetEnvelope<RelationshipResponse>>() {}));
            if (response == null || !response.ok() || response.data() == null
                    || !targetUserId.equals(response.data().targetUserId())) {
                throw new ServiceUnavailableException("NET trả về dữ liệu quan hệ không hợp lệ");
            }
            return response.data();
        } catch (RestClientException ex) {
            throw new ServiceUnavailableException("Không thể xác minh quan hệ từ NET", ex);
        }
    }
    /** CT-NET batched facts; malformed/partial NET replies must fail closed. */
    public Map<String, RelationshipResponse> getRelationships(
            String currentUserId, Collection<String> targetUserIds) {
        if (currentUserId == null || currentUserId.isBlank() || targetUserIds == null) {
            throw new IllegalArgumentException("viewer/targets không hợp lệ");
        }
        LinkedHashSet<String> targets = new LinkedHashSet<>(targetUserIds);
        if (targets.isEmpty()) return Map.of();
        if (targets.size() > 100 || targets.stream().anyMatch(id -> id == null || id.isBlank())) {
            throw new IllegalArgumentException("1..100 target IDs là bắt buộc");
        }
        try {
            NetEnvelope<BatchRelationshipResponse> response = withRetry(() -> client.post()
                    .uri("/api/v1/network/relationships/batch")
                    // Only use inside an authenticated, trusted service network.
                    .header("X-User-Id", currentUserId)
                    .body(new BatchRelationshipRequest(List.copyOf(targets)))
                    .retrieve()
                    .body(new ParameterizedTypeReference<NetEnvelope<BatchRelationshipResponse>>() {}));
            if (response == null || !response.ok() || response.data() == null
                    || response.data().items() == null) {
                throw new ServiceUnavailableException("NET không trả đủ relationship facts");
            }
            Map<String, RelationshipResponse> result = new HashMap<>();
            for (RelationshipResponse item : response.data().items()) {
                if (item == null || item.targetUserId() == null
                        || !targets.contains(item.targetUserId())
                        || result.putIfAbsent(item.targetUserId(), item) != null) {
                    throw new ServiceUnavailableException("NET trả relationship fact không hợp lệ");
                }
            }
            if (result.size() != targets.size()) {
                throw new ServiceUnavailableException("NET trả thiếu relationship facts");
            }
            return Map.copyOf(result);
        } catch (RestClientException ex) {
            throw new ServiceUnavailableException("Không thể xác minh quan hệ theo lô từ NET", ex);
        }
    }

    /**
     * Contract §1: mỗi lần gọi tối đa 300 ms; retry tối đa 1 lần và chỉ khi UNAVAILABLE
     * (không kết nối được / HTTP 503). Read timeout KHÔNG retry để không vượt ngân sách độ trễ.
     * Đây là các RPC đọc (facts) nên retry an toàn; lỗi khác fail-closed ngay.
     */
    private static <T> T withRetry(Supplier<T> call) {
        try {
            return call.get();
        } catch (RestClientException ex) {
            if (!isUnavailable(ex)) throw ex;
            return call.get();
        }
    }

    private static boolean isUnavailable(RestClientException ex) {
        if (ex instanceof HttpServerErrorException http) {
            return http.getStatusCode().value() == 503;
        }
        if (ex instanceof ResourceAccessException) {
            Throwable c = ex.getCause();
            return c instanceof java.net.ConnectException
                    || c instanceof java.net.NoRouteToHostException
                    || c instanceof java.net.UnknownHostException
                    || c instanceof java.net.http.HttpConnectTimeoutException
                    || (c instanceof java.net.SocketTimeoutException
                        && String.valueOf(c.getMessage()).toLowerCase().contains("connect"));
        }
        return false;
    }
}
