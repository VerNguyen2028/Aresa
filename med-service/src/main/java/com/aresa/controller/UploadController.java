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
import com.aresa.dto.CompleteUploadResponse;
import com.aresa.dto.CreateUploadRequest;
import com.aresa.dto.CreateUploadResponse;
import com.aresa.dto.GetFileStateResponse;
import com.aresa.service.MediaUploadService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@Tag(name = "Upload", description = "CT-MED mục 8 — CreateUpload/CompleteUpload/GetFileState")
public class UploadController {

    private final MediaUploadService mediaUploadService;

    @PostMapping("/api/v1/med/uploads")
    @Operation(summary = "CreateUpload", description = "Kiểm claimedSize theo purpose (CV=5.000.000 byte)")
    public ResponseEntity<ApiResponse<CreateUploadResponse>> createUpload(
            @Valid @RequestBody CreateUploadRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(mediaUploadService.createUpload(request)));
    }

    @PostMapping("/api/v1/med/uploads/{uploadId}:complete")
    @Operation(summary = "CompleteUpload", description = "GAP: chưa đọc actualSize/checksum thật từ storage")
    public ResponseEntity<ApiResponse<CompleteUploadResponse>> completeUpload(
            @PathVariable UUID uploadId, @Valid @RequestBody CompleteUploadRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(mediaUploadService.completeUpload(uploadId, request)));
    }

    @GetMapping("/api/v1/med/files/{fileId}/state")
    @Operation(summary = "GetFileState")
    public ResponseEntity<ApiResponse<GetFileStateResponse>> getFileState(@PathVariable UUID fileId) {
        return ResponseEntity.ok(ApiResponse.ok(mediaUploadService.getFileState(fileId)));
    }
}
