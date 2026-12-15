package com.aresa.rec.service;

import com.aresa.rec.application.CandidateCvService;
import com.aresa.rec.application.dto.ApplicationResponse;
import com.aresa.rec.application.port.in.RecruitmentUseCases;
import com.aresa.rec.application.port.out.CandidateCvStore;
import com.aresa.rec.exception.BusinessException;
import com.aresa.rec.security.Actor;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CandidateCvServiceTests {
    private final CandidateCvStore store = mock(CandidateCvStore.class);
    private final RecruitmentUseCases recruitment = mock(RecruitmentUseCases.class);
    private final CandidateCvService cvs = new CandidateCvService(store, recruitment);
    private final Actor owner = new Actor(UUID.randomUUID(), Set.of("member"), "member");
    private final Actor company = new Actor(UUID.randomUUID(), Set.of("company"), "company");
    private final UUID id = UUID.randomUUID();

    @Test
    void removeIsScopedToMemberAndDoesNotRevealForeignFiles() {
        assertEquals(403, assertThrows(BusinessException.class, () -> cvs.remove(company, id)).status());
        verifyNoInteractions(store);
        assertEquals(404, assertThrows(BusinessException.class, () -> cvs.remove(owner, id)).status());
        verify(store).remove(owner.userId(), id);
    }

    @Test
    void removedFileIsAvailableOnlyThroughAuthorizedApplication() {
        when(store.remove(owner.userId(), id)).thenReturn(true);
        cvs.remove(owner, id);
        assertEquals(404, assertThrows(BusinessException.class, () -> cvs.ownContent(owner, id)).status());
        verify(store).content(owner.userId(), id, false);

        var applicationId = UUID.randomUUID();
        var application = mock(ApplicationResponse.class);
        when(recruitment.application(applicationId, company)).thenReturn(application);
        when(application.candidateUserId()).thenReturn(owner.userId());
        when(application.cvFileId()).thenReturn(id);
        when(application.cvFileVersion()).thenReturn("v1");
        var file = new CandidateCvStore.FileRef(id, "v1", "cv.pdf", "application/pdf", 1L, Instant.now());
        var cv = new CandidateCvStore.Content(file, new byte[]{1});
        when(store.content(owner.userId(), id, true)).thenReturn(Optional.of(cv));
        assertSame(cv, cvs.applicationContent(company, applicationId));
    }
}
