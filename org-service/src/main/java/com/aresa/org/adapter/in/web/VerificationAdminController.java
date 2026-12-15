package com.aresa.org.adapter.in.web;

import com.aresa.org.application.dto.PageResponse;
import com.aresa.org.adapter.in.web.dto.VerificationDecisionRequest;
import com.aresa.org.application.dto.VerificationResponse;
import com.aresa.org.domain.model.VerificationStatus;
import com.aresa.org.application.port.in.CompanyUseCases;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/verifications")
public class VerificationAdminController {
    private final CompanyUseCases service;

    public VerificationAdminController(CompanyUseCases service) { this.service = service; }

    @GetMapping
    public PageResponse<VerificationResponse> list(@RequestParam(defaultValue = "PENDING") VerificationStatus status,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size,
            @AuthenticationPrincipal Jwt jwt) {
        return service.verificationQueue(status, page, size, JwtActor.from(jwt));
    }

    @GetMapping("/{companyId}/document")
    public ResponseEntity<byte[]> document(@PathVariable UUID companyId, @AuthenticationPrincipal Jwt jwt) {
        var doc = service.verificationDocument(companyId, JwtActor.from(jwt));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(doc.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(doc.fileName(), StandardCharsets.UTF_8).build().toString())
                .body(doc.bytes());
    }

    @PostMapping("/{companyId}/decision")
    public VerificationResponse decide(@PathVariable UUID companyId,
            @Valid @RequestBody VerificationDecisionRequest request, @AuthenticationPrincipal Jwt jwt) {
        return service.decide(companyId, request.toInput(), JwtActor.from(jwt));
    }
}
