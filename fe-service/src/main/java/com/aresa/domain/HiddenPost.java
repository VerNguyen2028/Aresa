package com.aresa.domain;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class HiddenPost {
    private String id;
    private String userId;
    private String postId;
    private String reason;
    private LocalDateTime createdAt;
}
