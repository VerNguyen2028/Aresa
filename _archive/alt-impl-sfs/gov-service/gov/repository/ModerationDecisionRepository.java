package com.aresa.gov.repository;

import com.aresa.gov.domain.ModerationDecision;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModerationDecisionRepository extends JpaRepository<ModerationDecision, UUID> {
    Optional<ModerationDecision> findByOperationId(String operationId);
}
