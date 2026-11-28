package com.aresa.gov.service;

import com.aresa.gov.dto.GovDtos.ContentCheckRequest;
import com.aresa.gov.dto.GovDtos.ContentCheckResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * GOV-X02 (rule-based tối thiểu). Chưa có AI moderation: SRS yêu cầu policy/confidence được duyệt trước.
 * Verdict gắn với contentHash: caller phải kiểm lại khi nội dung đổi.
 */
@Service
public class ContentCheckService {
    private final List<String> banned;
    private final String policyVersion;

    public ContentCheckService(@Value("${gov.content.banned-keywords:}") String csv,
                               @Value("${gov.content.policy-version:dev-1}") String policyVersion) {
        this.banned = Arrays.stream(csv.split(",")).map(String::trim).filter(s -> !s.isEmpty())
                .map(s -> s.toLowerCase(Locale.ROOT)).toList();
        this.policyVersion = policyVersion;
    }

    public ContentCheckResponse check(ContentCheckRequest r) {
        String text = r.text() == null ? "" : r.text();
        String lower = text.toLowerCase(Locale.ROOT);
        boolean hit = banned.stream().anyMatch(lower::contains);
        return new ContentCheckResponse(hit ? "DENY" : "ALLOW", policyVersion, sha256(text),
                hit ? List.of("BANNED_KEYWORD") : List.of());   // không lộ từ khóa cụ thể
    }

    private static String sha256(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
