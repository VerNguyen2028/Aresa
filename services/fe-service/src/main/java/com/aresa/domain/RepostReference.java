package com.aresa.domain;

import java.util.UUID;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "repost_references",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_repost_post",
                        columnNames = "repost_post_id"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class RepostReference {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "repost_post_id", nullable = false)
    private String repostPostId;

    @Column(name = "source_post_id", nullable = false)
    private String sourcePostId;

    @PrePersist
    public void prePersist() {

        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }
}