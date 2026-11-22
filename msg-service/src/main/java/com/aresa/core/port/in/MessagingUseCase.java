package com.aresa.core.port.in;

import java.util.List;
import java.util.UUID;

import com.aresa.dto.CreateConversationRequest;
import com.aresa.dto.SendMessageRequest;
import com.aresa.core.model.Conversation;
import com.aresa.core.model.Message;

public interface MessagingUseCase {

    Conversation openConversation(UUID senderId, CreateConversationRequest req);

    Message sendMessage(UUID senderId, UUID conversationId, SendMessageRequest req);

    List<Message> history(UUID readerId, UUID conversationId, long afterSeq);

    List<Message> search(UUID readerId, String q);

    Message edit(UUID senderId, UUID messageId, String newBody);

    Message recall(UUID senderId, UUID messageId);
}
