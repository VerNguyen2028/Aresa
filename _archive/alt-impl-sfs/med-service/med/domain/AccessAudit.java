package com.aresa.med.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Chỉ metadata tối thiểu: actor, usage, quyết định. Không log nội dung file. */
@Entity
@Table(name = "access_audit")
@Getter @Setter @NoArgsConstructor
public class AccessAudit {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "actor_id", nullable = false, length = 64)
    private String actorId;

    @Column(name = "usage_id", nullable = false)
    private UUID usageId;

    @Column(name = "file_id", nullable = false)
    private UUID fileId;

    @Column(name = "usage_purpose", length = 40)
    private String usagePurpose;

    @Column(nullable = false, length = 20)
    private String decision;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() { createdAt = Instant.now(); }
}
