package com.aresa.service;

import com.aresa.entity.SavedPost;
import com.aresa.repository.*;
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
    @Mock PostRepository posts;
    @Mock ReactionRepository reactions;
    @Mock SavedPostRepository saved;
    @Mock HiddenPostRepository hidden;
    @Mock PostAccessService access;
    @Mock PostAudienceRepository audiences;
    @Mock RepostReferenceRepository reposts;
    @Mock NetworkClientService network;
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
        verify(reactions, never()).delete(any(com.aresa.entity.Reaction.class));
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
