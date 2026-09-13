package com.aresa.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.Participant;

public interface ParticipantRepository extends JpaRepository<Participant, UUID> {
    List<Participant> findByConversationId(UUID conversationId);

    List<Participant> findByUserId(UUID userId);

    Optional<Participant> findByConversationIdAndUserId(UUID conversationId, UUID userId);

    boolean existsByConversationIdAndUserId(UUID conversationId, UUID userId);
}
