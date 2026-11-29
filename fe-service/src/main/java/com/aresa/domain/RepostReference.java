package com.aresa.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RepostReference {
    private String id;
    private String repostPostId;
    private String sourcePostId;
}
