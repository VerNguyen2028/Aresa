package com.aresa.application.model;

import com.aresa.domain.Connection;
import com.aresa.domain.ConnectionInvitation;

public final class ApplicationModelMapper {
    private ApplicationModelMapper() {}

    public static InvitationView invitation(ConnectionInvitation invitation) {
        return new InvitationView(invitation.getId(), invitation.getSenderId(), invitation.getReceiverId(),
                invitation.getMessage(), invitation.getStatus(), invitation.getVersion(),
                invitation.getCreatedAt());
    }

    public static ConnectionView connection(Connection connection, String viewerId) {
        String other = viewerId.equals(connection.getUserLowId())
                ? connection.getUserHighId() : connection.getUserLowId();
        return new ConnectionView(connection.getId(), other, connection.getCreatedAt());
    }
}
