package com.aresa.med.adapter.in.web;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.med.adapter.in.web.dto.CompleteUploadRequest;
import com.aresa.med.adapter.in.web.dto.CompleteUploadResponse;
import com.aresa.med.adapter.in.web.dto.CreateUploadRequest;
import com.aresa.med.adapter.in.web.dto.CreateUploadResponse;
import com.aresa.med.adapter.in.web.dto.GetFileStateResponse;
import com.aresa.med.application.port.in.CompleteUploadCommand;
import com.aresa.med.application.port.in.CreateUploadCommand;
import com.aresa.med.application.port.in.MediaUseCases;
import com.aresa.med.domain.model.FilePurpose;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Adapter vào (HTTP). Đường dẫn theo SFS MED-X01: POST /media/uploads, POST /media/uploads/{id}/complete,
 * GET /media/{id}/status (tiền tố /api/v1). Bản gốc trong zip chưa có controller nên đây là phần bổ sung.
 */
@RestController
@Tag(name = "Media", description = "Tải lên và trạng thái tệp (MED)")
public class MediaController {

    /** TODO: lấy từ principal đã xác thực (token/phiên); hiện dùng UUID rỗng như bản gốc. */
    private static final UUID UNAUTHENTICATED_UPLOADER = new UUID(0L, 0L);

    private final MediaUseCases media;

    public MediaController(MediaUseCases media) {
        this.media = media;
    }

    @PostMapping("/api/v1/media/uploads")
    @Operation(summary = "Tạo phiên upload", description = "Kiểm giới hạn dung lượng theo purpose và cấp quyền tải lên có thời hạn")
    public ResponseEntity<ApiResponse<CreateUploadResponse>> createUpload(
            @Valid @RequestBody CreateUploadRequest request) {
        var result = media.createUpload(new CreateUploadCommand(UNAUTHENTICATED_UPLOADER,
                FilePurpose.parse(request.getPurpose()), request.getOwnerService(), request.getClaimedSize()));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(CreateUploadResponse.from(result)));
    }

    @PostMapping("/api/v1/media/uploads/{uploadId}/complete")
    @Operation(summary = "Hoàn tất upload", description = "Gọi lại khi đã READY sẽ trả kết quả cũ")
    public ResponseEntity<ApiResponse<CompleteUploadResponse>> completeUpload(@PathVariable UUID uploadId,
            @Valid @RequestBody CompleteUploadRequest request) {
        var result = media.completeUpload(uploadId,
                new CompleteUploadCommand(request.getClientChecksum(), request.getIdempotencyKey()));
        return ResponseEntity.ok(ApiResponse.ok(CompleteUploadResponse.from(result)));
    }

    @GetMapping("/api/v1/media/{fileId}/status")
    @Operation(summary = "Trạng thái tệp")
    public ResponseEntity<ApiResponse<GetFileStateResponse>> getStatus(@PathVariable UUID fileId) {
        return ResponseEntity.ok(ApiResponse.ok(GetFileStateResponse.from(media.getFileState(fileId))));
    }
}
