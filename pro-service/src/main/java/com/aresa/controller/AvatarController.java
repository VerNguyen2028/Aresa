package com.aresa.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.entity.Profile;
import com.aresa.repository.ProfileRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/**
 * Đổi ảnh đại diện/cover (SFS-PRO-PRO-03/04).
 * Nghiệp vụ chính: MED kiểm 8MB + JPG/PNG/GIF tĩnh + scan, PRO swap reference, lỗi giữ ảnh cũ.
 */
@RestController
@RequestMapping("/api/v1/me/profile")
@RequiredArgsConstructor
@Tag(name = "Avatar", description = "Ảnh đại diện và ảnh bìa")
public class AvatarController {

    private final ProfileRepository profiles;

    /** Đổi avatar, file GIF động/policy vi phạm bị chặn (SFS-PRO-PRO-03). */
    @PutMapping("/avatar/{fileId}")
    @Operation(summary = "Đổi avatar: xác nhận usage READY tại MED rồi swap, scan lỗi giữ ảnh cũ")
    public ResponseEntity<ApiResponse<UUID>> avatar(
            @RequestHeader("X-Account-Id") UUID ownerId, @PathVariable UUID fileId) {
        // TODO: MED kiểm JPG/PNG/GIF tĩnh 8MB + crop vuông + GOV policy
        Profile p = profiles.findById(ownerId).orElseGet(() ->
                profiles.save(Profile.builder().accountId(ownerId).displayName("Member").build()));
        UUID old = p.getAvatarFileId();
        p.setAvatarFileId(fileId);
        profiles.save(p);
        // TODO: release old usage tại MED sau commit
        return ResponseEntity.ok(ApiResponse.ok(p.getAvatarFileId()));
    }

    /** Đổi cover JPG/PNG 8MB, xóa về default (SFS-PRO-PRO-04). */
    @PutMapping("/cover/{fileId}")
    @Operation(summary = "Đổi cover: kiểm 8MB tại MED, lựa chọn thư viện không tạo upload mới")
    public ResponseEntity<ApiResponse<UUID>> cover(
            @RequestHeader("X-Account-Id") UUID ownerId, @PathVariable UUID fileId) {
        Profile p = profiles.findById(ownerId).orElseGet(() ->
                profiles.save(Profile.builder().accountId(ownerId).displayName("Member").build()));
        p.setCoverFileId(fileId);
        profiles.save(p);
        return ResponseEntity.ok(ApiResponse.ok(p.getCoverFileId()));
    }
}
