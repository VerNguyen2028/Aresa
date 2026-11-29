package com.aresa.application.model;

public record RelationshipFact(
        String targetUserId,
        CanonicalPair pair,
        boolean connected,
        boolean blocked,
        boolean following,
        long version) {}
