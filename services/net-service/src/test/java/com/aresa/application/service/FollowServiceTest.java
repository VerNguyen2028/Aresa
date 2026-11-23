package com.aresa.application.service;

import com.aresa.application.port.out.InvitationPairLockPort;

import com.aresa.adapter.out.persistence.entity.FollowEdge;
import com.aresa.domain.TargetType;
import com.aresa.application.exception.BadRequestException;
import com.aresa.application.port.out.BlockStore;
import com.aresa.application.port.out.FollowStore;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FollowServiceTest {
    @Mock FollowStore follows;
    @Mock BlockStore blocks;
    @Mock InvitationPairLockPort pairLock;
    @InjectMocks FollowService service;

    @Test void repeatedPutReturnsExistingWithoutExtraWriteOrVersion() {
        FollowEdge existing = new FollowEdge();
        existing.setFollowerId("u1"); existing.setTargetType(TargetType.USER);
        existing.setTargetId("u2");
        when(follows.findByFollowerIdAndTargetTypeAndTargetId("u1", TargetType.USER, "u2"))
                .thenReturn(Optional.of(existing));
        assertSame(existing, service.follow("u1", TargetType.USER, "u2"));
        verify(follows, only()).findByFollowerIdAndTargetTypeAndTargetId("u1", TargetType.USER, "u2");
        verify(pairLock, never()).bumpVersion(any(), any());
    }

    @Test void repeatedDeleteSucceedsWithoutVersionBump() {
        when(follows.findByFollowerIdAndTargetTypeAndTargetId("u1", TargetType.USER, "u2"))
                .thenReturn(Optional.empty());
        assertDoesNotThrow(() -> service.unfollow("u1", TargetType.USER, "u2"));
        verify(follows, only()).findByFollowerIdAndTargetTypeAndTargetId("u1", TargetType.USER, "u2");
        verify(pairLock, never()).bumpVersion(any(), any());
    }

    @Test void missingTargetIsBadRequest() {
        assertThrows(BadRequestException.class,
                () -> service.follow("u1", TargetType.USER, " "));
        verifyNoInteractions(follows);
    }
    @Test void companyFollowRetryUsesTransactionLock() {
        var existing = new FollowEdge();
        existing.setFollowerId("u1"); existing.setTargetType(TargetType.COMPANY);
        existing.setTargetId("company1");
        when(follows.findByFollowerIdAndTargetTypeAndTargetId("u1", TargetType.COMPANY, "company1"))
                .thenReturn(Optional.of(existing));
        assertSame(existing, service.follow("u1", TargetType.COMPANY, "company1"));
        verify(pairLock).lockCompanyFollow("u1", "company1");
        verify(follows, only()).findByFollowerIdAndTargetTypeAndTargetId("u1", TargetType.COMPANY, "company1");
    }

    @Test void stateReportsFollowingCounterAndPairVersionForUser() {
        when(follows.existsByFollowerIdAndTargetTypeAndTargetId("u1", TargetType.USER, "u2")).thenReturn(true);
        when(follows.countByTargetTypeAndTargetId(TargetType.USER, "u2")).thenReturn(7L);
        when(pairLock.currentVersion("u1", "u2")).thenReturn(5L);
        var state = service.state("u1", TargetType.USER, "u2");
        assertTrue(state.following());
        assertEquals(7L, state.followerCount());
        assertEquals(5L, state.version());
    }

    @Test void companyStateHasNoPairVersion() {
        when(follows.existsByFollowerIdAndTargetTypeAndTargetId("u1", TargetType.COMPANY, "c1")).thenReturn(false);
        when(follows.countByTargetTypeAndTargetId(TargetType.COMPANY, "c1")).thenReturn(0L);
        var state = service.state("u1", TargetType.COMPANY, "c1");
        assertFalse(state.following());
        assertNull(state.version());
        verifyNoInteractions(pairLock);
    }
}
