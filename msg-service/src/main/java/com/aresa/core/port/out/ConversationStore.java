package com.aresa.core.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.aresa.core.model.Conversation;

public interface ConversationStore {

    <S extends Conversation> S save(S entity);

    Optional<Conversation> findById(UUID id);

    Optional<Conversation> findRecruitmentByIdForUpdate(UUID id);

    Optional<Conversation> findRecruitmentConversation(UUID companyId, UUID candidateId);

    List<Conversation> findByMergedIntoIdIn(List<UUID> ids);
    Optional<Conversation> findDirectoryConversation(UUID senderId, UUID recipientId);

    List<Conversation> findRecruitmentInbox(UUID accountId);

    Integer lockRecruitmentConversation(String key);
}
