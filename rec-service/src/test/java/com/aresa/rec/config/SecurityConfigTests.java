package com.aresa.rec.config;

import com.aresa.rec.adapter.in.web.JwtActor;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class SecurityConfigTests {
    private static HttpServer server;
    private static RSAKey key;
    private static String issuer;
    private static final String USER = "5ab843a3-48c2-4b55-b582-e5c96fcd56cf";
    private final SecurityConfig config = new SecurityConfig();

    @BeforeAll
    static void serveTestPublicKey() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        var pair = generator.generateKeyPair();
        key = new RSAKey.Builder((RSAPublicKey) pair.getPublic())
                .privateKey((RSAPrivateKey) pair.getPrivate()).keyID("test-only").build();
        byte[] jwks = new JWKSet(key.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/jwks", exchange -> {
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, jwks.length);
            try (var output = exchange.getResponseBody()) { output.write(jwks); }
        });
        server.start();
        issuer = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterAll
    static void stopTestServer() {
        if (server != null) server.stop(0);
    }

    @Test
    void acceptsOnlyVerifiedIdentityAndRoles() throws Exception {
        Jwt jwt = config.jwtDecoder(issuer, issuer + "/jwks", "aresa-api").decode(token("valid"));
        var actor = JwtActor.from(jwt);
        assertEquals(UUID.fromString(USER), actor.userId());
        assertTrue(actor.isCompany());
        assertFalse(actor.isAdmin());
    }

    @Test
    void acceptsIamVuHs256TokenAndNormalizesUserRole() throws Exception {
        byte[] secret = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        Instant now = Instant.now();
        var claims = new JWTClaimsSet.Builder().issuer("aresa-iam").subject(USER).audience("aresa")
                .issueTime(Date.from(now.minusSeconds(5))).expirationTime(Date.from(now.plusSeconds(120)))
                .claim("sid", UUID.randomUUID().toString()).claim("roles", List.of("USER")).build();
        var signed = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        signed.sign(new MACSigner(secret));
        Jwt jwt = config.jwtDecoder("aresa-iam", "", Base64.getEncoder().encodeToString(secret), "aresa")
                .decode(signed.serialize());
        assertTrue(JwtActor.from(jwt).isMember());
    }

    @ParameterizedTest
    @ValueSource(strings = {"issuer", "audience", "no-audience", "expired", "no-expiry", "subject", "roles", "no-roles", "signature"})
    void rejectsInvalidTokens(String problem) throws Exception {
        String token = token(problem);
        assertThrows(JwtException.class,
                () -> config.jwtDecoder(issuer, issuer + "/jwks", "aresa-api").decode(token));
    }

    @Test
    void missingIamRejectsEveryBearerToken() {
        assertThrows(JwtException.class, () -> config.jwtDecoder("", "", "aresa-api").decode("untrusted"));
        assertThrows(IllegalStateException.class, () -> config.jwtDecoder(issuer, "", "aresa-api"));
    }

    @Test
    void absentOrInvalidPrincipalCannotBecomeAnActor() {
        assertEquals(401, assertThrows(ResponseStatusException.class, () -> JwtActor.from(null)).getStatusCode().value());
        var jwt = Jwt.withTokenValue("test").header("alg", "none").subject("bad-identity")
                .claim("roles", List.of("admin")).build();
        assertEquals(401, assertThrows(ResponseStatusException.class, () -> JwtActor.from(jwt)).getStatusCode().value());
    }

    private static String token(String problem) throws Exception {
        Instant now = Instant.now();
        var claims = new JWTClaimsSet.Builder()
                .issuer(problem.equals("issuer") ? "https://wrong.example" : issuer)
                .subject(problem.equals("subject") ? "invalid" : USER)
                .issueTime(Date.from(now.minusSeconds(5)));
        if (!problem.equals("no-audience")) claims.audience(problem.equals("audience") ? "wrong-api" : "aresa-api");
        if (!problem.equals("no-expiry")) claims.expirationTime(Date.from(now.plusSeconds(problem.equals("expired") ? -120 : 120)));
        if (!problem.equals("no-roles")) claims.claim("roles", problem.equals("roles") ? 123 : List.of("company"));
        RSAKey signer = key;
        if (problem.equals("signature")) {
            var generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            var pair = generator.generateKeyPair();
            signer = new RSAKey.Builder((RSAPublicKey) pair.getPublic()).privateKey((RSAPrivateKey) pair.getPrivate()).build();
        }
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test-only").build(), claims.build());
        jwt.sign(new RSASSASigner(signer));
        return jwt.serialize();
    }
}

