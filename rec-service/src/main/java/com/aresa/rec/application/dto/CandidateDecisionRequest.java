package com.aresa.rec.application.dto;

public record CandidateDecisionRequest(Long version, boolean accepted, String reason) {}
