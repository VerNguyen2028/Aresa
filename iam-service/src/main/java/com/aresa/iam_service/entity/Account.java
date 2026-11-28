package com.aresa.iam_service.entity;

public record Account(String id, String issuer, String subject, String email,
                      boolean emailVerified, String status, long securityVersion, long emailVersion, boolean onboardingComplete,
                      String policyVersion, String displayName, boolean localCredential) {}