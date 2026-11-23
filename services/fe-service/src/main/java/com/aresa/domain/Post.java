package com.aresa.domain;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class Post {
    private String id;
    private String authorId;
    private String body;
    private PostState state;
    private boolean edited;
    private Long version;
    private String clientOperationId;
    private String requestHash;
    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
