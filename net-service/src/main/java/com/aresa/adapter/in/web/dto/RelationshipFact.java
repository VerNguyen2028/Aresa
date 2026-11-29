package com.aresa.adapter.in.web.dto;

/** Relationship fact; blocked means either direction is blocked. */
public record RelationshipFact(
        String targetUserId,
        CanonicalPair pair,
        boolean connected,
        boolean blocked,
        boolean following,
        // Contract mục 2: V (uint64) là chuỗi thập phân trong JSON.
        @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING)
        long version) {}
