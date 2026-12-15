package com.aresa.adapter.inbound.http;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.core.port.in.ProfileUseCase;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/**
 * Đổi ảnh đại diện/cover (SFS-PRO-PRO-03/04).
 */
@RestController
@RequestMapping("/api/v1/me/profile")
@RequiredArgsConstructor
@Tag(name = "Avatar", description = "Ảnh đại diện và ảnh bìa")
public class AvatarController {

    private final ProfileUseCase profiles;

    @PutMapping("/avatar/{fileId}")
    @Operation(summary = "Đổi avatar")
    public ResponseEntity<ApiResponse<UUID>> avatar(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID fileId) {
        UUID ownerId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponse.ok(profiles.updateAvatar(ownerId, fileId)));
    }

    @PutMapping("/cover/{fileId}")
    @Operation(summary = "Đổi cover")
    public ResponseEntity<ApiResponse<UUID>> cover(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID fileId) {
        UUID ownerId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponse.ok(profiles.updateCover(ownerId, fileId)));
    }
}
