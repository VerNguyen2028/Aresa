package com.aresa.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "comments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_comment_author_operation",
                        columnNames = {"author_id", "client_operation_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Comment {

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
    @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING)
    private Long version;

    // Nội bộ: không trả cho người xem khác trong danh sách bình luận.
    @com.fasterxml.jackson.annotation.JsonIgnore
    @Column(name = "client_operation_id", length = 128)
    private String clientOperationId;

    @com.fasterxml.jackson.annotation.JsonIgnore
    @Column(name = "request_hash", length = 64)
    private String requestHash;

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
            state = CommentState.ACTIVE;
        }
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}