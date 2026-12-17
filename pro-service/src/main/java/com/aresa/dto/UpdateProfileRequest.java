package com.aresa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Dữ liệu cập nhật hồ sơ (SFS-PRO-PRO-02). Email liên hệ đổi cần OTP proof riêng. */
@Data
public class UpdateProfileRequest {
    @NotBlank
    @Size(max = 100)
    private String displayName;

    @Size(max = 220)
    private String headline;

    @Size(max = 255)
    private String location;

    @Size(max = 2000)
    private String about;

    @Size(max = 255)
    private String contactEmail;

    /** Proof OTP đổi contact email do IAM cấp; null nếu không đổi email. */
    private String emailProof;

    private Long expectedVersion;
}
