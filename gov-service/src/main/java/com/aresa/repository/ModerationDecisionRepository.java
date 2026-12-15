package com.aresa.repository;

import java.util.List;
import java.util.UUID;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.ModerationDecision;

public interface ModerationDecisionRepository extends JpaRepository<ModerationDecision, UUID> {
    Optional<ModerationDecision> findFirstByModerationCase_IdOrderByDecidedAtDesc(UUID caseId);

    List<ModerationDecision> findByModerationCase_Id(UUID caseId);
}
