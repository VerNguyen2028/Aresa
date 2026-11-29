package com.aresa.adapter.out.persistence.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** UC-NET-13: người dùng ẩn một gợi ý. Không phải BlockEdge; không ngăn gửi lời mời. */
@Entity
@Table(
        name = "hidden_connection_suggestions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_hidden_suggestion",
                        columnNames = {"user_id", "target_user_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class HiddenConnectionSuggestion {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "target_user_id", nullable = false)
    private String targetUserId;

    @Column(length = 500)
    private String feedback;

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
