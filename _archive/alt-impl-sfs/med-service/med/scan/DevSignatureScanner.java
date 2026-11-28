package com.aresa.med.scan;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** DEV ONLY: chỉ bắt chuỗi EICAR ở đầu file. Bật ClamAV (med.scan.clamav.enabled=true) cho môi trường thật. */
@Component
@Slf4j
@ConditionalOnProperty(name = "med.scan.clamav.enabled", havingValue = "false", matchIfMissing = true)
public class DevSignatureScanner implements MalwareScanner {
    private static final String EICAR = "EICAR-STANDARD-ANTIVIRUS-TEST-FILE";

    @Override
    public ScanOutcome scan(Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            String head = new String(in.readNBytes(4096), StandardCharsets.ISO_8859_1);
            return head.contains(EICAR) ? ScanOutcome.infected("EICAR") : ScanOutcome.clean();
        } catch (IOException e) {
            log.warn("Dev scan IO error: {}", e.getMessage());
            return ScanOutcome.error("IO_ERROR");
        }
    }
}
