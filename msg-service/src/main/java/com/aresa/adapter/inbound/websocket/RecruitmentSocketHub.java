package com.aresa.adapter.inbound.websocket;

import java.time.Instant;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;

import com.aresa.core.model.Message;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Sinks;

@Component
public class RecruitmentSocketHub {
    private final ConcurrentHashMap<UUID, Set<Sinks.Many<Event>>> online = new ConcurrentHashMap<>();

    Sinks.Many<Event> connect(UUID accountId) {
        var queue = Sinks.many().unicast().<Event>onBackpressureBuffer(new ArrayBlockingQueue<>(128));
        push(queue, new Event("ready", null, null, null, null));
        online.compute(accountId, (key, sessions) -> {
            var group = sessions == null ? ConcurrentHashMap.<Sinks.Many<Event>>newKeySet() : sessions;
            group.add(queue);
            return group;
        });
        return queue;
    }

    void disconnect(UUID accountId, Sinks.Many<Event> queue) {
        online.computeIfPresent(accountId, (key, sessions) -> {
            sessions.remove(queue);
            return sessions.isEmpty() ? null : sessions;
        });
    }

    public void inboxChanged(Collection<UUID> accounts) {
        var update = new Event("inbox", null, null, null, null);
        for (UUID account : accounts) deliver(account, update);
    }

    public void messageSaved(Message message, Collection<UUID> accounts) {
        for (UUID account : accounts) {
            var view = ChatMessage.forAccount(message, account);
            deliver(account, new Event("message", message.getConversationId(), view.own() ? message.getClientMessageId() : null,
                    view, null));
        }
    }

    private void deliver(UUID accountId, Event event) {
        var sessions = online.get(accountId);
        if (sessions != null) sessions.forEach(queue -> push(queue, event));
    }

    static void push(Sinks.Many<Event> queue, Event event) {
        synchronized (queue) {
            if (queue.tryEmitNext(event) == Sinks.EmitResult.FAIL_OVERFLOW) queue.tryEmitError(new IllegalStateException("WebSocket client backlog exceeded"));
        }
    }

    record Event(String type, UUID conversationId, UUID clientMessageId, ChatMessage message, String detail) {}

    public record ChatMessage(UUID id, long sequence, String body, Instant createdAt, boolean own) {
        public static ChatMessage forAccount(Message message, UUID account) {
            return new ChatMessage(message.getId(), message.getSequence(), message.getBody(), message.getCreatedAt(),
                    account.equals(message.getSenderId()));
        }
    }
}
