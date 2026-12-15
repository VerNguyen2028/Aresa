package com.aresa.rec.adapter.out.med;

import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriUtils;

@Component
public class MedStorageClient {
    private static final Logger log = LoggerFactory.getLogger(MedStorageClient.class);

    private final RestClient client;
    private final String serviceToken;
    private final boolean configured;

    public MedStorageClient(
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

    public Optional<UUID> uploadCv(UUID ownerId, String fileName, byte[] bytes) {
        if (!configured) {
            return Optional.empty();
        }
        try {
            StoredMediaResponse response = client.post()
                    .uri("/internal/med/files")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header("X-Service-Token", serviceToken)
                    .header("X-Purpose", "CV")
                    .header("X-Owner-Service", "REC")
                    .header("X-Uploader-Id", ownerId.toString())
                    .header("X-File-Name", UriUtils.encode(fileName, StandardCharsets.UTF_8))
                    .body(bytes)
                    .retrieve()
                    .body(StoredMediaResponse.class);
            return response != null ? Optional.ofNullable(response.fileId()) : Optional.empty();
        } catch (Exception ex) {
            log.warn("Failed uploading CV to med-service, falling back to DB bytea: {}", ex.getMessage());
            return Optional.empty();
        }
    }

    public Optional<byte[]> download(UUID medFileId) {
        if (!configured || medFileId == null) {
            return Optional.empty();
        }
        try {
            byte[] data = client.get()
                    .uri("/internal/med/files/{fileId}/content", medFileId)
                    .header("X-Service-Token", serviceToken)
                    .retrieve()
                    .body(byte[].class);
            return Optional.ofNullable(data);
        } catch (Exception ex) {
            log.warn("Failed fetching file {} from med-service: {}", medFileId, ex.getMessage());
            return Optional.empty();
        }
    }

    private record StoredMediaResponse(UUID fileId) {}
}
