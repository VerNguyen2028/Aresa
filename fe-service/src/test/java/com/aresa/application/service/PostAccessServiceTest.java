package com.aresa.application.service;

import com.aresa.dto.RelationshipResponse;
import com.aresa.domain.*;
import com.aresa.domain.exception.*;
import com.aresa.application.port.out.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostAccessServiceTest {
    @Mock PostStore posts;
    @Mock PostAudienceStore audiences;
    @Mock RelationshipClient network;
    @Mock RepostReferenceStore reposts;
    @InjectMocks PostAccessService access;
    Post post;

    @BeforeEach void setUp() {
        post = new Post();
        post.setId("post1"); post.setAuthorId("owner"); post.setState(PostState.PUBLISHED);
    }
    private void setup(AudienceType type) {
        PostAudience audience = new PostAudience(); audience.setAudienceType(type);
        when(posts.findById("post1")).thenReturn(Optional.of(post));
        when(audiences.findByPostId("post1")).thenReturn(Optional.of(audience));
        lenient().when(reposts.findByRepostPostId("post1")).thenReturn(Optional.empty());
    }
    @Test void selfOnlyRejectsOtherUser() {
        setup(AudienceType.SELF);
        assertThrows(ForbiddenException.class, () -> access.assertCanView("other", "post1"));
        verifyNoInteractions(network);
    }
    @Test void connectionsMustReallyBeConnected() {
        setup(AudienceType.CONNECTIONS);
        when(network.getRelationship("other", "owner"))
                .thenReturn(new RelationshipResponse("owner", false, false, false));
        assertThrows(ForbiddenException.class, () -> access.assertCanView("other", "post1"));
    }
    @Test void publicStillRejectsBlock() {
        setup(AudienceType.PUBLIC);
        when(network.getRelationship("other", "owner"))
                .thenReturn(new RelationshipResponse("owner", false, false, true));
        assertThrows(ForbiddenException.class, () -> access.assertCanView("other", "post1"));
    }
    @Test void unavailableNetworkNeverDefaultsToUnblocked() {
        setup(AudienceType.PUBLIC);
        when(network.getRelationship("other", "owner"))
                .thenThrow(new ServiceUnavailableException("NET unreachable"));
        assertThrows(ServiceUnavailableException.class, () -> access.assertCanView("other", "post1"));
    }
    @Test void repostCannotExposeRevokedSource() {
        setup(AudienceType.PUBLIC);
        RepostReference ref = new RepostReference();
        ref.setSourcePostId("source");
        when(reposts.findByRepostPostId("post1")).thenReturn(Optional.of(ref));
        Post source = new Post(); source.setId("source");
        source.setAuthorId("someone"); source.setState(PostState.PUBLISHED);
        PostAudience sourceAudience = new PostAudience();
        sourceAudience.setAudienceType(AudienceType.SELF);
        when(posts.findById("source")).thenReturn(Optional.of(source));
        when(audiences.findByPostId("source")).thenReturn(Optional.of(sourceAudience));
        when(network.getRelationship("other", "owner"))
                .thenReturn(new RelationshipResponse("owner", false, false, false));
        assertThrows(ForbiddenException.class, () -> access.assertCanView("other", "post1"));
    }

    @Test void draftIsAuthorOnly() {
        post.setState(PostState.DRAFT);
        setup(AudienceType.PUBLIC);
        assertThrows(ResourceNotFoundException.class, () -> access.assertCanView("other", "post1"));
        assertSame(post, access.assertCanView("owner", "post1"));
    }
    @Test void feedUsesPreloadedFactsWithoutPerPostNetworkCall() {
        setup(AudienceType.PUBLIC);
        var fact = new RelationshipResponse("owner", false, false, false);
        assertSame(post, access.assertCanView("other", "post1", java.util.Map.of("owner", fact)));
        verifyNoInteractions(network);
    }

    @Test void mismatchedPreloadedAuthorFailsClosed() {
        setup(AudienceType.PUBLIC);
        assertThrows(ServiceUnavailableException.class, () ->
                access.assertCanView("other", "post1", java.util.Map.of(
                        "owner", new RelationshipResponse("another", false, false, false))));
        verifyNoInteractions(network);
    }

}
