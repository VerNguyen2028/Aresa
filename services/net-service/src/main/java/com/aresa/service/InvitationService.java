package com.aresa.service;

import com.aresa.dto.CreateInvitationRequest;
import com.aresa.dto.InvitationResponse;
import com.aresa.entity.Connection;
import com.aresa.entity.ConnectionInvitation;
import com.aresa.entity.InvitationStatus;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ConflictException;
import com.aresa.exception.ForbiddenException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.repository.BlockEdgeRepository;
import com.aresa.repository.ConnectionInvitationRepository;
import com.aresa.repository.ConnectionRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** SFS UC-NET-01..04 / CT-T15. All competing mutations acquire pair row FIRST. */
@Service
@RequiredArgsConstructor
public class InvitationService {

    /** Thông điệp an toàn: không cho biết người kia đã chặn mình (UC-NET-07 E1). */
    static final String BLOCKED_SAFE_MESSAGE = "Không thể thực hiện thao tác với thành viên này";

    private final ConnectionInvitationRepository invitations;
    private final ConnectionRepository connections;
    private final BlockEdgeRepository blocks;
    private final InvitationPairLockService pairLock;
    private final OutboxWriter outbox;
    @PersistenceContext private EntityManager entityManager;

    @Transactional
    public InvitationResponse create(String senderId, CreateInvitationRequest request) {
        Objects.requireNonNull(request, "request");
        String receiverId = request.targetId();
        if (senderId == null || senderId.isBlank() || receiverId == null
                || receiverId.isBlank() || senderId.equals(receiverId)) {
            throw new BadRequestException("Cặp userId không hợp lệ");
        }
        pairLock.lock(senderId, receiverId);
        // BR-NET-07: thứ tự ưu tiên chặn > trùng > đã kết nối > giới hạn.
        checkBlocked(senderId, receiverId);
        // SFS UC-NET-01 A1: return the incoming pending invitation for explicit UC-NET-02.
        var incoming = invitations.findFirstBySenderIdAndReceiverIdAndStatus(
                receiverId, senderId, InvitationStatus.PENDING);
        if (incoming.isPresent()) return InvitationResponse.from(incoming.get());
        if (invitations.findFirstBySenderIdAndReceiverIdAndStatus(
                senderId, receiverId, InvitationStatus.PENDING).isPresent()) {
            throw new ConflictException("Lời mời đang chờ xử lý đã tồn tại");
        }
        if (connections.existsByUserLowIdAndUserHighId(
                InvitationPairLockService.low(senderId, receiverId),
                InvitationPairLockService.high(senderId, receiverId))) {
            throw new ConflictException("Hai người đã kết nối");
        }
        ConnectionInvitation invitation = new ConnectionInvitation();
        invitation.setSenderId(senderId);
        invitation.setReceiverId(receiverId);
        invitation.setPairLowId(InvitationPairLockService.low(senderId, receiverId));
        invitation.setPairHighId(InvitationPairLockService.high(senderId, receiverId));
        invitation.setMessage(request.message());
        invitation.setStatus(InvitationStatus.PENDING);
        invitations.saveAndFlush(invitation);
        // Invitation notification schema/route is HOLD, do NOT invent a domain event.
        return InvitationResponse.from(invitation);
    }

    @Transactional
    public InvitationResponse accept(String actor, String invitationId, long expectedVersion) {
        ConnectionInvitation invitation = loadLocked(invitationId, actor, true, expectedVersion);
        // ACK mất rồi client retry: trả kết nối cũ, không tạo thêm và không phát thêm event.
        if (invitation.getStatus() == InvitationStatus.ACCEPTED) {
            return acceptedView(invitation);
        }
        requirePending(invitation, expectedVersion, true);
        checkBlocked(invitation.getSenderId(), invitation.getReceiverId());
        String low = InvitationPairLockService.low(invitation.getSenderId(), invitation.getReceiverId());
        String high = InvitationPairLockService.high(invitation.getSenderId(), invitation.getReceiverId());
        if (connections.existsByUserLowIdAndUserHighId(low, high)) {
            throw new ConflictException("Kết nối đã tồn tại");
        }
        Connection connection = new Connection();
        connection.setUserLowId(low); connection.setUserHighId(high);
        connections.saveAndFlush(connection);
        invitation.setStatus(InvitationStatus.ACCEPTED);
        invitations.saveAndFlush(invitation);
        long pairVersion = pairLock.bumpVersion(low, high);
        outbox.append("ConnectionAccepted", "network.connection.accepted.v1",
                connection.getId(), pairVersion, invitation.getId(), Map.of(
                    "connectionId", connection.getId(),
                    "invitationId", invitation.getId(),
                    "pair", Map.of("lowUserId", low, "highUserId", high),
                    "pairVersion", Long.toString(pairVersion)));
        // Accept + connection + exactly one logical event: same local transaction.
        return InvitationResponse.from(invitation, connection.getId(), pairVersion);
    }

    @Transactional
    public InvitationResponse reject(String actor, String invitationId, long expectedVersion) {
        ConnectionInvitation invitation = loadLocked(invitationId, actor, true, expectedVersion);
        // Retry: trạng thái đích đã đạt thì trả trạng thái hiện tại (UC-NET-03 E1).
        if (invitation.getStatus() == InvitationStatus.REJECTED) {
            return InvitationResponse.from(invitation);
        }
        requirePending(invitation, expectedVersion, true);
        invitation.setStatus(InvitationStatus.REJECTED);
        invitations.saveAndFlush(invitation);
        // BR-NET-03: không thông báo cho người gửi, không phát event.
        return InvitationResponse.from(invitation);
    }

    @Transactional
    public InvitationResponse withdraw(String actor, String invitationId, long expectedVersion) {
        ConnectionInvitation invitation = loadLocked(invitationId, actor, false, expectedVersion);
        if (invitation.getStatus() == InvitationStatus.WITHDRAWN) {
            return InvitationResponse.from(invitation);
        }
        // UC-NET-04 A1: Accept thắng thì Withdraw không biến thành hủy kết nối,
        // trả trạng thái accepted hiện có để người gửi biết kết nối đã được tạo.
        if (invitation.getStatus() == InvitationStatus.ACCEPTED) {
            return acceptedView(invitation);
        }
        // BR-NET-03: không để người gửi suy ra lời mời đã bị từ chối => không lộ status ở đây.
        requirePending(invitation, expectedVersion, false);
        invitation.setStatus(InvitationStatus.WITHDRAWN);
        invitations.saveAndFlush(invitation);
        // BR-NET-04: không thông báo cho người nhận.
        return InvitationResponse.from(invitation);
    }

    /** Khóa pair rồi đọc lại hàng; chưa kiểm trạng thái để từng thao tác tự quyết (retry idempotent). */
    private ConnectionInvitation loadLocked(String id, String actor, boolean recipient,
                                            long expectedVersion) {
        if (actor == null || actor.isBlank() || expectedVersion < 0)
            throw new BadRequestException("Principal/expectedVersion không hợp lệ");
        ConnectionInvitation row = invitations.findById(Objects.requireNonNull(id, "invitationId không được null"))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lời mời"));
        String allowed = recipient ? row.getReceiverId() : row.getSenderId();
        if (!actor.equals(allowed)) throw new ForbiddenException("Không có quyền thao tác lời mời");
        // Initial read only discovers pair; all state checks happen after pair row lock.
        pairLock.lock(row.getSenderId(), row.getReceiverId());
        entityManager.refresh(row);
        if (!actor.equals(recipient ? row.getReceiverId() : row.getSenderId()))
            throw new ForbiddenException("Không có quyền thao tác lời mời");
        return row;
    }

    private void requirePending(ConnectionInvitation row, long expectedVersion, boolean revealStatus) {
        if (row.getStatus() != InvitationStatus.PENDING) {
            throw new ConflictException(revealStatus
                    ? "Lời mời đã ở trạng thái " + row.getStatus()
                    : "Lời mời không còn ở trạng thái chờ");
        }
        if (row.getVersion() == null || row.getVersion() != expectedVersion) {
            throw new ConflictException("Version lời mời đã thay đổi");
        }
    }

    private InvitationResponse acceptedView(ConnectionInvitation row) {
        String low = InvitationPairLockService.low(row.getSenderId(), row.getReceiverId());
        String high = InvitationPairLockService.high(row.getSenderId(), row.getReceiverId());
        String connectionId = connections.findByUserLowIdAndUserHighId(low, high)
                .map(Connection::getId).orElse(null);
        return InvitationResponse.from(row, connectionId, pairLock.currentVersion(low, high));
    }

    private void checkBlocked(String a, String b) {
        // Check the second direction first to preserve the neutral-safe behavior when the
        // other party already blocked the actor, while still failing closed for either direction.
        if (blocks.existsByBlockerIdAndBlockedUserId(b, a)
                || blocks.existsByBlockerIdAndBlockedUserId(a, b))
            throw new ForbiddenException(BLOCKED_SAFE_MESSAGE);
    }

    public List<InvitationResponse> received(String userId) {
        return invitations.findByReceiverIdAndStatusOrderByCreatedAtDesc(userId, InvitationStatus.PENDING)
                .stream().map(InvitationResponse::from).toList();
    }

    public List<InvitationResponse> sent(String userId) {
        return invitations.findBySenderIdAndStatusOrderByCreatedAtDesc(userId, InvitationStatus.PENDING)
                .stream().map(InvitationResponse::from).toList();
    }

    /**
     * UC-NET-05: lọc theo direction (received|sent|all) và status (mặc định PENDING).
     * BR-NET-03: phía người gửi không bao giờ thấy lời mời REJECTED.
     */
    public List<InvitationResponse> list(String userId, String direction, String status) {
        if (userId == null || userId.isBlank()) throw new BadRequestException("Thiếu principal");
        String dir = direction == null || direction.isBlank()
                ? "all" : direction.trim().toLowerCase(Locale.ROOT);
        if (!dir.equals("all") && !dir.equals("received") && !dir.equals("sent")) {
            throw new BadRequestException("direction phải là received, sent hoặc all");
        }
        InvitationStatus wanted = parseStatus(status);
        List<InvitationResponse> out = new ArrayList<>();
        if (!dir.equals("sent")) {
            invitations.findByReceiverIdOrderByCreatedAtDesc(userId).stream()
                    .filter(i -> i.getStatus() == wanted)
                    .map(InvitationResponse::from).forEach(out::add);
        }
        if (!dir.equals("received") && wanted != InvitationStatus.REJECTED) {
            invitations.findBySenderIdOrderByCreatedAtDesc(userId).stream()
                    .filter(i -> i.getStatus() == wanted)
                    .map(InvitationResponse::from).forEach(out::add);
        }
        out.sort((a, b) -> b.createdAt().compareTo(a.createdAt()));
        return out;
    }

    private static InvitationStatus parseStatus(String status) {
        if (status == null || status.isBlank()) return InvitationStatus.PENDING;
        try {
            return InvitationStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("status không hợp lệ");
        }
    }
}
