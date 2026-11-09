package com.aresa.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.entity.ChannelPreference;
import com.aresa.entity.DeliveryAttempt;
import com.aresa.entity.Notification;
import com.aresa.entity.ProcessedEvent;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ForbiddenException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.repository.ChannelPreferenceRepository;
import com.aresa.repository.DeliveryAttemptRepository;
import com.aresa.repository.NotificationRepository;
import com.aresa.repository.ProcessedEventRepository;

import lombok.RequiredArgsConstructor;

/**
 * Phân phối + inbox + preference của NOT (NOT-X01/X02/X03).
 * Domain commit không chờ email; event trùng chỉ một notification; mute chat không chặn lưu message.
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    /** Loại event cấm gửi theo BR-NET-03/04/06 + BR-FE-10. */
    private static final Set<String> SUPPRESSED_TYPES = Set.of(
            "ConnectionRejected", "ConnectionWithdrawn", "ConnectionRemoved", "PostBookmarked");

    /** Nhóm cảnh báo bắt buộc, không cho tắt. */
    private static final Set<String> MANDATORY_GROUPS = Set.of("security");

    private final NotificationRepository notifications;
    private final DeliveryAttemptRepository attempts;
    private final ChannelPreferenceRepository preferences;
    private final ProcessedEventRepository processed;

    /** Tiếp nhận event nghiệp vụ đã commit, lọc + dedupe + lưu inbox (NOT-X01). */
    @Transactional
    public Notification ingest(UUID eventId, String eventType, UUID recipientId,
            String channel, String templateVersion, String type, UUID resourceId, String title) {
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
                .type(type).resourceId(resourceId).title(title)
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
    public List<Notification> inbox(UUID ownerId) {
        return notifications.findByRecipientIdOrderByCreatedAtDesc(ownerId);
    }

    /** Đánh dấu đã đọc, chỉ chủ inbox, lặp lại no-op (NOT-X03). */
    @Transactional
    public Notification markRead(UUID ownerId, UUID id) {
        Notification n = notifications.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Thong bao khong ton tai"));
        if (!n.getRecipientId().equals(ownerId)) {
            throw new ForbiddenException("Khong duoc doc inbox cua nguoi khac");
        }
        if (n.getReadAt() == null) {
            n.setReadAt(Instant.now());
            if ("QUEUED".equals(n.getStatus())) {
                n.setStatus("READ");
            }
        }
        return notifications.save(n);
    }

    /** Đổi cấu hình kênh, nhóm security không cho tắt (NOT-X03). */
    @Transactional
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
    public List<ChannelPreference> listPreferences(UUID ownerId) {
        return preferences.findByAccountId(ownerId);
    }

    /** Gửi lại delivery lỗi, giữ business eventId (NOT-X02). OTP hết hạn không gửi như mã mới. */
    @Transactional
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
