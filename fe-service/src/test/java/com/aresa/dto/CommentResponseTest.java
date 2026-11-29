package com.aresa.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.aresa.domain.Comment;
import com.aresa.domain.CommentState;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class CommentResponseTest {
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    @Test
    void preservesCommentJsonContractWithoutExposingPersistenceFields() throws Exception {
        Comment comment = new Comment();
        comment.setId("comment-id");
        comment.setPostId("post-id");
        comment.setAuthorId("author-id");
        comment.setBody("body");
        comment.setState(CommentState.ACTIVE);
        comment.setVersion(2L);
        comment.setClientOperationId("private-operation");
        comment.setRequestHash("private-hash");
        comment.setCreatedAt(LocalDateTime.of(2026, 1, 2, 3, 4));
        comment.setUpdatedAt(LocalDateTime.of(2026, 1, 2, 3, 5));

        var json = mapper.readTree(mapper.writeValueAsString(CommentResponse.from(comment)));

        assertEquals("2", json.get("version").asText());
        assertFalse(json.has("clientOperationId"));
        assertFalse(json.has("requestHash"));
    }
}
