package com.aresa.org.application;

import com.aresa.org.adapter.out.med.MedMediaClient;
import com.aresa.org.adapter.out.med.MedMediaClient.MediaPayload;
import com.aresa.org.application.port.in.CompanyUseCases;
import com.aresa.org.application.port.out.CompanyPages;
import com.aresa.org.application.port.out.VerificationRequests;

import com.aresa.org.application.dto.CompanyManagementResponse;
import com.aresa.org.application.dto.CompanyProfileRequest;
import com.aresa.org.application.dto.CompanyResponse;
import com.aresa.org.application.dto.DeactivateCompanyRequest;
import com.aresa.org.application.dto.PageResponse;
import com.aresa.org.application.dto.RecruitmentAccessResponse;
import com.aresa.org.application.dto.UpdateCompanyRequest;
import com.aresa.org.application.dto.VerificationDecisionRequest;
import com.aresa.org.application.dto.VerificationResponse;
import com.aresa.org.application.dto.VerificationSubmissionRequest;
import com.aresa.org.domain.model.CompanyPage;
import com.aresa.org.domain.model.PageVerificationRequest;
import com.aresa.org.exception.OrgException;
import com.aresa.org.domain.model.CompanyStatus;
import com.aresa.org.domain.model.VerificationStatus;
import com.aresa.org.security.Actor;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

@Service
@Transactional(readOnly = true)
public class CompanyService implements CompanyUseCases {
    private final CompanyPages companies;
    private final VerificationRequests verifications;
    private final MedMediaClient medClient;

    public CompanyService(CompanyPages companies, VerificationRequests verifications) {
        this(companies, verifications, null);
    }

    @Autowired
    public CompanyService(CompanyPages companies, VerificationRequests verifications, MedMediaClient medClient) {
        this.companies = companies;
        this.verifications = verifications;
        this.medClient = medClient;
    }

    public PageResponse<CompanyResponse> list(int page, int size) {
        validatePage(page, size);
        return companies.findVerified(page, size).map(CompanyResponse::from);
    }

    public byte[] publicLogo(UUID fileId) {
        return companies.findPublicLogo(fileId)
                .or(() -> medClient == null ? java.util.Optional.empty()
                        : medClient.fetch(fileId).map(MediaPayload::bytes))
                .orElseThrow(() -> new OrgException(404, "Không tìm thấy logo doanh nghiệp."));
    }

    @Override
    public MediaPayload verificationDocument(UUID companyId, Actor actor) {
        var company = company(companyId, false);
        if (!actor.isAdmin()) {
            requireOwner(company, actor);
        }
        var verification = verifications.load(companyId)
                .orElseThrow(() -> new OrgException(404, "Doanh nghiệp chưa gửi hồ sơ xác minh."));
        String docIdRaw = verification.getEvidence() != null
                ? verification.getEvidence().path("documentFileId").asText("")
                : "";
        if (docIdRaw.isBlank()) {
            throw new OrgException(404, "Hồ sơ chưa đính kèm tệp xác minh.");
        }
        UUID docFileId;
        try {
            docFileId = UUID.fromString(docIdRaw.trim());
        } catch (IllegalArgumentException ex) {
            throw new OrgException(404, "Mã tệp xác minh không hợp lệ.");
        }
        if (medClient == null) {
            throw new OrgException(503, "Dịch vụ lưu trữ media chưa được kết nối.");
        }
        return medClient.fetch(docFileId)
                .orElseThrow(() -> new OrgException(404, "Không tìm thấy tệp tài liệu xác minh."));
    }

    public CompanyResponse get(UUID companyId) {
        return CompanyResponse.from(company(companyId, false));
    }

    public PageResponse<CompanyManagementResponse> managedCompanies(int page, int size, Actor actor) {
        requireEmployer(actor);
        validatePage(page, size);
        var result = actor.isAdmin() ? companies.findAll(page, size)
                : companies.findByCreatedByUserId(actor.userId(), page, size);
        return result.map(CompanyManagementResponse::from);
    }

    public CompanyManagementResponse manage(UUID companyId, Actor actor) {
        var company = company(companyId, false);
        requireOwner(company, actor);
        return CompanyManagementResponse.from(company);
    }

    public RecruitmentAccessResponse recruitmentAccess(UUID companyId, Actor actor) {
        var company = company(companyId, false);
        requireOwner(company, actor);
        return new RecruitmentAccessResponse(companyId, company.getName(), company.isVerified(), company.canRecruit());
    }

    @Transactional
    public CompanyManagementResponse create(CompanyProfileRequest request, Actor actor) {
        requireEmployer(actor);
        var company = new CompanyPage(actor.userId(), request.toProfile(), Instant.now());
        return CompanyManagementResponse.from(companies.store(company));
    }

    @Transactional
    public CompanyManagementResponse update(UUID companyId, UpdateCompanyRequest request, Actor actor) {
        var company = company(companyId, true);
        requireOwner(company, actor);
        requireVersion(company.getVersion(), request.version());
        requireEditable(company);
        if (company.getStatus() == CompanyStatus.PENDING) {
            throw new OrgException(409, "Không thể sửa trang trong khi hồ sơ đang chờ xét duyệt.");
        }
        company.updateProfile(request.profile().toProfile(), Instant.now());
        return CompanyManagementResponse.from(companies.store(company));
    }

    public VerificationResponse verification(UUID companyId, Actor actor) {
        requireOwner(company(companyId, false), actor);
        return VerificationResponse.from(verifications.load(companyId)
                .orElseThrow(() -> new OrgException(404, "Doanh nghiệp chưa gửi hồ sơ xác minh.")));
    }

    @Transactional
    public VerificationResponse submitVerification(UUID companyId, VerificationSubmissionRequest request, Actor actor) {
        var company = company(companyId, true);
        requireOwner(company, actor);
        validateJson(request.businessInfo(), true);
        validateJson(request.evidence(), false);
        var current = verifications.load(companyId).orElse(null);
        if (current != null && current.getIdempotencyKey().equals(request.idempotencyKey())) {
            if (!current.getRequestedByUserId().equals(actor.userId())
                    || !current.getBusinessInfo().equals(request.businessInfo())
                    || !current.getEvidence().equals(request.evidence())) {
                throw new OrgException(409, "Idempotency key đã được dùng với dữ liệu khác.");
            }
            return VerificationResponse.from(current);
        }
        requireVersion(company.getVersion(), request.companyVersion());
        requireEditable(company);
        if (company.getStatus() == CompanyStatus.PENDING || company.isVerified()) {
            throw new OrgException(409, "Trang đang chờ xét duyệt hoặc đã được xác minh.");
        }
        // shortcut: only the latest verification key is retained; add history before requiring permanent retries.
        if (current == null) current = new PageVerificationRequest(companyId);
        var now = Instant.now();
        current.submit(actor.userId(), request.idempotencyKey(), request.businessInfo(), request.evidence(), now);
        company.markPending(now);
        companies.store(company);
        return VerificationResponse.from(verifications.store(current));
    }

    public PageResponse<VerificationResponse> verificationQueue(VerificationStatus status, int page, int size, Actor actor) {
        requireAdmin(actor);
        validatePage(page, size);
        var requests = status == VerificationStatus.PENDING
                ? verifications.findByStatuses(status, CompanyStatus.PENDING, page, size)
                : verifications.findByStatus(status, page, size);
        return requests.map(VerificationResponse::from);
    }

    @Transactional
    public VerificationResponse decide(UUID companyId, VerificationDecisionRequest request, Actor actor) {
        requireAdmin(actor);
        var company = company(companyId, true);
        var verification = verifications.load(companyId)
                .orElseThrow(() -> new OrgException(404, "Không tìm thấy hồ sơ xác minh."));
        requireVersion(company.getVersion(), request.companyVersion());
        requireVersion(verification.getVersion(), request.verificationVersion());
        if (company.getStatus() != CompanyStatus.PENDING || verification.getStatus() != VerificationStatus.PENDING) {
            throw new OrgException(409, "Hồ sơ không còn ở trạng thái chờ xét duyệt.");
        }
        if (!request.approved() && (request.reason() == null || request.reason().isBlank())) {
            throw new OrgException(400, "Cần nêu lý do từ chối xác minh.");
        }
        var now = Instant.now();
        verification.decide(actor.userId(), request.approved(), request.reason(), now);
        company.decideVerification(request.approved(), now);
        companies.store(company);
        return VerificationResponse.from(verifications.store(verification));
    }

    @Transactional
    public CompanyManagementResponse deactivate(UUID companyId, DeactivateCompanyRequest request, Actor actor) {
        var company = company(companyId, true);
        requireOwner(company, actor);
        requireVersion(company.getVersion(), request.version());
        requireEditable(company);
        company.deactivate(request.reason(), Instant.now());
        return CompanyManagementResponse.from(companies.store(company));
    }

    private CompanyPage company(UUID companyId, boolean lock) {
        return (lock ? companies.findForUpdate(companyId) : companies.findByCompanyId(companyId))
                .orElseThrow(() -> new OrgException(404, "Không tìm thấy doanh nghiệp."));
    }

    private static void requireEmployer(Actor actor) {
        if (!actor.isCompany() && !actor.isAdmin()) throw new OrgException(403, "Tính năng dành cho doanh nghiệp.");
    }

    private static void requireOwner(CompanyPage company, Actor actor) {
        requireEmployer(actor);
        if (!actor.isAdmin() && !company.getCreatedByUserId().equals(actor.userId())) {
            throw new OrgException(403, "Bạn không có quyền quản lý doanh nghiệp này.");
        }
    }

    private static void requireAdmin(Actor actor) {
        if (!actor.isAdmin()) throw new OrgException(403, "Chỉ quản trị viên được xét duyệt hồ sơ.");
    }

    private static void requireEditable(CompanyPage company) {
        if (company.getStatus() == CompanyStatus.DEACTIVATED) throw new OrgException(409, "Trang đã ngừng hoạt động.");
    }

    private static void requireVersion(Long actual, Long expected) {
        if (expected == null || !Objects.equals(actual, expected)) {
            throw new OrgException(409, "Phiên bản đã thay đổi. Hãy tải lại dữ liệu.");
        }
    }

    private static void validatePage(int page, int size) {
        if (page < 0 || page > 100_000 || size < 1 || size > 50) throw new OrgException(400, "Phân trang không hợp lệ.");
    }

    private static void validateJson(JsonNode node, boolean objectOnly) {
        if (node == null || node.isEmpty() || (objectOnly ? !node.isObject() : !node.isObject() && !node.isArray())
                || node.toString().length() > 64_000) {
            throw new OrgException(400, "Hồ sơ xác minh phải chứa dữ liệu JSON hợp lệ, tối đa 64.000 ký tự mỗi trường.");
        }
        countJson(node, 0, new int[]{0});
    }

    private static void countJson(JsonNode node, int depth, int[] count) {
        if (depth > 12 || ++count[0] > 1000) throw new OrgException(400, "JSON xác minh quá lớn hoặc quá sâu.");
        for (JsonNode child : node) countJson(child, depth + 1, count);
    }
}
