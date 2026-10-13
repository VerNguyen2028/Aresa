package com.aresa.service;

import com.aresa.dto.RelationshipResponse;
import com.aresa.entity.*;
import com.aresa.repository.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FeedServiceTest {
    @Mock PostRepository posts;
    @Mock PostAudienceRepository audiences;
    @Mock HiddenPostRepository hidden;
    @Mock RepostReferenceRepository reposts;
    @Mock PostAccessService access;
    @Mock NetworkClientService network;
    @InjectMocks FeedService service;

    private Post post(String id, LocalDateTime at) {
        Post p = new Post(); p.setId(id); p.setAuthorId("author");
        p.setBody(id); p.setState(PostState.PUBLISHED); p.setCreatedAt(at);
        return p;
    }

    @Test void shortBatchWithUnusedItemsStillHasNextPage() {
        var a = post("a", LocalDateTime.of(2026, 9, 29, 12, 0));
        var b = post("b", LocalDateTime.of(2026, 9, 29, 11, 0));
        when(posts.findFeedBatch(eq(PostState.PUBLISHED), isNull(), isNull(), any()))
                .thenReturn(List.of(a, b));
        when(network.getRelationships(eq("viewer"), anyCollection()))
                .thenReturn(Map.of("author", new RelationshipResponse("author", true, false, false)));
        when(access.canView(eq("viewer"), eq("a"), anyMap())).thenReturn(true);
        PostAudience audience = new PostAudience(); audience.setAudienceType(AudienceType.PUBLIC);
        when(audiences.findByPostId("a")).thenReturn(Optional.of(audience));

        var result = service.getFeedPage("viewer", null, 1);
        assertEquals(1, result.items().size());
        assertTrue(result.hasMore(), "Unused item b must remain reachable via cursor");
        assertNotNull(result.nextCursor());
        verify(network, times(1)).getRelationships(eq("viewer"), anyCollection());
        verify(network, never()).getRelationship(any(), any());
    }

    @Test void feedDoesNotIncludePublicPostsFromUnrelatedAuthors() {
        var unrelated = post("unrelated-post", LocalDateTime.of(2026, 9, 29, 12, 0));
        when(posts.findFeedBatch(eq(PostState.PUBLISHED), isNull(), isNull(), any()))
                .thenReturn(List.of(unrelated));
        when(network.getRelationships(eq("viewer"), anyCollection()))
                .thenReturn(Map.of("author", new RelationshipResponse("author", false, false, false)));

        var result = service.getFeedPage("viewer", null, 10);

        assertTrue(result.items().isEmpty(),
                "A readable public post is not a feed candidate without a connection or follow");
        verify(access, never()).canView(eq("viewer"), eq("unrelated-post"), anyMap());
    }
}
