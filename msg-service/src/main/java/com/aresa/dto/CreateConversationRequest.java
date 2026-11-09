package com.aresa.dto;

import java.util.UUID;

import jakarta.validation.constraints.Size;
import lombok.Data;

/** Mở hội thoại trực tiếp hoặc hỗ trợ tuyển dụng (SFS-MSG-MSG-01/JA11). */
@Data
public class CreateConversationRequest {
    private UUID targetId;
    private UUID companyId;
    private UUID applicationId;
    private String type;
}
