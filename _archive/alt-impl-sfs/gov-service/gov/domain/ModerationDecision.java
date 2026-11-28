package com.aresa.gov.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "moderation_decisions", uniqueConstraints = {
        @UniqueConstraint(name = "uq_decision_case", columnNames = "case_id"),
        @UniqueConstraint(name = "uq_decision_operation", columnNames = "operation_id")})
@Getter @Setter @NoArgsConstructor
public class ModerationDecision {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "case_id", nullable = false)
    private UUID caseId;

    @Column(name = "decided_by", nullable = false, length = 64)
    private String decidedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DecisionType decision;

    @Column(length = 500)
    private String reason;

    @Column(name = "operation_id", nullable = false, length = 64)
    private String operationId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() { createdAt = Instant.now(); }
}
