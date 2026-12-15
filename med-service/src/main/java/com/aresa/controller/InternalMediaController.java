package com.aresa.controller;

import com.aresa.exception.ForbiddenException;
import com.aresa.service.MediaStorageService;
import com.aresa.service.MediaStorageService.LoadedMedia;
import com.aresa.service.MediaStorageService.StoredMedia;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Cluster-internal binary bridge for sibling services ({@code rec-service}, {@code org-service}, {@code pro-service})
 * so they retain their own domain authorization checks while delegating blob persistence to {@code med-service}
 * (Azure Blob Storage or local fallback).
 */
@RestController
@RequestMapping("/internal/med")
public class InternalMediaController {

    private final MediaStorageService mediaStorageService;
    private final byte[] expectedToken;

    public InternalMediaController(
            MediaStorageService mediaStorageService,
            @Value("${app.med.internal-token:}") String internalToken) {
        this.mediaStorageService = mediaStorageService;
        this.expectedToken = internalToken == null
                ? new byte[0]
                : internalToken.trim().getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping(value = "/files", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ResponseEntity<StoredMedia> storeInternal(
            @RequestHeader(value = "X-Service-Token", required = false) String serviceToken,
            @RequestHeader("X-Purpose") String purpose,
            @RequestHeader(value = "X-Owner-Service", defaultValue = "INTERNAL") String ownerService,
            @RequestHeader(value = "X-Uploader-Id", required = false) String uploaderIdHeader,
            @RequestHeader(value = "X-File-Name", required = false) String fileNameHeader,
            @RequestBody byte[] bytes) {
        authorize(serviceToken);
        UUID uploaderId = StringUtils.hasText(uploaderIdHeader) ? UUID.fromString(uploaderIdHeader.trim()) : null;
        String fileName = StringUtils.hasText(fileNameHeader)
                ? URLDecoder.decode(fileNameHeader, StandardCharsets.UTF_8)
                : "file.bin";
        StoredMedia stored = mediaStorageService.storeFile(uploaderId, purpose, ownerService, fileName, bytes);
        return ResponseEntity.status(HttpStatus.CREATED).body(stored);
    }

    @GetMapping("/files/{fileId}/content")
    public ResponseEntity<byte[]> loadInternal(
            @RequestHeader(value = "X-Service-Token", required = false) String serviceToken,
            @PathVariable UUID fileId) {
        authorize(serviceToken);
        LoadedMedia loaded = mediaStorageService.loadInternal(fileId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(loaded.contentType()))
                .header("X-File-Name", URLEncoder.encode(loaded.fileName(), StandardCharsets.UTF_8))
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(loaded.bytes());
    }

    private void authorize(String credential) {
        if (expectedToken.length < 16 || !StringUtils.hasText(credential)) {
            throw new ForbiddenException("Invalid internal service token");
        }
        byte[] actual = credential.trim().getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expectedToken, actual)) {
            throw new ForbiddenException("Invalid internal service token");
        }
    }
}
