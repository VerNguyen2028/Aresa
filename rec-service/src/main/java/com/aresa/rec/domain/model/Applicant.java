package com.aresa.rec.domain.model;

import java.util.UUID;

public class Applicant {
    private UUID id;
    private UUID candidateUserId;

    protected Applicant() {}
    public UUID getId() { return id; }
    public UUID getCandidateUserId() { return candidateUserId; }

    public Applicant(State state) {
        this.id = state.id();
        this.candidateUserId = state.candidateUserId();
    }

    public State state() {
        return new State(
            id, candidateUserId);
    }

    public record State(
            UUID id, UUID candidateUserId) {}
}
