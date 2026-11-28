package com.aresa.iam_service.service;

import com.aresa.iam_service.configuration.IamProperties;
import com.aresa.iam_service.exception.IamException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

/**
 * Issues and verifies the ARESA application JWT carried in the HttpOnly auth cookie.
 * Signed with HS256 using {@code iam.app-jwt.signing-key} (Base64, >= 32 bytes). Keycloak/Google tokens are never
 * used as the application token.
 */
@Service
public class AppTokenService {
    private static final Logger log = LoggerFactory.getLogger(AppTokenService.class);

    private final String issuer;
    private final String audience;
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;

    public AppTokenService(IamProperties props) {
        this.issuer = props.get("app-jwt.issuer", "aresa-iam");
        this.audience = props.get("app-jwt.audience", "aresa");
        SecretKey key = key(props.get("app-jwt.signing-key", ""));

        if (key == null) {
            log.error("iam.app-jwt.signing-key (IAM_JWT_SIGNING_KEY) is missing or shorter than 32 bytes: "
                    + "application sessions cannot be issued or verified.");
            this.encoder = null;
            this.decoder = token -> {
                throw new BadJwtException("Application token signing key is not configured");
            };
            return;
        }

        this.encoder = NimbusJwtEncoder.withSecretKey(key).build();
        NimbusJwtDecoder nimbus = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        nimbus.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer),
                jwt -> {
                    boolean ok = jwt.getAudience() != null && jwt.getAudience().contains(audience)
                            && jwt.getSubject() != null && !jwt.getSubject().isBlank()
                            && jwt.getClaimAsString("sid") != null
                            && jwt.getExpiresAt() != null;
                    return ok ? OAuth2TokenValidatorResult.success()
                            : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Invalid application token", null));
                }));
        this.decoder = nimbus;
    }

    /**
     * @param accountId stable application account id (never the Keycloak/Google subject)
     */
    public String issue(String accountId, String sessionId, List<String> roles, Instant issuedAt, Instant expiresAt) {
        if (encoder == null) {
            throw IamException.unavailable("IAM_SESSION_CONFIGURATION", "Application session signing is not configured.");
        }
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .audience(List.of(audience))
                .subject(accountId)
                .issuedAt(issuedAt)
                .notBefore(issuedAt)
                .expiresAt(expiresAt)
                .id(UUID.randomUUID().toString())
                .claim("sid", sessionId)
                .claim("roles", List.copyOf(roles))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public JwtDecoder decoder() {
        return decoder;
    }

    public Jwt decode(String token) {
        return decoder.decode(token);
    }

    private static SecretKey key(String encoded) {
        if (encoded == null || encoded.isBlank()) {
            return null;
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(encoded.trim());
        } catch (IllegalArgumentException e) {
            try {
                bytes = Base64.getUrlDecoder().decode(encoded.trim());
            } catch (IllegalArgumentException e2) {
                return null;
            }
        }
        return bytes.length < 32 ? null : new SecretKeySpec(bytes, "HmacSHA256");
    }
}
