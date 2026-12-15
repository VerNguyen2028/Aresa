package com.aresa.adapter.inbound.http;

import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.dto.JobSeekingRequest;
import com.aresa.dto.ProfileDto;
import com.aresa.dto.UpdateProfileRequest;
import com.aresa.dto.VisibilityRequest;
import com.aresa.core.model.JobSeekingPreference;
import com.aresa.core.port.in.ProfileUseCase;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Hồ sơ nghề nghiệp: xem/lọc quyền, sửa, visibility, preview, job-seeking.
 * Nghiệp vụ chính: mọi response đều qua policy từng trường; preview dùng chung engine.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Profile", description = "Hồ sơ nghề nghiệp PRO")
public class ProfileController {

    private final ProfileUseCase profiles;

    /** Xem hồ sơ nghề nghiệp của thành viên, chỉ trả field được phép (SFS-PRO-PRO-01). */
    @GetMapping("/profiles/{accountId}")
    @Operation(summary = "Xem hồ sơ: tải profile + lọc contact/headline theo visibility và quan hệ kết nối")
    public ResponseEntity<ApiResponse<ProfileDto>> view(
            @PathVariable UUID accountId,
            @AuthenticationPrincipal Jwt jwt) {
        // Relationship-based visibility requires a verified relationship from NET.
        return ResponseEntity.ok(ApiResponse.ok(profiles.viewProfile(
                accountId, jwt != null ? UUID.fromString(jwt.getSubject()) : null, false)));
    }

    @GetMapping("/me/profile")
    public ResponseEntity<ApiResponse<ProfileDto>> ownProfile(@AuthenticationPrincipal Jwt jwt) {
        UUID ownerId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponse.ok(profiles.viewProfile(ownerId, ownerId, false)));
    }

    /** Cập nhật thông tin cá nhân của chính mình, đổi contact email cần OTP (SFS-PRO-PRO-02). */
    @PatchMapping("/me/profile")
    @Operation(summary = "Sửa hồ sơ: kiểm version, bắt OTP khi đổi email liên hệ, không đụng email đăng nhập IAM")
    public ResponseEntity<ApiResponse<ProfileDto>> update(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateProfileRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(profiles.updateOwnProfile(UUID.fromString(jwt.getSubject()), req)));
    }

    /** Đổi quyền hiển thị từng trường, áp dụng ngay cho request mới (SFS-PRO-PRO-11). */
    @PutMapping("/me/profile/visibility")
    @Operation(summary = "Đổi visibility: ghi nguyên tử map field→PUBLIC/CONNECTIONS/SELF, chặn ẩn hoàn toàn tên/avatar")
    public ResponseEntity<ApiResponse<Map<String, String>>> visibility(
            @RequestHeader("X-Account-Id") UUID ownerId,
            @Valid @RequestBody VisibilityRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(profiles.updateVisibility(ownerId, req)));
    }

    /** Xem trước hồ sơ như người lạ/kết nối thấy (SFS-PRO-PRO-12). */
    @GetMapping("/me/profile/preview")
    @Operation(summary = "Preview hồ sơ: render bằng policy của audience giả lập, không cấp quyền sửa")
    public ResponseEntity<ApiResponse<ProfileDto>> preview(
            @RequestHeader("X-Account-Id") UUID ownerId,
            @RequestParam(defaultValue = "stranger") String audience) {
        return ResponseEntity.ok(ApiResponse.ok(profiles.preview(ownerId, audience)));
    }

    /** Bật/tắt thông báo thay đổi hồ sơ ra mạng lưới (SFS-PRO-PRO-13). */
    @PutMapping("/me/profile/change-preference")
    @Operation(summary = "Bật/tắt activity hồ sơ: khi tắt vẫn đồng bộ index kỹ thuật nhưng không fan-out bảng tin")
    public ResponseEntity<ApiResponse<Boolean>> changePreference(
            @RequestHeader("X-Account-Id") UUID ownerId,
            @RequestBody Map<String, Boolean> body) {
        boolean enabled = body.getOrDefault("enabled", true);
        return ResponseEntity.ok(ApiResponse.ok(profiles.updateChangePreference(ownerId, enabled)));
    }

    /** Lưu trạng thái tìm việc + audience (SFS-PRO-PRO-15). */
    @PutMapping("/me/job-seeking")
    @Operation(summary = "Đặt trạng thái tìm việc: lương chỉ recruiter, audience recruiter ẩn nhãn với kết nối thường")
    public ResponseEntity<ApiResponse<JobSeekingPreference>> jobSeeking(
            @RequestHeader("X-Account-Id") UUID ownerId,
            @RequestBody JobSeekingRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(profiles.updateJobSeeking(ownerId, req)));
    }
}
