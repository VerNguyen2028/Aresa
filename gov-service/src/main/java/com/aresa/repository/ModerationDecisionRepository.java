package com.aresa.repository;

import java.util.List;
import java.util.UUID;
import java.util.Optional;
import java.time.OffsetDateTime;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.ModerationDecision;

public interface ModerationDecisionRepository extends JpaRepository<ModerationDecision, UUID> {
    Optional<ModerationDecision> findFirstByModerationCase_IdOrderByDecidedAtDesc(UUID caseId);

    List<ModerationDecision> findByModerationCase_Id(UUID caseId);

    @Query("""
            SELECT d.id FROM ModerationDecision d
            WHERE d.enforcementState = com.aresa.entity.EnforcementState.PENDING
              AND d.action = com.aresa.entity.ModerationAction.REMOVE
              AND d.moderationCase.targetType = com.aresa.entity.ReportTargetType.POST
              AND (d.retryAt IS NULL OR d.retryAt <= :now)
            ORDER BY d.decidedAt, d.id
            """)
    List<UUID> duePostDecisions(@Param("now") OffsetDateTime now, Pageable page);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM ModerationDecision d WHERE d.id = :id")
    Optional<ModerationDecision> lockDecision(@Param("id") UUID id);
}
