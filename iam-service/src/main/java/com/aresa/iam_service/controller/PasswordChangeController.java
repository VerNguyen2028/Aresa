package com.aresa.iam_service.controller;

import com.aresa.iam_service.service.PasswordChangeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me/password-change")
public class PasswordChangeController {
    private final PasswordChangeService changes;

    public PasswordChangeController(PasswordChangeService changes) {
        this.changes = changes;
    }

    record EmailRequest(@Email @NotBlank @Size(max = 320) String email) {}
    record CodeRequest(@NotNull @Pattern(regexp = "[0-9]{6}") String code) {}

    @PostMapping("/email")
    public void send(@AuthenticationPrincipal Jwt jwt, @RequestBody @Valid EmailRequest body) {
        changes.send(jwt.getSubject(), jwt.getClaimAsString("sid"), body.email());
    }

    @PostMapping("/otp")
    public ResponseEntity<Map<String, String>> verify(@AuthenticationPrincipal Jwt jwt, @RequestBody @Valid CodeRequest body) {
        var start = changes.verify(jwt.getSubject(), jwt.getClaimAsString("sid"), body.code());
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, start.transactionCookie().toString())
                .body(Map.of("location", start.location().toASCIIString()));
    }
}
