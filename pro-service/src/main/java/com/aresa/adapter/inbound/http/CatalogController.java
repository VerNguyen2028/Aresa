package com.aresa.adapter.inbound.http;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.dto.ExperienceRequest;
import com.aresa.core.model.Certificate;
import com.aresa.core.model.Education;
import com.aresa.core.model.Experience;
import com.aresa.core.model.FeaturedReference;
import com.aresa.core.model.Skill;
import com.aresa.core.port.in.CatalogUseCase;
import com.aresa.core.port.in.ExperienceUseCase;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/**
 * Kinh nghiệm/học vấn/kỹ năng/chứng chỉ/featured của PRO.
 * Nghiệp vụ chính: giữ giới hạn số lượng + unique + ownership, link tổ chức tối đa 1 trang/mục.
 */
@RestController
@RequestMapping("/api/v1/me")
@RequiredArgsConstructor
@Tag(name = "Profile catalog", description = "Kinh nghiệm, học vấn, kỹ năng, chứng chỉ, featured")
public class CatalogController {

    private final ExperienceUseCase experiences;
    private final CatalogUseCase catalog;

    /** Thêm/sửa/xóa kinh nghiệm, gắn logo tổ chức khi có organizationId (SFS-PRO-PRO-05/09). */
    @GetMapping("/experiences")
    @Operation(summary = "Liệt kê kinh nghiệm: trả cả mục nhập tay lẫn mục gắn trang doanh nghiệp")
    public ResponseEntity<ApiResponse<List<Experience>>> listExp(@RequestHeader("X-Account-Id") UUID ownerId) {
        return ResponseEntity.ok(ApiResponse.ok(experiences.list(ownerId)));
    }

    @PostMapping("/experiences")
    @Operation(summary = "Thêm kinh nghiệm: kiểm ngày tháng + mô tả 2000 ký tự, current thì bỏ endDate")
    public ResponseEntity<ApiResponse<Experience>> createExp(
            @RequestHeader("X-Account-Id") UUID ownerId,
            @Valid @RequestBody ExperienceRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(experiences.create(ownerId, req)));
    }

    @PutMapping("/experiences/{id}")
    @Operation(summary = "Sửa kinh nghiệm: chỉ chủ sở hữu, giữ nguyên liên kết tổ chức cũ nếu không gửi mới")
    public ResponseEntity<ApiResponse<Experience>> updateExp(
            @RequestHeader("X-Account-Id") UUID ownerId,
            @PathVariable UUID id,
            @Valid @RequestBody ExperienceRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(experiences.update(ownerId, id, req)));
    }

    @DeleteMapping("/experiences/{id}")
    @Operation(summary = "Xóa kinh nghiệm: xác nhận ở client, server chỉ xóa của đúng chủ")
    public ResponseEntity<ApiResponse<Boolean>> deleteExp(
            @RequestHeader("X-Account-Id") UUID ownerId, @PathVariable UUID id) {
        experiences.delete(ownerId, id);
        return ResponseEntity.ok(ApiResponse.ok(true));
    }

    /** Quản lý kỹ năng, tối đa 50/hồ sơ, chống trùng tên chuẩn hóa (SFS-PRO-PRO-07). */
    @GetMapping("/skills")
    @Operation(summary = "Liệt kê kỹ năng theo thứ tự ưu tiên kéo-thả")
    public ResponseEntity<ApiResponse<List<Skill>>> listSkills(@RequestHeader("X-Account-Id") UUID ownerId) {
        return ResponseEntity.ok(ApiResponse.ok(catalog.listSkills(ownerId)));
    }

    @PostMapping("/skills")
    @Operation(summary = "Thêm kỹ năng: chặn trùng + chặn vượt 50, hai request đồng thời chỉ một thắng")
    public ResponseEntity<ApiResponse<Skill>> addSkill(
            @RequestHeader("X-Account-Id") UUID ownerId, @RequestBody Map<String, String> body) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(catalog.addSkill(ownerId, body.get("name"))));
    }

    @DeleteMapping("/skills/{id}")
    @Operation(summary = "Xóa kỹ năng của chính mình")
    public ResponseEntity<ApiResponse<Boolean>> removeSkill(
            @RequestHeader("X-Account-Id") UUID ownerId, @PathVariable UUID id) {
        catalog.removeSkill(ownerId, id);
        return ResponseEntity.ok(ApiResponse.ok(true));
    }

    /** Học vấn + chứng chỉ (SFS-PRO-PRO-06/08). */
    @GetMapping("/education")
    @Operation(summary = "Liệt kê học vấn")
    public ResponseEntity<ApiResponse<List<Education>>> listEdu(@RequestHeader("X-Account-Id") UUID ownerId) {
        return ResponseEntity.ok(ApiResponse.ok(catalog.listEducation(ownerId)));
    }

    @PostMapping("/education")
    @Operation(summary = "Thêm học vấn: kiểm năm học + mô tả 3000 ký tự")
    public ResponseEntity<ApiResponse<Education>> addEdu(
            @RequestHeader("X-Account-Id") UUID ownerId, @Valid @RequestBody EducationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(catalog.addEducation(request.toEducation(ownerId))));
    }

    @PutMapping("/education/{id}")
    public ResponseEntity<ApiResponse<Education>> updateEdu(
            @RequestHeader("X-Account-Id") UUID ownerId, @PathVariable UUID id,
            @Valid @RequestBody EducationRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(catalog.updateEducation(ownerId, id, request.toEducation(ownerId))));
    }

    @DeleteMapping("/education/{id}")
    public ResponseEntity<ApiResponse<Boolean>> deleteEdu(
            @RequestHeader("X-Account-Id") UUID ownerId, @PathVariable UUID id) {
        catalog.removeEducation(ownerId, id);
        return ResponseEntity.ok(ApiResponse.ok(true));
    }

    public record EducationRequest(
            @NotBlank @Size(max = 255) String schoolText,
            UUID organizationId,
            @Size(max = 255) String degree, @Size(max = 255) String major,
            @Min(1900) @Max(2200) Integer startYear, @Min(1900) @Max(2200) Integer endYear,
            @Size(max = 3000) String description) {
        Education toEducation(UUID ownerId) {
            return Education.builder()
                    .accountId(ownerId).schoolText(schoolText.strip()).organizationId(organizationId).degree(degree)
                    .major(major).startYear(startYear).endYear(endYear).description(description)
                    .build();
        }
    }

    @PostMapping("/certificates")
    @Operation(summary = "Thêm chứng chỉ: tên 200 ký tự, URL sai chỉ warning vẫn cho lưu")
    public ResponseEntity<ApiResponse<Certificate>> addCert(
            @RequestHeader("X-Account-Id") UUID ownerId, @RequestBody Certificate c) {
        c.setAccountId(ownerId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(catalog.addCertificate(c)));
    }

    @GetMapping("/certificates")
    @Operation(summary = "Liệt kê chứng chỉ, chứng chỉ hết hạn vẫn hiện nhãn đã hết hạn")
    public ResponseEntity<ApiResponse<List<Certificate>>> listCerts(@RequestHeader("X-Account-Id") UUID ownerId) {
        return ResponseEntity.ok(ApiResponse.ok(catalog.listCertificates(ownerId)));
    }

    /** Featured tối đa 10, lưu reference không copy nội dung (SFS-PRO-PRO-10). */
    @GetMapping("/featured")
    @Operation(summary = "Liệt kê featured đầu hồ sơ")
    public ResponseEntity<ApiResponse<List<FeaturedReference>>> listFeatured(
            @RequestHeader("X-Account-Id") UUID ownerId) {
        return ResponseEntity.ok(ApiResponse.ok(catalog.listFeatured(ownerId)));
    }

    @PostMapping("/featured")
    @Operation(summary = "Thêm featured: chặn mục 11, link chết là warning, bài gốc mất quyền thì ẩn nội dung")
    public ResponseEntity<ApiResponse<FeaturedReference>> addFeatured(
            @RequestHeader("X-Account-Id") UUID ownerId, @RequestBody FeaturedReference ref) {
        ref.setAccountId(ownerId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(catalog.addFeatured(ref)));
    }

    @DeleteMapping("/featured/{id}")
    @Operation(summary = "Gỡ featured, release file usage tại MED sau commit")
    public ResponseEntity<ApiResponse<Boolean>> removeFeatured(
            @RequestHeader("X-Account-Id") UUID ownerId, @PathVariable UUID id) {
        catalog.removeFeatured(ownerId, id);
        return ResponseEntity.ok(ApiResponse.ok(true));
    }
}
