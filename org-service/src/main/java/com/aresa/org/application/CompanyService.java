package com.aresa.org.application;

import com.aresa.org.application.port.in.CompanyUseCases;
import com.aresa.org.application.port.out.CompanyPages;
import com.aresa.org.application.port.out.VerificationRequests;
import com.aresa.org.application.port.out.VerificationDocuments;
import com.aresa.org.application.port.out.VerificationNotices;
import com.aresa.org.application.dto.VerificationDocument;
import java.util.Map;
import java.util.regex.Pattern;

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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

@Service
@Transactional(readOnly = true)
public class CompanyService implements CompanyUseCases {
    private final CompanyPages companies;
    private final VerificationRequests verifications;

    private final VerificationDocuments documents;
    private final VerificationNotices notices;

    public CompanyService(CompanyPages companies, VerificationRequests verifications,
                          VerificationDocuments documents, VerificationNotices notices) {
        this.companies = companies;
        this.verifications = verifications;
        this.documents = documents;
        this.notices = notices;
    }

    public PageResponse<CompanyResponse> list(int page, int size) {
        validatePage(page, size);
        return companies.findVerified(page, size).map(CompanyResponse::from);
    }

    public byte[] publicLogo(UUID fileId) {
        return companies.findPublicLogo(fileId).orElseThrow(() -> new OrgException(404, "Không tìm thấy logo doanh nghiệp."));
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

    public VerificationDocument verificationDocument(UUID companyId, UUID documentId, Actor actor) {
        requireOwner(company(companyId, false), actor);
        return documents.find(companyId, documentId)
                .orElseThrow(() -> new OrgException(404, "Không tìm thấy giấy tờ xác minh."));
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
        if (request.document() == null) {
            throw new OrgException(400, "Vui lòng tải lên giấy tờ xác minh.");
        }
        validateBusinessInfo(request.businessInfo());
        documents.store(companyId, request.document());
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
        if (request.approved() && !hasReviewedDocument(companyId, request.reviewedDocumentId(), verification.getEvidence())) {
            throw new OrgException(400, "Cần mở và xác nhận giấy tờ của hồ sơ trước khi phê duyệt.");
        }
        var now = Instant.now();
        String reason = request.reason() == null ? null : request.reason().strip();
        verification.decide(actor.userId(), request.approved(), reason, now);
        company.decideVerification(request.approved(), now);
        companies.store(company);
        if (!request.approved()) {
            notices.enqueueRejection(companyId, company.getCreatedByUserId(), company.getName(), reason);
        }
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

    private boolean hasReviewedDocument(UUID companyId, UUID id, JsonNode evidence) {
        if (id == null || !evidence.isArray() || evidence.isEmpty()) return false;
        var file = evidence.get(0);
        return "org".equals(file.path("storage").asString()) && id.toString().equals(file.path("fileId").asString())
                && documents.exists(companyId, id);
    }

    private static final Map<String, Integer> REQUIRED_BUSINESS_FIELDS = Map.of("legalName", 200, "taxId", 13,
            "registeredAddress", 500, "province", 120, "industry", 160, "contactEmail", 254, "contactPhone", 24);
    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");

    private static void validateBusinessInfo(JsonNode info) {
        for (var field : REQUIRED_BUSINESS_FIELDS.entrySet()) {
            var value = info.path(field.getKey());
            if (!value.isString() || value.asString().isBlank() || value.asString().length() > field.getValue()
                    || value.asString().chars().anyMatch(Character::isISOControl)) {
                throw new OrgException(400, "Thông tin xác minh bắt buộc bị thiếu hoặc không hợp lệ: " + field.getKey());
            }
        }
        String taxId = info.path("taxId").asString().strip();
        String email = info.path("contactEmail").asString().strip();
        String phone = info.path("contactPhone").asString().strip();
        if (!taxId.matches("[0-9]{10,13}") || !EMAIL.matcher(email).matches()
                || !phone.matches("\\+?[0-9 ().-]+") || !phone.replaceAll("[^0-9]", "").matches("[0-9]{8,15}")) {
            throw new OrgException(400, "Mã số thuế, email hoặc số điện thoại xác minh không hợp lệ.");
        }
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
