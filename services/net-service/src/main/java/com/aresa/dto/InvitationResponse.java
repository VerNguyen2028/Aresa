package com.aresa.dto;

import java.time.LocalDateTime;

import com.aresa.entity.ConnectionInvitation;
import com.aresa.entity.InvitationStatus;

public record InvitationResponse(
        String id,
        String senderId,
        String receiverId,
        String message,
        InvitationStatus status,
        @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING)
        Long version,
        LocalDateTime createdAt
) {

    public static InvitationResponse from(
            ConnectionInvitation invitation) {

        return new InvitationResponse(
                invitation.getId(),
                invitation.getSenderId(),
                invitation.getReceiverId(),
                invitation.getMessage(),
                invitation.getStatus(),
                invitation.getVersion(),
                invitation.getCreatedAt()
        );
    }
}