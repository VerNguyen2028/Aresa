package com.example.oidcbff.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.oidcbff.OidcBffDemoApplicationTests;
import com.example.oidcbff.domain.AppUser;
import com.example.oidcbff.domain.AppUserRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

@SpringBootTest(properties = {
        "management.health.redis.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:bff_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@Import(OidcBffDemoApplicationTests.TestBffConfig.class)
class AppUserProvisioningServiceTest {

    @Autowired
    private AppUserProvisioningService provisioningService;

    @Autowired
    private AppUserRepository appUserRepository;

    @BeforeEach
    void setUp() {
        appUserRepository.deleteAll();
    }

    @Test
    void createsNewLinkedUserOnFirstGoogleLoginAndUpdatesExistingRowOnSubsequentLogin() {
        OidcUser firstLogin = oidcUser(
                "kc-uuid-001",
                "alice@example.com",
                true,
                "Alice Old",
                "alice",
                "google");

        AppUser created = provisioningService.provisionOrUpdate(firstLogin);

        assertThat(created.getId()).isNotNull();
        assertThat(created.getKeycloakSub()).isEqualTo("kc-uuid-001");
        assertThat(created.getEmail()).isEqualTo("alice@example.com");
        assertThat(created.isEmailVerified()).isTrue();
        assertThat(created.getFullName()).isEqualTo("Alice Old");
        assertThat(created.getIdentityProvider()).isEqualTo("google");
        assertThat(created.getCreatedAt()).isNotNull();
        assertThat(created.getLastLoginAt()).isNotNull();
        assertThat(appUserRepository.count()).isEqualTo(1);

        OidcUser secondLogin = oidcUser(
                "kc-uuid-001",
                "alice.new@example.com",
                true,
                "Alice Updated",
                "alice",
                "google");

        AppUser updated = provisioningService.provisionOrUpdate(secondLogin);

        assertThat(appUserRepository.count()).isEqualTo(1);
        assertThat(updated.getId()).isEqualTo(created.getId());
        assertThat(updated.getCreatedAt()).isEqualTo(created.getCreatedAt());
        assertThat(updated.getEmail()).isEqualTo("alice.new@example.com");
        assertThat(updated.getFullName()).isEqualTo("Alice Updated");
        assertThat(updated.getLastLoginAt()).isAfterOrEqualTo(created.getLastLoginAt());
    }

    @Test
    void defaultsIdentityProviderToKeycloakWhenClaimIsMissing() {
        OidcUser localKeycloakLogin = oidcUser(
                "kc-uuid-002",
                "demo-user@example.com",
                true,
                "Demo User",
                "demo-user",
                null);

        AppUser saved = provisioningService.provisionOrUpdate(localKeycloakLogin);

        assertThat(saved.getKeycloakSub()).isEqualTo("kc-uuid-002");
        assertThat(saved.getIdentityProvider()).isEqualTo("keycloak");
    }

    private static OidcUser oidcUser(
            String sub,
            String email,
            boolean emailVerified,
            String name,
            String preferredUsername,
            String identityProvider) {

        Map<String, Object> claims = new java.util.LinkedHashMap<>();
        claims.put("sub", sub);
        claims.put("email", email);
        claims.put("email_verified", emailVerified);
        claims.put("name", name);
        claims.put("preferred_username", preferredUsername);
        if (identityProvider != null) {
            claims.put("identity_provider", identityProvider);
        }

        OidcIdToken idToken = new OidcIdToken(
                "id-token-value",
                Instant.now(),
                Instant.now().plusSeconds(300),
                claims);

        return new DefaultOidcUser(
                List.of(new SimpleGrantedAuthority("OIDC_USER")),
                idToken);
    }
}
