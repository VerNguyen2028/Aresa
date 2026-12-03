package com.aresa.core.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.core.model.Conversation;
import com.aresa.core.model.HandoffAssignment;
import com.aresa.core.model.MessageRequest;
import com.aresa.core.model.Participant;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ConflictException;
import com.aresa.exception.ForbiddenException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.core.port.out.ConversationStore;
import com.aresa.core.port.out.HandoffAssignmentStore;
import com.aresa.core.port.out.MessageRequestStore;
import com.aresa.core.port.out.ParticipantStore;

import com.aresa.core.port.in.ConversationPolicyUseCase;

import lombok.RequiredArgsConstructor;

/**
 * Yêu cầu nhắn tin + preference/archive + handoff bot→người (SFS-MSG-MSG-05/06/07/09, AI11/12).
 */
@Service
@RequiredArgsConstructor
public class ConversationPolicyService implements ConversationPolicyUseCase {

    private final MessageRequestStore requests;
    private final ParticipantStore participants;
    private final ConversationStore conversations;
    private final HandoffAssignmentStore handoffs;

    /** Gửi yêu cầu nhắn tin khi chưa được nhắn trực tiếp (SFS-MSG-MSG-07). */
    @Transactional
    @Override
    public MessageRequest createRequest(UUID fromId, UUID toId, String intro) {
        if (fromId.equals(toId)) {
            throw new BadRequestException("Khong the gui yeu cau cho chinh minh");
        }
        // TODO: block guard NET trước khi cho tạo request
        var pending = requests.findByFromIdAndToIdAndStatus(fromId, toId, "PENDING");
        if (!pending.isEmpty()) {
            return pending.get(0);
        }
        return requests.save(MessageRequest.builder()
                .fromId(fromId).toId(toId).intro(intro).status("PENDING").createdAt(Instant.now()).build());
    }

    /** Accept/reject yêu cầu, accept mở hội thoại nguyên tử (SFS-MSG-MSG-09). */
    @Transactional
    @Override
    public MessageRequest decide(UUID readerId, UUID requestId, boolean accept) {
        MessageRequest r = requests.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Yeu cau khong ton tai"));
        if (!r.getToId().equals(readerId)) {
            throw new ForbiddenException("Chi nguoi nhan duoc xu ly yeu cau");
        }
        if (!"PENDING".equals(r.getStatus())) {
            throw new ConflictException("Yeu cau da duoc xu ly");
        }
        r.setStatus(accept ? "ACCEPTED" : "REJECTED");
        return requests.save(r);
    }

    /** Đọc/tắt thông báo + archive per-participant (SFS-MSG-MSG-05/06). Mute không chặn nhận tin. */
    @Transactional
    @Override
    public Participant updatePreference(UUID readerId, UUID conversationId, Boolean muted,
            Boolean archived, Boolean unreadReminder, Long readSeq) {
        Participant p = participants.findByConversationIdAndAccountId(conversationId, readerId)
                .orElseThrow(() -> new ForbiddenException("Khong thuoc hoi thoai"));
        if (muted != null) {
            p.setMuted(muted);
        }
        if (archived != null) {
            p.setArchived(archived);
        }
        if (unreadReminder != null) {
            // Unread là reminder cá nhân, không rút read receipt đã gửi (BR-MSG-05)
            p.setUnreadReminder(unreadReminder);
        }
        if (readSeq != null && readSeq > p.getLastReadSeq()) {
            p.setLastReadSeq(readSeq);
        }
        return participants.save(p);
    }

    /** Chuyển bot→người: đổi mode + tăng version trước khi tóm tắt/NOT (SFS-MSG-AI11). */
    @Transactional
    @Override
    public Conversation handoff(UUID conversationId, long expectedModeVersion) {
        Conversation c = conversations.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Hoi thoai khong ton tai"));
        if (c.getModeVersion() != expectedModeVersion) {
            throw new ConflictException("Hoi thoai da doi mode");
        }
        c.setMode("HANDOFF_PENDING");
        c.setModeVersion(c.getModeVersion() + 1);
        return conversations.save(c);
        // TODO: outbox HandoffRequested + summary chỉ session hiện tại
    }

    /** Admin nhận hỗ trợ bằng compare-and-set, chỉ một thắng (SFS-MSG-AI12). */
    @Transactional
    @Override
    public Conversation claim(UUID conversationId, UUID adminId, long expectedModeVersion) {
        Conversation c = conversations.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Hoi thoai khong ton tai"));
        if (c.getModeVersion() != expectedModeVersion) {
            throw new ConflictException("Da co admin khac tiep nhan");
        }
        // TODO: ORG kiểm admin đúng company
        c.setMode("HUMAN");
        c.setModeVersion(c.getModeVersion() + 1);
        conversations.save(c);
        handoffs.save(HandoffAssignment.builder()
                .conversationId(conversationId).assigneeId(adminId).status("ACTIVE").claimedAt(Instant.now()).build());
        return c;
    }

    /** Trả hội thoại về bot: tăng version để output bot cũ không xen vào (SFS-MSG-AI12). */
    @Transactional
    @Override
    public Conversation returnToBot(UUID conversationId, long expectedModeVersion) {
        Conversation c = conversations.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Hoi thoai khong ton tai"));
        if (c.getModeVersion() != expectedModeVersion) {
            throw new ConflictException("Mode da thay doi");
        }
        c.setMode("BOT");
        c.setModeVersion(c.getModeVersion() + 1);
        return conversations.save(c);
    }

    @Transactional(readOnly = true)
    @Override
    public List<MessageRequest> pendingFor(UUID readerId) {
        return requests.findByToIdAndStatus(readerId, "PENDING");
    }
}
