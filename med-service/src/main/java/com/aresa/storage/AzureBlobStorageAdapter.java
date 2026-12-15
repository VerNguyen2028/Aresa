package com.aresa.storage;

import com.azure.core.util.BinaryData;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.models.BlobHttpHeaders;
import com.azure.storage.blob.options.BlobParallelUploadOptions;
import com.aresa.exception.ResourceNotFoundException;
import org.springframework.util.StringUtils;

/**
 * Azure Blob Storage implementation using {@code BlobServiceClient} and a single logical container
 * partitioned by key prefix ({@code purpose/ownerService/fileId/vN}).
 */
public class AzureBlobStorageAdapter implements BlobStoragePort {

    private final BlobServiceClient serviceClient;
    private final String containerName;
    private volatile BlobContainerClient containerClient;

    public AzureBlobStorageAdapter(BlobServiceClient serviceClient, String containerName) {
        this.serviceClient = serviceClient;
        this.containerName = StringUtils.hasText(containerName) ? containerName.trim() : "aresa-media";
    }

    @Override
    public String providerName() {
        return "AZURE_BLOB";
    }

    @Override
    public void put(String blobKey, byte[] bytes, String contentType) {
        BlobClient blobClient = container().getBlobClient(normalizeKey(blobKey));
        BlobParallelUploadOptions options = new BlobParallelUploadOptions(BinaryData.fromBytes(bytes));
        if (StringUtils.hasText(contentType)) {
            options.setHeaders(new BlobHttpHeaders().setContentType(contentType));
        }
        blobClient.uploadWithResponse(options, null, null);
    }

    @Override
    public byte[] get(String blobKey) {
        BlobClient blobClient = container().getBlobClient(normalizeKey(blobKey));
        if (!Boolean.TRUE.equals(blobClient.exists())) {
            throw new ResourceNotFoundException("Không tìm thấy tệp trong Azure Blob Storage: " + blobKey);
        }
        return blobClient.downloadContent().toBytes();
    }

    @Override
    public boolean exists(String blobKey) {
        return Boolean.TRUE.equals(container().getBlobClient(normalizeKey(blobKey)).exists());
    }

    @Override
    public void delete(String blobKey) {
        container().getBlobClient(normalizeKey(blobKey)).deleteIfExists();
    }

    private BlobContainerClient container() {
        BlobContainerClient client = this.containerClient;
        if (client == null) {
            synchronized (this) {
                client = this.containerClient;
                if (client == null) {
                    client = serviceClient.getBlobContainerClient(containerName);
                    client.createIfNotExists();
                    this.containerClient = client;
                }
            }
        }
        return client;
    }

    private static String normalizeKey(String key) {
        return key.startsWith("/") ? key.substring(1) : key;
    }
}
