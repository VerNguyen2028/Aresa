package com.aresa.med.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateUploadRequest {

    @NotBlank(message = "purpose không được để trống")
    private String purpose; // CV | PROFILE_PHOTO | COMPANY_LOGO | FEATURED | CHATBOT_DOC

    @NotBlank(message = "ownerService không được để trống")
    @Size(max = 32, message = "ownerService tối đa 32 ký tự")
    private String ownerService;

    /** Ngữ cảnh tài nguyên đích; hiện chưa dùng để ra quyết định. */
    @Size(max = 255, message = "resourceContext tối đa 255 ký tự")
    private String resourceContext;

    /** MIME client khai báo; không phải bằng chứng (MIME thật sẽ do bước quét xác định). */
    @Size(max = 128, message = "claimedMime tối đa 128 ký tự")
    private String claimedMime;

    @NotNull(message = "claimedSize không được để trống")
    @Positive(message = "claimedSize phải lớn hơn 0")
    private Long claimedSize;
}
