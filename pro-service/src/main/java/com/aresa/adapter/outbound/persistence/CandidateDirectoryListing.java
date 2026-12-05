package com.aresa.adapter.outbound.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "candidate_directory")
class CandidateDirectoryListing {
    @Id
    @Column(name = "account_id")
    private UUID accountId;

    @Column(nullable = false)
    private boolean featured;

    @Column(nullable = false, columnDefinition = "bytea")
    private byte[] photo;

    protected CandidateDirectoryListing() {}
}
