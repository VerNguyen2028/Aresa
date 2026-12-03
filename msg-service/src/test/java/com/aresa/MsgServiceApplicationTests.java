package com.aresa;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.core.model.Message;
import com.aresa.core.port.in.MessagingUseCase;
import com.aresa.dto.CreateConversationRequest;
import com.aresa.dto.SendMessageRequest;

import jakarta.persistence.EntityManager;

@SpringBootTest
class MsgServiceApplicationTests {

    @Autowired
    private MessagingUseCase messaging;

    @Autowired
    private EntityManager entityManager;

    @Test
    void contextLoads() {
    }

    @Test
    @Transactional
    void persistsOneMessageWhenClientRetriesTheSameRequest() {
        UUID senderId = UUID.randomUUID();
        var conversationRequest = new CreateConversationRequest();
        conversationRequest.setTargetId(UUID.randomUUID());
        UUID conversationId = messaging.openConversation(senderId, conversationRequest).getId();

        var request = new SendMessageRequest();
        request.setClientMessageId(UUID.randomUUID());
        request.setBody("Message for persistence test");
        UUID messageId = messaging.sendMessage(senderId, conversationId, request).getId();
        assertThat(messageId).isNotNull();
        entityManager.flush();
        entityManager.clear();

        assertThat(messaging.sendMessage(senderId, conversationId, request).getId()).isEqualTo(messageId);
        assertThat(messaging.history(senderId, conversationId, 0))
                .extracting(Message::getId)
                .containsExactly(messageId);
    }

}
