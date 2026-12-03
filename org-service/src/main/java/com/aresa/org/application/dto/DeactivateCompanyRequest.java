package com.aresa.org.application.dto;


public record DeactivateCompanyRequest(
        Long version,
        String reason) {}
