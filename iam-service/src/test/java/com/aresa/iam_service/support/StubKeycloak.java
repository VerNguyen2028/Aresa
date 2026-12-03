package com.aresa.iam_service.support;

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.util.JSONObjectUtils;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Minimal in-process Keycloak stand-in: JWKS + token endpoint with real client authentication, one-time codes,
 * redirect_uri matching and S256 PKCE verification. ID tokens are RS256-signed like Keycloak's.
 */
public final class StubKeycloak {
    public static final String REALM = "aresa-iam";
    public static final String CLIENT_ID = "aresa-bff";
    public static final String CLIENT_SECRET = "stub-client-secret";

    public enum Scenario { NORMAL, SERVER_ERROR, BAD_SIGNATURE, WRONG_AUDIENCE, EXPIRED, WRONG_NONCE, ACCESS_TOKEN_AS_ID_TOKEN }

    private record IssuedCode(String challenge, String nonce, String redirectUri, String subject, String email, String name) {}

    private final HttpServer server;
    private final RSAKey signingKey;
    private final RSAKey rogueKey;
    private final Map<String, IssuedCode> codes = new ConcurrentHashMap<>();
    private volatile Scenario scenario = Scenario.NORMAL;

    private StubKeycloak() throws Exception {
        signingKey = new RSAKeyGenerator(2048).keyID("kc-key-1").generate();
        rogueKey = new RSAKeyGenerator(2048).keyID("kc-key-1").generate();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/realms/" + REALM + "/protocol/openid-connect/certs",
                ex -> respond(ex, 200, new JWKSet(signingKey.toPublicJWK()).toString()));
        server.createContext("/realms/" + REALM + "/protocol/openid-connect/token", this::token);
        server.start();
    }

    public static StubKeycloak start() {
        try {
            return new StubKeycloak();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    public String issuer() {
        return baseUrl() + "/realms/" + REALM;
    }

    public void scenario(Scenario scenario) {
        this.scenario = scenario;
    }

    /**
     * Simulates the user completing Google login at Keycloak: validates the authorization request and returns the
     * authorization code Keycloak would append to the redirect_uri.
     */
    public String authorize(URI authorizationUrl, String subject, String email) {
        Map<String, String> q = query(authorizationUrl.getRawQuery());
        if (!authorizationUrl.toString().startsWith(issuer() + "/protocol/openid-connect/auth?")
                || !CLIENT_ID.equals(q.get("client_id")) || !"code".equals(q.get("response_type"))
                || !"S256".equals(q.get("code_challenge_method")) || q.containsKey("client_secret")) {
            throw new IllegalArgumentException("Invalid authorization request: " + authorizationUrl);
        }
        String code = UUID.randomUUID().toString();
        codes.put(code, new IssuedCode(q.get("code_challenge"), q.get("nonce"), q.get("redirect_uri"), subject, email, "Test User"));
        return code;
    }

    private void token(HttpExchange ex) throws IOException {
        Map<String, String> form = query(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        if (scenario == Scenario.SERVER_ERROR) {
            respond(ex, 500, "{\"error\":\"server_error\"}");
            return;
        }
        if (!CLIENT_ID.equals(form.get("client_id")) || !CLIENT_SECRET.equals(form.get("client_secret"))) {
            respond(ex, 401, "{\"error\":\"invalid_client\"}");
            return;
        }
        IssuedCode issued = form.get("code") == null ? null : codes.remove(form.get("code")); // one-time use
        if (!"authorization_code".equals(form.get("grant_type")) || issued == null) {
            respond(ex, 400, "{\"error\":\"invalid_grant\",\"error_description\":\"Code not valid\"}");
            return;
        }
        if (!issued.redirectUri().equals(form.get("redirect_uri"))) {
            respond(ex, 400, "{\"error\":\"invalid_grant\",\"error_description\":\"Incorrect redirect_uri\"}");
            return;
        }
        if (form.get("code_verifier") == null || !s256(form.get("code_verifier")).equals(issued.challenge())) {
            respond(ex, 400, "{\"error\":\"invalid_grant\",\"error_description\":\"PKCE verification failed: Code mismatch\"}");
            return;
        }
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("access_token", sign(claims(issued, "Bearer").build(), signingKey));
            body.put("id_token", idToken(issued));
            body.put("refresh_token", "stub-refresh-token");
            body.put("token_type", "Bearer");
            body.put("expires_in", 300);
            respond(ex, 200, JSONObjectUtils.toJSONString(body));
        } catch (Exception e) {
            respond(ex, 500, "{\"error\":\"server_error\"}");
        }
    }

    private String idToken(IssuedCode issued) throws Exception {
        JWTClaimsSet.Builder claims = claims(issued, "ID");
        Instant now = Instant.now();
        switch (scenario) {
            case WRONG_AUDIENCE -> claims.audience("another-client").claim("azp", "another-client");
            case EXPIRED -> claims.issueTime(Date.from(now.minusSeconds(900))).expirationTime(Date.from(now.minusSeconds(300)));
            case WRONG_NONCE -> claims.claim("nonce", "not-the-nonce");
            case ACCESS_TOKEN_AS_ID_TOKEN -> claims.claim("typ", "Bearer");
            default -> { }
        }
        return sign(claims.build(), scenario == Scenario.BAD_SIGNATURE ? rogueKey : signingKey);
    }

    private JWTClaimsSet.Builder claims(IssuedCode issued, String typ) {
        Instant now = Instant.now();
        return new JWTClaimsSet.Builder()
                .issuer(issuer())
                .subject(issued.subject())
                .audience(CLIENT_ID)
                .claim("azp", CLIENT_ID)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(300)))
                .claim("auth_time", now.getEpochSecond())
                .claim("typ", typ)
                .claim("nonce", issued.nonce())
                .claim("sid", "kc-session-" + issued.subject())
                .claim("email", issued.email())
                .claim("email_verified", true)
                .claim("identity_provider", "google")
                .claim("name", issued.name());
    }

    private static String sign(JWTClaimsSet claims, RSAKey key) throws Exception {
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).type(JOSEObjectType.JWT).build(), claims);
        jwt.sign(new RSASSASigner(key));
        return jwt.serialize();
    }

    private static String s256(String verifier) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public static Map<String, String> query(String raw) {
        Map<String, String> result = new LinkedHashMap<>();
        if (raw == null || raw.isEmpty()) {
            return result;
        }
        for (String pair : raw.split("&")) {
            int i = pair.indexOf('=');
            String k = URLDecoder.decode(i < 0 ? pair : pair.substring(0, i), StandardCharsets.UTF_8);
            String v = i < 0 ? "" : URLDecoder.decode(pair.substring(i + 1), StandardCharsets.UTF_8);
            result.put(k, v);
        }
        return result;
    }

    private static void respond(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(status, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }
}
