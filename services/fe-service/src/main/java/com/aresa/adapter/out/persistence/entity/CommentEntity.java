package com.aresa.adapter.out.persistence.entity;

import com.aresa.domain.CommentState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "comments", uniqueConstraints = @UniqueConstraint(
        name = "uk_comment_author_operation", columnNames = {"author_id", "client_operation_id"}))
@Getter
@Setter
@NoArgsConstructor
public class CommentEntity {
    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "post_id", nullable = false)
    private String postId;

    @Column(name = "parent_id")
    private String parentId;

    @Column(name = "author_id", nullable = false)
    private String authorId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CommentState state;

    @Version
    private Long version;

    @Column(name = "client_operation_id", length = 128)
    private String clientOperationId;

    @Column(name = "request_hash", length = 64)
    private String requestHash;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (state == null) state = CommentState.ACTIVE;
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
