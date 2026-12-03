package com.aresa.core.port.in;

import java.util.List;
import java.util.UUID;

import com.aresa.core.model.Conversation;
import com.aresa.core.model.MessageRequest;
import com.aresa.core.model.Participant;

public interface ConversationPolicyUseCase {

    MessageRequest createRequest(UUID fromId, UUID toId, String intro);

    MessageRequest decide(UUID readerId, UUID requestId, boolean accept);

    Participant updatePreference(UUID readerId, UUID conversationId, Boolean muted,
            Boolean archived, Boolean unreadReminder, Long readSeq);

    Conversation handoff(UUID conversationId, long expectedModeVersion);

    Conversation claim(UUID conversationId, UUID adminId, long expectedModeVersion);

    Conversation returnToBot(UUID conversationId, long expectedModeVersion);

    List<MessageRequest> pendingFor(UUID readerId);
}
