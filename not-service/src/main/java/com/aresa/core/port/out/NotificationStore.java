package com.aresa.core.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.aresa.core.model.Notification;

public interface NotificationStore {

    <S extends Notification> S save(S entity);

    Optional<Notification> findById(UUID id);

    List<Notification> findByRecipientIdAndDismissedAtIsNullOrderByCreatedAtDescIdDesc(UUID recipientId);

    Optional<Notification> findByIdAndRecipientIdAndDismissedAtIsNull(UUID id, UUID recipientId);

    boolean existsByRecipientIdAndDismissedAtIsNullAndReadAtIsNull(UUID recipientId);

    void markAllRead(UUID recipientId, Instant now);

    Optional<Notification> findByEventIdAndRecipientIdAndChannelAndTemplateVersion(
            UUID eventId, UUID recipientId, String channel, String templateVersion);
}
