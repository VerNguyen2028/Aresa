package com.aresa.adapter.out.persistence.entity;

import com.aresa.domain.TargetType;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "follow_edges",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_follow",
                        columnNames = {
                                "follower_id",
                                "target_type",
                                "target_id"
                        }
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class FollowEdge {

    @Id
    @Column(length = 36)
    private String id;

    @Column(
            name = "follower_id",
            nullable = false
    )
    private String followerId;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "target_type",
            nullable = false
    )
    private TargetType targetType;

    @Column(
            name = "target_id",
            nullable = false
    )
    private String targetId;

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