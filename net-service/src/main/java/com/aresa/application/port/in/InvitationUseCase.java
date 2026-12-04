package com.aresa.application.port.in;

import com.aresa.application.model.CreateInvitationCommand;
import com.aresa.application.model.InvitationPage;
import com.aresa.application.model.InvitationView;
import com.aresa.domain.InvitationDirection;
import com.aresa.domain.InvitationStatus;
import java.time.LocalDateTime;
import java.util.List;

public interface InvitationUseCase {
    InvitationView create(String senderId, CreateInvitationCommand request);
    InvitationView accept(String actor, String invitationId, long expectedVersion);
    InvitationView reject(String actor, String invitationId, long expectedVersion);
    InvitationView withdraw(String actor, String invitationId, long expectedVersion);
    List<InvitationView> received(String userId);
    List<InvitationView> sent(String userId);
    InvitationPage list(String userId, InvitationDirection direction, InvitationStatus status,
                                LocalDateTime from, LocalDateTime to, String cursor, int size);
}