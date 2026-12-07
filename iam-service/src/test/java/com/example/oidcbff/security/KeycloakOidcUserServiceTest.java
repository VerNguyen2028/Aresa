package com.example.oidcbff.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.example.oidcbff.service.AppUserProvisioningService;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

class KeycloakOidcUserServiceTest {

    @Test
    void extractsRealmAndClientRolesFromIdTokenAndJwtAccessToken() throws Exception {
        OidcIdToken idToken = new OidcIdToken(
                "id-token-value",
                Instant.now(),
                Instant.now().plusSeconds(300),
                Map.of(
                        "sub", "user-42",
                        "email", "bob@example.com",
                        "realm_access", Map.of("roles", List.of("user", "ROLE_AUDITOR"))
                ));

        DefaultOidcUser delegateUser = new DefaultOidcUser(
                List.of(new SimpleGrantedAuthority("OIDC_USER")),
                idToken);

        String jwtAccessToken = buildSignedJwt(Map.of(
                "sub", "user-42",
                "realm_access", Map.of("roles", List.of("manager")),
                "resource_access", Map.of(
                        "demo-bff-app", Map.of("roles", List.of("admin", "editor")),
                        "other-client", Map.of("roles", List.of("ignored"))
                )
        ));

        OidcUserRequest request = buildUserRequest(jwtAccessToken, idToken);
        AppUserProvisioningService provisioningService = mock(AppUserProvisioningService.class);
        KeycloakOidcUserService service = new KeycloakOidcUserService(req -> delegateUser, provisioningService);

        OidcUser result = service.loadUser(request);

        verify(provisioningService).provisionOrUpdate(result);
        assertThat(result.getName()).isEqualTo("user-42");
        assertThat(result.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder(
                        "OIDC_USER",
                        "ROLE_USER",
                        "ROLE_AUDITOR",
                        "ROLE_MANAGER",
                        "ROLE_ADMIN",
                        "ROLE_EDITOR")
                .doesNotContain("ROLE_IGNORED");
    }

    @Test
    void skipsOpaqueNonJwtAccessTokenGracefully() {
        OidcIdToken idToken = new OidcIdToken(
                "id-token-value",
                Instant.now(),
                Instant.now().plusSeconds(300),
                Map.of(
                        "sub", "user-99",
                        "realm_access", Map.of("roles", List.of("viewer"))
                ));
        DefaultOidcUser delegateUser = new DefaultOidcUser(
                List.of(new SimpleGrantedAuthority("OIDC_USER")),
                idToken);

        OidcUserRequest request = buildUserRequest("opaque-non-jwt-token", idToken);
        AppUserProvisioningService provisioningService = mock(AppUserProvisioningService.class);
        KeycloakOidcUserService service = new KeycloakOidcUserService(req -> delegateUser, provisioningService);

        OidcUser result = service.loadUser(request);

        verify(provisioningService).provisionOrUpdate(result);
        assertThat(result.getName()).isEqualTo("user-99");
        assertThat(result.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("OIDC_USER", "ROLE_VIEWER");
    }

    private static OidcUserRequest buildUserRequest(String accessTokenValue, OidcIdToken idToken) {
        ClientRegistration registration = ClientRegistration.withRegistrationId("keycloak")
                .clientId("demo-bff-app")
                .clientSecret("test-secret")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .scope("openid", "profile", "email")
                .authorizationUri("https://keycloak.test/auth")
                .tokenUri("https://keycloak.test/token")
                .userNameAttributeName("sub")
                .build();

        OAuth2AccessToken accessToken = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER,
                accessTokenValue,
                Instant.now(),
                Instant.now().plusSeconds(300));

        return new OidcUserRequest(registration, accessToken, idToken);
    }

    private static String buildSignedJwt(Map<String, Object> claims) throws Exception {
        JWTClaimsSet.Builder claimsBuilder = new JWTClaimsSet.Builder();
        claims.forEach(claimsBuilder::claim);
        SignedJWT signedJwt = new SignedJWT(
                new JWSHeader(JWSAlgorithm.HS256),
                claimsBuilder.build());
        byte[] secret = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        signedJwt.sign(new MACSigner(secret));
        return signedJwt.serialize();
    }
}
