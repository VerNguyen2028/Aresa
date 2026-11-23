package com.aresa.adapter.out.persistence.entity;

import com.aresa.domain.InvitationStatus;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "connection_invitations",
        indexes = {
                @Index(
                        name = "idx_invitation_sender",
                        columnList = "sender_id"
                ),
                @Index(
                        name = "idx_invitation_receiver",
                        columnList = "receiver_id"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class ConnectionInvitation {

    @Id
    @Column(length = 36)
    private String id;

    @Column(
            name = "sender_id",
            nullable = false
    )
    private String senderId;

    @Column(
            name = "receiver_id",
            nullable = false
    )
    private String receiverId;

    @Column(name = "pair_low_id")
    private String pairLowId;

    @Column(name = "pair_high_id")
    private String pairHighId;

    @Column(length = 500)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InvitationStatus status;

    @Version
    private Long version;

    @Column(
            name = "created_at",
            nullable = false
    )
    private LocalDateTime createdAt;

    @Column(
            name = "updated_at",
            nullable = false
    )
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }

        LocalDateTime now = LocalDateTime.now();

        createdAt = now;
        updatedAt = now;

        if (status == null) {
            status = InvitationStatus.PENDING;
        }
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}