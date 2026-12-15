package com.aresa.storage;

/**
 * Abstraction for storing binary media/document objects (Azure Blob Storage in production,
 * local filesystem fallback when Azure Storage credentials are not yet supplied).
 */
public interface BlobStoragePort {

    String providerName();

    void put(String blobKey, byte[] bytes, String contentType);

    byte[] get(String blobKey);

    boolean exists(String blobKey);

    void delete(String blobKey);
}
