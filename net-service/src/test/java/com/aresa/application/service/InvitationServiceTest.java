package com.aresa.application.service;

import com.aresa.application.port.out.InvitationPairLockPort;

import com.aresa.domain.Connection;
import com.aresa.domain.ConnectionInvitation;
import com.aresa.domain.InvitationStatus;
import com.aresa.domain.InvitationDirection;
import com.aresa.application.model.CreateInvitationCommand;
import com.aresa.application.port.out.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InvitationServiceTest {
    @Mock InvitationStore invitations;
    @Mock ConnectionStore connections;
    @Mock BlockStore blocks;
    @Mock InvitationPairLockPort pairLock;
    @Mock OutboxWriter outbox;
    @Mock com.aresa.application.port.out.PersistenceContextPort persistenceContext;
    @InjectMocks InvitationService service;

    // Mockito.any() trả về null khi khai báo matcher, không phải giá trị gọi repository thực tế.
    @Test void acceptWritesOneConnectionAndOneFact() {
        var inv = new ConnectionInvitation();
        inv.setId("inv1"); inv.setSenderId("u1"); inv.setReceiverId("u2");
        inv.setStatus(InvitationStatus.PENDING); inv.setVersion(0L);
        when(invitations.findInvitationById("inv1")).thenReturn(Optional.of(inv));
        when(pairLock.bumpVersion("u1", "u2")).thenReturn(2L);
        when(connections.saveConnection(any(Connection.class))).thenAnswer(i -> {
            Connection value = new Connection();
            value.setId("connection1");
            return value;
        });
        when(invitations.saveInvitation(inv)).thenReturn(inv);
        
        assertEquals(InvitationStatus.ACCEPTED, service.accept("u2", "inv1", 0).status());
        verify(pairLock).lock("u1","u2");
        verify(connections,times(1)).saveConnection(any(Connection.class));
        verify(outbox,times(1)).append(eq("ConnectionAccepted"),
             eq("network.connection.accepted.v1"), eq("connection1"), eq(2L), eq("inv1"), anyMap());
    }

    @Test void createReturnsPersistenceGeneratedFieldsFromSavedDomainModel() {
        var savedAt = LocalDateTime.now();
        when(invitations.saveInvitation(any(ConnectionInvitation.class))).thenAnswer(i -> {
            ConnectionInvitation saved = new ConnectionInvitation();
            saved.setId("generated-id");
            saved.setSenderId("u1");
            saved.setReceiverId("u2");
            saved.setStatus(InvitationStatus.PENDING);
            saved.setCreatedAt(savedAt);
            return saved;
        });

        var result = service.create("u1", new CreateInvitationCommand("u2", "hello"));

        assertEquals("generated-id", result.id());
        assertEquals(savedAt, result.createdAt());
    }
    @Test void wrongActorCannotAccept() {
        var inv=new ConnectionInvitation(); inv.setId("inv1");
        inv.setSenderId("u1"); inv.setReceiverId("u2");
        when(invitations.findInvitationById("inv1")).thenReturn(Optional.of(inv));
        assertThrows(com.aresa.application.exception.ForbiddenException.class,
             () -> service.accept("u3","inv1",0));
        verifyNoInteractions(outbox);
    }

    private ConnectionInvitation invitation(String id, String sender, String receiver,
                                            InvitationStatus status, LocalDateTime at) {
        var inv = new ConnectionInvitation();
        inv.setId(id); inv.setSenderId(sender); inv.setReceiverId(receiver);
        inv.setStatus(status); inv.setCreatedAt(at);
        return inv;
    }

    @Test void acceptRetryAfterLostAckReturnsSameResultWithoutSecondConnection() {
        var inv = invitation("inv1", "u1", "u2", InvitationStatus.ACCEPTED, LocalDateTime.now());
        inv.setVersion(1L);
        when(invitations.findInvitationById("inv1")).thenReturn(Optional.of(inv));

        // expectedVersion cũ (0) vì client chưa nhận được ACK: vẫn phải trả kết quả cũ.
        assertEquals(InvitationStatus.ACCEPTED, service.accept("u2", "inv1", 0).status());
        verify(connections, never()).saveConnection(any(Connection.class));
        verifyNoInteractions(outbox);
    }

    @Test void withdrawAfterAcceptReturnsAcceptedAndDoesNotDisconnect() {
        var inv = invitation("inv1", "u1", "u2", InvitationStatus.ACCEPTED, LocalDateTime.now());
        inv.setVersion(1L);
        when(invitations.findInvitationById("inv1")).thenReturn(Optional.of(inv));

        assertEquals(InvitationStatus.ACCEPTED, service.withdraw("u1", "inv1", 0).status());
        verify(connections, never()).deleteConnection(any(Connection.class));
        verifyNoInteractions(outbox);
    }

    @Test void acceptAfterWithdrawIsConflictAndCreatesNothing() {
        var inv = invitation("inv1", "u1", "u2", InvitationStatus.WITHDRAWN, LocalDateTime.now());
        inv.setVersion(1L);
        when(invitations.findInvitationById("inv1")).thenReturn(Optional.of(inv));

        assertThrows(com.aresa.application.exception.ConflictException.class,
                () -> service.accept("u2", "inv1", 1));
        verify(connections, never()).saveConnection(any(Connection.class));
    }

    @Test void quotaIsCheckedAfterBlockPendingAndConnection() {
        service.setMaxPendingSent(2);
        when(invitations.countBySenderIdAndStatus("u1", InvitationStatus.PENDING)).thenReturn(2L);
        var req = new com.aresa.application.model.CreateInvitationCommand("u2", null);
        assertThrows(com.aresa.application.exception.QuotaExceededException.class,
                () -> service.create("u1", req));
        verify(invitations, never()).saveInvitation(any(ConnectionInvitation.class));
    }

    @Test void blockWinsOverQuota() {
        service.setMaxPendingSent(1);
        when(blocks.existsByBlockerIdAndBlockedUserId("u1", "u2")).thenReturn(true);
        var req = new com.aresa.application.model.CreateInvitationCommand("u2", null);
        assertThrows(com.aresa.application.exception.ForbiddenException.class, () -> service.create("u1", req));
        verify(invitations, never()).countBySenderIdAndStatus(any(), any());
    }

    @Test void listHidesRejectedFromBothSidesAndWithdrawnFromReceiver() {
        var now = LocalDateTime.now();
        var sentPending = invitation("a", "me", "x", InvitationStatus.PENDING, now.minusMinutes(1));
        var sentRejected = invitation("b", "me", "x", InvitationStatus.REJECTED, now.minusMinutes(2));
        var sentWithdrawn = invitation("c", "me", "x", InvitationStatus.WITHDRAWN, now.minusMinutes(3));
        var recvPending = invitation("d", "y", "me", InvitationStatus.PENDING, now.minusMinutes(4));
        var recvWithdrawn = invitation("e", "y", "me", InvitationStatus.WITHDRAWN, now.minusMinutes(5));
        var recvRejected = invitation("f", "y", "me", InvitationStatus.REJECTED, now.minusMinutes(6));
        when(invitations.findBySenderIdOrderByCreatedAtDescIdDesc("me"))
                .thenReturn(List.of(sentPending, sentRejected, sentWithdrawn));
        when(invitations.findByReceiverIdOrderByCreatedAtDescIdDesc("me"))
                .thenReturn(List.of(recvPending, recvWithdrawn, recvRejected));
        var page = service.list("me", null, null, null, null, null, 10);
        assertEquals(List.of("a", "c", "d"),
                page.items().stream()
                        .map(response -> Objects.requireNonNull(response).id())
                        .toList());
        assertNull(page.nextCursor());
    }

    @Test void listPagesWithStableCursorWithoutDuplicates() {
        var now = LocalDateTime.now();
        var i1 = invitation("a", "me", "x", InvitationStatus.PENDING, now.minusMinutes(1));
        var i2 = invitation("b", "me", "y", InvitationStatus.PENDING, now.minusMinutes(2));
        var i3 = invitation("c", "me", "z", InvitationStatus.PENDING, now.minusMinutes(3));
        when(invitations.findBySenderIdOrderByCreatedAtDescIdDesc("me"))
                .thenReturn(List.of(i1, i2, i3));
        var first = service.list("me", InvitationDirection.SENT, null, null, null, null, 2);
        assertEquals(List.of("a", "b"),
                first.items().stream()
                        .map(response -> Objects.requireNonNull(response).id())
                        .toList());
        assertNotNull(first.nextCursor());
        var second = service.list("me", InvitationDirection.SENT, null, null, null, first.nextCursor(), 2);
        assertEquals(List.of("c"),
                second.items().stream()
                        .map(response -> Objects.requireNonNull(response).id())
                        .toList());
        assertNull(second.nextCursor());
    }
}
