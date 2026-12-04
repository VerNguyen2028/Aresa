package com.aresa.adapter.in.web.dto;

import java.time.LocalDateTime;

import com.aresa.domain.InvitationStatus;

public record InvitationResponse(
        String id,
        String senderId,
        String receiverId,
        String message,
        InvitationStatus status,
        @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING)
        Long version,
        LocalDateTime createdAt
) {}