package com.aresa.adapter.out.persistence.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "connections",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_connection_pair",
                        columnNames = {
                                "user_low_id",
                                "user_high_id"
                        }
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Connection {

    @Id
    @Column(length = 36)
    private String id;

    @Column(
            name = "user_low_id",
            nullable = false
    )
    private String userLowId;

    @Column(
            name = "user_high_id",
            nullable = false
    )
    private String userHighId;

    @Version
    private Long version;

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