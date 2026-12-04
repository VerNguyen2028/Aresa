package com.aresa.dto;

import java.util.UUID;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RequestAccountEnforcementResponse {
    private UUID decisionId;
    private String enforcementOperationId;
    private String state; // PENDING | APPLIED | FAILED
}
