package com.aresa.application.service;

import com.aresa.adapter.out.persistence.entity.Connection;
import com.aresa.application.exception.ForbiddenException;
import com.aresa.application.port.out.ConnectionStore;
import com.aresa.application.port.out.PersistenceContextPort;
import com.aresa.application.port.out.InvitationPairLockPort;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConnectionServiceTest {
    @Mock ConnectionStore connections;
    @Mock InvitationPairLockPort pairLock;
    @Mock PersistenceContextPort persistenceContext;
    @InjectMocks ConnectionService service;

    private Connection connection(String id, String low, String high, LocalDateTime at) {
        Connection c = new Connection();
        c.setId(id); c.setUserLowId(low); c.setUserHighId(high); c.setCreatedAt(at);
        return c;
    }

    @Test void retryDeleteOfMissingConnectionIsNoOp() {
        when(connections.findConnectionById("c1")).thenReturn(Optional.empty());
        assertDoesNotThrow(() -> service.removeConnection("u1", "c1"));
        verifyNoInteractions(pairLock);
        verify(connections, never()).deleteConnection(any(Connection.class));
    }

    @Test void nonMemberCannotDeleteExistingConnection() {
        when(connections.findConnectionById("c1")).thenReturn(Optional.of(connection("c1", "u1", "u2", LocalDateTime.now())));
        assertThrows(ForbiddenException.class, () -> service.removeConnection("u3", "c1"));
        verifyNoInteractions(pairLock);
    }

    @Test void connectionsByCursorShowOnlyTheOtherMemberAndPageWithoutDuplicates() {
        var now = LocalDateTime.now();
        when(connections.findAllByUser("me")).thenReturn(List.of(
                connection("c1", "me", "a", now.minusMinutes(1)),
                connection("c2", "b", "me", now.minusMinutes(2)),
                connection("c3", "c", "me", now.minusMinutes(3))));
        var first = service.getConnectionsByCursor("me", null, 2);
        assertEquals(List.of("a", "b"), first.items().stream().map(i -> i.userId()).toList());
        assertNotNull(first.nextCursor());
        var second = service.getConnectionsByCursor("me", first.nextCursor(), 2);
        assertEquals(List.of("c"), second.items().stream().map(i -> i.userId()).toList());
        assertNull(second.nextCursor());
    }
}
