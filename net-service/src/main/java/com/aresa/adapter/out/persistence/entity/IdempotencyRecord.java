package com.aresa.adapter.out.persistence.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Sổ idempotency (Contract mục 2): unique theo principal + action + target + key.
 * Cùng key + cùng hash trả lại kết quả đã lưu; khác hash → IDEMPOTENCY_CONFLICT.
 * Ghi cùng transaction với thao tác nghiệp vụ. Thời gian giữ key chưa chốt nên chưa xóa tự động.
 */
@Entity
@Table(
        name = "idempotency_records",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_idempotency_key",
                        columnNames = {"principal_id", "action", "target", "idempotency_key"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class IdempotencyRecord {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "principal_id", nullable = false)
    private String principalId;

    @Column(nullable = false, length = 64)
    private String action;

    @Column(nullable = false)
    private String target;

    @Column(name = "idempotency_key", nullable = false, length = 128)
    private String idempotencyKey;

    @Column(name = "request_hash", nullable = false, length = 64)
    private String requestHash;

    @Column(name = "response_json", nullable = false, columnDefinition = "TEXT")
    private String responseJson;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
        createdAt = LocalDateTime.now();
    }
}
