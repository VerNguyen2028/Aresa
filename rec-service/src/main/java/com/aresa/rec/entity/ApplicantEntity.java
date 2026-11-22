package com.aresa.rec.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "applicants", uniqueConstraints = @UniqueConstraint(name = "applicants_candidate_user_id_key", columnNames = "candidate_user_id"))
public class ApplicantEntity {
    @Id @Column(nullable = false) private UUID id;
    @Column(name = "candidate_user_id", nullable = false, unique = true) private UUID candidateUserId;

    protected ApplicantEntity() {}
    public UUID getId() { return id; }
    public UUID getCandidateUserId() { return candidateUserId; }
}
