package com.aresa.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.Participant;

public interface ParticipantRepository extends JpaRepository<Participant, UUID> {
    List<Participant> findByConversationId(UUID conversationId);

    List<Participant> findByAccountId(UUID accountId);

    Optional<Participant> findByConversationIdAndAccountId(UUID conversationId, UUID accountId);

    boolean existsByConversationIdAndAccountId(UUID conversationId, UUID accountId);
}
