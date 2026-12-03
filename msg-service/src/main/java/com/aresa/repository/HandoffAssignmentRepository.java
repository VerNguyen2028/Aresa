package com.aresa.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.HandoffAssignment;

public interface HandoffAssignmentRepository extends JpaRepository<HandoffAssignment, UUID> {
    Optional<HandoffAssignment> findFirstByConversationIdOrderByClaimedAtDesc(UUID conversationId);
}
