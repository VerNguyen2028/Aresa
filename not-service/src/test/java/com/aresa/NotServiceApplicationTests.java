package com.aresa;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.core.model.Notification;
import com.aresa.core.port.in.NotificationUseCase;

import jakarta.persistence.EntityManager;

@SpringBootTest
class NotServiceApplicationTests {

    @Autowired
    private NotificationUseCase notifications;

    @Autowired
    private EntityManager entityManager;

    @Test
    void contextLoads() {
    }

    @Test
    @Transactional
    void rejectionKeepsTheOriginalReasonWhenDeliveryIsRetried() {
        UUID event = UUID.randomUUID();
        UUID owner = UUID.randomUUID();
        UUID company = UUID.randomUUID();
        String type = "CompanyVerificationRejected";
        String reason = "Giấy chứng nhận không hợp lệ.\n" + "x".repeat(1000);
        notifications.ingest(event, type, owner, "INAPP", "v1", type, company, "Đã từ chối", reason);
        entityManager.flush();
        entityManager.clear();
        notifications.ingest(event, type, owner, "INAPP", "v1", type, company, "Đã từ chối", "Khác");
        assertThat(notifications.inbox(owner)).singleElement().satisfies(notice -> {
            assertThat(notice.getReason()).isEqualTo(reason);
            assertThat(notice.getResourceId()).isEqualTo(company);
        });
    }

    @Test
    @Transactional
    void persistsOneNotificationWhenAnEventIsReplayed() {
        UUID eventId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();
        String eventType = "ApplicationSubmitted";

        var created = notifications.ingest(eventId, eventType, recipientId, "INAPP", "v1", eventType,
                null, "Application submitted");
        assertThat(created.getId()).isNotNull();
        entityManager.flush();
        entityManager.clear();

        var replayed = notifications.ingest(eventId, eventType, recipientId, "INAPP", "v1", eventType,
                null, "Application submitted");
        assertThat(replayed.getId()).isEqualTo(created.getId());
        assertThat(notifications.inbox(recipientId))
                .extracting(Notification::getId)
                .containsExactly(created.getId());
    }

}
