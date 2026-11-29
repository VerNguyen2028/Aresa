package com.aresa.application.service;

import com.aresa.common.Idempotency;
import com.aresa.dto.CreatePostRequest;
import com.aresa.dto.UpdatePostRequest;
import com.aresa.domain.*;
import com.aresa.domain.exception.ConflictException;
import com.aresa.domain.exception.IdempotencyConflictException;
import com.aresa.application.port.out.*;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {
    @Mock PostStore posts;
    @Mock PostAudienceStore audiences;
    @Mock PostAccessService access;
    @Mock RepostReferenceStore reposts;
    @Mock PublishingGuard guard;
    @Mock OutboxPort outbox;
    @InjectMocks PostService service;

    private Post post(String id, PostState state) {
        Post p = new Post();
        p.setId(id); p.setAuthorId("u1"); p.setBody("hello"); p.setState(state);
        return p;
    }

    @Test void retryWithSameKeyReturnsOriginalPostWithoutCreatingAnother() {
        Post existing = post("p1", PostState.DRAFT);
        existing.setClientOperationId("k1");
        existing.setRequestHash(Idempotency.hash("create", "hello", AudienceType.PUBLIC, true));
        PostAudience aud = new PostAudience(); aud.setAudienceType(AudienceType.PUBLIC);
        when(posts.findByAuthorIdAndClientOperationId("u1", "k1")).thenReturn(Optional.of(existing));
        when(audiences.findByPostId("p1")).thenReturn(Optional.of(aud));
        var res = service.create("u1", new CreatePostRequest("hello", AudienceType.PUBLIC, true, null), "k1");
        assertEquals("p1", res.id());
        verify(posts, never()).save(any(Post.class));
    }

    @Test void sameKeyDifferentPayloadIsIdempotencyConflict() {
        Post existing = post("p1", PostState.DRAFT);
        existing.setRequestHash(Idempotency.hash("create", "hello", AudienceType.PUBLIC, true));
        when(posts.findByAuthorIdAndClientOperationId("u1", "k1")).thenReturn(Optional.of(existing));
        assertThrows(IdempotencyConflictException.class, () -> service.create("u1",
                new CreatePostRequest("other body", AudienceType.PUBLIC, true, "k1"), null));
    }

    @Test void deleteReplayIsIdempotentAndEmitsNoSecondEvent() {
        when(posts.findById("p1")).thenReturn(Optional.of(post("p1", PostState.REMOVED)));
        assertDoesNotThrow(() -> service.delete("u1", "p1", null));
        verifyNoInteractions(outbox);
    }

    @Test void deleteWithStaleVersionIsConflict() {
        Post p = post("p1", PostState.PUBLISHED); p.setVersion(3L);
        when(posts.findById("p1")).thenReturn(Optional.of(p));
        assertThrows(ConflictException.class, () -> service.delete("u1", "p1", 2L));
        verifyNoInteractions(outbox);
    }

    @Test void publishingDraftGoesThroughGuardAndIsNotLabelledEdited() {
        Post draft = post("p1", PostState.DRAFT);
        PostAudience aud = new PostAudience(); aud.setAudienceType(AudienceType.PUBLIC);
        when(posts.findById("p1")).thenReturn(Optional.of(draft));
        when(posts.save(any(Post.class))).thenAnswer(i -> i.getArgument(0));
        when(audiences.findByPostId("p1")).thenReturn(Optional.of(aud));
        when(audiences.save(any(PostAudience.class))).thenAnswer(i -> i.getArgument(0));
        var res = service.update("u1", "p1",
                new UpdatePostRequest("hello v2", AudienceType.PUBLIC, null, true));
        verify(guard).beforePublish();
        assertEquals(PostState.PUBLISHED, res.state());
        assertFalse(res.edited());
    }

    @Test void editingDraftWithoutPublishSkipsGuard() {
        PostAudience aud = new PostAudience(); aud.setAudienceType(AudienceType.SELF);
        when(posts.findById("p1")).thenReturn(Optional.of(post("p1", PostState.DRAFT)));
        when(posts.save(any(Post.class))).thenAnswer(i -> i.getArgument(0));
        when(audiences.findByPostId("p1")).thenReturn(Optional.of(aud));
        when(audiences.save(any(PostAudience.class))).thenAnswer(i -> i.getArgument(0));
        service.update("u1", "p1", new UpdatePostRequest("x", AudienceType.SELF, null, null));
        verifyNoInteractions(guard);
    }
}
