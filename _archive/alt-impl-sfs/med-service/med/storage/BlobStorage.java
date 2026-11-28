package com.aresa.med.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

/** Port lưu byte. Prod: adapter Azure Blob (private container, versioning). Dev: LocalBlobStorage. */
public interface BlobStorage {

    record WriteResult(long size, String sha256) {}

    /** Ghi stream, dừng và xóa nếu vượt maxBytes (ném ApiException 413). */
    WriteResult write(String key, InputStream in, long maxBytes) throws IOException;

    InputStream open(String key) throws IOException;

    /** Đường dẫn local để sniff/scan (adapter Azure: tải về thư mục tạm). */
    Path toLocalPath(String key);

    void move(String fromKey, String toKey) throws IOException;

    void delete(String key) throws IOException;
}
