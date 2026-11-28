package com.aresa.iam_service.keycloak;

import com.aresa.iam_service.configuration.IamProperties;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.web.client.RestTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Builds the decoder used to verify Keycloak ID tokens.
 * <p>
 * Intentionally NOT exposed as a {@code JwtDecoder} bean: the application's own cookie JWT uses a different
 * decoder (see {@code AppTokenService}) and the two must never be interchangeable.
 */
public final class KeycloakConfiguration {
    static final Duration CLOCK_SKEW = Duration.ofSeconds(60);

    private KeycloakConfiguration() {}

    /**
     * Signature is verified against Keycloak's published JWKS ({issuer}/protocol/openid-connect/certs).
     * Claims validated: iss, exp/nbf, aud contains client_id, azp, iat, sub, typ.
     * The nonce is per-request and is validated by {@link KeycloakIdentityProvider}.
     */
    static NimbusJwtDecoder idTokenDecoder(IamProperties properties, ClientHttpRequestFactory factory) {
        String issuer = KeycloakIdentityProvider.issuer(properties);
        String clientId = properties.get("keycloak-client-id", "aresa-iam");
        SignatureAlgorithm algorithm = SignatureAlgorithm.from(properties.get("keycloak-id-token-algorithm", "RS256"));
        if (algorithm == null) {
            throw new IllegalStateException("Unsupported iam.keycloak-id-token-algorithm");
        }

        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(issuer + "/protocol/openid-connect/certs")
                .jwsAlgorithm(algorithm)
                .restOperations(new RestTemplate(factory))
                .build();

        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer),
                idTokenClaimsValidator(clientId, Clock.systemUTC())));
        return decoder;
    }

    static OAuth2TokenValidator<Jwt> idTokenClaimsValidator(String clientId, Clock clock) {
        return jwt -> {
            List<String> audience = jwt.getAudience();
            if (audience == null || !audience.contains(clientId)) {
                return failure("ID token audience does not contain the client");
            }
            String azp = jwt.getClaimAsString("azp");
            if (audience.size() > 1 && azp == null) {
                return failure("ID token with multiple audiences requires azp");
            }
            if (azp != null && !clientId.equals(azp)) {
                return failure("ID token authorized party mismatch");
            }
            String subject = jwt.getSubject();
            if (subject == null || subject.isBlank()) {
                return failure("ID token subject is missing");
            }
            Instant issuedAt = jwt.getIssuedAt();
            if (issuedAt == null || issuedAt.isAfter(clock.instant().plus(CLOCK_SKEW))) {
                return failure("ID token issued-at is missing or in the future");
            }
            if (jwt.getExpiresAt() == null) {
                return failure("ID token expiry is missing");
            }
            // Keycloak marks ID tokens with typ=ID; rejects access/refresh tokens substituted as ID tokens.
            String typ = jwt.getClaimAsString("typ");
            if (typ != null && !"ID".equals(typ)) {
                return failure("Token is not an ID token");
            }
            return OAuth2TokenValidatorResult.success();
        };
    }

    private static OAuth2TokenValidatorResult failure(String description) {
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", description, null));
    }
}
