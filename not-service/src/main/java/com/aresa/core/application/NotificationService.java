package com.aresa.core.application;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.core.model.ChannelPreference;
import com.aresa.core.model.DeliveryAttempt;
import com.aresa.core.model.Notification;
import com.aresa.core.model.ProcessedEvent;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ForbiddenException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.core.port.out.ChannelPreferenceStore;
import com.aresa.core.port.out.DeliveryAttemptStore;
import com.aresa.core.port.out.NotificationStore;
import com.aresa.core.port.out.ProcessedEventStore;

import com.aresa.core.port.in.NotificationUseCase;

import lombok.RequiredArgsConstructor;

/**
 * Phân phối + inbox + preference của NOT (NOT-X01/X02/X03).
 * Domain commit không chờ email; event trùng chỉ một notification; mute chat không chặn lưu message.
 */
@Service
@RequiredArgsConstructor
public class NotificationService implements NotificationUseCase {

    /** Loại event cấm gửi theo BR-NET-03/04/06 + BR-FE-10. */
    private static final Set<String> SUPPRESSED_TYPES = Set.of(
            "ConnectionRejected", "ConnectionWithdrawn", "ConnectionRemoved", "PostBookmarked");

    /** Nhóm cảnh báo bắt buộc, không cho tắt. */
    private static final Set<String> MANDATORY_GROUPS = Set.of("security");

    private final NotificationStore notifications;
    private final DeliveryAttemptStore attempts;
    private final ChannelPreferenceStore preferences;
    private final ProcessedEventStore processed;

    /** Tiếp nhận event nghiệp vụ đã commit, lọc + dedupe + lưu inbox (NOT-X01). */
    @Transactional
    @Override
    public Notification ingest(UUID eventId, String eventType, UUID recipientId,
            String channel, String templateVersion, String type, UUID resourceId, String title) {
        return ingest(eventId, eventType, recipientId, channel, templateVersion, type, resourceId, title, null);
    }

    @Transactional
    @Override
    public Notification ingest(UUID eventId, String eventType, UUID recipientId,
            String channel, String templateVersion, String type, UUID resourceId, String title, String reason) {
        if (SUPPRESSED_TYPES.contains(eventType)) {
            // Từ chối/thu hồi/hủy kết nối không gửi cho bên kia
            return null;
        }
        if (processed.existsById(eventId)) {
            return notifications.findByEventIdAndRecipientIdAndChannelAndTemplateVersion(
                    eventId, recipientId, channel, templateVersion).orElse(null);
        }
        var existing = notifications.findByEventIdAndRecipientIdAndChannelAndTemplateVersion(
                eventId, recipientId, channel, templateVersion);
        if (existing.isPresent()) {
            return existing.get();
        }
        // TODO: lọc channel preference/mute hội thoại từ MSG trước khi lưu
        Notification n = Notification.builder()
                .eventId(eventId).recipientId(recipientId).channel(channel)
                .templateVersion(templateVersion == null ? "v1" : templateVersion)
                .type(type).resourceId(resourceId).title(title).reason(reason)
                .status("QUEUED").createdAt(Instant.now())
                .build();
        Notification saved = notifications.save(n);
        attempts.save(DeliveryAttempt.builder()
                .notificationId(saved.getId()).status("QUEUED").attemptNo(1).createdAt(Instant.now()).build());
        processed.save(ProcessedEvent.builder()
                .eventId(eventId).eventType(eventType).processedAt(Instant.now()).build());
        return saved;
    }

    /** Inbox của chính mình, deep-link không cấp quyền resource (NOT-X03). */
    @Transactional(readOnly = true)
    @Override
    public List<Notification> inbox(UUID ownerId) {
        return notifications.findByRecipientIdAndDismissedAtIsNullOrderByCreatedAtDescIdDesc(ownerId);
    }

    /** Đánh dấu đã đọc, chỉ chủ inbox, lặp lại no-op (NOT-X03). */
    @Transactional
    @Override
    public Notification markRead(UUID ownerId, UUID id) {
        Notification n = visibleNotice(ownerId, id);
        if (n.getReadAt() == null) {
            n.setReadAt(Instant.now());
            if ("QUEUED".equals(n.getStatus())) {
                n.setStatus("READ");
            }
        }
        return notifications.save(n);
    }

    @Transactional(readOnly = true)
    @Override
    public boolean hasUnread(UUID ownerId) {
        return notifications.existsByRecipientIdAndDismissedAtIsNullAndReadAtIsNull(ownerId);
    }

    @Transactional
    @Override
    public void readAll(UUID ownerId) {
        notifications.markAllRead(ownerId, Instant.now());
    }

    @Transactional
    @Override
    public void dismiss(UUID ownerId, UUID id) {
        var notice = visibleNotice(ownerId, id);
        notice.setDismissedAt(Instant.now());
        notifications.save(notice);
    }

    private Notification visibleNotice(UUID ownerId, UUID id) {
        return notifications.findByIdAndRecipientIdAndDismissedAtIsNull(id, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông báo."));
    }

    /** Đổi cấu hình kênh, nhóm security không cho tắt (NOT-X03). */
    @Transactional
    @Override
    public ChannelPreference updatePreference(UUID ownerId, String group, boolean enabled) {
        if (group == null || group.isBlank()) {
            throw new BadRequestException("Thieu nhom kenh");
        }
        if (MANDATORY_GROUPS.contains(group) && !enabled) {
            throw new ForbiddenException("Canh bao bao mat khong duoc tat");
        }
        ChannelPreference p = preferences.findByAccountIdAndGroupName(ownerId, group)
                .orElse(ChannelPreference.builder().accountId(ownerId).groupName(group).build());
        p.setEnabled(enabled);
        return preferences.save(p);
    }

    @Transactional(readOnly = true)
    @Override
    public List<ChannelPreference> listPreferences(UUID ownerId) {
        return preferences.findByAccountId(ownerId);
    }

    /** Gửi lại delivery lỗi, giữ business eventId (NOT-X02). OTP hết hạn không gửi như mã mới. */
    @Transactional
    @Override
    public DeliveryAttempt retry(UUID notificationId) {
        Notification n = notifications.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Thong bao khong ton tai"));
        List<DeliveryAttempt> history = attempts.findByNotificationIdOrderByAttemptNoDesc(notificationId);
        int next = history.isEmpty() ? 1 : history.get(0).getAttemptNo() + 1;
        if (next > 5) {
            throw new BadRequestException("Qua so lan thu lai, chuyen DLQ");
        }
        // TODO: kiểm OTP/challenge còn hiệu lực với IAM trước khi gửi lại mã
        return attempts.save(DeliveryAttempt.builder()
                .notificationId(n.getId()).status("QUEUED").attemptNo(next)
                .nextAttemptAt(Instant.now().plusSeconds(30L * next)).createdAt(Instant.now()).build());
    }
}
