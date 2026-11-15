package com.aresa.iam_service.keycloak;

import com.aresa.iam_service.configuration.IamProperties;
import com.aresa.iam_service.exception.IamException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class KeycloakIdentityProviderTest {

    private static IamProperties props(String base, boolean insecure) {
        return new IamProperties(new MockEnvironment()
                .withProperty("iam.keycloak-base-url", base)
                .withProperty("iam.keycloak-realm", "aresa-iam")
                .withProperty("iam.keycloak-client-id", "aresa-bff")
                .withProperty("iam.keycloak-client-secret", "super-secret")
                .withProperty("iam.allow-insecure-http", Boolean.toString(insecure)));
    }

    @Test
    void authorizationUrlContainsOidcPkceParametersAndNoSecret() {
        KeycloakIdentityProvider provider = new KeycloakIdentityProvider(props("https://auth.aresa.example/", false));
        URI uri = provider.authorizationUri("https://api.aresa.example/api/v1/auth/google/callback", "st", "no",
                "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", "google", false);

        assertThat(uri.getScheme()).isEqualTo("https");
        assertThat(uri.getPath()).isEqualTo("/realms/aresa-iam/protocol/openid-connect/auth");
        assertThat(uri.getQuery())
                .contains("client_id=aresa-bff", "response_type=code", "scope=openid profile email",
                        "redirect_uri=https://api.aresa.example/api/v1/auth/google/callback", "state=st", "nonce=no",
                        "code_challenge=E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", "code_challenge_method=S256",
                        "kc_idp_hint=google")
                .doesNotContain("secret", "access_type", "prompt");
    }

    @Test
    void insecureKeycloakUrlRejectedUnlessExplicitlyAllowed() {
        KeycloakIdentityProvider provider = new KeycloakIdentityProvider(props("http://kc.internal", false));
        assertThatThrownBy(() -> provider.authorizationUri("https://x/cb", "s", "n", "c", null, false))
                .isInstanceOf(IamException.class);
    }

    // ------------------------------------------------------------------ ID token claim validation

    private static final Instant NOW = Instant.parse("2026-11-15T12:00:00Z");
    private static final OAuth2TokenValidator<Jwt> VALIDATOR =
            KeycloakConfiguration.idTokenClaimsValidator("aresa-bff", Clock.fixed(NOW, ZoneOffset.UTC));

    private static Jwt.Builder idToken() {
        return Jwt.withTokenValue("t").header("alg", "RS256")
                .issuer("https://auth.aresa.example/realms/aresa-iam")
                .subject("kc-user-1").audience(List.of("aresa-bff")).claim("azp", "aresa-bff").claim("typ", "ID")
                .issuedAt(NOW.minusSeconds(5)).expiresAt(NOW.plusSeconds(300));
    }

    @Test
    void acceptsValidIdTokenClaims() {
        assertThat(VALIDATOR.validate(idToken().build()).hasErrors()).isFalse();
    }

    @Test
    void rejectsWrongAudienceAzpTypeAndFutureIat() {
        assertThat(VALIDATOR.validate(idToken().audience(List.of("other")).build()).hasErrors()).isTrue();
        assertThat(VALIDATOR.validate(idToken().claim("azp", "other").build()).hasErrors()).isTrue();
        assertThat(VALIDATOR.validate(idToken().audience(List.of("aresa-bff", "x")).claims(c -> c.remove("azp")).build()).hasErrors()).isTrue();
        assertThat(VALIDATOR.validate(idToken().claim("typ", "Bearer").build()).hasErrors()).isTrue();
        assertThat(VALIDATOR.validate(idToken().issuedAt(NOW.plusSeconds(600)).build()).hasErrors()).isTrue();
    }
}
