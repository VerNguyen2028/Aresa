package com.aresa.adapter.outbound.persistence;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.aresa.core.model.Notification;
import com.aresa.core.port.out.NotificationStore;

public interface NotificationRepository extends JpaRepository<Notification, UUID>, NotificationStore {
    @Override
    @Modifying
    @Query("""
            UPDATE Notification n SET n.readAt = :now,
                n.status = CASE WHEN n.status = 'QUEUED' THEN 'READ' ELSE n.status END
            WHERE n.recipientId = :recipientId AND n.dismissedAt IS NULL AND n.readAt IS NULL
            """)
    void markAllRead(@Param("recipientId") UUID recipientId, @Param("now") Instant now);
}
