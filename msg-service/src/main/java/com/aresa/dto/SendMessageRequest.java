package com.aresa.dto;

import java.util.UUID;

import jakarta.validation.constraints.Size;
import lombok.Data;

/** Gửi tin nhắn (SFS-MSG-MSG-02). clientMessageId chống trùng khi retry/mất ACK. */
@Data
public class SendMessageRequest {
    private UUID clientMessageId;

    @Size(max = 4000)
    private String body;

    private String attachmentRefs;
}
