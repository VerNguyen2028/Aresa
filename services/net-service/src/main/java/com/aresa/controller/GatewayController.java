package com.aresa.controller;

import java.net.URI;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.service.GatewayService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Gateway", description = "Gateway routing cho FE")
public class GatewayController {

    private final GatewayService gatewayService;

    @GetMapping("/health")
    @Operation(summary = "Health check của gateway")
    public ResponseEntity<ApiResponse<Map<String, String>>> health() {
        return ResponseEntity.ok(ApiResponse.ok(gatewayService.getUpstreamHealth()));
    }

    @GetMapping("/{service}/**")
    @Operation(summary = "Forward request tới backend service")
    public ResponseEntity<String> proxy(
            @PathVariable String service,
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestHeader Map<String, String> headers) {
        return ResponseEntity.ok(gatewayService.proxyMessage(service, userId));
    }
}
