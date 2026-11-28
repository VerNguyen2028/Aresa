package com.aresa.med.service;

import com.aresa.med.domain.Purpose;
import java.util.Optional;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Giới hạn theo purpose (SFS MED-X01). Quy ước MB = 1024*1024 là TẠM (SFS-OI-03 chưa chốt).
 * Purpose chưa có giới hạn trong SRS bị TẮT cho tới khi cấu hình med.limits.<purpose>-bytes.
 */
@Component
public class LimitPolicy {
    private static final long MB = 1024L * 1024L;
    private final Environment env;

    public LimitPolicy(Environment env) { this.env = env; }

    public Optional<Long> maxBytes(Purpose p) {
        return switch (p) {
            case CV -> Optional.of(5 * MB);
            case AVATAR, COVER -> Optional.of(8 * MB);
            case COMPANY_LOGO -> Optional.of(2 * MB);
            case FEATURED -> Optional.of(100 * MB);
            case CHATBOT_SOURCE -> Optional.of(10 * MB);
            default -> Optional.ofNullable(env.getProperty(
                    "med.limits." + p.name().toLowerCase().replace('_', '-') + "-bytes", Long.class));
        };
    }
}
