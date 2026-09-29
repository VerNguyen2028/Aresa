package com.aresa.service;

import com.aresa.entity.*;
import com.aresa.repository.*;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InvitationServiceTest {
    @Mock ConnectionInvitationRepository invitations;
    @Mock ConnectionRepository connections;
    @Mock BlockEdgeRepository blocks;
    @Mock InvitationPairLockService pairLock;
    @Mock OutboxWriter outbox;
    @Mock EntityManager entityManager;
    @InjectMocks InvitationService service;

    // Mockito.any() trả về null khi khai báo matcher, không phải giá trị gọi repository thực tế.
    @SuppressWarnings("null")
    @Test void acceptWritesOneConnectionAndOneFact() {
        var inv = new ConnectionInvitation();
        inv.setId("inv1"); inv.setSenderId("u1"); inv.setReceiverId("u2");
        inv.setStatus(InvitationStatus.PENDING); inv.setVersion(0L);
        when(invitations.findById("inv1")).thenReturn(Optional.of(inv));
        when(pairLock.bumpVersion("u1", "u2")).thenReturn(2L);
        when(connections.saveAndFlush(any(Connection.class))).thenAnswer(i -> {
            Connection value=i.getArgument(0);
            value.setId("connection1"); return value;
        });
        when(invitations.saveAndFlush(inv)).thenReturn(inv);
        ReflectionTestUtils.setField(Objects.requireNonNull(service), "entityManager", Objects.requireNonNull(entityManager));
        assertEquals(InvitationStatus.ACCEPTED, service.accept("u2", "inv1", 0).status());
        verify(pairLock).lock("u1","u2");
        verify(connections,times(1)).saveAndFlush(any(Connection.class));
        verify(outbox,times(1)).append(eq("ConnectionAccepted"),
             eq("network.connection.accepted.v1"), eq("connection1"), eq(2L), eq("inv1"), anyMap());
    }
    @Test void wrongActorCannotAccept() {
        var inv=new ConnectionInvitation(); inv.setId("inv1");
        inv.setSenderId("u1"); inv.setReceiverId("u2");
        when(invitations.findById("inv1")).thenReturn(Optional.of(inv));
        assertThrows(com.aresa.exception.ForbiddenException.class,
             () -> service.accept("u3","inv1",0));
        verifyNoInteractions(outbox);
    }
}
