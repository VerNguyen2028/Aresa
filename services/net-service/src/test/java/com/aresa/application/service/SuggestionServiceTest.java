package com.aresa.application.service;

import com.aresa.adapter.out.persistence.entity.Connection;
import com.aresa.adapter.out.persistence.entity.HiddenConnectionSuggestion;
import com.aresa.domain.InvitationStatus;
import com.aresa.application.exception.BadRequestException;
import com.aresa.application.port.out.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
// Service gọi repo với nhiều đối số khác nhau; stub riêng từng đối số nên dùng lenient.
@MockitoSettings(strictness = Strictness.LENIENT)
class SuggestionServiceTest {
    @Mock ConnectionStore connections;
    @Mock BlockStore blocks;
    @Mock InvitationStore invitations;
    @Mock HiddenSuggestionStore hidden;
    @Mock JdbcTemplate jdbc;
    @InjectMocks SuggestionService service;

    private Connection pair(String a, String b) {
        Connection c = new Connection();
        c.setUserLowId(a); c.setUserHighId(b);
        return c;
    }

    @Test void filtersConnectedBlockedHiddenAndPendingCandidates() {
        when(connections.findAllByUser("me")).thenReturn(List.of(pair("f1", "me"), pair("f2", "me")));
        // f1 và f2 cùng quen "good"; "blocked", "hid", "pend" bị loại; "f2" đã là kết nối của me.
        when(connections.findAllByUser("f1")).thenReturn(List.of(
                pair("f1", "me"), pair("f1", "good"), pair("blocked", "f1"),
                pair("f1", "hid"), pair("f1", "pend"), pair("f1", "f2")));
        when(connections.findAllByUser("f2")).thenReturn(List.of(
                pair("f2", "me"), pair("f2", "good"), pair("f2", "other")));
        var hiddenRow = new HiddenConnectionSuggestion();
        hiddenRow.setUserId("me"); hiddenRow.setTargetUserId("hid");
        when(hidden.findByUserId("me")).thenReturn(List.of(hiddenRow));
        when(blocks.existsByBlockerIdAndBlockedUserId("me", "blocked")).thenReturn(true);
        when(invitations.countBetweenUsers("me", "pend", InvitationStatus.PENDING)).thenReturn(1L);

        var result = service.suggestions("me", 10);

        // "good" có 2 bạn chung nên đứng trước "other" (1 bạn chung).
        assertEquals(List.of("good", "other"), result.stream().map(r -> r.userId()).toList());
        assertTrue(result.stream().allMatch(r -> "MUTUAL_CONNECTIONS".equals(r.reason())));
    }

    @Test void hideRejectsSelf() {
        assertThrows(BadRequestException.class, () -> service.hide("me", "me", null));
        verifyNoInteractions(jdbc);
    }

    @Test void invalidLimitIsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.suggestions("me", 0));
        assertThrows(BadRequestException.class, () -> service.suggestions("me", 51));
    }
}
