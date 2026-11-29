package com.aresa.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "repost_references", uniqueConstraints = @UniqueConstraint(
        name = "uk_repost_post", columnNames = "repost_post_id"))
@Getter
@Setter
@NoArgsConstructor
public class RepostReferenceEntity {
    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "repost_post_id", nullable = false)
    private String repostPostId;

    @Column(name = "source_post_id", nullable = false)
    private String sourcePostId;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID().toString();
    }
}
