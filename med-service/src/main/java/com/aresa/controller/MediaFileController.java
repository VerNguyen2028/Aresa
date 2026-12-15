package com.aresa.controller;

import com.aresa.common.ApiResponse;
import com.aresa.exception.BadRequestException;
import com.aresa.service.MediaStorageService;
import com.aresa.service.MediaStorageService.LoadedMedia;
import com.aresa.service.MediaStorageService.StoredMedia;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
public class MediaFileController {

    private final MediaStorageService mediaStorageService;

    @GetMapping({"/api/v1/health", "/api/v1/health/ready"})
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "storageProvider", mediaStorageService.storageProvider());
    }

    @PostMapping(value = "/api/v1/med/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<StoredMedia>> uploadMultipart(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("file") MultipartFile file,
            @RequestParam("purpose") String purpose,
            @RequestParam(value = "ownerService", defaultValue = "WEB") String ownerService) {
        UUID uploaderId = parseSubject(jwt);
        try {
            StoredMedia stored = mediaStorageService.storeFile(
                    uploaderId, purpose, ownerService, file.getOriginalFilename(), file.getBytes());
            return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(stored));
        } catch (IOException ex) {
            throw new BadRequestException("Không đọc được nội dung tệp tải lên.");
        }
    }

    @PostMapping(value = "/api/v1/med/files/raw", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ResponseEntity<ApiResponse<StoredMedia>> uploadRaw(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader("X-Purpose") String purpose,
            @RequestHeader(value = "X-Owner-Service", defaultValue = "WEB") String ownerService,
            @RequestHeader(value = "X-File-Name", required = false) String rawFileName,
            @RequestBody byte[] bytes) {
        UUID uploaderId = parseSubject(jwt);
        String decodedName = StringUtils.hasText(rawFileName)
                ? URLDecoder.decode(rawFileName, StandardCharsets.UTF_8)
                : "upload.bin";
        StoredMedia stored = mediaStorageService.storeFile(uploaderId, purpose, ownerService, decodedName, bytes);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(stored));
    }

    @PutMapping(value = "/api/v1/med/uploads/{uploadId}/content", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ResponseEntity<ApiResponse<StoredMedia>> uploadSessionContent(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID uploadId,
            @RequestHeader(value = "X-File-Name", required = false) String rawFileName,
            @RequestBody byte[] bytes) {
        UUID requesterId = parseSubject(jwt);
        String decodedName = StringUtils.hasText(rawFileName)
                ? URLDecoder.decode(rawFileName, StandardCharsets.UTF_8)
                : null;
        StoredMedia stored = mediaStorageService.storeForUploadSession(uploadId, requesterId, decodedName, bytes);
        return ResponseEntity.ok(ApiResponse.ok(stored));
    }

    @GetMapping("/api/v1/med/public/{fileId}")
    public ResponseEntity<byte[]> downloadPublic(@PathVariable UUID fileId) {
        LoadedMedia loaded = mediaStorageService.loadPublic(fileId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(loaded.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
                .header("X-Content-Type-Options", "nosniff")
                .body(loaded.bytes());
    }

    @GetMapping("/api/v1/med/files/{fileId}/content")
    public ResponseEntity<byte[]> downloadAuthorized(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID fileId) {
        UUID requesterId = parseSubject(jwt);
        boolean admin = isAdmin(jwt);
        LoadedMedia loaded = mediaStorageService.loadPrivateOrAuthorized(fileId, requesterId, admin);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(loaded.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(loaded.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(loaded.bytes());
    }

    private static UUID parseSubject(Jwt jwt) {
        if (jwt == null || !StringUtils.hasText(jwt.getSubject())) {
            throw new BadRequestException("Thiếu thông tin người dùng xác thực.");
        }
        return UUID.fromString(jwt.getSubject());
    }

    private static boolean isAdmin(Jwt jwt) {
        if (jwt == null) {
            return false;
        }
        List<String> roles = jwt.getClaimAsStringList("roles");
        return roles != null && roles.stream().anyMatch(r -> "ADMIN".equalsIgnoreCase(r));
    }
}
