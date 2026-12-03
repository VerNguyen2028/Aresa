package com.aresa.iam_service.support;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.Base64;

/**
 * Shared real PostgreSQL (Testcontainers) + stub Keycloak for integration tests.
 * Containers are started once per JVM and reused by every Spring test context.
 */
public abstract class IntegrationTestSupport {
    public static final String CALLBACK_URI = "http://localhost/api/v1/auth/google/callback";
    public static final String FRONTEND_URL = "https://app.test/home";
    public static final String FRONTEND_ERROR_URL = "https://app.test/login";
    public static final String FRONTEND_ORIGIN = "https://app.test";

    private static final String TEST_DATABASE_URL = System.getenv("ARESA_IAM_TEST_DB_URL");
    protected static final PostgreSQLContainer POSTGRES = TEST_DATABASE_URL != null ? null : new PostgreSQLContainer("postgres:16-alpine")
            // Keycloak owns keycloak.user_entity in the shared Azure DB; V3-V6 reference it, so emulate its PK.
            .withInitScript("testcontainers/keycloak-user-entity.sql");
    protected static final StubKeycloak KEYCLOAK;

    static {
        if (POSTGRES != null) POSTGRES.start();
        KEYCLOAK = StubKeycloak.start();
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> POSTGRES == null ? TEST_DATABASE_URL : POSTGRES.getJdbcUrl());
        registry.add("spring.datasource.username", () -> POSTGRES == null
                ? System.getenv("ARESA_IAM_TEST_DB_USERNAME") : POSTGRES.getUsername());
        registry.add("spring.datasource.password", () -> POSTGRES == null
                ? System.getenv("ARESA_IAM_TEST_DB_PASSWORD") : POSTGRES.getPassword());
        registry.add("iam.google-idp-alias", () -> "google");
        registry.add("iam.cookie-secure", () -> "true");
        registry.add("iam.keycloak-base-url", KEYCLOAK::baseUrl);
        registry.add("iam.keycloak-realm", () -> StubKeycloak.REALM);
        registry.add("iam.keycloak-client-id", () -> StubKeycloak.CLIENT_ID);
        registry.add("iam.keycloak-client-secret", () -> StubKeycloak.CLIENT_SECRET);
        registry.add("iam.allow-insecure-http", () -> "true");
        registry.add("iam.oidc-callback-uri", () -> CALLBACK_URI);
        registry.add("iam.frontend-url", () -> FRONTEND_URL);
        registry.add("iam.frontend-error-url", () -> FRONTEND_ERROR_URL);
        registry.add("iam.trusted-origins", () -> FRONTEND_ORIGIN);
        registry.add("iam.oidc-transaction-cleanup-enabled", () -> "false");
        registry.add("iam.app-jwt.signing-key", () -> Base64.getEncoder().encodeToString(
                "integration-test-signing-key-0123456789-abcdef".getBytes()));
    }
}
