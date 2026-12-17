package com.aresa.org.adapter.out.persistence;

import com.aresa.org.application.port.out.VerificationNotices;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class VerificationNoticeQueue implements VerificationNotices {
    private static final Logger log = LoggerFactory.getLogger(VerificationNoticeQueue.class);
    private final JdbcTemplate database;
    private final RestClient client;

    public VerificationNoticeQueue(JdbcTemplate database,
            @Value("${NOT_API_URL:http://127.0.0.1:8088}") String url,
            @Value("${NOT_EVENT_TOKEN:}") String token) {
        this.database = database;
        if (token.length() < 32) {
            log.warn("Verification notices will stay queued until NOT_EVENT_TOKEN is configured");
            client = null;
            return;
        }
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(3));
        client = RestClient.builder().baseUrl(url).requestFactory(factory)
                .defaultHeader("X-Service-Token", token).build();
    }

    @Override
    public void enqueueRejection(UUID companyId, UUID ownerId, String companyName, String reason) {
        database.update("""
                INSERT INTO verification_notice_queue (event_id, company_id, recipient_id, title, reason)
                VALUES (?, ?, ?, ?, ?)
                """, UUID.randomUUID(), companyId, ownerId, "Đã từ chối xác minh doanh nghiệp " + companyName, reason);
    }

    // Only committed decisions are visible. NOT deduplicates retries using the original event ID.
    @Scheduled(fixedDelay = 1000)
    @Transactional
    public void deliver() {
        if (client == null) return;
        var notices = database.query("""
                SELECT event_id, recipient_id, company_id, title, reason
                FROM verification_notice_queue WHERE retry_at <= now()
                ORDER BY retry_at LIMIT 1 FOR UPDATE SKIP LOCKED
                """, (row, index) -> new Notice(row.getObject("event_id", UUID.class),
                row.getObject("recipient_id", UUID.class), row.getObject("company_id", UUID.class),
                "CompanyVerificationRejected", row.getString("title"), row.getString("reason")));
        if (notices.isEmpty()) return;
        var notice = notices.getFirst();
        try {
            client.post().uri("/internal/notifications/ingest").body(notice).retrieve().toBodilessEntity();
            database.update("DELETE FROM verification_notice_queue WHERE event_id = ?", notice.eventId());
        } catch (RestClientException failure) {
            database.update("UPDATE verification_notice_queue SET retry_at = now() + interval '30 seconds' WHERE event_id = ?",
                    notice.eventId());
            log.warn("Verification notice {} pending retry ({})", notice.eventId(), failure.getClass().getSimpleName());
        }
    }

    private record Notice(UUID eventId, UUID recipientId, UUID resourceId, String eventType, String title, String reason) {}
}
