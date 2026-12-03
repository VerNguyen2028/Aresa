package com.aresa.org.application.dto;

import java.util.UUID;

public record RecruitmentAccessResponse(UUID companyId, String name, boolean verified, boolean canRecruit) {}
