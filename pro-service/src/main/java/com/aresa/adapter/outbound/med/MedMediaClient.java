package com.aresa.adapter.outbound.med;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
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

    public Optional<byte[]> fetch(UUID fileId) {
        if (!configured || fileId == null) {
            return Optional.empty();
        }
        try {
            byte[] data = client.get()
                    .uri("/internal/med/files/{fileId}/content", fileId)
                    .header("X-Service-Token", serviceToken)
                    .retrieve()
                    .body(byte[].class);
            return data != null && data.length > 0 ? Optional.of(data) : Optional.empty();
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }
}
