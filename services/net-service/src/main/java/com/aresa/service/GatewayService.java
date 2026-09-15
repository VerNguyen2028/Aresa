package com.aresa.service;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class GatewayService {

    private final String proUrl;
    private final String msgUrl;
    private final String notUrl;

    public GatewayService(
            @Value("${app.upstream.pro-url}") String proUrl,
            @Value("${app.upstream.msg-url}") String msgUrl,
            @Value("${app.upstream.not-url}") String notUrl) {
        this.proUrl = proUrl;
        this.msgUrl = msgUrl;
        this.notUrl = notUrl;
    }

    public Map<String, String> getUpstreamHealth() {
        return Map.of("pro", proUrl, "msg", msgUrl, "not", notUrl);
    }

    public String proxyMessage(String service, String userId) {
        String targetBase = switch (service) {
            case "pro" -> proUrl;
            case "msg" -> msgUrl;
            case "not" -> notUrl;
            default -> throw new IllegalArgumentException("Unknown service: " + service);
        };
        String path = "/" + org.springframework.web.servlet.HandlerMapping.class.getName();
        return "Gateway is ready to proxy to " + targetBase + " for service " + service
                + ". UserId=" + userId + ". Path=" + path;
    }
}