package com.aresa.application.service;

import com.aresa.application.port.in.InvitationUseCase;

import com.aresa.domain.Cursor;
import com.aresa.application.model.ApplicationModelMapper;
import com.aresa.application.model.CreateInvitationCommand;
import com.aresa.application.model.InvitationPage;
import com.aresa.application.model.InvitationView;
import com.aresa.domain.Connection;
import com.aresa.domain.ConnectionInvitation;
import com.aresa.domain.InvitationDirection;
import com.aresa.domain.InvitationStatus;
import com.aresa.application.exception.BadRequestException;
import com.aresa.application.exception.ConflictException;
import com.aresa.application.exception.ForbiddenException;
import com.aresa.application.exception.QuotaExceededException;
import com.aresa.application.exception.ResourceNotFoundException;
import com.aresa.application.port.out.BlockStore;
import com.aresa.application.port.out.InvitationStore;
import com.aresa.application.port.out.ConnectionStore;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

/** SFS UC-NET-01..04 / CT-T15. All competing mutations acquire pair row FIRST. */
@RequiredArgsConstructor
public class InvitationService implements InvitationUseCase {
    private final InvitationStore invitations;
    private final ConnectionStore connections;
    private final BlockStore blocks;
    private final com.aresa.application.port.out.InvitationPairLockPort pairLock;
    private final OutboxWriter outbox;
    private final com.aresa.application.port.out.PersistenceContextPort persistenceContext;
    /** UC-NET-07 bước 4: giới hạn lời mời PENDING đã gửi; 0 = chưa bật (SRS chưa chốt con số). */
    private int maxPendingSent;

    public void setMaxPendingSent(int maxPendingSent) {
        this.maxPendingSent = maxPendingSent;
    }

    @Transactional
    public InvitationView create(String senderId, CreateInvitationCommand request) {
        Objects.requireNonNull(request, "request");
        String receiverId = request.targetId();
        if (senderId == null || senderId.isBlank() || receiverId == null
                || receiverId.isBlank() || senderId.equals(receiverId)) {
            throw new BadRequestException("Cặp userId không hợp lệ");
        }
        pairLock.lock(senderId, receiverId);
        // BR-NET-07: chặn > trùng đang chờ > đã kết nối > giới hạn.
        checkBlocked(senderId, receiverId);
        // SFS UC-NET-01 A1: return the incoming pending invitation for explicit UC-NET-02.
        var incoming = invitations.findFirstBySenderIdAndReceiverIdAndStatus(
                receiverId, senderId, InvitationStatus.PENDING);
        if (incoming.isPresent()) return ApplicationModelMapper.invitation(incoming.get());
        if (invitations.findFirstBySenderIdAndReceiverIdAndStatus(
                senderId, receiverId, InvitationStatus.PENDING).isPresent()) {
            throw new ConflictException("Lời mời đang chờ xử lý đã tồn tại");
        }
        if (connections.existsByUserLowIdAndUserHighId(
                com.aresa.domain.CanonicalUserPair.low(senderId,receiverId),
                com.aresa.domain.CanonicalUserPair.high(senderId,receiverId))) {
            throw new ConflictException("Hai người đã kết nối");
        }
        if (maxPendingSent > 0
                && invitations.countBySenderIdAndStatus(senderId, InvitationStatus.PENDING) >= maxPendingSent) {
            throw new QuotaExceededException("Đã đạt giới hạn lời mời đang chờ");
        }
        ConnectionInvitation invitation = new ConnectionInvitation();
        invitation.setSenderId(senderId);
        invitation.setReceiverId(receiverId);
        invitation.setPairLowId(com.aresa.domain.CanonicalUserPair.low(senderId, receiverId));
        invitation.setPairHighId(com.aresa.domain.CanonicalUserPair.high(senderId, receiverId));
        invitation.setMessage(request.message());
        invitation.setStatus(InvitationStatus.PENDING);
        invitation = invitations.saveInvitation(invitation);
        if (outbox != null) {
            outbox.append("ConnectionInvited", "network.invitation.created.v1",
                    invitation.getId(), 1L, invitation.getId(), Map.of(
                        "invitationId", invitation.getId(),
                        "senderId", senderId,
                        "receiverId", receiverId,
                        "recipientId", receiverId,
                        "resourceId", invitation.getId(),
                        "title", "Bạn nhận được lời mời kết nối mới trên Aresa"));
        }
        return ApplicationModelMapper.invitation(invitation);
    }

    @Transactional
    public InvitationView accept(String actor, String invitationId, long expectedVersion) {
        ConnectionInvitation invitation = loadAndLock(invitationId, actor, true, expectedVersion);
        // ACK bị mất rồi client retry: trả lại kết quả cũ, không tạo thêm connection/event.
        if (invitation.getStatus() == InvitationStatus.ACCEPTED) return ApplicationModelMapper.invitation(invitation);
        requirePending(invitation, expectedVersion);
        checkBlocked(invitation.getSenderId(), invitation.getReceiverId());
        String low = com.aresa.domain.CanonicalUserPair.low(invitation.getSenderId(),invitation.getReceiverId());
        String high = com.aresa.domain.CanonicalUserPair.high(invitation.getSenderId(),invitation.getReceiverId());
        if (connections.existsByUserLowIdAndUserHighId(low, high)) {
            throw new ConflictException("Kết nối đã tồn tại");
        }
        Connection connection = new Connection();
        connection.setUserLowId(low); connection.setUserHighId(high);
        connection = connections.saveConnection(connection);
        invitation.setStatus(InvitationStatus.ACCEPTED);
        invitation = invitations.saveInvitation(invitation);
        long pairVersion = pairLock.bumpVersion(low, high);
        outbox.append("ConnectionAccepted", "network.connection.accepted.v1",
                connection.getId(), pairVersion, invitation.getId(), Map.of(
                    "connectionId", connection.getId(),
                    "invitationId", invitation.getId(),
                    "recipientId", invitation.getSenderId(),
                    "resourceId", connection.getId(),
                    "title", "Lời mời kết nối của bạn đã được chấp nhận",
                    "pair", Map.of("lowUserId",low,"highUserId",high),
                    "pairVersion", Long.toString(pairVersion)));
        // Accept + connection + exactly one logical event: same local transaction.
        return ApplicationModelMapper.invitation(invitation);
    }

    @Transactional
    public InvitationView reject(String actor, String invitationId, long expectedVersion) {
        ConnectionInvitation invitation = loadAndLock(invitationId, actor, true, expectedVersion);
        if (invitation.getStatus() == InvitationStatus.REJECTED) return ApplicationModelMapper.invitation(invitation);
        requirePending(invitation, expectedVersion);
        invitation.setStatus(InvitationStatus.REJECTED);
        invitation = invitations.saveInvitation(invitation);
        return ApplicationModelMapper.invitation(invitation);
    }

    @Transactional
    public InvitationView withdraw(String actor, String invitationId, long expectedVersion) {
        ConnectionInvitation invitation = loadAndLock(invitationId, actor, false, expectedVersion);
        // UC-NET-04 A1: accept thắng thì trả trạng thái ACCEPTED hiện có (không hủy kết nối);
        // retry sau khi đã withdraw cũng trả lại terminal state cũ.
        if (invitation.getStatus() == InvitationStatus.WITHDRAWN
                || invitation.getStatus() == InvitationStatus.ACCEPTED) {
            return ApplicationModelMapper.invitation(invitation);
        }
        requirePending(invitation, expectedVersion);
        invitation.setStatus(InvitationStatus.WITHDRAWN);
        invitation = invitations.saveInvitation(invitation);
        return ApplicationModelMapper.invitation(invitation);
    }

    /** Khóa pair → đọc lại hàng → kiểm đúng actor. Trạng thái/version do từng thao tác kiểm sau. */
    private ConnectionInvitation loadAndLock(String id, String actor, boolean recipient,
                                             long expectedVersion) {
        if (actor == null || actor.isBlank() || expectedVersion < 0)
            throw new BadRequestException("Principal/expectedVersion không hợp lệ");
        ConnectionInvitation row = invitations.findInvitationById(Objects.requireNonNull(id, "invitationId không được null"))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lời mời"));
        String allowed = recipient ? row.getReceiverId() : row.getSenderId();
        if (!actor.equals(allowed)) throw new ForbiddenException("Không có quyền thao tác lời mời");
        // Initial read only discovers pair; all state checks happen after pair row lock.
        pairLock.lock(row.getSenderId(), row.getReceiverId());
        persistenceContext.refresh(row);
        if (!actor.equals(recipient ? row.getReceiverId() : row.getSenderId()))
            throw new ForbiddenException("Không có quyền thao tác lời mời");
        return row;
    }

    private void requirePending(ConnectionInvitation row, long expectedVersion) {
        if (row.getStatus() != InvitationStatus.PENDING || row.getVersion() == null
                || row.getVersion() != expectedVersion) {
            throw new ConflictException("Lời mời đã đổi trạng thái hoặc version");
        }
    }

    private void checkBlocked(String a, String b) {
        if (blocks.existsByBlockerIdAndBlockedUserId(a,b)
                || blocks.existsByBlockerIdAndBlockedUserId(b,a))
            throw new ForbiddenException("Hai thành viên đang có quan hệ chặn");
    }

    public List<InvitationView> received(String userId) {
        return invitations.findByReceiverIdAndStatusOrderByCreatedAtDesc(userId,InvitationStatus.PENDING)
                .stream().map(ApplicationModelMapper::invitation).toList();
    }
    public List<InvitationView> sent(String userId) {
        return invitations.findBySenderIdAndStatusOrderByCreatedAtDesc(userId,InvitationStatus.PENDING)
                .stream().map(ApplicationModelMapper::invitation).toList();
    }

    /**
     * UC-NET-05: lọc theo hướng / trạng thái / khoảng thời gian, phân trang cursor (createdAt, id).
     * Không lộ quyết định bị giấu: lời mời bị từ chối ẩn với cả hai phía; lời mời đã thu hồi
     * ẩn với người nhận. Luôn đọc trực tiếp DB, không cache (BR-NET-05).
     */
    @Transactional(readOnly = true)
    public InvitationPage list(String userId, InvitationDirection direction,
                                       InvitationStatus status, LocalDateTime from,
                                       LocalDateTime to, String cursor, int size) {
        if (userId == null || userId.isBlank()) throw new BadRequestException("Principal không hợp lệ");
        if (size < 1 || size > 100) throw new BadRequestException("size thuộc [1,100]");
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("from phải trước to");
        }
        final Cursor decoded = Cursor.decode(cursor);
        List<ConnectionInvitation> candidates = new ArrayList<>();
        Set<InvitationStatus> sentVisible = EnumSet.of(InvitationStatus.PENDING,
                InvitationStatus.ACCEPTED, InvitationStatus.WITHDRAWN);
        Set<InvitationStatus> receivedVisible = EnumSet.of(InvitationStatus.PENDING,
                InvitationStatus.ACCEPTED);
        if (direction == null || direction == InvitationDirection.SENT) {
            invitations.findBySenderIdOrderByCreatedAtDescIdDesc(userId).stream()
                    .filter(i -> sentVisible.contains(i.getStatus())).forEach(candidates::add);
        }
        if (direction == null || direction == InvitationDirection.RECEIVED) {
            invitations.findByReceiverIdOrderByCreatedAtDescIdDesc(userId).stream()
                    .filter(i -> receivedVisible.contains(i.getStatus())).forEach(candidates::add);
        }
        List<ConnectionInvitation> filtered = candidates.stream()
                .filter(i -> status == null || i.getStatus() == status)
                .filter(i -> from == null || !i.getCreatedAt().isBefore(from))
                .filter(i -> to == null || !i.getCreatedAt().isAfter(to))
                .sorted(Comparator.comparing(
                                (ConnectionInvitation invitation) ->
                                        Objects.requireNonNull(invitation).getCreatedAt())
                        .thenComparing(invitation -> Objects.requireNonNull(invitation).getId()).reversed())
                .filter(i -> decoded == null || decoded.isAfter(i.getCreatedAt(), i.getId()))
                .limit((long) size + 1)
                .toList();
        boolean more = filtered.size() > size;
        List<ConnectionInvitation> page = more ? filtered.subList(0, size) : filtered;
        String next = null;
        if (more) {
            ConnectionInvitation last = page.get(page.size() - 1);
            next = Cursor.encode(last.getCreatedAt(), last.getId());
        }
        return new InvitationPage(
                page.stream().map(ApplicationModelMapper::invitation).toList(), next);
    }
}
