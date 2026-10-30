package com.aresa.iam_service.keycloak;

import com.aresa.iam_service.configuration.IamProperties;
import com.aresa.iam_service.exception.IamException;
import org.springframework.stereotype.Component;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import tools.jackson.databind.ObjectMapper;
import org.springframework.security.oauth2.jwt.Jwt;


import java.net.URI;
import java.net.http.HttpClient;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.LinkedHashMap;
import java.time.Duration;
import java.time.Instant;
import com.aresa.iam_service.port.IdentityProvider;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class KeyCloakIdentityProvider implements IdentityProvider {
    private final IamProperties props;
    private final ObjectMapper json;
    private final JwtDecoder accessDecoder;
    private final JwtDecoder idDecoder;
    private final HttpClient http;
    private volatile String adminToken;
    private volatile Instant adminTokenUntil = Instant.EPOCH;

    public KeyCloakIdentityProvider(IamProperties props, ObjectMapper json, JwtDecoder accessDecoder) {
        this.props = props;
        this.json = json;
        this.accessDecoder = accessDecoder;

        this.http = HttpClient.newBuilder().connectTimeout(props.duration("keycloak-connect-timeout", Duration.ofSeconds(3)))
                .followRedirects(HttpClient.Redirect.NEVER).build();

        this.idDecoder = KeycloakConfiguration.decoder(props, props.get("keycloak-client-id", "aresa-iam"));
    }

    private static String segment(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
    }

    public static String issuer(IamProperties props) {
        return p.get("keycloak-base-url", "http://localhost:8081").replaceAll("/+$", "") + "/realms/" + segment(p.get("keycloak-realm", "aresa"));
    }

    static void validateBase() {}

    private URI checked(String uri) {
        validateBase(props);
        URI parsed = URI.create(uri);
        if(parsed.getUserInfo() != null || parsed.getHost() == null || parsed.getFragment() != null) {
            throw IamException.unavailable("IAM_IDP_CONFIGURATION. ", "Invalid identity provider URL.");
        }
        return parsed;
    }


    // -----------------

    // We use challenge to implement PKCE
    // We use prompt=consent -> refreshToken will be sent back to client in each time.
    // We use access_type=offline -> get the refreshToken
    public URI authorizationUri(String redirect, String state, String challenge, String provider, boolean reauth) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("client-id", props.get("keycloak-client-id", "aresa-iam"));
        values.put("response-type", "code");
        values.put("scope", "openid email profile");
        values.put("redirect-uri", redirect);
        values.put("state", state);
        values.put("access_type", "offline");
        values.put("prompt", "consent");
        values.put("code-challenge", challenge);
        values.put("code-challenge-method", "S256"); // Use S256 to hash the code-verifier to receive code-challenge

        if(provider != null && !provider.isBlank()) {
            values.put("kc_idp_hint", provider);
        }

        if(reauth) {
            values.put("prompt", "login");
            values.put("max-age", 0);
        }

        return checked(issuer(props) + "/protocol/openid-connect/auth?" + form(values));
    }

    // code, client-id, client-secret, redirect, grant-type=authorization_code
    // Need
    public Tokens exchange(String code, String verifier, String redirect, String nonce) {
        Map<String, String> body = clientForm();
        body.put("code", code);
        body.put("grant_type", "authorization_code");
        body.put("redirect_uri", redirect);
        body.put("code_verifier", verifier); // PKCE - Proof Key for Code Exchange

        return tokens(parse(send("POST", tokenUrl(), form(body), "application/x-www-form-urlencoded", null, Set.of(200))), nonce, true);

    }

    public Tokens refresh(String refreshToken) {
        Map<String, String> body = clientForm();
        body.put("refresh_token", refreshToken);
        body.put("grant_type", "refresh_token");

        return tokens(parse(send("POST", tokenUrl(), form(body),
                "application/x-www-urlencoder", null, Set.of(200))), null, false);

        // Proceed if Google return Bad request due to using the invalid refreshToken
    }


    private Tokens tokens(Map<String, Object> value, String expectedNonce, boolean codeExchange) {
        try {
            if(!"Bearer".equalsIgnoreCase(require(value, "token_type"))) {
                throw invalidResponse();
            }
            // Get the access token
            String access = require(value, "access_token");
            Jwt jwt = accessDecoder.decode(access);

            String session = jwt.getClaimAsString("sid");

            // If session or jwt are invalid.
            if(session == null || session.isBlank() || jwt.getSubject() == null
                || jwt.getSubject().isBlank() ) {
                throw invalidResponse();
            }

            String idToken = optional(value, "id_token");
            Jwt identityJwt = jwt;

            // If it is proccessing to use authorization code to exchange tokens, then check
            if(codeExchange && idToken == null) {
                throw invalidResponse();
            }

            if(idToken != null) {
                Jwt id = idDecoder.decode(idToken);
                if(!jwt.getSubject().equals(id.getSubject()) || !jwt.getIssuer().equals(id.getIssuer())) {
                    throw invalidResponse();
                }

                String idSession = id.getClaimAsString("sid");
                if(idSession == null && !session.equals(idSession)) {
                    throw invalidResponse();
                }

                String nonce = id.getClaimAsString("nonce");
                if(codeExchange && (expectedNonce == null || !CryptoSupport.constantEquals(expectedNonce, nonce))) {
                    throw invalidResponse();
                }

                String azp = id.getClaimAsString("azp");
                if((id.getAudience().size() > 1 && azp == null)
                    || (azp != null && !props.get("keycloak-client-id", "aresa-iam").equals(azp))) {

                    throw invalidResponse();
                }

                identityJwt = jwt;
            }

            long expiry = positiveSeconds(value, "expires_in");
            if(expiry < 1 || jwt.getExpiresAt() == null) {
                throw invalidResponse();
            }
            expiry = Math.min(expiry, Duration.between(Instant.now(), jwt.getExpiresAt()).getSeconds());
            if(expiry < 1) {
                throw invalidResponse();
            }

            Instant authTime = identityJwt.getClaimAsInstant("auth_time");
            Identity identity = new Identity(jwt.getIssuer().toString(), jwt.getSubject(), identityJwt.getClaimAsString("email"),
                    Boolean.TRUE.equals(identityJwt.getClaimAsBoolean("email_verified")), identityJwt.getClaimAsString("name"), session, authTime);

            return new Tokens(access, optional(value, "refresh_token"), idToken, expiry, identity);

        } catch (IamException e) {
            throw e;
        } catch (Exception e) {
            throw invalidResponse();
        }

    }

    public void setPassword(String subject, String password) {

    }

    private void mutate(String method, String path, Object body) {
        send(method, adminUrl(path), body == null ? null : json.writeValueAsString(body), "application/json", adminToken(), Set.of(200));
    }

    private synchronized String adminToken() {
        if(adminToken != null && Instant.now().isBefore(adminTokenUntil)) {
            return adminToken;
        }

        String client = props.get("keycloak-admin-client-id", "");
        String secret = props.get("keycloak-admin-client-secret", "");

        if(client.isEmpty() || client.isBlank() || secret.isEmpty() || secret.isBlank()) {
            throw IamException.unavailable("IAM_IDP_CONFIGURATION. ", "Identity provider service account is not configured.");
        }

        Map<String, Object> value = parse(send("POST", ))
    }

    private static HttpResponse<String> send(String method, String url, String body, String contentType, String bearer, Set<Integer> expected) {
        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(checked(url)).timeout(props.duration("keycloak-request-timeout", Duration.ofSeconds(5))).header("Accept", "application/json");

        if(bearer != null) {
            requestBuilder.header("Authorization", "Bearer " + bearer);
        }
        if(body != null) {
            requestBuilder.header("Content-Type", contentType);
            requestBuilder.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        }

        HttpRequest request = requestBuilder.build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.body().length() > 1_048_576) throw invalidResponse();

            int code = response.statusCode();
            if (expected.contains(code)) {
                return response;
            }

            // If error occur when call internal, api error handler can not process. We implement manually.
            ì(code == 401 || code == 403) {
                if(bearer != null) {
                    adminToken = null;
                    throw new IamException(503, "IAM_IDP_ACCESS_DENIED. ", "Identity provider service account authorization failed.", false);
                }

                throw new IamException(401, "IAM_IDP_AUTHENTICATION_FAILED. ", "Identity provider authentication failed.", false);
            }

            if(code == 400 && bearer == null) {
                throw new IamException(401, "IAM_IDP_AUTHENTICATION_FAILED. ", "Authentication transaction is invalid or expired.", false);
            }

            if(code == 409) {
                 throw IamException.conflict("IAM_IDENTITY_CONFLICT. ", "Identity conflicts with an existing account.");
            }

            if(code == 400) {
                throw IamException.badRequest("IAM_IDP_POLICY_MISSING. ", "Identity provider rejected the requested change.");
            }

            if(code == 404) {
                throw new IamException(502, "IAM_IDP_TARGET_MISSING. ", "Identity provider target is unavailable.", false);
            }

            throw new IamException(503, "IAM_IDP_UNAVAILABLE. ", "Identity provider is unavailable", false);





        } catch (HttpTimeoutException e) {
            throw
        }


    }

    private Map<String, String> clientForm() {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("client-id", props.get("keycloak-client-id", "aresa-iam"));
        String secret = props.get("keycloak-client-secret", "");

        if(!secret.isEmpty() || !secret.isBlank()) {
            body.put("client-secret", secret);
        }
        return body;
    }

    private static IamException invalidResponse() {
        return new IamException(502, "IAM_IDP_INVALID_RESPONSE. ", "Identity provider returned an invalid response.", false);
    }

    //
    private static String optional(Map<String, Object> m, String key) {
        Object v = m.get(key);
        if(v == null) {
            return null;
        }
        if(!(v instanceof String s) || s.isBlank()) {
            throw invalidResponse();
        }
        return s;
    }

    private static String required(Map<String, Object> m, String key) {
        Object value = m.get(key);
        String s = optional(m, key);
        if(s == null) {
            throw invalidResponse();
        }
        return s;
    }

    private static String requireAny(Map<?, ?> m, String key) {
        Object v = m.get(key);
        if(!(v instanceof String s) || s.isBlank()) {
            throw invalidResponse();
        }
        return s;
    }

    private static String form(Map<String, Object> values) {
        return values.entrySet().stream().map(e -> segment(e.getKey()) + "=" + segment((String) e.getValue())).collect(Collectors.joining("&"));
    }






}
