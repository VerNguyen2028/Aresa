package com.aresa.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.dto.CompleteUploadRequest;
import com.aresa.dto.FileStatusResponse;
import com.aresa.dto.InitiateUploadRequest;
import com.aresa.dto.UploadSessionResponse;
import com.aresa.service.MediaUploadService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@Tag(name = "Media", description = "Upload, scan và truy xuất trạng thái file (MED)")
public class MediaController {

    private final MediaUploadService mediaUploadService;

    @PostMapping("/api/v1/media/uploads")
    @Operation(summary = "Khởi tạo phiên upload", description = "Kiểm tra giới hạn theo purpose, trả blobKey được cấp")
    public ResponseEntity<ApiResponse<UploadSessionResponse>> initiateUpload(
            @Valid @RequestBody InitiateUploadRequest request) {
        UploadSessionResponse response = mediaUploadService.initiateUpload(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(response));
    }

    @PostMapping("/api/v1/media/uploads/{fileId}/complete")
    @Operation(summary = "Hoàn tất upload", description = "MVP: bỏ qua ClamAV/Tika thật, chỉ kiểm tra lại size rồi chuyển READY/REJECTED")
    public ResponseEntity<ApiResponse<FileStatusResponse>> completeUpload(
            @PathVariable UUID fileId, @Valid @RequestBody CompleteUploadRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(mediaUploadService.completeUpload(fileId, request)));
    }

    @GetMapping("/api/v1/media/{fileId}/status")
    @Operation(summary = "Tra trạng thái file")
    public ResponseEntity<ApiResponse<FileStatusResponse>> getStatus(@PathVariable UUID fileId) {
        return ResponseEntity.ok(ApiResponse.ok(mediaUploadService.getStatus(fileId)));
    }
}
