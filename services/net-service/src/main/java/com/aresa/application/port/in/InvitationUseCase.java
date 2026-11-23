package com.aresa.application.port.in;

import com.aresa.adapter.in.web.dto.CreateInvitationRequest;
import com.aresa.adapter.in.web.dto.InvitationPageResponse;
import com.aresa.adapter.in.web.dto.InvitationResponse;
import com.aresa.domain.InvitationDirection;
import com.aresa.domain.InvitationStatus;
import java.time.LocalDateTime;
import java.util.List;

public interface InvitationUseCase {
    InvitationResponse create(String senderId, CreateInvitationRequest request);
    InvitationResponse accept(String actor, String invitationId, long expectedVersion);
    InvitationResponse reject(String actor, String invitationId, long expectedVersion);
    InvitationResponse withdraw(String actor, String invitationId, long expectedVersion);
    List<InvitationResponse> received(String userId);
    List<InvitationResponse> sent(String userId);
    InvitationPageResponse list(String userId, InvitationDirection direction, InvitationStatus status,
                                LocalDateTime from, LocalDateTime to, String cursor, int size);
}