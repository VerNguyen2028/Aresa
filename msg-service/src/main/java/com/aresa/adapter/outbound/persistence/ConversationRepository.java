package com.aresa.adapter.outbound.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.Conversation;
import com.aresa.core.port.out.ConversationStore;

public interface ConversationRepository extends JpaRepository<Conversation, UUID>, ConversationStore {
    List<Conversation> findByCompanyId(UUID companyId);
}
