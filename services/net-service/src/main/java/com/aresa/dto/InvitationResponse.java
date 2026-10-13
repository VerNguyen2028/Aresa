package com.aresa.dto;

import java.time.LocalDateTime;

import com.aresa.entity.ConnectionInvitation;
import com.aresa.entity.InvitationStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * CT-NET DecideInvitation: invitationState + pairVersion + connectionId?.
 * connectionId/pairVersion chỉ có khi lời mời đã được chấp nhận.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record InvitationResponse(
        String id,
        String senderId,
        String receiverId,
        String message,
        InvitationStatus status,
        Long version,
        LocalDateTime createdAt,
        String connectionId,
        Long pairVersion
) {

    public static InvitationResponse from(ConnectionInvitation invitation) {
        return from(invitation, null, null);
    }

    public static InvitationResponse from(
            ConnectionInvitation invitation, String connectionId, Long pairVersion) {
        return new InvitationResponse(
                invitation.getId(),
                invitation.getSenderId(),
                invitation.getReceiverId(),
                invitation.getMessage(),
                invitation.getStatus(),
                invitation.getVersion(),
                invitation.getCreatedAt(),
                connectionId,
                pairVersion
        );
    }
}
