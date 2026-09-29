package com.aresa.dto;

public record RelationshipResponse(
        String targetUserId,
        boolean connected,
        boolean following,
        boolean blocked
) {
}