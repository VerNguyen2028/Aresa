package com.aresa.storage;

import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.common.StorageSharedKeyCredential;
import java.nio.file.Path;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Configuration
@Slf4j
public class StorageConfig {

    @Bean
    public BlobStoragePort blobStoragePort(
            @Value("${app.med.azure.connection-string:}") String connectionString,
            @Value("${app.med.azure.account-name:}") String accountName,
            @Value("${app.med.azure.account-key:}") String accountKey,
            @Value("${app.med.azure.endpoint:}") String endpoint,
            @Value("${app.med.azure.container:aresa-media}") String container,
            @Value("${app.med.local-dir:/var/tmp/aresa-med-blobs}") String localDir) {

        if (StringUtils.hasText(connectionString)) {
            BlobServiceClient client = new BlobServiceClientBuilder()
                    .connectionString(connectionString.trim())
                    .buildClient();
            log.info("MED storage initialized using AZURE_BLOB (connection string, container={})", container);
            return new AzureBlobStorageAdapter(client, container);
        }

        if (StringUtils.hasText(accountName) && StringUtils.hasText(accountKey)) {
            String resolvedEndpoint = StringUtils.hasText(endpoint)
                    ? endpoint.trim()
                    : "https://" + accountName.trim() + ".blob.core.windows.net";
            BlobServiceClient client = new BlobServiceClientBuilder()
                    .endpoint(resolvedEndpoint)
                    .credential(new StorageSharedKeyCredential(accountName.trim(), accountKey.trim()))
                    .buildClient();
            log.info("MED storage initialized using AZURE_BLOB (account={}, container={})", accountName, container);
            return new AzureBlobStorageAdapter(client, container);
        }

        log.info("MED Azure Blob credentials not configured; using LOCAL_DISK fallback at {}", localDir);
        return new LocalFilesystemStorageAdapter(Path.of(localDir));
    }
}
