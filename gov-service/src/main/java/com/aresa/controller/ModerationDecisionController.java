package com.aresa.controller;

import java.util.UUID;
import org.springframework.web.bind.annotation.RequestAttribute;
import com.aresa.config.GovSessionFilter;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.dto.DecideModerationCaseRequest;
import com.aresa.dto.DecideModerationCaseResponse;
import com.aresa.service.ModerationDecisionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@Tag(name = "ModerationDecision", description = "CT-GOV.DecideModerationCase")
public class ModerationDecisionController {

    private final ModerationDecisionService moderationDecisionService;

    @PostMapping("/api/v1/gov/moderation-cases/{caseId}/decisions")
    @Operation(summary = "Quyết định case (KEEP/REMOVE/REMOVE_NOW)", description = "Bắt buộc expectedVersion + CommandContext idempotent")
    public ResponseEntity<ApiResponse<DecideModerationCaseResponse>> decide(
            @PathVariable UUID caseId, @Valid @RequestBody DecideModerationCaseRequest request,
            @RequestAttribute(GovSessionFilter.ACTOR) UUID actor) {
        DecideModerationCaseResponse response = moderationDecisionService.decide(caseId, request, actor);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(response));
    }
}
