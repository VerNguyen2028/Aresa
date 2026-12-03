package com.aresa.core.model;

import java.time.LocalDate;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Chứng chỉ thuộc PRO (SFS-PRO-PRO-08). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Certificate {
    private UUID id;

    private UUID accountId;

    private String name;

    private String issuer;

    private LocalDate issueDate;

    private LocalDate expiryDate;

    @Builder.Default
    private boolean noExpiry = false;

    private String credentialId;

    private String verifyUrl;
}
