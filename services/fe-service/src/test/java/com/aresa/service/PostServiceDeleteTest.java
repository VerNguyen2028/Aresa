package com.aresa.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aresa.entity.Post;
import com.aresa.entity.PostState;
import com.aresa.exception.ConflictException;
import com.aresa.exception.ForbiddenException;
import com.aresa.repository.PostAudienceRepository;
import com.aresa.repository.PostRepository;
import com.aresa.repository.RepostReferenceRepository;

@ExtendWith(MockitoExtension.class)
class PostServiceDeleteTest {
    @Mock PostRepository posts;
    @Mock PostAudienceRepository audiences;
    @Mock PostAccessService access;
    @Mock RepostReferenceRepository reposts;
    @Mock PublishingGuard guard;
    @Mock OutboxWriter outbox;
    @InjectMocks PostService service;

    private Post post(PostState state) {
        Post p = new Post();
        p.setId("p1");
        p.setAuthorId("author");
        p.setBody("b");
        p.setState(state);
        p.setVersion(3L);
        return p;
    }

    @Test void replayDeleteOfRemovedPostIsIdempotentAndEmitsNoSecondTombstone() {
        when(posts.findById("p1")).thenReturn(Optional.of(post(PostState.REMOVED)));
        assertDoesNotThrow(() -> service.delete("author", "p1", null));
        verifyNoInteractions(outbox);
        verify(posts, never()).saveAndFlush(org.mockito.ArgumentMatchers.<Post>any());
    }

    @Test void nonAuthorCannotDelete() {
        when(posts.findById("p1")).thenReturn(Optional.of(post(PostState.PUBLISHED)));
        assertThrows(ForbiddenException.class, () -> service.delete("other", "p1", null));
        verifyNoInteractions(outbox);
    }

    @Test void staleExpectedVersionIsConflict() {
        when(posts.findById("p1")).thenReturn(Optional.of(post(PostState.PUBLISHED)));
        assertThrows(ConflictException.class, () -> service.delete("author", "p1", 2L));
        verifyNoInteractions(outbox);
    }
}
