package com.aresa.rec.adapter.out.persistence.entity;

import com.aresa.rec.domain.model.Applicant;
import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "applicants", uniqueConstraints = @UniqueConstraint(name = "applicants_candidate_user_id_key", columnNames = "candidate_user_id"))
public class ApplicantEntity {
    @Id @Column(nullable = false) private UUID id;
    @Column(name = "candidate_user_id", nullable = false, unique = true) private UUID candidateUserId;

    protected ApplicantEntity() {}

    public Applicant toDomain() {
        return new Applicant(new Applicant.State(
            id, candidateUserId));
    }
}
