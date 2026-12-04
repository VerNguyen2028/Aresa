package com.aresa.rec.application;

import com.aresa.rec.exception.BusinessException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.ZipInputStream;

record RecruitmentDocument(String filename, String mimeType) {
    static final int MAX_BYTES = 5_000_000;
    private static final int MAX_DOCX_EXPANSION = 32 * 1024 * 1024;

    static RecruitmentDocument validate(String filename, byte[] bytes, String label) {
        String name = filename == null ? "" : filename.strip();
        if (name.isEmpty() || name.length() > 255 || name.contains("/") || name.contains("\\")
                || name.codePoints().anyMatch(Character::isISOControl)) {
            throw new BusinessException(400, "Tên tệp " + label + " không hợp lệ.");
        }
        if (bytes.length == 0) throw new BusinessException(400, "Tệp " + label + " trống.");
        if (bytes.length > MAX_BYTES) throw new BusinessException(413, "Tệp " + label + " vượt quá 5 MB.");

        String extension = name.toLowerCase(Locale.ROOT);
        if (extension.endsWith(".pdf") && bytes.length >= 5
                && new String(bytes, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-")) {
            return new RecruitmentDocument(name, "application/pdf");
        }
        if (extension.endsWith(".docx") && isDocx(bytes)) {
            return new RecruitmentDocument(name, "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        }
        throw new BusinessException(415, "Vui lòng chọn tệp " + label + " PDF hoặc DOCX hợp lệ.");
    }

    private static boolean isDocx(byte[] bytes) {
        try (var zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            boolean contentTypes = false;
            boolean document = false;
            int expanded = 0;
            int entries = 0;
            byte[] buffer = new byte[8192];
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (++entries > 1024) return false;
                for (int read; (read = zip.read(buffer)) != -1;) {
                    expanded += read;
                    if (expanded > MAX_DOCX_EXPANSION) return false;
                }
                contentTypes |= !entry.isDirectory() && "[Content_Types].xml".equals(entry.getName());
                document |= !entry.isDirectory() && "word/document.xml".equals(entry.getName());
            }
            return contentTypes && document;
        } catch (IOException | IllegalArgumentException e) {
            return false;
        }
    }
}
