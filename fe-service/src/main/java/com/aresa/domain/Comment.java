package com.aresa.domain;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class Comment {
    private String id;
    private String postId;
    private String parentId;
    private String authorId;
    private String body;
    private CommentState state;
    private Long version;
    private String clientOperationId;
    private String requestHash;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
