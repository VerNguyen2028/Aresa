package com.example.oidcbff.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Mints short-lived HS256 internal JWTs for downstream Spring Resource Servers (org-service, rec-service)
 * after Envoy extAuth validates the browser's server-side Redis session.
 */
@Service
public class InternalJwtService {

    private static final long TOKEN_TTL_SECONDS = 300L;

    private final String issuerUri;
    private final String audience;
    private final byte[] secretBytes;

    public InternalJwtService(
            @Value("${JWT_ISSUER_URI:https://aresa.tech/iam}") String issuerUri,
            @Value("${JWT_AUDIENCE:aresa-api}") String audience,
            @Value("${JWT_HMAC_SECRET_BASE64:}") String hmacSecretBase64) {
        this.issuerUri = issuerUri;
        this.audience = audience;
        this.secretBytes = decodeSecret(hmacSecretBase64);
    }

    private static byte[] decodeSecret(String hmacSecretBase64) {
        if (!StringUtils.hasText(hmacSecretBase64)) {
            return null;
        }
        byte[] decoded = Base64.getDecoder().decode(hmacSecretBase64.strip());
        if (decoded.length < 32) {
            throw new IllegalStateException("JWT_HMAC_SECRET_BASE64 must decode to at least 32 bytes");
        }
        return decoded;
    }

    public boolean isEnabled() {
        return secretBytes != null && StringUtils.hasText(issuerUri) && StringUtils.hasText(audience);
    }

    public String mintToken(UUID accountId, String email, List<String> roles) {
        return mintToken(accountId, email, null, roles);
    }

    public String mintToken(UUID accountId, String email, String displayName, List<String> roles) {
        if (!isEnabled()) {
            throw new IllegalStateException("Internal JWT signing is not enabled");
        }
        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(issuerUri)
                .audience(audience)
                .subject(accountId.toString())
                .claim("roles", roles != null ? roles : List.of("USER"))
                .claim("email", email != null ? email : "")
                .claim("name", displayName != null ? displayName : "")
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(TOKEN_TTL_SECONDS)))
                .build();

        SignedJWT signedJwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.HS256).type(JOSEObjectType.JWT).build(),
                claims);
        try {
            signedJwt.sign(new MACSigner(secretBytes));
        } catch (JOSEException ex) {
            throw new IllegalStateException("Failed to sign internal JWT", ex);
        }
        return signedJwt.serialize();
    }
}
