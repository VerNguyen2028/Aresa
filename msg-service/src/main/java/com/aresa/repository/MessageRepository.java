package com.aresa.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.Message;

public interface MessageRepository extends JpaRepository<Message, UUID> {
    List<Message> findByConversationIdOrderBySequenceAsc(UUID conversationId);

    List<Message> findByConversationIdAndSequenceGreaterThanOrderBySequenceAsc(UUID conversationId, long seq);

    Optional<Message> findByConversationIdAndSenderIdAndClientMessageId(
            UUID conversationId, UUID senderId, UUID clientMessageId);

    long countByConversationId(UUID conversationId);
}
