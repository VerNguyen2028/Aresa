package com.aresa.adapter.outbound.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.MessageRequest;
import com.aresa.core.port.out.MessageRequestStore;

public interface MessageRequestRepository extends JpaRepository<MessageRequest, UUID>, MessageRequestStore {
}
