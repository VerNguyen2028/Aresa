package com.aresa.core.port.out;

import java.util.Optional;
import java.util.UUID;

import com.aresa.core.model.Conversation;

public interface ConversationStore {

    <S extends Conversation> S save(S entity);

    Optional<Conversation> findById(UUID id);
}
