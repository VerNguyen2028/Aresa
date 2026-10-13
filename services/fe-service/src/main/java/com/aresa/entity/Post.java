package com.aresa.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "posts",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_post_author_operation",
                        columnNames = {"author_id", "client_operation_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Post {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "author_id", nullable = false)
    private String authorId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PostState state;

    @Column(nullable = false)
    private boolean edited;

    @Version
    private Long version;

    /** Idempotency key do client gửi (nullable); unique theo (author_id, client_operation_id). */
    @Column(name = "client_operation_id", length = 128)
    private String clientOperationId;

    /** SHA-256 payload đã chuẩn hóa; cùng key khác hash → IDEMPOTENCY_CONFLICT. */
    @Column(name = "request_hash", length = 64)
    private String requestHash;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {

        if (id == null) {
            id = UUID.randomUUID().toString();
        }

        LocalDateTime now = LocalDateTime.now();

        createdAt = now;
        updatedAt = now;

        if (state == null) {
            state = PostState.DRAFT;
        }
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}