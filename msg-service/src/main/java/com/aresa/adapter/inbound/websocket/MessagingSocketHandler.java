package com.aresa.adapter.inbound.websocket;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.aresa.adapter.inbound.websocket.RecruitmentSocketHub.Event;
import com.aresa.core.port.in.MessagingUseCase;
import com.aresa.dto.SendMessageRequest;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ForbiddenException;
import com.aresa.exception.ResourceNotFoundException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.socket.CloseStatus;
import org.springframework.web.reactive.socket.WebSocketHandler;
import org.springframework.web.reactive.socket.WebSocketMessage;
import org.springframework.web.reactive.socket.WebSocketSession;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;
import reactor.core.scheduler.Scheduler;

@Component
@RequiredArgsConstructor
public class MessagingSocketHandler implements WebSocketHandler {
    private static final String PROTOCOL = "aresa-chat";

    private final MessagingSocketTickets tickets;
    private final RecruitmentSocketHub hub;
    private final MessagingUseCase messaging;
    private final Scheduler jpaScheduler;
    private final ObjectMapper json;

    @Override
    public List<String> getSubProtocols() {
        return List.of(PROTOCOL);
    }

    @Override
    public Mono<Void> handle(WebSocketSession session) {
        var headers = session.getHandshakeInfo().getHeaders();
        var protocols = headers.getValuesAsList("Sec-WebSocket-Protocol");
        if (protocols.size() != 2 || !PROTOCOL.equals(protocols.getFirst())) {
            return session.close(CloseStatus.POLICY_VIOLATION);
        }
        var ticket = tickets.consume(protocols.getLast(), headers.getFirst(HttpHeaders.ORIGIN));
        if (ticket == null) return session.close(CloseStatus.POLICY_VIOLATION);

        var queue = hub.connect(ticket.accountId());
        var events = queue.asFlux().map(event -> session.textMessage(encode(event)));
        var heartbeat = Flux.interval(Duration.ofSeconds(25))
                .map(tick -> session.pingMessage(factory -> factory.wrap(new byte[0])));
        var incoming = session.receive().filter(frame -> frame.getType() != WebSocketMessage.Type.PONG)
                .concatMap(frame -> handleFrame(session, ticket.accountId(), queue, frame), 1).then();

        // Revalidate the IAM session through the ticket endpoint periodically on reconnect.
        long expiresIn = Math.min(300, Math.max(0, Duration.between(Instant.now(), ticket.sessionExpiry()).getSeconds()));
        var expiry = Mono.delay(Duration.ofSeconds(expiresIn)).then(Mono.defer(() -> session.close(CloseStatus.GOING_AWAY)));
        var outgoing = session.send(Flux.merge(events, heartbeat));
        return Mono.firstWithSignal(incoming, outgoing, expiry)
                .doFinally(signal -> hub.disconnect(ticket.accountId(), queue));
    }

    private Mono<Void> handleFrame(WebSocketSession session, UUID accountId, Sinks.Many<Event> queue, WebSocketMessage frame) {
        if (frame.getType() != WebSocketMessage.Type.TEXT || frame.getPayload().readableByteCount() > 32_768) {
            return session.close(CloseStatus.TOO_BIG_TO_PROCESS);
        }
        SendCommand command;
        try {
            command = json.readValue(frame.getPayloadAsText(), SendCommand.class);
        } catch (Exception invalid) {
            return session.close(CloseStatus.BAD_DATA);
        }
        if (command == null || !"send".equals(command.type()) || command.conversationId() == null || command.clientMessageId() == null) {
            return session.close(CloseStatus.BAD_DATA);
        }
        if (command.body() == null || command.body().isBlank() || command.body().length() > 4000) {
            RecruitmentSocketHub.push(queue, error(command, "Tin nhắn phải có từ 1 đến 4.000 ký tự."));
            return Mono.empty();
        }

        return Mono.fromRunnable(() -> {
            var request = new SendMessageRequest();
            request.setBody(command.body().strip());
            request.setClientMessageId(command.clientMessageId());
            var message = messaging.sendRecruitmentMessage(accountId, command.conversationId(), request);
            hub.messageSaved(message, messaging.recruitmentRecipients(accountId, command.conversationId()));
        }).subscribeOn(jpaScheduler).onErrorResume(failure -> {
            String detail = failure instanceof ResourceNotFoundException || failure instanceof ForbiddenException
                    || failure instanceof BadRequestException ? failure.getMessage() : "Không gửi được tin nhắn. Hãy thử lại.";
            RecruitmentSocketHub.push(queue, error(command, detail));
            return Mono.empty();
        }).then();
    }

    private static Event error(SendCommand command, String detail) {
        return new Event("error", command.conversationId(), command.clientMessageId(), null, detail);
    }

    private String encode(Event event) {
        try {
            return json.writeValueAsString(event);
        } catch (Exception error) {
            throw new IllegalStateException("Cannot encode chat event", error);
        }
    }

    private record SendCommand(String type, UUID conversationId, UUID clientMessageId, String body) {}
}
