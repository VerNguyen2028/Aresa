package com.aresa.service;

import com.aresa.entity.Connection;
import com.aresa.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import com.aresa.entity.TargetType;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ForbiddenException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NetworkQueryServiceTest {
    @Mock ConnectionRepository connections;
    @Mock FollowEdgeRepository follows;
    @Mock BlockEdgeRepository blocks;
    @Mock InvitationPairLockService pairLock;
    @InjectMocks NetworkQueryService network;

    private Connection pair(String low, String high) {
        Connection c = new Connection(); c.setUserLowId(low); c.setUserHighId(high); return c;
    }
    @Test void mutualConnectionsAreNotExposedWithoutTargetPrivacyPolicy() {
        assertThrows(ForbiddenException.class, () -> network.mutualConnections("a", "b"));
        verifyNoInteractions(connections);
    }
    @Test void connectionCountUsesCountQueryNotFullLoad() {
        when(connections.countByUser("a")).thenReturn(7L);
        assertEquals(7L, network.connectionCount("a", "a"));
        verify(connections, never()).findAllByUser(any());
    }
    @Test void anotherMembersConnectionCountIsNotExposedWithoutPrivacyPolicy() {
        assertThrows(ForbiddenException.class, () -> network.connectionCount("a", "b"));
        verifyNoInteractions(connections);
    }
    @Test void batchFactsAreOrderedVersionedAndDeduplicated() {
        when(connections.existsByUserLowIdAndUserHighId("a", "z")).thenReturn(true);
        when(follows.existsByFollowerIdAndTargetTypeAndTargetId("z", TargetType.USER, "a"))
                .thenReturn(true);
        when(pairLock.currentVersion("z", "a")).thenReturn(4L);
        var facts = network.relationships("z", List.of("a", "a"));
        assertEquals(1, facts.size());
        var fact = facts.get(0);
        assertEquals("a", fact.pair().lowUserId());
        assertEquals("z", fact.pair().highUserId());
        assertTrue(fact.connected());
        assertTrue(fact.following());
        assertFalse(fact.blocked());
        assertEquals(4L, fact.version());
    }

    @Test void batchRejectsInvalidInput() {
        assertThrows(BadRequestException.class, () -> network.relationships("u", List.of()));
        assertThrows(BadRequestException.class, () -> network.relationships("", List.of("a")));
    }

}
