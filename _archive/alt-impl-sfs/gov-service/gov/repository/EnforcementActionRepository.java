package com.aresa.gov.repository;

import com.aresa.gov.domain.ActionStatus;
import com.aresa.gov.domain.EnforcementAction;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnforcementActionRepository extends JpaRepository<EnforcementAction, UUID> {
    Optional<EnforcementAction> findByDecisionId(UUID decisionId);

    long countByStatus(ActionStatus status);
}
