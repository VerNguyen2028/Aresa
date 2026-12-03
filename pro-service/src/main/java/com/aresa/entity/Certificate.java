package com.aresa.entity;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Chứng chỉ thuộc PRO (SFS-PRO-PRO-08). */
@Entity
@Table(name = "certificates")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Certificate {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(length = 200, nullable = false)
    private String name;

    @Column(length = 255)
    private String issuer;

    @Column(name = "issue_date")
    private LocalDate issueDate;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "no_expiry")
    @Builder.Default
    private boolean noExpiry = false;

    @Column(name = "credential_id", length = 255)
    private String credentialId;

    @Column(name = "verify_url", length = 1024)
    private String verifyUrl;
}
