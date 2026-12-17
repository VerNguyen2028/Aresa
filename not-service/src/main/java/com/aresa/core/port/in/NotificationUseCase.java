package com.aresa.core.port.in;

import java.util.List;
import java.util.UUID;

import com.aresa.core.model.ChannelPreference;
import com.aresa.core.model.DeliveryAttempt;
import com.aresa.core.model.Notification;

public interface NotificationUseCase {

    Notification ingest(UUID eventId, String eventType, UUID recipientId,
            String channel, String templateVersion, String type, UUID resourceId, String title);

    Notification ingest(UUID eventId, String eventType, UUID recipientId,
            String channel, String templateVersion, String type, UUID resourceId, String title, String reason);

    List<Notification> inbox(UUID ownerId);

    Notification markRead(UUID ownerId, UUID id);
    boolean hasUnread(UUID ownerId);
    void readAll(UUID ownerId);
    void dismiss(UUID ownerId, UUID id);

    ChannelPreference updatePreference(UUID ownerId, String group, boolean enabled);

    List<ChannelPreference> listPreferences(UUID ownerId);

    DeliveryAttempt retry(UUID notificationId);
}
