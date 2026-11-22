package com.aresa.core.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.aresa.core.model.MessageRequest;

public interface MessageRequestStore {

    <S extends MessageRequest> S save(S entity);

    Optional<MessageRequest> findById(UUID id);

    List<MessageRequest> findByToIdAndStatus(UUID toId, String status);

    List<MessageRequest> findByFromIdAndToIdAndStatus(UUID fromId, UUID toId, String status);
}
