package com.aresa.application.model;

import com.aresa.domain.InvitationStatus;
import java.time.LocalDateTime;

public record InvitationView(
        String id,
        String senderId,
        String receiverId,
        String message,
        InvitationStatus status,
        Long version,
        LocalDateTime createdAt) {}
