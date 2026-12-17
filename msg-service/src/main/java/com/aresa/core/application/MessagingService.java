package com.aresa.core.application;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.dto.CreateConversationRequest;
import com.aresa.dto.SendMessageRequest;
import com.aresa.core.model.Conversation;
import com.aresa.core.model.Message;
import com.aresa.core.model.Participant;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ForbiddenException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.core.port.out.ConversationStore;
import com.aresa.core.port.out.MessageStore;
import com.aresa.core.port.out.NetworkContacts;
import com.aresa.core.port.out.ParticipantStore;
import com.aresa.core.port.out.RecruitmentApplications.Application;

import com.aresa.core.port.in.MessagingUseCase;

import lombok.RequiredArgsConstructor;

/**
 * Nghiệp vụ hội thoại/tin nhắn MSG (blocking JPA).
 * Controller WebFlux bọc mọi call bằng Mono.fromCallable(...).subscribeOn(jpaScheduler)
 * để không block event-loop (arc42 §5.6).
 */
@Service
@RequiredArgsConstructor
public class MessagingService implements MessagingUseCase {

    private final ConversationStore conversations;
    private final ParticipantStore participants;
    private final MessageStore messages;
    private final NetworkContacts networkContacts;

    /** Mở hội thoại: kiểm quyền gửi (MSG-08) rồi mở/tái dùng, không tạo trùng cặp DM (SFS-MSG-MSG-01). */
    @Transactional
    @Override
    public Conversation openConversation(UUID senderId, CreateConversationRequest req) {
        // TODO: gọi NET BatchRelationshipFacts + IAM trạng thái + ORG/REC khi recruitingContext
        if (senderId.equals(req.getTargetId())) {
            throw new BadRequestException("Khong the tao hoi thoai voi chinh minh");
        }
        // MVP: tái dùng conversation DIRECT đã có đúng 2 participant (tránh trùng theo BR-MSG-01)
        List<Participant> mine = participants.findByAccountId(senderId);
        for (Participant p : mine) {
            Conversation c = conversations.findById(p.getConversationId()).orElse(null);
            if (c != null && "DIRECT".equals(c.getType())) {
                List<Participant> members = participants.findByConversationId(c.getId());
                if (members.size() == 2 && members.stream().anyMatch(m -> m.getAccountId().equals(req.getTargetId()))) {
                    // TODO: kiểm lại quyền gửi hiện tại trước khi trả conversation cũ
                    return c;
                }
            }
        }
        Conversation c = Conversation.builder()
                .type(req.getType() == null ? "DIRECT" : req.getType())
                .mode("HUMAN")
                .companyId(req.getCompanyId())
                .applicationId(req.getApplicationId())
                .createdAt(Instant.now())
                .build();
        c = conversations.save(c);
        participants.save(Participant.builder().conversationId(c.getId()).accountId(senderId).build());
        if (req.getTargetId() != null) {
            participants.save(Participant.builder().conversationId(c.getId()).accountId(req.getTargetId()).build());
        }
        return c;
    }

    @Override
    @Transactional
    public Conversation openRecruitment(UUID recruiterId, Application application) {
        if (recruiterId.equals(application.candidateId())) {
            throw new ForbiddenException("Không thể mở hội thoại với chính mình.");
        }
        conversations.lockRecruitmentConversation("recruiting:" + application.companyId() + ":" + application.candidateId());
        var conversation = conversations.findRecruitmentConversation(application.companyId(), application.candidateId())
                .orElseGet(() -> {
                    var created = conversations.save(Conversation.builder()
                            .type("RECRUITING").companyId(application.companyId()).candidateId(application.candidateId())
                            .applicationId(application.id()).companyName(application.companyName())
                            .candidateName(application.candidateName()).jobTitle(application.jobTitle())
                            .createdAt(Instant.now()).build());
                    participants.save(Participant.builder().conversationId(created.getId())
                            .accountId(application.candidateId()).role("CANDIDATE").build());
                    return created;
                });
        // The caller has already checked the recruiter's access to the application with REC.
        if (!participants.existsByConversationIdAndAccountId(conversation.getId(), recruiterId)) {
            participants.save(Participant.builder().conversationId(conversation.getId())
                    .accountId(recruiterId).role("RECRUITER").build());
        }
        return conversation;
    }

    @Override
    @Transactional
    public Conversation openDirectoryChat(UUID senderId, UUID targetId, String token) {
        if (senderId.equals(targetId)) throw new BadRequestException("Không thể nhắn tin cho chính mình.");
        var names = networkContacts.resolveDirectoryContact(senderId, targetId, token);
        networkContacts.requireNotBlocked(senderId, targetId);
        UUID first = senderId.compareTo(targetId) < 0 ? senderId : targetId;
        UUID second = first.equals(senderId) ? targetId : senderId;
        conversations.lockRecruitmentConversation("directory:" + first + ":" + second);
        return conversations.findDirectoryConversation(senderId, targetId).orElseGet(() -> {
            var thread = conversations.save(Conversation.builder().type("DIRECTORY").initiatorId(senderId)
                    .initiatorName(names.sender()).recipientName(names.target()).createdAt(Instant.now()).build());
            participants.save(Participant.builder().conversationId(thread.getId()).accountId(senderId).build());
            participants.save(Participant.builder().conversationId(thread.getId()).accountId(targetId).build());
            return thread;
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<InboxConversation> recruitmentInbox(UUID accountId) {
        var threads = conversations.findRecruitmentInbox(accountId);
        if (threads.isEmpty()) return List.of();
        var aliases = conversations.findByMergedIntoIdIn(threads.stream().map(Conversation::getId).toList()).stream()
                .collect(Collectors.groupingBy(Conversation::getMergedIntoId,
                        Collectors.mapping(Conversation::getId, Collectors.toList())));
        var readSequences = participants.findByAccountId(accountId).stream().collect(Collectors.toMap(
                Participant::getConversationId, Participant::getLastReadSeq, Math::max));
        return threads.stream().map(thread -> new InboxConversation(
                thread, aliases.getOrDefault(thread.getId(), List.of()),
                messages.countByConversationIdAndSequenceGreaterThanAndSenderIdNotAndRecalledFalse(
                        thread.getId(), readSequences.getOrDefault(thread.getId(), 0L), accountId))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> recruitmentRecipients(UUID accountId, UUID conversationId) {
        var thread = requireRecruitmentParticipant(accountId, conversationId);
        return participants.findByConversationId(thread.getId()).stream().map(Participant::getAccountId).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Message> recruitmentHistory(UUID accountId, UUID conversationId, Long afterSeq, Long beforeSeq) {
        conversationId = requireRecruitmentParticipant(accountId, conversationId).getId();
        if (afterSeq != null && (afterSeq < 0 || beforeSeq != null) || beforeSeq != null && beforeSeq <= 0) {
            throw new BadRequestException("Mốc tải tin nhắn không hợp lệ.");
        }
        if (afterSeq != null) {
            return messages.findTop50ByConversationIdAndSequenceGreaterThanOrderBySequenceAsc(conversationId, afterSeq);
        }
        var page = beforeSeq == null ? messages.findTop50ByConversationIdOrderBySequenceDesc(conversationId)
                : messages.findTop50ByConversationIdAndSequenceLessThanOrderBySequenceDesc(conversationId, beforeSeq);
        return page.reversed();
    }

    @Override
    @Transactional
    public Message sendRecruitmentMessage(UUID senderId, UUID conversationId, SendMessageRequest request) {
        var thread = requireRecruitmentParticipant(senderId, conversationId);
        conversationId = thread.getId();
        if ("DIRECTORY".equals(thread.getType())) {
            var recipient = participants.findByConversationId(conversationId).stream()
                    .map(Participant::getAccountId).filter(account -> !account.equals(senderId)).findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người nhận."));
            networkContacts.requireNotBlocked(senderId, recipient);
        }
        conversations.findRecruitmentByIdForUpdate(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy cuộc trò chuyện."));
        return sendMessage(senderId, conversationId, request);
    }

    @Override
    @Transactional
    public void markRecruitmentRead(UUID accountId, UUID conversationId, long sequence) {
        var thread = requireRecruitmentParticipant(accountId, conversationId);
        if (sequence <= 0 || !messages.existsByConversationIdAndSequence(thread.getId(), sequence)) {
            throw new BadRequestException("Mốc đọc tin nhắn không hợp lệ.");
        }
        participants.advanceReadSequence(thread.getId(), accountId, sequence);
    }

    private Conversation requireRecruitmentParticipant(UUID accountId, UUID conversationId) {
        var conversation = conversations.findById(conversationId);
        if (conversation.isPresent() && conversation.get().getMergedIntoId() != null) {
            conversation = conversations.findById(conversation.get().getMergedIntoId());
        }
        if (conversation.isEmpty() || !List.of("RECRUITING", "DIRECTORY").contains(conversation.get().getType())
                || !participants.existsByConversationIdAndAccountId(conversation.get().getId(), accountId)) {
            throw new ResourceNotFoundException("Không tìm thấy cuộc trò chuyện.");
        }
        return conversation.get();
    }

    /** Gửi tin: kiểm participant + block/mode, persist + outbox trước ACK (SFS-MSG-MSG-02). */
    @Transactional
    @Override
    public Message sendMessage(UUID senderId, UUID conversationId, SendMessageRequest req) {
        Conversation c = conversations.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Hoi thoai khong ton tai"));
        if (!participants.existsByConversationIdAndAccountId(conversationId, senderId)) {
            throw new ForbiddenException("Khong phai thanh vien hoi thoai");
        }
        if ("CLOSED".equals(c.getMode())) {
            throw new ForbiddenException("Hoi thoai da dong");
        }
        // TODO: EvaluateMessagingPermission mỗi lần gửi (block/mute/recruiting), không cache allow
        // TODO: MED reserve attachments; NOT nhận tín hiệu theo mute
        UUID clientId = req.getClientMessageId() == null ? UUID.randomUUID() : req.getClientMessageId();
        var existing = messages.findByConversationIdAndSenderIdAndClientMessageId(conversationId, senderId, clientId);
        if (existing.isPresent()) {
            return existing.get();
        }
        long seq = messages.countByConversationId(conversationId) + 1;
        Message m = Message.builder()
                .conversationId(conversationId).senderId(senderId).clientMessageId(clientId)
                .sequence(seq).body(req.getBody()).attachmentRefs(req.getAttachmentRefs())
                .modeVersion(c.getModeVersion()).createdAt(Instant.now())
                .build();
        Message saved = messages.save(m);
        // TODO: outbox MessageAccepted + realtime delivery qua Redis registry; client resume theo cursor
        return saved;
    }

    /** Đọc lịch sử theo sequence ổn định, chặn nội dung ngoài quyền (SFS-MSG-MSG-03). */
    @Transactional(readOnly = true)
    @Override
    public List<Message> history(UUID readerId, UUID conversationId, long afterSeq) {
        if (!participants.existsByConversationIdAndAccountId(conversationId, readerId)) {
            throw new ForbiddenException("Khong co quyen xem hoi thoai");
        }
        // Quyền đọc lịch sử tách quyền gửi mới (BR-MSG-03): bị chặn gửi vẫn có thể còn lịch sử cũ theo policy
        return messages.findByConversationIdAndSequenceGreaterThanOrderBySequenceAsc(conversationId, afterSeq);
    }

    /** Tìm tin trong phạm vi participant, recall tombstone chặn text cũ (SFS-MSG-MSG-04). */
    @Transactional(readOnly = true)
    @Override
    public List<Message> search(UUID readerId, String q) {
        if (q == null || q.isBlank()) {
            return List.of();
        }
        // MVP: lọc trong các conversation của reader rồi match body (không gửi transcript sang SRCH công khai)
        List<Message> out = new java.util.ArrayList<>();
        for (Participant p : participants.findByAccountId(readerId)) {
            for (Message m : messages.findByConversationIdOrderBySequenceAsc(p.getConversationId())) {
                if (!m.isRecalled() && m.getBody() != null && m.getBody().toLowerCase().contains(q.toLowerCase())) {
                    out.add(hideRecalled(m));
                }
            }
        }
        return out;
    }

    /** Sửa/thu hồi tin của mình trong window cấu hình (SFS-MSG-MSG-10). Recall giữ tombstone + seq. */
    @Transactional
    @Override
    public Message edit(UUID senderId, UUID messageId, String newBody) {
        Message m = messages.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Tin nhan khong ton tai"));
        if (!m.getSenderId().equals(senderId)) {
            throw new ForbiddenException("Chi tac gia duoc sua tin");
        }
        // TODO: kiểm window edit/recall từ app.messaging.*
        m.setBody(newBody);
        m.setEdited(true);
        return messages.save(m);
    }

    @Transactional
    @Override
    public Message recall(UUID senderId, UUID messageId) {
        Message m = messages.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Tin nhan khong ton tai"));
        if (!m.getSenderId().equals(senderId)) {
            throw new ForbiddenException("Chi tac gia duoc thu hoi tin");
        }
        m.setRecalled(true);
        m.setBody(null);
        m.setAttachmentRefs(null);
        return messages.save(m);
    }

    private Message hideRecalled(Message m) {
        if (m.isRecalled()) {
            m.setBody(null);
            m.setAttachmentRefs(null);
        }
        return m;
    }
}
