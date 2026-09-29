package com.aresa.service;

import com.aresa.entity.Connection;
import com.aresa.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NetworkQueryServiceTest {
    @Mock ConnectionRepository connections;
    @Mock FollowEdgeRepository follows;
    @Mock BlockEdgeRepository blocks;
    @InjectMocks NetworkQueryService network;

    private Connection pair(String low, String high) {
        Connection c = new Connection(); c.setUserLowId(low); c.setUserHighId(high); return c;
    }
    @Test void mutualById() {
        when(connections.findAllByUser("a")).thenReturn(List.of(pair("a","c"),pair("a","d")));
        when(connections.findAllByUser("b")).thenReturn(List.of(pair("b","c"),pair("b","e")));
        assertEquals(List.of("c"), network.mutualConnections("a", "b"));
    }
}
