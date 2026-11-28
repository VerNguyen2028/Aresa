package com.aresa.med.scan;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** clamd qua giao thức zINSTREAM (TCP). Timeout/lỗi => ERROR (không bao giờ coi là sạch). */
@Component
@Slf4j
@ConditionalOnProperty(name = "med.scan.clamav.enabled", havingValue = "true")
public class ClamAvScanner implements MalwareScanner {
    @Value("${med.scan.clamav.host:localhost}") private String host;
    @Value("${med.scan.clamav.port:3310}") private int port;
    @Value("${med.scan.clamav.timeout-ms:15000}") private int timeoutMs;

    @Override
    public ScanOutcome scan(Path file) {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(host, port), timeoutMs);
            s.setSoTimeout(timeoutMs);
            OutputStream out = new BufferedOutputStream(s.getOutputStream());
            out.write("zINSTREAM\0".getBytes(StandardCharsets.US_ASCII));
            byte[] buf = new byte[8192];
            try (InputStream in = Files.newInputStream(file)) {
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(ByteBuffer.allocate(4).putInt(n).array());
                    out.write(buf, 0, n);
                }
            }
            out.write(new byte[]{0, 0, 0, 0});
            out.flush();
            String resp = new String(s.getInputStream().readAllBytes(), StandardCharsets.US_ASCII).trim();
            if (resp.endsWith("OK")) return ScanOutcome.clean();
            if (resp.contains("FOUND")) return ScanOutcome.infected(resp);
            return ScanOutcome.error("UNEXPECTED_RESPONSE");
        } catch (IOException e) {
            log.warn("ClamAV error: {}", e.getMessage());
            return ScanOutcome.error("SCAN_UNAVAILABLE");
        }
    }
}
