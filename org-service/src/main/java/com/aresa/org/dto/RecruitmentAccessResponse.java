package com.aresa.org.dto;

import java.util.UUID;

public record RecruitmentAccessResponse(UUID companyId, String name, boolean verified, boolean canRecruit) {}
