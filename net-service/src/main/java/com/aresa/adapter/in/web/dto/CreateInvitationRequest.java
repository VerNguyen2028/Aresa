package com.aresa.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateInvitationRequest(

        @NotBlank(message = "targetId không được để trống")
        String targetId,

        @Size(
                max = 500,
                message = "Message tối đa 500 ký tự"
        )
        String message
) {
}