package com.aresa.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.MessageRequest;

public interface MessageRequestRepository extends JpaRepository<MessageRequest, UUID> {
    List<MessageRequest> findByToIdAndStatus(UUID toId, String status);

    List<MessageRequest> findByFromIdAndToIdAndStatus(UUID fromId, UUID toId, String status);
}
