package com.aresa.med.storage;

import com.aresa.med.common.ApiException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class LocalBlobStorage implements BlobStorage {
    private final Path root;

    public LocalBlobStorage(@Value("${med.storage.root:./data/media}") String rootDir) throws IOException {
        this.root = Path.of(rootDir).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }

    private Path resolve(String key) {
        Path p = root.resolve(key).normalize();
        if (!p.startsWith(root)) {                       // chặn path traversal
            throw new IllegalArgumentException("Invalid storage key");
        }
        return p;
    }

    @Override
    public WriteResult write(String key, InputStream in, long maxBytes) throws IOException {
        Path p = resolve(key);
        Files.createDirectories(p.getParent());
        MessageDigest md = sha256();
        long total = 0;
        boolean exceeded = false;
        try (OutputStream out = Files.newOutputStream(p, StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                total += n;
                if (total > maxBytes) { exceeded = true; break; }
                md.update(buf, 0, n);
                out.write(buf, 0, n);
            }
        }
        if (exceeded) {
            Files.deleteIfExists(p);
            throw ApiException.tooLarge("Tệp vượt giới hạn " + maxBytes + " byte");
        }
        return new WriteResult(total, HexFormat.of().formatHex(md.digest()));
    }

    @Override
    public InputStream open(String key) throws IOException {
        return Files.newInputStream(resolve(key));
    }

    @Override
    public Path toLocalPath(String key) { return resolve(key); }

    @Override
    public void move(String fromKey, String toKey) throws IOException {
        Path to = resolve(toKey);
        Files.createDirectories(to.getParent());
        Files.move(resolve(fromKey), to, StandardCopyOption.REPLACE_EXISTING);
    }

    @Override
    public void delete(String key) throws IOException {
        Files.deleteIfExists(resolve(key));
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
