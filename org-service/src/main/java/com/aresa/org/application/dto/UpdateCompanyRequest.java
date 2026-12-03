package com.aresa.org.application.dto;


public record UpdateCompanyRequest(
        Long version,
        CompanyProfileRequest profile) {}
