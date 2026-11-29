package com.aresa.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PostAudience {
    private String id;
    private String postId;
    private AudienceType audienceType;
}
