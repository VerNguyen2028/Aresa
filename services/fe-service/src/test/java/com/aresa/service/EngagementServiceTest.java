package com.aresa.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aresa.entity.Reaction;
import com.aresa.entity.SavedPost;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ForbiddenException;
import com.aresa.exception.ServiceUnavailableException;
import com.aresa.repository.HiddenPostRepository;
import com.aresa.repository.PostAudienceRepository;
import com.aresa.repository.ReactionRepository;
import com.aresa.repository.RepostReferenceRepository;
import com.aresa.repository.SavedPostRepository;

@ExtendWith(MockitoExtension.class)
class EngagementServiceTest {

    @Mock
    ReactionRepository reactions;

    @Mock
    SavedPostRepository saved;

    @Mock
    HiddenPostRepository hidden;

    @Mock
    PostAccessService access;

    @Mock
    PostAudienceRepository audiences;

    @Mock
    RepostReferenceRepository reposts;

    @InjectMocks
    EngagementService service;

    private SavedPost savedPost(String user, String post) {
        SavedPost s = new SavedPost();
        s.setUserId(user);
        s.setPostId(post);
        return s;
    }

    @Test
    void repeatedSaveReturnsExistingWithoutWriteOrConflict() {
        SavedPost existing = savedPost("u1", "p1");

        when(saved.findByUserIdAndPostId("u1", "p1"))
                .thenReturn(Optional.of(existing));

        assertSame(existing, service.savePost("u1", "p1"));

        verify(saved, never()).save(any(SavedPost.class));
        verify(access).assertCanInteract("u1", "p1");
    }

    @Test
    void saveIsRejectedWhenViewerHasLostAccessEvenIfAlreadySaved() {
        when(access.assertCanInteract("u1", "p1"))
                .thenThrow(new ForbiddenException("no longer visible"));

        assertThrows(
                ForbiddenException.class,
                () -> service.savePost("u1", "p1")
        );

        verifyNoInteractions(saved);
    }

    @Test
    void unsaveMissingIsNoop() {
        when(saved.findByUserIdAndPostId("u1", "p1"))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(() -> service.unsavePost("u1", "p1"));

        verify(saved, never()).delete(any());
    }

    @Test
    void removeMissingReactionIsNoop() {
        when(reactions.findByPostIdAndUserId("p1", "u1"))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(() -> service.removeReaction("u1", "p1"));

        verify(reactions, never()).delete(any());
    }

    @Test
    void savedListKeepsPlaceholderWhenViewerLostAccess() {
        when(saved.findByUserIdOrderByCreatedAtDesc("u1"))
                .thenReturn(List.of(savedPost("u1", "gone")));

        when(access.assertCanView("u1", "gone"))
                .thenThrow(new ForbiddenException("x"));

        var result = service.getSavedPosts("u1");

        assertEquals(1, result.size());
        assertFalse(result.get(0).available());
        assertNull(
                result.get(0).post(),
                "placeholder must not leak author/body"
        );

        verify(saved, never()).delete(any(SavedPost.class));
    }

    @Test
    void savedListDoesNotSwallowDependencyFailure() {
        when(saved.findByUserIdOrderByCreatedAtDesc("u1"))
                .thenReturn(List.of(savedPost("u1", "p1")));

        when(access.assertCanView("u1", "p1"))
                .thenThrow(new ServiceUnavailableException("NET"));

        assertThrows(
                ServiceUnavailableException.class,
                () -> service.getSavedPosts("u1")
        );
    }

    @Test
    void overlongHideReasonIsBadRequest() {
        String reason = "x".repeat(
                EngagementService.MAX_HIDE_REASON + 1
        );

        assertThrows(
                BadRequestException.class,
                () -> service.hidePost("u1", "p1", reason)
        );

        verifyNoInteractions(hidden);
    }
}