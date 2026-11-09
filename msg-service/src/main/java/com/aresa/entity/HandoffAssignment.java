package com.aresa.entity;

import java.time.Instant;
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

/** Phân công hỗ trợ + claim compare-and-set (SFS-MSG-AI12). Hai admin claim chỉ một thắng. */
@Entity
@Table(name = "handoff_assignments")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HandoffAssignment {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "conversation_id", nullable = false)
    private UUID conversationId;

    @Column(name = "assignee_id")
    private UUID assigneeId;

    /** PENDING | ACTIVE | RETURNED */
    @Column(length = 16)
    @Builder.Default
    private String status = "PENDING";

    private Instant claimedAt;
}
