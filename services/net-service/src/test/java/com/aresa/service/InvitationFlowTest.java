package com.aresa.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.aresa.dto.CreateInvitationRequest;
import com.aresa.entity.Connection;
import com.aresa.entity.ConnectionInvitation;
import com.aresa.entity.InvitationStatus;
import com.aresa.exception.ConflictException;
import com.aresa.exception.ForbiddenException;
import com.aresa.repository.BlockEdgeRepository;
import com.aresa.repository.ConnectionInvitationRepository;
import com.aresa.repository.ConnectionRepository;

import jakarta.persistence.EntityManager;

@ExtendWith(MockitoExtension.class)
class InvitationFlowTest {
    @Mock ConnectionInvitationRepository invitations;
    @Mock ConnectionRepository connections;
    @Mock BlockEdgeRepository blocks;
    @Mock InvitationPairLockService pairLock;
    @Mock OutboxWriter outbox;
    @Mock EntityManager entityManager;
    @InjectMocks InvitationService service;

    private ConnectionInvitation invitation(InvitationStatus status, long version) {
        var inv = new ConnectionInvitation();
        inv.setId("inv1"); inv.setSenderId("u1"); inv.setReceiverId("u2");
        inv.setStatus(status); inv.setVersion(version);
        inv.setCreatedAt(LocalDateTime.of(2026, 9, 29, 10, 0));
        return inv;
    }

    private void wire(ConnectionInvitation inv) {
        when(invitations.findById("inv1")).thenReturn(Optional.of(inv));
        ReflectionTestUtils.setField(service, "entityManager", entityManager);
    }

    @Test void acceptRetryAfterLostAckReturnsExistingConnectionWithoutNewEventOrWrite() {
        var inv = invitation(InvitationStatus.ACCEPTED, 1);
        wire(inv);
        var existing = new Connection(); existing.setId("c1");
        when(connections.findByUserLowIdAndUserHighId("u1", "u2")).thenReturn(Optional.of(existing));
        when(pairLock.currentVersion("u1", "u2")).thenReturn(2L);
        var response = service.accept("u2", "inv1", 0);
        assertEquals(InvitationStatus.ACCEPTED, response.status());
        assertEquals("c1", response.connectionId());
        assertEquals(2L, response.pairVersion());
        verify(connections, never()).saveAndFlush(any());
        verifyNoInteractions(outbox);
    }

    @Test void withdrawAfterAcceptKeepsConnectionAndReportsAccepted() {
        var inv = invitation(InvitationStatus.ACCEPTED, 1);
        wire(inv);
        when(connections.findByUserLowIdAndUserHighId("u1", "u2")).thenReturn(Optional.empty());
        when(pairLock.currentVersion("u1", "u2")).thenReturn(2L);
        var response = service.withdraw("u1", "inv1", 0);
        assertEquals(InvitationStatus.ACCEPTED, response.status());
        verify(invitations, never()).saveAndFlush(any());
        verify(connections, never()).delete(any());
    }

    @Test void withdrawOfRejectedInvitationDoesNotRevealRejection() {
        wire(invitation(InvitationStatus.REJECTED, 1));
        var ex = assertThrows(ConflictException.class, () -> service.withdraw("u1", "inv1", 1));
        assertFalse(ex.getMessage().contains("REJECTED"));
    }

    @Test void rejectRetryReturnsCurrentState() {
        wire(invitation(InvitationStatus.REJECTED, 1));
        assertEquals(InvitationStatus.REJECTED, service.reject("u2", "inv1", 0).status());
        verify(invitations, never()).saveAndFlush(any());
        verifyNoInteractions(outbox);
    }

    @Test void blockedSenderGetsNeutralMessage() {
        when(blocks.existsByBlockerIdAndBlockedUserId("u2", "u1")).thenReturn(true);
        var ex = assertThrows(ForbiddenException.class,
                () -> service.create("u1", new CreateInvitationRequest("u2", null)));
        assertEquals(InvitationService.BLOCKED_SAFE_MESSAGE, ex.getMessage());
        assertFalse(ex.getMessage().toLowerCase().contains("chặn"));
    }

    @Test void pendingDuplicateIsCheckedBeforeAlreadyConnected() {
        when(invitations.findFirstBySenderIdAndReceiverIdAndStatus("u2", "u1", InvitationStatus.PENDING))
                .thenReturn(Optional.empty());
        when(invitations.findFirstBySenderIdAndReceiverIdAndStatus("u1", "u2", InvitationStatus.PENDING))
                .thenReturn(Optional.of(invitation(InvitationStatus.PENDING, 0)));
        assertThrows(ConflictException.class,
                () -> service.create("u1", new CreateInvitationRequest("u2", null)));
        verify(connections, never()).existsByUserLowIdAndUserHighId(any(), any());
    }

    @Test void senderNeverSeesRejectedInListing() {
        assertTrue(service.list("u1", "sent", "REJECTED").isEmpty());
        verifyNoInteractions(invitations);
    }
}
