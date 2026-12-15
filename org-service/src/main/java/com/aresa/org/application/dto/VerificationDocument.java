package com.aresa.org.application.dto;

import com.aresa.org.exception.OrgException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;

public record VerificationDocument(UUID id, String name, String contentType, byte[] content) {
    public static final int MAX_BYTES = 5 * 1024 * 1024;

    public static VerificationDocument fromUpload(UUID companyId, String key, String name, byte[] content) {
        if (content.length == 0 || content.length > MAX_BYTES) {
            throw new OrgException(400, "Giấy tờ xác minh phải có dung lượng từ 1 byte đến 5 MB.");
        }
        String type;
        if (startsWith(content, 0x25, 0x50, 0x44, 0x46, 0x2d) &&
                new String(content, Math.max(0, content.length - 1024), Math.min(1024, content.length),
                        StandardCharsets.ISO_8859_1).stripTrailing().endsWith("%%EOF")) {
            type = "application/pdf";
        } else if (startsWith(content, 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)) {
            type = "image/png";
        } else if (startsWith(content, 0xff, 0xd8, 0xff) && content.length > 4
                && content[content.length - 2] == (byte) 0xff && content[content.length - 1] == (byte) 0xd9) {
            type = "image/jpeg";
        } else {
            throw new OrgException(400, "Giấy tờ xác minh phải là tệp PDF, PNG hoặc JPEG hợp lệ.");
        }
        String safeName = name == null ? "" : name.strip();
        if (safeName.isEmpty() || safeName.length() > 200 || safeName.indexOf('/') >= 0
                || safeName.indexOf('\\') >= 0 || safeName.chars().anyMatch(Character::isISOControl)) {
            throw new OrgException(400, "Tên giấy tờ xác minh không hợp lệ.");
        }
        UUID id = UUID.nameUUIDFromBytes((companyId + ":" + key).getBytes(StandardCharsets.UTF_8));
        return new VerificationDocument(id, safeName, type, content);
    }

    public JsonNode evidence() {
        var evidence = JsonNodeFactory.instance.arrayNode();
        evidence.addObject().put("fileId", id.toString()).put("fileName", name)
                .put("mimeType", contentType).put("storage", "org").put("sha256", sha256());
        return evidence;
    }

    private String sha256() {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }

    private static boolean startsWith(byte[] bytes, int... signature) {
        if (bytes.length <= signature.length) return false;
        for (int i = 0; i < signature.length; i++) {
            if (Byte.toUnsignedInt(bytes[i]) != signature[i]) return false;
        }
        return true;
    }
}
