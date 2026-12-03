package com.aresa.adapter.outbound.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.HandoffAssignment;
import com.aresa.core.port.out.HandoffAssignmentStore;

public interface HandoffAssignmentRepository extends JpaRepository<HandoffAssignment, UUID>, HandoffAssignmentStore {
    Optional<HandoffAssignment> findFirstByConversationIdOrderByClaimedAtDesc(UUID conversationId);
}
