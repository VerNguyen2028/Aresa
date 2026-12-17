package com.aresa.org.service;

import com.aresa.org.application.dto.CompanyProfileRequest;
import com.aresa.org.application.dto.DeactivateCompanyRequest;
import com.aresa.org.application.dto.UpdateCompanyRequest;
import com.aresa.org.application.dto.VerificationDecisionRequest;
import com.aresa.org.application.dto.VerificationSubmissionRequest;
import com.aresa.org.domain.model.CompanyPage;
import com.aresa.org.domain.model.PageVerificationRequest;
import com.aresa.org.exception.OrgException;
import com.aresa.org.domain.model.CompanyStatus;
import com.aresa.org.domain.model.VerificationStatus;
import com.aresa.org.application.CompanyService;
import com.aresa.org.application.port.out.CompanyPages;
import com.aresa.org.application.port.out.VerificationRequests;
import com.aresa.org.application.port.out.VerificationDocuments;
import com.aresa.org.application.port.out.VerificationNotices;
import com.aresa.org.application.dto.VerificationDocument;
import java.nio.charset.StandardCharsets;
import com.aresa.org.application.dto.PageResponse;
import java.util.List;
import com.aresa.org.security.Actor;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CompanyServiceTests {
    private final CompanyPages companies = mock(CompanyPages.class);
    private final VerificationRequests verifications = mock(VerificationRequests.class);
    private final VerificationDocuments documents = mock(VerificationDocuments.class);
    private final VerificationNotices notices = mock(VerificationNotices.class);
    private final CompanyService service = new CompanyService(companies, verifications, documents, notices);
    private final JsonMapper mapper = JsonMapper.builder().build();
    private final Actor owner = new Actor(UUID.randomUUID(), Set.of("company"), "token");
    private final Actor admin = new Actor(UUID.randomUUID(), Set.of("admin"), "token");
    private CompanyPage company;

    @BeforeEach
    void setup() {
        company = new CompanyPage(owner.userId(), profile("aresa").toProfile(), Instant.now());
        ReflectionTestUtils.setField(company, "version", 0L);
        when(companies.findForUpdate(company.getCompanyId())).thenReturn(Optional.of(company));
        when(companies.findByCompanyId(company.getCompanyId())).thenReturn(Optional.of(company));
        when(companies.store(any())).thenAnswer(call -> {
            CompanyPage value = call.getArgument(0);
            ReflectionTestUtils.setField(value, "version", value.getVersion() == null ? 0L : value.getVersion() + 1);
            return value;
        });
        when(verifications.store(any())).thenAnswer(call -> {
            PageVerificationRequest value = call.getArgument(0);
            ReflectionTestUtils.setField(value, "version", value.getVersion() == null ? 0L : value.getVersion() + 1);
            return value;
        });
    }

    @Test
    void newCompanyUsesAuthenticatedOwnerAndCannotRecruit() {
        var response = service.create(profile("new-company"), owner);
        assertEquals(owner.userId(), response.createdByUserId());
        assertNotNull(response.accountId());
        assertNotEquals(response.accountId(), response.company().companyId());
        assertEquals(CompanyStatus.UNVERIFIED, response.company().status());
        assertFalse(response.company().verified());
        assertFalse(response.company().canRecruit());
    }

    @Test
    void candidatesCannotCreateCompanyPages() {
        var candidate = new Actor(UUID.randomUUID(), Set.of("member"), "token");
        assertStatus(403, () -> service.create(profile("new-company"), candidate));
        verify(companies, never()).store(any());
    }

    @Test
    void anotherEmployerCannotReadPrivateDataOrRecruitmentAccess() {
        var outsider = new Actor(UUID.randomUUID(), Set.of("company"), "token");
        assertStatus(403, () -> service.manage(company.getCompanyId(), outsider));
        assertStatus(403, () -> service.recruitmentAccess(company.getCompanyId(), outsider));
        assertStatus(403, () -> service.verification(company.getCompanyId(), outsider));
    }

    @Test
    void ownersCanRediscoverTheirUnverifiedPagesWithoutListingOtherCompanies() {
        when(companies.findByCreatedByUserId(owner.userId(), 0, 20))
                .thenReturn(new PageResponse<>(List.of(company), 1, 0, 20, 1));
        var response = service.managedCompanies(0, 20, owner);
        assertEquals(1, response.items().size());
        assertEquals(CompanyStatus.UNVERIFIED, response.items().getFirst().company().status());
        verify(companies).findByCreatedByUserId(owner.userId(), 0, 20);
        verify(companies, never()).findAll(anyInt(), anyInt());
    }

    @Test
    void staleVersionAndPendingReviewPreventProfileEdits() {
        assertStatus(409, () -> service.update(company.getCompanyId(), new UpdateCompanyRequest(7L, profile("updated")), owner));
        company.markPending(Instant.now());
        assertStatus(409, () -> service.update(company.getCompanyId(), new UpdateCompanyRequest(0L, profile("updated")), owner));
        verify(companies, never()).store(any());
    }

    @Test
    void submissionMarksCompanyPendingAndKeepsIdentityServerOwned() {
        var response = service.submitVerification(company.getCompanyId(), submission("submit-1", 0L), owner);
        assertEquals(owner.userId(), response.requestedByUserId());
        assertEquals(company.getCompanyId(), response.companyId());
        assertEquals(VerificationStatus.PENDING, response.status());
        assertEquals(CompanyStatus.PENDING, company.getStatus());
        assertFalse(company.canRecruit());
    }

    @Test
    void repeatedSubmissionReturnsExistingDecisionBeforeStaleVersionOrStateChecks() {
        var existing = pendingVerification("submit-1");
        existing.decide(admin.userId(), true, null, Instant.now());
        company.decideVerification(true, Instant.now());
        ReflectionTestUtils.setField(company, "version", 12L);
        when(verifications.load(company.getCompanyId())).thenReturn(Optional.of(existing));

        var retry = service.submitVerification(company.getCompanyId(), submission("submit-1", 0L), owner);

        assertEquals(VerificationStatus.APPROVED, retry.status());
        assertTrue(company.canRecruit());
        verify(companies, never()).store(any());
        verify(verifications, never()).store(any());
    }

    @Test
    void sameKeyWithDifferentPayloadAndNewKeyWhilePendingConflict() {
        var existing = pendingVerification("submit-1");
        company.markPending(Instant.now());
        when(verifications.load(company.getCompanyId())).thenReturn(Optional.of(existing));
        var changed = new VerificationSubmissionRequest(0L, "submit-1", mapper.readTree("{\"taxId\":\"changed\"}"),
                mapper.readTree("[{\"fileId\":\"proof\"}]"));
        assertStatus(409, () -> service.submitVerification(company.getCompanyId(), changed, owner));
        assertStatus(409, () -> service.submitVerification(company.getCompanyId(), submission("submit-2", 0L), owner));
    }

    @Test
    void onlyAdminCanDecideAndApprovalEnablesRecruitment() {
        var verification = pendingVerification("submit-1");
        company.markPending(Instant.now());
        when(verifications.load(company.getCompanyId())).thenReturn(Optional.of(verification));
        var document = submission("submit-1", 0L).document();
        var decision = new VerificationDecisionRequest(0L, 0L, true, null, document.id());
        assertStatus(403, () -> service.decide(company.getCompanyId(), decision, owner));

        assertStatus(400, () -> service.decide(company.getCompanyId(), decision, admin));
        when(documents.exists(company.getCompanyId(), document.id())).thenReturn(true);
        var response = service.decide(company.getCompanyId(), decision, admin);

        assertEquals(VerificationStatus.APPROVED, response.status());
        verifyNoInteractions(notices);
        assertEquals(admin.userId(), response.reviewedByUserId());
        assertTrue(company.canRecruit());
        assertTrue(service.recruitmentAccess(company.getCompanyId(), owner).canRecruit());
    }

    @Test
    void rejectionNeedsReasonAndBothVersionsMustMatch() {
        company.markPending(Instant.now());
        when(verifications.load(company.getCompanyId())).thenReturn(Optional.of(pendingVerification("submit-1")));
        assertStatus(409, () -> service.decide(company.getCompanyId(), new VerificationDecisionRequest(0L, 9L, true, null), admin));
        assertStatus(400, () -> service.decide(company.getCompanyId(), new VerificationDecisionRequest(0L, 0L, false, " "), admin));
        verifyNoInteractions(notices);
        var response = service.decide(company.getCompanyId(),
                new VerificationDecisionRequest(0L, 0L, false, "  Giấy phép đã hết hạn  "), admin);
        assertEquals("Giấy phép đã hết hạn", response.decisionReason());
        verify(notices).enqueueRejection(company.getCompanyId(), owner.userId(), company.getName(), response.decisionReason());
        assertEquals(CompanyStatus.REJECTED, company.getStatus());
        assertFalse(company.canRecruit());
    }

    @Test
    void editingAVerifiedPageRequiresVerificationAgain() {
        company.decideVerification(true, Instant.now());
        var response = service.update(company.getCompanyId(), new UpdateCompanyRequest(0L, profile("new-name")), owner);
        assertEquals(CompanyStatus.UNVERIFIED, response.company().status());
        assertFalse(response.company().canRecruit());
        assertNull(response.verifiedAt());
    }

    @Test
    void deactivationRevokesRecruitmentAndPreventsEditingOrSubmission() {
        company.decideVerification(true, Instant.now());
        var response = service.deactivate(company.getCompanyId(), new DeactivateCompanyRequest(0L, "Ngừng hoạt động"), owner);
        assertEquals(CompanyStatus.DEACTIVATED, response.company().status());
        assertFalse(service.get(company.getCompanyId()).canRecruit());
        assertStatus(409, () -> service.update(company.getCompanyId(), new UpdateCompanyRequest(1L, profile("updated")), owner));
        assertStatus(409, () -> service.submitVerification(company.getCompanyId(), submission("new-request", 1L), owner));
    }

    @Test
    void verificationJsonShapeAndSizeAreBounded() {
        var arrayInfo = new VerificationSubmissionRequest(0L, "bad", mapper.readTree("[]"), mapper.readTree("[1]"));
        assertStatus(400, () -> service.submitVerification(company.getCompanyId(), arrayInfo, owner));
        var oversized = new VerificationSubmissionRequest(0L, "large",
                mapper.readTree("{\"value\":\"" + "x".repeat(64_000) + "\"}"), mapper.readTree("[1]"));
        assertStatus(400, () -> service.submitVerification(company.getCompanyId(), oversized, owner));
    }

    private PageVerificationRequest pendingVerification(String key) {
        var request = new PageVerificationRequest(company.getCompanyId());
        var payload = submission(key, 0L);
        request.submit(owner.userId(), key, payload.businessInfo(), payload.evidence(), Instant.now());
        ReflectionTestUtils.setField(request, "version", 0L);
        return request;
    }

    @Test
    void pendingQueueOnlyContainsCompaniesStillAwaitingReview() {
        when(verifications.findByStatuses(VerificationStatus.PENDING, CompanyStatus.PENDING, 0, 10))
                .thenReturn(new PageResponse<>(List.of(), 0, 0, 10, 0));

        assertEquals(0, service.verificationQueue(VerificationStatus.PENDING, 0, 10, admin).total());

        verify(verifications, never()).findByStatus(eq(VerificationStatus.PENDING), anyInt(), anyInt());
    }

    private VerificationSubmissionRequest submission(String key, long version) {
        var document = VerificationDocument.fromUpload(company.getCompanyId(), key, "company.pdf",
                "%PDF-1.4\n%%EOF\n".getBytes(StandardCharsets.US_ASCII));
        return new VerificationSubmissionRequest(version, key, mapper.readTree("""
                {"legalName":"Aresa QA","taxId":"0123456789","registeredAddress":"12 Nguyễn Văn Linh",
                 "province":"Đà Nẵng","industry":"Phần mềm","contactEmail":"qa@example.test","contactPhone":"0901234567"}
                """), document.evidence(), document);
    }

    private static CompanyProfileRequest profile(String slug) {
        return new CompanyProfileRequest(slug, "Aresa", "Công nghệ", "Phần mềm", "Đà Nẵng",
                null, null, "business@example.com", "0901234567", "https://example.com", true, true);
    }

    private static void assertStatus(int status, org.junit.jupiter.api.function.Executable operation) {
        assertEquals(status, assertThrows(OrgException.class, operation).status());
    }
}
