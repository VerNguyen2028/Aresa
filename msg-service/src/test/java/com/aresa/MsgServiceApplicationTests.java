package com.aresa;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

import com.aresa.adapter.outbound.persistence.RecruitmentThreadMigration;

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

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private RecruitmentThreadMigration migration;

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

        var anotherJob = new Application(UUID.randomUUID(), candidate, application.companyId(),
                "Ứng viên", "Doanh nghiệp", "Kỹ sư dữ liệu");
        UUID secondRecruiter = UUID.randomUUID();
        assertThat(messaging.openRecruitment(secondRecruiter, anotherJob).getId()).isEqualTo(thread);
        assertThat(messaging.recruitmentInbox(candidate)).hasSize(1);
        assertThat(messaging.recruitmentInbox(secondRecruiter)).hasSize(1);
        assertThat(messaging.recruitmentRecipients(candidate, thread))
                .containsExactlyInAnyOrder(recruiter, secondRecruiter, candidate);

        var otherCompany = new Application(UUID.randomUUID(), candidate, UUID.randomUUID(),
                "Ứng viên", "Doanh nghiệp khác", "Kỹ sư dữ liệu");
        assertThat(messaging.openRecruitment(outsider, otherCompany).getId()).isNotEqualTo(thread);
        assertThat(messaging.recruitmentInbox(candidate)).hasSize(2);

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
    void mergesOldJobThreadsAndPreservesMessagesAndBookmarks() {
        UUID company = UUID.randomUUID();
        UUID candidate = UUID.randomUUID();
        UUID recruiter = UUID.randomUUID();
        UUID secondRecruiter = UUID.randomUUID();
        UUID outsider = UUID.randomUUID();
        UUID first = insertLegacyThread(company, recruiter, candidate, 1);
        UUID second = insertLegacyThread(company, secondRecruiter, candidate, 0);
        UUID clientMessageId = UUID.randomUUID();
        UUID old = insertLegacyMessage(first, candidate, clientMessageId, "Tin cũ hơn", 3);
        UUID recent = insertLegacyMessage(second, candidate, clientMessageId, "Tin mới hơn", 2);

        migration.run(null);
        entityManager.clear();

        assertThat(messaging.recruitmentInbox(candidate)).singleElement().satisfies(row -> {
            assertThat(row.conversation().getId()).isEqualTo(first);
            assertThat(row.previousIds()).containsExactly(second);
        });
        assertThat(messaging.recruitmentInbox(secondRecruiter)).hasSize(1);
        assertThat(messaging.recruitmentHistory(candidate, second, null, null))
                .extracting(Message::getId).containsExactly(old, recent);
        assertThat(messaging.recruitmentHistory(recruiter, first, 1L, null))
                .extracting(Message::getBody).containsExactly("Tin mới hơn");
        assertThatThrownBy(() -> messaging.recruitmentHistory(outsider, second, null, null))
                .isInstanceOf(ResourceNotFoundException.class);

        var request = new SendMessageRequest();
        request.setClientMessageId(UUID.randomUUID());
        request.setBody("Tin nhắn tiếp theo");
        var sent = messaging.sendRecruitmentMessage(secondRecruiter, second, request);
        assertThat(sent.getConversationId()).isEqualTo(first);
        assertThat(sent.getSequence()).isEqualTo(3);
    }

    private UUID insertLegacyThread(UUID company, UUID recruiter, UUID candidate, int ageDays) {
        var id = jdbc.queryForObject("""
                INSERT INTO conversations (id, company_id, application_id, type, mode, mode_version, version, created_at)
                VALUES (gen_random_uuid(), ?, gen_random_uuid(), 'RECRUITING', 'HUMAN', 0, 0, now() - ? * interval '1 day')
                RETURNING id
                """, UUID.class, company, ageDays);
        jdbc.update("""
                INSERT INTO participants (id, conversation_id, account_id, role, muted, archived, unread_reminder, last_read_seq)
                VALUES (gen_random_uuid(), ?, ?, 'RECRUITER', false, false, false, 0),
                       (gen_random_uuid(), ?, ?, 'CANDIDATE', false, false, false, 0)
                """, id, recruiter, id, candidate);
        return id;
    }

    private UUID insertLegacyMessage(UUID conversation, UUID sender, UUID clientId, String body, int ageHours) {
        return jdbc.queryForObject("""
                INSERT INTO messages (id, conversation_id, sender_id, client_message_id, sequence, body,
                                      created_at, edited, recalled, mode_version)
                VALUES (gen_random_uuid(), ?, ?, ?, 1, ?, now() - ? * interval '1 hour', false, false, 0)
                RETURNING id
                """, UUID.class, conversation, sender, clientId, body, ageHours);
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
