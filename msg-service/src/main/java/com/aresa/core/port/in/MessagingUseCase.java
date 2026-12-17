package com.aresa.core.port.in;

import java.util.List;
import java.util.UUID;

import com.aresa.dto.CreateConversationRequest;
import com.aresa.dto.SendMessageRequest;
import com.aresa.core.model.Conversation;
import com.aresa.core.model.Message;
import com.aresa.core.port.out.RecruitmentApplications.Application;

public interface MessagingUseCase {

    Conversation openConversation(UUID senderId, CreateConversationRequest req);

    Conversation openRecruitment(UUID recruiterId, Application application);
    Conversation openDirectoryChat(UUID senderId, UUID targetId, String token);

    record InboxConversation(Conversation conversation, List<UUID> previousIds, long unreadCount) {}

    List<InboxConversation> recruitmentInbox(UUID accountId);

    List<UUID> recruitmentRecipients(UUID accountId, UUID conversationId);

    void markRecruitmentRead(UUID accountId, UUID conversationId, long sequence);

    List<Message> recruitmentHistory(UUID accountId, UUID conversationId, Long afterSeq, Long beforeSeq);

    Message sendRecruitmentMessage(UUID senderId, UUID conversationId, SendMessageRequest request);

    Message sendMessage(UUID senderId, UUID conversationId, SendMessageRequest req);

    List<Message> history(UUID readerId, UUID conversationId, long afterSeq);

    List<Message> search(UUID readerId, String q);

    Message edit(UUID senderId, UUID messageId, String newBody);

    Message recall(UUID senderId, UUID messageId);
}
