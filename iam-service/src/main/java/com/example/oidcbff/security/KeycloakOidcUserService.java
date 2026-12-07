package com.example.oidcbff.security;

import com.example.oidcbff.service.AppUserProvisioningService;
import com.nimbusds.jwt.JWTParser;
import java.text.ParseException;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.IdTokenClaimNames;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Loads the OIDC user from Keycloak and maps realm/client roles (from both ID token claims
 * and JWT access token claims) into Spring Security {@code ROLE_*} granted authorities.
 */
@Service
public class KeycloakOidcUserService implements OAuth2UserService<OidcUserRequest, OidcUser> {

    private final OAuth2UserService<OidcUserRequest, OidcUser> delegate;
    private final AppUserProvisioningService provisioningService;

    @Autowired
    public KeycloakOidcUserService(AppUserProvisioningService provisioningService) {
        this(new OidcUserService(), provisioningService);
    }

    KeycloakOidcUserService(
            OAuth2UserService<OidcUserRequest, OidcUser> delegate,
            AppUserProvisioningService provisioningService) {
        this.delegate = delegate;
        this.provisioningService = provisioningService;
    }

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
        OidcUser oidcUser = delegate.loadUser(userRequest);
        String clientId = userRequest.getClientRegistration().getClientId();

        Set<GrantedAuthority> mappedAuthorities = new LinkedHashSet<>(oidcUser.getAuthorities());
        return mapAndProvision(
                oidcUser.getIdToken(),
                oidcUser.getUserInfo(),
                userRequest.getAccessToken().getTokenValue(),
                clientId,
                mappedAuthorities);
    }

    /**
     * Extracts Keycloak roles from ID/access tokens and JIT-provisions the {@code app_users} record.
     */
    public OidcUser mapAndProvision(
            OidcIdToken idToken,
            org.springframework.security.oauth2.core.oidc.OidcUserInfo userInfo,
            String accessTokenValue,
            String clientId,
            Set<GrantedAuthority> baseAuthorities) {
        Set<GrantedAuthority> mappedAuthorities = baseAuthorities != null
                ? new LinkedHashSet<>(baseAuthorities)
                : new LinkedHashSet<>();
        extractKeycloakRoles(idToken.getClaims(), clientId, mappedAuthorities);
        extractRolesFromAccessToken(accessTokenValue, clientId, mappedAuthorities);

        DefaultOidcUser mappedUser = userInfo != null
                ? new DefaultOidcUser(mappedAuthorities, idToken, userInfo, IdTokenClaimNames.SUB)
                : new DefaultOidcUser(mappedAuthorities, idToken, IdTokenClaimNames.SUB);
        provisioningService.provisionOrUpdate(mappedUser);
        return mappedUser;
    }

    private void extractRolesFromAccessToken(
            String accessTokenValue,
            String clientId,
            Set<GrantedAuthority> target) {
        if (!StringUtils.hasText(accessTokenValue)) {
            return;
        }
        try {
            Map<String, Object> claims = JWTParser.parse(accessTokenValue).getJWTClaimsSet().getClaims();
            extractKeycloakRoles(claims, clientId, target);
        } catch (ParseException | RuntimeException ignored) {
            // Non-JWT (opaque) access tokens do not carry embedded claims; skip gracefully.
        }
    }

    private void extractKeycloakRoles(
            Map<String, Object> claims,
            String clientId,
            Set<GrantedAuthority> target) {
        if (claims == null || claims.isEmpty()) {
            return;
        }

        if (claims.get("realm_access") instanceof Map<?, ?> realmAccess) {
            addRoles(realmAccess.get("roles"), target);
        }

        if (StringUtils.hasText(clientId)
                && claims.get("resource_access") instanceof Map<?, ?> resourceAccess
                && resourceAccess.get(clientId) instanceof Map<?, ?> clientAccess) {
            addRoles(clientAccess.get("roles"), target);
        }
    }

    private void addRoles(Object rolesClaim, Set<GrantedAuthority> target) {
        if (!(rolesClaim instanceof Collection<?> roles)) {
            return;
        }
        for (Object roleObj : roles) {
            if (roleObj instanceof String roleName && StringUtils.hasText(roleName)) {
                String normalized = roleName.trim().toUpperCase(Locale.ROOT);
                String authority = normalized.startsWith("ROLE_") ? normalized : "ROLE_" + normalized;
                target.add(new SimpleGrantedAuthority(authority));
            }
        }
    }
}
