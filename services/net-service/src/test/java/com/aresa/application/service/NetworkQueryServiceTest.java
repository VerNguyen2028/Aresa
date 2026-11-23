package com.aresa.application.service;

import com.aresa.application.port.out.InvitationPairLockPort;

import com.aresa.adapter.out.persistence.entity.Connection;
import com.aresa.application.port.out.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import com.aresa.domain.TargetType;
import com.aresa.application.exception.BadRequestException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NetworkQueryServiceTest {
    @Mock ConnectionStore connections;
    @Mock FollowStore follows;
    @Mock BlockStore blocks;
    @Mock InvitationPairLockPort pairLock;
    @InjectMocks NetworkQueryService network;

    private Connection pair(String low, String high) {
        Connection c = new Connection(); c.setUserLowId(low); c.setUserHighId(high); return c;
    }
    @Test void mutualById() {
        when(connections.findAllByUser("a")).thenReturn(List.of(pair("a","c"),pair("a","d")));
        when(connections.findAllByUser("b")).thenReturn(List.of(pair("b","c"),pair("b","e")));
        assertEquals(List.of("c"), network.mutualConnections("a", "b"));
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
