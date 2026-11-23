package com.aresa.domain;

import java.util.UUID;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "post_audiences",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_post_audience",
                        columnNames = "post_id"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class PostAudience {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "post_id", nullable = false)
    private String postId;

    @Enumerated(EnumType.STRING)
    @Column(name = "audience_type", nullable = false)
    private AudienceType audienceType;

    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }
}