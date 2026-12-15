package com.aresa.storage;

import com.aresa.exception.BadRequestException;
import com.aresa.exception.ResourceNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Local disk fallback used when Azure Blob credentials are absent (local dev / pre-provisioning).
 */
public class LocalFilesystemStorageAdapter implements BlobStoragePort {

    private final Path rootDir;

    public LocalFilesystemStorageAdapter(Path rootDir) {
        this.rootDir = rootDir.toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootDir);
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot initialize local media storage directory: " + this.rootDir, ex);
        }
    }

    @Override
    public String providerName() {
        return "LOCAL_DISK";
    }

    @Override
    public void put(String blobKey, byte[] bytes, String contentType) {
        Path target = resolveSafe(blobKey);
        try {
            Files.createDirectories(target.getParent());
            Path temp = Files.createTempFile(target.getParent(), ".upload-", ".tmp");
            Files.write(temp, bytes);
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể ghi tệp media vào bộ nhớ cục bộ.", ex);
        }
    }

    @Override
    public byte[] get(String blobKey) {
        Path target = resolveSafe(blobKey);
        if (!Files.isRegularFile(target)) {
            throw new ResourceNotFoundException("Không tìm thấy dữ liệu tệp.");
        }
        try {
            return Files.readAllBytes(target);
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể đọc dữ liệu tệp.", ex);
        }
    }

    @Override
    public boolean exists(String blobKey) {
        return Files.isRegularFile(resolveSafe(blobKey));
    }

    @Override
    public void delete(String blobKey) {
        try {
            Files.deleteIfExists(resolveSafe(blobKey));
        } catch (IOException ignored) {
            // Best-effort cleanup
        }
    }

    private Path resolveSafe(String blobKey) {
        String clean = blobKey == null ? "" : blobKey.replace('\\', '/').replaceAll("^/+", "");
        if (clean.isBlank() || clean.contains("..")) {
            throw new BadRequestException("Khóa lưu trữ không hợp lệ.");
        }
        Path resolved = rootDir.resolve(clean).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new BadRequestException("Khóa lưu trữ vượt phạm vi thư mục.");
        }
        return resolved;
    }
}
