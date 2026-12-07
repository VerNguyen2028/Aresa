package com.example.oidcbff.service;

import com.example.oidcbff.domain.AppUser;
import com.example.oidcbff.domain.AppUserRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

/**
 * Performs Just-In-Time (JIT) user provisioning and profile synchronization into {@code app_db.app_users}
 * keyed by Keycloak's immutable {@code sub} claim.
 */
@Service
public class AppUserProvisioningService {

    private static final String DEFAULT_IDENTITY_PROVIDER = "keycloak";

    private final AppUserRepository appUserRepository;

    public AppUserProvisioningService(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    @Transactional
    public AppUser provisionOrUpdate(OidcUser oidcUser) {
        Assert.notNull(oidcUser, "oidcUser cannot be null");
        String keycloakSub = oidcUser.getSubject();
        Assert.hasText(keycloakSub, "OIDC subject (sub) cannot be empty");

        String email = oidcUser.getEmail();
        boolean emailVerified = Boolean.TRUE.equals(oidcUser.getEmailVerified());
        String fullName = oidcUser.getFullName();
        String preferredUsername = oidcUser.getPreferredUsername();
        String identityProvider = resolveIdentityProvider(oidcUser);
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);

        AppUser user = appUserRepository.findByKeycloakSub(keycloakSub)
                .map(existing -> {
                    existing.updateOnLogin(email, emailVerified, fullName, preferredUsername, identityProvider, now);
                    return existing;
                })
                .orElseGet(() -> AppUser.create(
                        keycloakSub, email, emailVerified, fullName, preferredUsername, identityProvider, now));

        return appUserRepository.save(user);
    }

    @Transactional
    public Optional<AppUser> promoteToCompanyBySub(String keycloakSub) {
        if (!StringUtils.hasText(keycloakSub)) {
            return Optional.empty();
        }
        return appUserRepository.findByKeycloakSub(keycloakSub).map(user -> {
            user.promoteToCompany();
            return appUserRepository.save(user);
        });
    }

    @Transactional(readOnly = true)
    public Optional<AppUser> findByKeycloakSub(String keycloakSub) {
        if (!StringUtils.hasText(keycloakSub)) {
            return Optional.empty();
        }
        return appUserRepository.findByKeycloakSub(keycloakSub);
    }

    private String resolveIdentityProvider(OidcUser oidcUser) {
        String provider = oidcUser.getClaimAsString("identity_provider");
        return StringUtils.hasText(provider) ? provider : DEFAULT_IDENTITY_PROVIDER;
    }
}
