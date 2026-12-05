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
 * WebSocket tin nhắn tuyển dụng. BFF cấp vé một lần, sau đó client khôi phục lịch sử qua HTTP khi cần.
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
