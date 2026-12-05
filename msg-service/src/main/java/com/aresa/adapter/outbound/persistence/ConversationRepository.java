package com.aresa.adapter.outbound.persistence;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.aresa.core.model.Conversation;
import com.aresa.core.port.out.ConversationStore;

public interface ConversationRepository extends JpaRepository<Conversation, UUID>, ConversationStore {
    List<Conversation> findByCompanyId(UUID companyId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Conversation c where c.id = :id and c.type in ('RECRUITING', 'DIRECTORY')")
    Optional<Conversation> findRecruitmentByIdForUpdate(UUID id);

    @Query("""
            select c from Conversation c, Participant p
            where p.conversationId = c.id and p.accountId = :recruiterId and p.role = 'RECRUITER'
                and c.type = 'RECRUITING' and c.applicationId = :applicationId
            """)
    Optional<Conversation> findRecruitmentConversation(UUID applicationId, UUID recruiterId);

    @Query("""
            select c from Conversation c
            where c.type = 'DIRECTORY'
              and exists (select sender from Participant sender where sender.conversationId = c.id and sender.accountId = :senderId)
              and exists (select recipient from Participant recipient where recipient.conversationId = c.id and recipient.accountId = :recipientId)
            """)
    Optional<Conversation> findDirectoryConversation(UUID senderId, UUID recipientId);

    @Query("""
            select c from Conversation c, Participant p
            where p.conversationId = c.id and p.accountId = :accountId and c.type in ('RECRUITING', 'DIRECTORY')
            order by c.createdAt desc, c.id desc
            """)
    List<Conversation> findRecruitmentInbox(UUID accountId);

    @Query(value = "select 1 from pg_advisory_xact_lock(hashtextextended(:key, 0))", nativeQuery = true)
    Integer lockRecruitmentConversation(String key);
}
