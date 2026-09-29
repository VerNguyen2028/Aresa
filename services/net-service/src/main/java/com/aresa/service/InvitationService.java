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
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** SFS UC-NET-01..04 / CT-T15. All competing mutations acquire pair row FIRST. */
@Service
@RequiredArgsConstructor
public class InvitationService {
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
        checkBlocked(senderId, receiverId);
        if (connections.existsByUserLowIdAndUserHighId(
                InvitationPairLockService.low(senderId,receiverId),
                InvitationPairLockService.high(senderId,receiverId))) {
            throw new ConflictException("Hai người đã kết nối");
        }
        // SFS UC-NET-01 A1: return the incoming pending invitation for explicit UC-NET-02.
        var incoming = invitations.findFirstBySenderIdAndReceiverIdAndStatus(
                receiverId, senderId, InvitationStatus.PENDING);
        if (incoming.isPresent()) return InvitationResponse.from(incoming.get());
        if (invitations.findFirstBySenderIdAndReceiverIdAndStatus(
                senderId, receiverId, InvitationStatus.PENDING).isPresent()) {
            throw new ConflictException("Lời mời đang chờ xử lý đã tồn tại");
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
        ConnectionInvitation invitation = loadAndLock(invitationId, actor, true, expectedVersion);
        checkBlocked(invitation.getSenderId(), invitation.getReceiverId());
        String low = InvitationPairLockService.low(invitation.getSenderId(),invitation.getReceiverId());
        String high = InvitationPairLockService.high(invitation.getSenderId(),invitation.getReceiverId());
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
                    "pair", Map.of("lowUserId",low,"highUserId",high),
                    "pairVersion", Long.toString(pairVersion)));
        // Accept + connection + exactly one logical event: same local transaction.
        return InvitationResponse.from(invitation);
    }

    @Transactional
    public InvitationResponse reject(String actor, String invitationId, long expectedVersion) {
        ConnectionInvitation invitation = loadAndLock(invitationId, actor, true, expectedVersion);
        invitation.setStatus(InvitationStatus.REJECTED);
        invitations.saveAndFlush(invitation);
        return InvitationResponse.from(invitation);
    }

    @Transactional
    public InvitationResponse withdraw(String actor, String invitationId, long expectedVersion) {
        ConnectionInvitation invitation = loadAndLock(invitationId, actor, false, expectedVersion);
        invitation.setStatus(InvitationStatus.WITHDRAWN);
        invitations.saveAndFlush(invitation);
        return InvitationResponse.from(invitation);
    }

    private ConnectionInvitation loadAndLock(String id, String actor, boolean recipient,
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
        if (row.getStatus() != InvitationStatus.PENDING || row.getVersion() == null
                || row.getVersion() != expectedVersion) {
            throw new ConflictException("Lời mời đã đổi trạng thái hoặc version");
        }
        return row;
    }

    private void checkBlocked(String a, String b) {
        if (blocks.existsByBlockerIdAndBlockedUserId(a,b)
                || blocks.existsByBlockerIdAndBlockedUserId(b,a))
            throw new ForbiddenException("Hai thành viên đang có quan hệ chặn");
    }

    public List<InvitationResponse> received(String userId) {
        return invitations.findByReceiverIdAndStatusOrderByCreatedAtDesc(userId,InvitationStatus.PENDING)
                .stream().map(InvitationResponse::from).toList();
    }
    public List<InvitationResponse> sent(String userId) {
        return invitations.findBySenderIdAndStatusOrderByCreatedAtDesc(userId,InvitationStatus.PENDING)
                .stream().map(InvitationResponse::from).toList();
    }
}
