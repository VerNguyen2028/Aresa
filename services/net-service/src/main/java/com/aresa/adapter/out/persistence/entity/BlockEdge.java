package com.aresa.adapter.out.persistence.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "block_edges",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_block",
                        columnNames = {
                                "blocker_id",
                                "blocked_user_id"
                        }
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class BlockEdge {

    @Id
    @Column(length = 36)
    private String id;

    @Column(
            name = "blocker_id",
            nullable = false
    )
    private String blockerId;

    @Column(
            name = "blocked_user_id",
            nullable = false
    )
    private String blockedUserId;

    @Column(
            name = "created_at",
            nullable = false
    )
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {

        if (id == null) {
            id = UUID.randomUUID().toString();
        }

        createdAt = LocalDateTime.now();
    }
}