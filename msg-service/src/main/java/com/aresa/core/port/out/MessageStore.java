package com.aresa.core.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.aresa.core.model.Message;

public interface MessageStore {

    <S extends Message> S save(S entity);

    Optional<Message> findById(UUID id);

    long countByConversationIdAndSequenceGreaterThanAndSenderIdNotAndRecalledFalse(
            UUID conversationId, long sequence, UUID senderId);

    boolean existsByConversationIdAndSequence(UUID conversationId, long sequence);

    List<Message> findByConversationIdOrderBySequenceAsc(UUID conversationId);

    List<Message> findByConversationIdAndSequenceGreaterThanOrderBySequenceAsc(UUID conversationId, long seq);

    List<Message> findTop50ByConversationIdOrderBySequenceDesc(UUID conversationId);

    List<Message> findTop50ByConversationIdAndSequenceLessThanOrderBySequenceDesc(UUID conversationId, long sequence);

    List<Message> findTop50ByConversationIdAndSequenceGreaterThanOrderBySequenceAsc(UUID conversationId, long sequence);

    Optional<Message> findByConversationIdAndSenderIdAndClientMessageId(
            UUID conversationId, UUID senderId, UUID clientMessageId);

    long countByConversationId(UUID conversationId);
}
