package com.aresa.dto;

import java.util.UUID;

import lombok.Builder;
import lombok.Data;

/** Response chung cho Reserve/Finalize/Abort/Release — field nào không áp dụng thì null. */
@Data
@Builder
public class UsageOperationResponse {
    private UUID reservationId; // = usageId, alias cho rõ theo từng op
    private UUID usageId;
    private String usageState; // RESERVED | COMMITTED | ABORTED | RELEASED
    private String usageVersion; // V dạng chuỗi thập phân
}
