package com.aresa.adapter.inbound.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.reactive.socket.WebSocketHandler;
import org.springframework.web.reactive.socket.WebSocketSession;

import reactor.core.publisher.Mono;

/**
 * Socket handler MVP: xác thực vé, gắn principal vào connection, không log vé/token.
 * TODO: Redis registry connection-owner + Pub/Sub đánh thức pod chứa socket (arc42 §8.11).
 */
@Component
public class MessagingSocketHandler implements WebSocketHandler {

    @Override
    public Mono<Void> handle(WebSocketSession session) {
        // TODO: verify ticket một lần từ query param, gắn principal, heartbeat/TTL, drain khi scale-down
        return session.send(session.receive()
                .map(msg -> session.textMessage("ACK:" + msg.getPayloadAsText()))
                .doOnNext(m -> {
                    // Không log body chat riêng tư
                }));
    }
}
