package com.aresa.dto;

/** Relationship fact; blocked means either direction is blocked. */
public record RelationshipFact(
        String targetUserId,
        CanonicalPair pair,
        boolean connected,
        boolean blocked,
        boolean following,
        long version) {}
