package com.aresa.rec.application;

import com.aresa.rec.application.port.in.RecruitmentUseCases;
import com.aresa.rec.application.port.out.CandidateCvStore;
import com.aresa.rec.application.port.out.CandidateCvStore.Content;
import com.aresa.rec.application.port.out.CandidateCvStore.FileRef;
import com.aresa.rec.exception.BusinessException;
import com.aresa.rec.security.Actor;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.zip.ZipInputStream;
import org.springframework.stereotype.Service;

@Service
public class CandidateCvService {
    public static final int MAX_FILE_BYTES = 5_000_000;
    private static final int MAX_DOCX_EXPANSION = 32 * 1024 * 1024;
    private static final String PDF = "application/pdf";
    private static final String DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    private final CandidateCvStore store;
    private final RecruitmentUseCases recruitment;

    public CandidateCvService(CandidateCvStore store, RecruitmentUseCases recruitment) {
        this.store = store;
        this.recruitment = recruitment;
    }

    public List<FileRef> list(Actor actor) {
        requireMember(actor);
        return store.list(actor.userId());
    }

    public FileRef upload(Actor actor, String filename, byte[] bytes) {
        requireMember(actor);
        String name = filename.strip();
        if (name.isEmpty() || name.length() > 255 || name.contains("/") || name.contains("\\")
                || name.codePoints().anyMatch(Character::isISOControl)) {
            throw new BusinessException(400, "Tên tệp CV không hợp lệ.");
        }
        if (bytes.length == 0) throw new BusinessException(400, "Tệp CV trống.");
        if (bytes.length > MAX_FILE_BYTES) throw new BusinessException(413, "Tệp CV vượt quá 5 MB.");
        String extension = name.toLowerCase(Locale.ROOT);
        String mimeType;
        if (extension.endsWith(".pdf") && bytes.length >= 5
                && new String(bytes, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-")) {
            mimeType = PDF;
        } else if (extension.endsWith(".docx") && isDocx(bytes)) {
            mimeType = DOCX;
        } else {
            throw new BusinessException(415, "Vui lòng chọn tệp CV PDF hoặc DOCX hợp lệ.");
        }
        return store.create(actor.userId(), name, mimeType, bytes);
    }

    public Content ownContent(Actor actor, UUID id) {
        requireMember(actor);
        return content(actor.userId(), id);
    }

    public Content applicationContent(Actor actor, UUID id) {
        var application = recruitment.application(id, actor);
        if (application.cvFileId() == null) throw missingCv();
        Content cv = content(application.candidateUserId(), application.cvFileId());
        if (!Objects.equals(cv.file().cvFileVersion(), application.cvFileVersion())) throw missingCv();
        return cv;
    }

    private Content content(UUID owner, UUID id) {
        return store.content(owner, id).orElseThrow(CandidateCvService::missingCv);
    }

    private static BusinessException missingCv() {
        return new BusinessException(404, "Tệp CV không khả dụng.");
    }

    private static void requireMember(Actor actor) {
        if (!actor.isMember()) throw new BusinessException(403, "Chức năng lưu CV chỉ dành cho ứng viên.");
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
