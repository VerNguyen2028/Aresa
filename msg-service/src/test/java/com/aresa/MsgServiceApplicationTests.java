package com.aresa;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.core.model.Message;
import com.aresa.core.port.in.MessagingUseCase;
import com.aresa.dto.CreateConversationRequest;
import com.aresa.dto.SendMessageRequest;
import com.aresa.core.port.out.RecruitmentApplications.Application;
import com.aresa.exception.ResourceNotFoundException;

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
    void recruitmentInboxIsPrivateAndParticipantsCanReply() {
        UUID recruiter = UUID.randomUUID();
        UUID candidate = UUID.randomUUID();
        UUID outsider = UUID.randomUUID();
        var application = new Application(UUID.randomUUID(), candidate, UUID.randomUUID(),
                "Ứng viên", "Doanh nghiệp", "Kỹ sư phần mềm");

        UUID thread = messaging.openRecruitment(recruiter, application).getId();
        assertThat(messaging.openRecruitment(recruiter, application).getId()).isEqualTo(thread);
        assertThat(messaging.recruitmentInbox(recruiter)).hasSize(1);
        assertThat(messaging.recruitmentInbox(candidate)).hasSize(1);
        assertThat(messaging.recruitmentInbox(outsider)).isEmpty();

        var outgoing = new SendMessageRequest();
        outgoing.setClientMessageId(UUID.randomUUID());
        outgoing.setBody("Bạn có thể phỏng vấn vào thứ Hai không?");
        var sent = messaging.sendRecruitmentMessage(recruiter, thread, outgoing);
        var reply = new SendMessageRequest();
        reply.setClientMessageId(UUID.randomUUID());
        reply.setBody("Tôi có thể tham gia.");
        var received = messaging.sendRecruitmentMessage(candidate, thread, reply);
        entityManager.flush();
        entityManager.clear();

        assertThat(messaging.sendRecruitmentMessage(recruiter, thread, outgoing).getId()).isEqualTo(sent.getId());
        assertThat(messaging.recruitmentHistory(candidate, thread, null, null))
                .extracting(Message::getId).containsExactly(sent.getId(), received.getId());
        assertThat(messaging.recruitmentHistory(recruiter, thread, sent.getSequence(), null))
                .extracting(Message::getId).containsExactly(received.getId());
        assertThatThrownBy(() -> messaging.recruitmentHistory(outsider, thread, null, null))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> messaging.sendRecruitmentMessage(outsider, thread, reply))
                .isInstanceOf(ResourceNotFoundException.class);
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
