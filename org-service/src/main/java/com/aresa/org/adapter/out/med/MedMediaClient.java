package com.aresa.org.adapter.out.med;

import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

@Component
public class MedMediaClient {

    private final RestClient client;
    private final String serviceToken;
    private final boolean configured;

    public MedMediaClient(
            @Value("${app.med.base-url:}") String baseUrl,
            @Value("${app.med.token:}") String serviceToken) {
        this.serviceToken = serviceToken == null ? "" : serviceToken.trim();
        this.configured = StringUtils.hasText(baseUrl) && StringUtils.hasText(this.serviceToken);
        if (this.configured) {
            var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
            var factory = new JdkClientHttpRequestFactory(http);
            factory.setReadTimeout(Duration.ofSeconds(10));
            this.client = RestClient.builder().baseUrl(baseUrl.trim()).requestFactory(factory).build();
        } else {
            this.client = null;
        }
    }

    public Optional<MediaPayload> fetch(UUID fileId) {
        if (!configured || fileId == null) {
            return Optional.empty();
        }
        try {
            ResponseEntity<byte[]> response = client.get()
                    .uri("/internal/med/files/{fileId}/content", fileId)
                    .header("X-Service-Token", serviceToken)
                    .retrieve()
                    .toEntity(byte[].class);
            byte[] body = response.getBody();
            if (body == null || body.length == 0) {
                return Optional.empty();
            }
            MediaType type = response.getHeaders().getContentType();
            String contentType = type != null ? type.toString() : MediaType.APPLICATION_OCTET_STREAM_VALUE;
            String encodedName = response.getHeaders().getFirst("X-File-Name");
            String fileName = StringUtils.hasText(encodedName)
                    ? URLDecoder.decode(encodedName, StandardCharsets.UTF_8)
                    : fileId.toString();
            return Optional.of(new MediaPayload(fileName, contentType, body));
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    public record MediaPayload(String fileName, String contentType, byte[] bytes) {}
}
