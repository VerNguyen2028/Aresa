package com.aresa.rec.application;

import com.aresa.rec.application.port.in.RecruitmentUseCases;
import com.aresa.rec.application.port.out.CandidateCvStore;
import com.aresa.rec.application.port.out.CandidateCvStore.Content;
import com.aresa.rec.application.port.out.CandidateCvStore.FileRef;
import com.aresa.rec.exception.BusinessException;
import com.aresa.rec.security.Actor;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CandidateCvService {
    public static final int MAX_FILE_BYTES = RecruitmentDocument.MAX_BYTES;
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
        var document = RecruitmentDocument.validate(filename, bytes, "CV");
        return store.create(actor.userId(), document.filename(), document.mimeType(), bytes);
    }

    @Transactional
    public void remove(Actor actor, UUID id) {
        requireMember(actor);
        if (!store.remove(actor.userId(), id)) throw missingCv();
    }

    public Content ownContent(Actor actor, UUID id) {
        requireMember(actor);
        return store.content(actor.userId(), id, false).orElseThrow(CandidateCvService::missingCv);
    }

    public Content applicationContent(Actor actor, UUID id) {
        var application = recruitment.application(id, actor);
        if (application.cvFileId() == null) throw missingCv();
        Content cv = store.content(application.candidateUserId(), application.cvFileId(), true)
                .orElseThrow(CandidateCvService::missingCv);
        if (!Objects.equals(cv.file().cvFileVersion(), application.cvFileVersion())) throw missingCv();
        return cv;
    }

    private static BusinessException missingCv() {
        return new BusinessException(404, "Tệp CV không khả dụng.");
    }

    private static void requireMember(Actor actor) {
        if (!actor.isMember()) throw new BusinessException(403, "Chức năng lưu CV chỉ dành cho ứng viên.");
    }
}
