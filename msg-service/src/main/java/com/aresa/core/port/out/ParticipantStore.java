package com.aresa.core.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.aresa.core.model.Participant;

public interface ParticipantStore {

    <S extends Participant> S save(S entity);

    List<Participant> findByConversationId(UUID conversationId);

    List<Participant> findByAccountId(UUID accountId);

    Optional<Participant> findByConversationIdAndAccountId(UUID conversationId, UUID accountId);

    int advanceReadSequence(UUID conversationId, UUID accountId, long sequence);

    boolean existsByConversationIdAndAccountId(UUID conversationId, UUID accountId);
}
