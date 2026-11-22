package com.aresa.config;

import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.HandlerMapping;
import org.springframework.web.reactive.handler.SimpleUrlHandlerMapping;
import org.springframework.web.reactive.socket.WebSocketHandler;
import org.springframework.web.reactive.socket.server.support.WebSocketHandlerAdapter;

import com.aresa.adapter.inbound.websocket.MessagingSocketHandler;

import lombok.RequiredArgsConstructor;

/**
 * Realtime MSG qua WebSocket reactive (SFS-MSG-MSG-02/11).
 * History/read-cursor vẫn ở DB MSG; socket chỉ delivery. Client resume theo cursor + dedupe messageId.
 * Handshake vé ngắn hạn TODO theo AS-14 (vé REST một lần, không bearer dài hạn trong URL).
 */
@Configuration
@RequiredArgsConstructor
public class WebSocketConfig {

    private final MessagingSocketHandler socketHandler;

    @Bean
    public HandlerMapping webSocketMapping() {
        Map<String, WebSocketHandler> map = Map.of("/messaging", socketHandler);
        SimpleUrlHandlerMapping mapping = new SimpleUrlHandlerMapping();
        mapping.setUrlMap(map);
        mapping.setOrder(-1);
        return mapping;
    }

    @Bean
    public WebSocketHandlerAdapter handlerAdapter() {
        return new WebSocketHandlerAdapter();
    }
}
