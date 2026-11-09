package com.aresa.controller;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.dto.SwapCvRequest;
import com.aresa.entity.Experience;
import com.aresa.entity.PrimaryCvReference;
import com.aresa.repository.ExperienceRepository;
import com.aresa.service.CvService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * CV chính + API nội bộ + liên kết tổ chức.
 * Nghiệp vụ chính: primary duy nhất, swap nguyên tử, đổi primary không đổi CV đơn cũ.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "CV & Internal", description = "CV chính, draft AI, API nội bộ")
public class CvController {

    private final CvService cvs;
    private final ExperienceRepository experiences;

    /** Lấy CV chính của chính mình, recruiter chỉ nhận qua đơn ứng tuyển (SFS-PRO-PRO-14). */
    @GetMapping("/me/cv")
    @Operation(summary = "Xem CV chính: chỉ chủ hồ sơ, file bytes do MED giữ")
    public ResponseEntity<ApiResponse<PrimaryCvReference>> get(
            @RequestHeader("X-Account-Id") UUID ownerId) {
        return ResponseEntity.ok(ApiResponse.ok(cvs.get(ownerId)));
    }

    /** Tải mới/thay thế CV chính PDF/DOCX 5MB, ghi đè không khôi phục (SFS-PRO-PRO-14). */
    @PutMapping("/me/cv")
    @Operation(summary = "Thay CV chính: kiểm READY tại MED rồi swap reference, stale version báo conflict")
    public ResponseEntity<ApiResponse<PrimaryCvReference>> swap(
            @RequestHeader("X-Account-Id") UUID ownerId,
            @Valid @RequestBody SwapCvRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(cvs.swap(ownerId, req)));
    }

    /** Xóa CV chính, giữ object nếu đơn REC còn tham chiếu (SFS-PRO-PRO-14). */
    @DeleteMapping("/me/cv")
    @Operation(summary = "Xóa CV chính: release usage của mình, không xóa CV trong đơn đã nộp")
    public ResponseEntity<ApiResponse<Boolean>> delete(@RequestHeader("X-Account-Id") UUID ownerId) {
        cvs.delete(ownerId);
        return ResponseEntity.ok(ApiResponse.ok(true));
    }

    /** Lưu CV từ draft AI đã duyệt, giữ bản gốc trừ khi chọn ghi đè (SFS-PRO-AI05). */
    @PostMapping("/me/cv/from-draft")
    @Operation(summary = "Lưu CV từ draft AI: AI không tự ghi, primary concurrent phải conflict")
    public ResponseEntity<ApiResponse<PrimaryCvReference>> fromDraft(
            @RequestHeader("X-Account-Id") UUID ownerId,
            @RequestBody Map<String, Object> body) {
        UUID draftId = body.get("draftId") == null ? null : UUID.fromString(body.get("draftId").toString());
        String fileVersion = body.getOrDefault("fileVersion", "v1").toString();
        Long expected = body.get("expectedVersion") == null ? null
                : Long.valueOf(body.get("expectedVersion").toString());
        return ResponseEntity.ok(ApiResponse.ok(cvs.saveFromDraft(ownerId, draftId, fileVersion, expected)));
    }

    /** Danh sách nhân viên có experience hiện tại tại công ty, phân trang ≤50 (SFS-PRO-ORG03). */
    @GetMapping("/companies/{id}/members")
    @Operation(summary = "Xem nhân viên công ty: chỉ experience hiện tại, ẩn profile hạn chế, không lộ count nhạy cảm")
    public ResponseEntity<ApiResponse<List<Experience>>> members(
            @PathVariable("id") UUID companyId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        // TODO: ORG kiểm trang active; NET/visibility lọc từng hồ sơ; MVP trả current experiences
        List<Experience> all = experiences.findByOrganizationIdAndCurrentTrue(companyId);
        int capped = Math.min(size, 50);
        int from = Math.min(page * capped, all.size());
        int to = Math.min(from + capped, all.size());
        return ResponseEntity.ok(ApiResponse.ok(all.subList(from, to)));
    }

    /** Batch profile tối thiểu cho FE/SRCH, đã lọc quyền (internal, chuyển gRPC theo arc42 §5.7). */
    @PostMapping("/internal/profiles/visible-batch")
    @Operation(summary = "Internal visible-batch: trả DTO tối thiểu được phép, không gửi CV vào index")
    public ResponseEntity<ApiResponse<String>> visibleBatch(@RequestBody Map<String, Object> body) {
        // TODO: implement batch theo contract gRPC BatchVisibleProfiles
        return ResponseEntity.ok(ApiResponse.ok("TODO"));
    }

    /** Cấp quyền dùng CV chính cho đơn ứng tuyển theo ý ứng viên (internal). */
    @PostMapping("/internal/profiles/cv-use-grants")
    @Operation(summary = "Internal cv-use-grants: chỉ cấp reference được ứng viên cho phép, không đọc mọi CV")
    public ResponseEntity<ApiResponse<String>> grant(@RequestBody Map<String, Object> body) {
        // TODO: kiểm primary thuộc requester + purpose=application
        return ResponseEntity.ok(ApiResponse.ok("TODO"));
    }
}
