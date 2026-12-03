package com.aresa.core.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.aresa.core.model.Message;

public interface MessageStore {

    <S extends Message> S save(S entity);

    Optional<Message> findById(UUID id);

    List<Message> findByConversationIdOrderBySequenceAsc(UUID conversationId);

    List<Message> findByConversationIdAndSequenceGreaterThanOrderBySequenceAsc(UUID conversationId, long seq);

    Optional<Message> findByConversationIdAndSenderIdAndClientMessageId(
            UUID conversationId, UUID senderId, UUID clientMessageId);

    long countByConversationId(UUID conversationId);
}
