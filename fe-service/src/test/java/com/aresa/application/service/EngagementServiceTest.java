package com.aresa.application.service;

import com.aresa.domain.SavedPost;
import com.aresa.application.port.out.*;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EngagementServiceTest {
    @Mock PostStore posts;
    @Mock ReactionStore reactions;
    @Mock SavedPostStore saved;
    @Mock HiddenPostStore hidden;
    @Mock PostAccessService access;
    @Mock PostAudienceStore audiences;
    @Mock RepostReferenceStore reposts;
    @Mock RelationshipClient network;
    @InjectMocks EngagementService service;

    @Test void repeatedSaveDoesNotToggleOrFail() {
        when(saved.existsByUserIdAndPostId("u1", "p1")).thenReturn(true);
        assertTrue(service.savePost("u1", "p1").saved());
        verify(saved, never()).save(any(SavedPost.class));
    }

    @Test void unsaveOfMissingBookmarkIsNoOp() {
        assertFalse(service.unsavePost("u1", "p1").saved());
        verify(saved, never()).delete(any(SavedPost.class));
    }

    @Test void removeMissingReactionIsNoOp() {
        assertDoesNotThrow(() -> service.removeReaction("u1", "p1"));
        verify(reactions, never()).delete(any(com.aresa.domain.Reaction.class));
    }

    @Test void savedListKeepsPlaceholderForUnavailablePostWithoutLeakingContent() {
        SavedPost sp = new SavedPost();
        sp.setId("s1"); sp.setUserId("u1"); sp.setPostId("gone"); sp.setCreatedAt(LocalDateTime.now());
        when(saved.findByUserIdOrderByCreatedAtDesc("u1")).thenReturn(List.of(sp));
        var page = service.getSavedPosts("u1", null, 20);
        assertEquals(1, page.items().size());
        var item = page.items().get(0);
        assertEquals("gone", item.postId());
        assertFalse(item.available());
        assertNull(item.post());
        verify(saved, never()).delete(any(SavedPost.class));
    }
}
