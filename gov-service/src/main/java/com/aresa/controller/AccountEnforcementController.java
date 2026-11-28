package com.aresa.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.aresa.common.ApiResponse;
import com.aresa.dto.RequestAccountEnforcementRequest;
import com.aresa.dto.RequestAccountEnforcementResponse;
import com.aresa.service.AccountEnforcementService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@Tag(name = "AccountEnforcement", description = "CT-GOV.RequestAccountEnforcement -> CT-IAM.EnforceAccountAccess")
public class AccountEnforcementController {

    private final AccountEnforcementService accountEnforcementService;

    @PostMapping("/api/v1/gov/accounts/{accountId}/enforcement")
    @Operation(summary = "Khóa/mở khóa tài khoản (LOCK/UNLOCK)", description = "Forward sang IAM; state PENDING cho tới khi có ACK")
    public ResponseEntity<ApiResponse<RequestAccountEnforcementResponse>> request(
            @PathVariable UUID accountId, @Valid @RequestBody RequestAccountEnforcementRequest request) {
        RequestAccountEnforcementResponse response = accountEnforcementService.request(accountId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(response));
    }
}
