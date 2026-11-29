package com.aresa.domain;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class Reaction {
    private String id;
    private String postId;
    private String userId;
    private ReactionType reactionType;
    private LocalDateTime updatedAt;
}
