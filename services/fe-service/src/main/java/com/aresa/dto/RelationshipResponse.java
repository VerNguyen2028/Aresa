package com.aresa.dto;

@com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
public record RelationshipResponse(
        String targetUserId,
        boolean connected,
        boolean following,
        boolean blocked
) {
}