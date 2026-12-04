package com.aresa.iam_service.keycloak;

import com.aresa.iam_service.exception.IamException;
import com.aresa.iam_service.service.CryptoSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;
import com.aresa.iam_service.port.IdentityProvider;
import com.aresa.iam_service.configuration.IamProperties;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.stream.Collectors;


@Component
public class KeycloakIdentityProvider implements IdentityProvider {
    private static final Logger log = LoggerFactory.getLogger(KeycloakIdentityProvider.class);
    private static final int MAX_TOKEN_RESPONSE_BYTES = 1_048_576;

    private final IamProperties props;
    private final RestClient http;
    private final JwtDecoder idTokenDecoder;

    public KeycloakIdentityProvider(IamProperties props) {
        this.props = props;
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(props.duration("keycloak-connect-timeout", Duration.ofSeconds(3)))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(props.duration("keycloak-request-timeout", Duration.ofSeconds(5)));
        this.http = RestClient.builder().requestFactory(factory).build();
        this.idTokenDecoder = KeycloakConfiguration.idTokenDecoder(props, (ClientHttpRequestFactory) factory);
    }

    @Override
    public URI authorizationUri(String redirect, String state, String nonce, String codeChallenge, String provider, boolean reauth) {
        // Only public parameters: the client secret is used exclusively in the back-channel token request.
        Map<String, String> values = new LinkedHashMap<>();
        values.put("client_id", clientId());
        values.put("response_type", "code");
        values.put("scope", "openid profile email");
        values.put("redirect_uri", redirect);
        values.put("state", state);
        values.put("nonce", nonce);
        values.put("code_challenge", codeChallenge);
        values.put("code_challenge_method", "S256");

        if(provider != null && !provider.isBlank()) {
            values.put("kc_idp_hint", provider); // Skip the Keycloak chooser and go straight to the Google broker.
        }
        if(reauth) {
            values.put("prompt", "login");
            values.put("max_age", "0"); // In regardless they logged in.
        }

        return checked(issuer(props) + "/protocol/openid-connect/auth?" + form(values)); // Endpoint of Keycloak
    }

    @Override
    public Tokens exchange(String code, String verifier, String redirectUri, String expectedNonceHash) {
        validateBase(props);
        String secret = props.get("keycloak-client-secret", "");
        if (secret == null || secret.isBlank()) {
            throw IamException.unavailable("IAM_IDP_CONFIGURATION", "Identity provider client credentials are not configured.");
        }

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("grant_type", "authorization_code");
        body.add("client_id", clientId());
        body.add("client_secret", secret);
        body.add("code", code);
        body.add("redirect_uri", redirectUri);
        body.add("code_verifier", verifier); // PKCE - Proof Key for Code Exchange

        Map<String, Object> response = postTokenRequest(body);
        return tokens(response, expectedNonceHash);
    }

    @Override
    public void logout(String idToken, URI redirectUri) {
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("id_token_hint", idToken);
        body.add("client_id", clientId());
        body.add("post_logout_redirect_uri", redirectUri.toString());
        try {
            http.post().uri(checked(issuer(props) + "/protocol/openid-connect/logout"))
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(body)
                    .exchange((request, response) -> {
                        if (!response.getStatusCode().is3xxRedirection()
                                || !redirectUri.equals(response.getHeaders().getLocation())) {
                            throw IamException.unavailable("IAM_IDP_LOGOUT_FAILED", "Identity provider did not complete logout.");
                        }
                        return null;
                    });
        } catch (RestClientException e) {
            throw IamException.unavailable("IAM_IDP_LOGOUT_FAILED", "Identity provider is unavailable.");
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> postTokenRequest(MultiValueMap<String, String> body) {
        try {
            return http.post()
                    .uri(checked(tokenUrl()))
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body)
                    .exchange((request, response) -> {
                        HttpStatusCode status = response.getStatusCode();
                        long length = response.getHeaders().getContentLength();
                        if (length > MAX_TOKEN_RESPONSE_BYTES) {
                            throw invalidResponse();
                        }
                        Map<String, Object> parsed;
                        try {
                            parsed = response.bodyTo(Map.class);
                        } catch (RestClientException e) {
                            parsed = null;
                        }
                        if (status.is2xxSuccessful()) {
                            if (parsed == null) {
                                throw invalidResponse();
                            }
                            return parsed;
                        }
                        throw tokenEndpointError(status.value(), parsed);
                    });
        } catch (IamException e) {
            throw e;
        } catch (ResourceAccessException e) {
            if (e.getCause() instanceof HttpTimeoutException) {
                throw new IamException(504, "IAM_IDP_TIMEOUT", "Identity provider did not respond in time.", true);
            }
            throw IamException.unavailable("IAM_IDP_UNAVAILABLE", "Identity provider is unavailable.");
        } catch (RestClientException e) {
            throw IamException.unavailable("IAM_IDP_UNAVAILABLE", "Identity provider is unavailable.");
        }
    }

    private IamException tokenEndpointError(int status, Map<String, Object> body) {
        String error = body == null ? null : safe(body.get("error"));
        String description = body == null ? null : safe(body.get("error_description"));
        // Only the OAuth error code/description are logged - never the code, verifier, secret or tokens.
        log.warn("Keycloak token endpoint rejected the code exchange: status={}, error={}, description={}",
                status, error, description);

        if ("invalid_grant".equals(error)) {
            if (description != null && description.toUpperCase().contains("PKCE")) {
                return new IamException(400, "IAM_IDP_PKCE_FAILED", "PKCE verification failed.", false);
            }
            return new IamException(400, "IAM_IDP_CODE_INVALID", "Authorization code is invalid or expired.", false);
        }
        if ("invalid_client".equals(error) || "unauthorized_client".equals(error)) {
            return IamException.unavailable("IAM_IDP_CONFIGURATION", "Identity provider rejected the client credentials.");
        }
        if (status >= 500) {
            return IamException.unavailable("IAM_IDP_UNAVAILABLE", "Identity provider is unavailable.");
        }
        return new IamException(502, "IAM_IDP_INVALID_RESPONSE", "Identity provider rejected the token request.", false);
    }

    private Tokens tokens(Map<String, Object> value, String expectedNonceHash) {
        if (!"Bearer".equalsIgnoreCase(required(value, "token_type"))) {
            throw invalidResponse();
        }
        String access = required(value, "access_token");
        String idToken = required(value, "id_token");
        long expiresIn = positiveSeconds(value, "expires_in");

        Jwt id;
        try {
            id = idTokenDecoder.decode(idToken);
        } catch (JwtException e) {
            log.warn("Keycloak ID token rejected: {}", e.getMessage());
            throw idTokenInvalid();
        }

        String nonce = id.getClaimAsString("nonce");
        if (expectedNonceHash == null || nonce == null
                || !CryptoSupport.constantEquals(expectedNonceHash, CryptoSupport.sha256(nonce))) {
            log.warn("Keycloak ID token rejected: nonce mismatch");
            throw idTokenInvalid();
        }

        Identity identity = new Identity(
                id.getClaimAsString("iss"),
                id.getSubject(),
                id.getClaimAsString("email"),
                Boolean.TRUE.equals(id.getClaimAsBoolean("email_verified")),
                displayName(id),
                id.getClaimAsString("sid"),
                id.getClaimAsInstant("auth_time"),
                id.getClaimAsString("identity_provider"));

        return new Tokens(access, optional(value, "refresh_token"), idToken, expiresIn, identity);
    }

    private static String displayName(Jwt id) {
        String name = id.getClaimAsString("name");
        if (name == null || name.isBlank()) {
            name = id.getClaimAsString("preferred_username");
        }
        return name == null ? null : (name.length() > 255 ? name.substring(0, 255) : name);
    }

    private String clientId() {
        return props.get("keycloak-client-id", "aresa-iam");
    }

    private String tokenUrl() {
        return issuer(props) + "/protocol/openid-connect/token";
    }

    private static String form(Map<String, String> values) {
        return values.entrySet().stream().map(e -> segment(e.getKey()) + "=" + segment(e.getValue())).collect(Collectors.joining("&"));
    }

    private static String segment(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private URI checked(String uri) {
        validateBase(props);

        URI parsed = URI.create(uri);
        if(parsed.getUserInfo() != null || parsed.getHost() == null || parsed.getFragment() != null) {
            throw IamException.unavailable("IAM_IDP_CONFIGURATION", "Invalid identity provider URL.");
        }
        return parsed;
    }

    public static String issuer(IamProperties props) {
        return props.get("keycloak-base-url", "http://localhost:8081").replaceAll("/+$", "") + "/realms/" + segment(props.get("keycloak-realm", "aresa"));
    }

    static void validateBase(IamProperties props) {
        try {
            URI base = URI.create(props.get("keycloak-base-url", "http://localhost:8081"));

            if(base.getHost() == null || base.getUserInfo() != null || base.getQuery() != null || base.getFragment() != null) {
                throw new IllegalArgumentException();
            }
            if(!"https".equals(base.getScheme()) && !("http".equals(base.getScheme()) && props.flag("allow-insecure-http", false))) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException e) {
            throw IamException.unavailable("IAM_IDP_CONFIGURATION", "Identity provider require a valid https base url.");
        }
    }

    private static IamException invalidResponse() {
        return new IamException(502, "IAM_IDP_INVALID_RESPONSE", "Identity provider returned an invalid response.", false);
    }

    private static IamException idTokenInvalid() {
        return new IamException(401, "IAM_ID_TOKEN_INVALID", "Identity token is invalid.", false);
    }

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
        String s = optional(m, key);
        if(s == null) {
            throw invalidResponse();
        }
        return s;
    }

    private static long positiveSeconds(Map<String, Object> value, String field) {
        Object raw = value.get(field);
        if(!(raw instanceof Number n) || n.longValue() < 1) {
            throw invalidResponse();
        }
        return n.longValue();
    }

    /** Restricts provider-supplied strings to a short, log-safe charset. */
    private static String safe(Object value) {
        if (!(value instanceof String s)) {
            return null;
        }
        String cleaned = s.replaceAll("[^A-Za-z0-9 _.:-]", "");
        return cleaned.length() > 120 ? cleaned.substring(0, 120) : cleaned;
    }
}


//package com.aresa.iam_service.keycloak;
//
//import com.aresa.iam_service.configuration.IamProperties;
//import com.aresa.iam_service.exception.IamException;
//import org.springframework.stereotype.Component;
//import org.springframework.security.oauth2.jwt.JwtDecoder;
//import tools.jackson.databind.ObjectMapper;
//import org.springframework.security.oauth2.jwt.Jwt;
//
//
//import java.net.URI;
//import java.net.URLDecoder;
//import java.net.http.HttpClient;
//import java.io.IOException;
//import java.net.http.HttpTimeoutException;
//import java.net.URLEncoder;
//import java.net.http.HttpRequest;
//import java.net.http.HttpResponse;
//import java.nio.charset.StandardCharsets;
//import java.time.DateTimeException;
//import java.util.*;
//import java.time.Duration;
//import java.time.Instant;
//import com.aresa.iam_service.port.IdentityProvider;
//
//import java.util.stream.Collectors;
//
//@Component
//public class KeyCloakIdentityProvider implements IdentityProvider {
//    private final IamProperties props;
//    private final ObjectMapper json;
//    private final JwtDecoder accessDecoder;
//    private final JwtDecoder idDecoder;
//    private final HttpClient http;
//    private volatile String adminToken;
//    private volatile Instant adminTokenUntil = Instant.EPOCH;
//
//    public KeyCloakIdentityProvider(IamProperties props, ObjectMapper json, JwtDecoder accessDecoder) {
//        this.props = props;
//        this.json = json;
//        this.accessDecoder = accessDecoder;
//
//        this.http = HttpClient.newBuilder().connectTimeout(props.duration("keycloak-connect-timeout", Duration.ofSeconds(3)))
//                .followRedirects(HttpClient.Redirect.NEVER).build();
//
//        this.idDecoder = KeycloakConfiguration.decoder(props, props.get("keycloak-client-id", "aresa-iam"));
//    }
//
//    private static String segment(String s) {
//        return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
//    }
//
//    public static String issuer(IamProperties props) {
//        return props.get("keycloak-base-url", "http://localhost:8081").replaceAll("/+$", "") + "/realms/" + segment(props.get("keycloak-realm", "aresa"));
//    }
//
//    static void validateBase(IamProperties props) {
//        try {
//            URI base = URI.create(props.get("keycloak-base-url", "http://localhost:8081"));
//
//            if(base.getHost() == null || base.getUserInfo() != null || base.getQuery() != null || base.getFragment() != null) {
//                throw new IllegalArgumentException();
//            }
//
//            if(!"http".equals(base.getScheme()) && !("https".equals(base.getScheme()) && props.flag("allow-insecure-http", false))) {
//                throw new IllegalArgumentException();
//            }
//        } catch (IllegalArgumentException e) {
//            throw IamException.unavailable("IAM_IDP_CONFIGURATION. ", "Identity provider require a valid https base url.");
//        }
//    }
//
//    private URI checked(String uri) {
//        validateBase(props);
//        URI parsed = URI.create(uri);
//        if(parsed.getUserInfo() != null || parsed.getHost() == null || parsed.getFragment() != null) {
//            throw IamException.unavailable("IAM_IDP_CONFIGURATION. ", "Invalid identity provider URL.");
//        }
//        return parsed;
//    }
//
//
//    // -----------------
//
//    // We use challenge to implement PKCE
//    // We use prompt=consent -> refreshToken will be sent back to client in each time.
//    // We use access_type=offline -> get the refreshToken
//    public URI authorizationUri(String redirect, String state, String nonce, String challenge, String provider, boolean reauth) {
//        Map<String, String> values = new LinkedHashMap<>();
//        values.put("client-id", props.get("keycloak-client-id", "aresa-iam"));
//        values.put("response-type", "code");
//        values.put("scope", "openid email profile");
//        values.put("redirect-uri", redirect);
//        values.put("state", state);
//        values.put("access_type", "offline");
//        values.put("prompt", "consent");
//        values.put("nonce", nonce);
//        values.put("code-challenge", challenge);
//        values.put("code-challenge-method", "S256"); // Use S256 to hash the code-verifier to receive code-challenge
//
//        if(provider != null && !provider.isBlank()) {
//            values.put("kc_idp_hint", provider);
//        }
//
//        if(reauth) {
//            values.put("prompt", "login");
//            values.put("max-age", 0);
//        }
//
//        return checked(issuer(props) + "/protocol/openid-connect/auth?" + form(values));
//    }
//
//    // code, client-id, client-secret, redirect, grant-type=authorization_code
//    // Need
//    public Tokens exchange(String code, String verifier, String redirect, String nonce) {
//        Map<String, String> body = clientForm();
//        body.put("code", code);
//        body.put("grant_type", "authorization_code");
//        body.put("redirect_uri", redirect);
//        body.put("code_verifier", verifier); // PKCE - Proof Key for Code Exchange
//
//        return tokens(parse(send("POST", tokenUrl(), form(body), "application/x-www-form-urlencoded", null, Set.of(200))), nonce, true);
//
//    }
//
//    public Tokens refresh(String refreshToken) {
//        Map<String, String> body = clientForm();
//        body.put("refresh_token", refreshToken);
//        body.put("grant_type", "refresh_token");
//
//        return tokens(parse(send("POST", tokenUrl(), form(body),
//                "application/x-www-urlencoder", null, Set.of(200))), null, false);
//
//        // Proceed if Google return Bad request due to using the invalid refreshToken
//    }
//
//
//    private Tokens tokens(Map<String, Object> value, String expectedNonce, boolean codeExchange) {
//        try {
//            if(!"Bearer".equalsIgnoreCase(required(value, "token_type"))) {
//                throw invalidResponse();
//            }
//            // Get the access token
//            String access = required(value, "access_token");
//            Jwt jwt = accessDecoder.decode(access);
//
//            String session = jwt.getClaimAsString("sid");
//
//            // If session or jwt are invalid.
//            if(session == null || session.isBlank() || jwt.getSubject() == null
//                || jwt.getSubject().isBlank() ) {
//                throw invalidResponse();
//            }
//
//            String idToken = optional(value, "id_token");
//            Jwt identityJwt = jwt;
//
//            // If it is proccessing to use authorization code to exchange tokens, then check
//            if(codeExchange && idToken == null) {
//                throw invalidResponse();
//            }
//
//            if(idToken != null) {
//                Jwt id = idDecoder.decode(idToken);
//                if(!jwt.getSubject().equals(id.getSubject()) || !jwt.getIssuer().equals(id.getIssuer())) {
//                    throw invalidResponse();
//                }
//
//                String idSession = id.getClaimAsString("sid");
//                if(idSession == null && !session.equals(idSession)) {
//                    throw invalidResponse();
//                }
//
//                String nonce = id.getClaimAsString("nonce");
//                if(codeExchange && (expectedNonce == null || !CryptoSupport.constantEquals(expectedNonce, nonce))) {
//                    throw invalidResponse();
//                }
//
//                String azp = id.getClaimAsString("azp");
//                if((id.getAudience().size() > 1 && azp == null)
//                    || (azp != null && !props.get("keycloak-client-id", "aresa-iam").equals(azp))) {
//
//                    throw invalidResponse();
//                }
//
//                identityJwt = jwt;
//            }
//
//            long expiry = positiveSeconds(value, "expires_in");
//            if(expiry < 1 || jwt.getExpiresAt() == null) {
//                throw invalidResponse();
//            }
//            expiry = Math.min(expiry, Duration.between(Instant.now(), jwt.getExpiresAt()).getSeconds());
//            if(expiry < 1) {
//                throw invalidResponse();
//            }
//
//            Instant authTime = identityJwt.getClaimAsInstant("auth_time");
//            Identity identity = new Identity(jwt.getIssuer().toString(), jwt.getSubject(), identityJwt.getClaimAsString("email"),
//                    Boolean.TRUE.equals(identityJwt.getClaimAsBoolean("email_verified")), identityJwt.getClaimAsString("name"), session, authTime);
//
//            return new Tokens(access, optional(value, "refresh_token"), idToken, expiry, identity);
//
//        } catch (IamException e) {
//            throw e;
//        } catch (Exception e) {
//            throw invalidResponse();
//        }
//
//    }
//
//    // Sign up withoput using email
//    public String createUser(String email, String password, String displayName, String operationId) {
//        Map<String, Object> body = new LinkedHashMap<>();
//        body.put("username", email);
//        body.put("email", email);
//        body.put("enable", true);
//        body.put("emailVerified", false);
//
//        body.put("attributes", Map.of("aresaOperationId", List.of(operationId)));
//        body.put("credentials", List.of(Map.of("type", "password", "temporary", false, "value", password)));
//
//        HttpResponse<String> response = send("POST", adminUrl("/users"), json.writeValueAsString(body),
//                "application/json", adminToken(), Set.of(201));
//
//        String location = response.headers().firstValue("Location").orElseThrow(KeyCloakIdentityProvider::invalidResponse);
//        try {
//            URI base = checked(adminUrl("/users/"));
//            URI raw = URI.create(location);
//            URI uri = base.resolve(raw).normalize();
//            String prefix = base.getRawPath();
//
//            if(!sameOrigin(base, uri) || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null
//                    || !uri.getRawPath().startsWith(prefix)) {
//                throw invalidResponse();
//            }
//            String id = URLDecoder.decode(uri.getRawPath().substring(prefix.length()), StandardCharsets.UTF_8);
//
//            if(id.isBlank() || id.contains("/") || id.equals(".") || id.equals("..")) {
//                throw invalidResponse();
//            }
//            return id;
//        } catch (IllegalArgumentException e) {
//            throw invalidResponse();
//        }
//    }
//
//    public void setPassword(String subject, String password) {
//
//    }
//
//    private void mutate(String method, String path, Object body) {
//        send(method, adminUrl(path), body == null ? null : json.writeValueAsString(body), "application/json", adminToken(), Set.of(200));
//    }
//
//    private synchronized String adminToken() {
//        if(adminToken != null && Instant.now().isBefore(adminTokenUntil)) {
//            return adminToken;
//        }
//
//        String client = props.get("keycloak-admin-client-id", "");
//        String secret = props.get("keycloak-admin-client-secret", "");
//
//        if(client.isEmpty() || client.isBlank() || secret.isEmpty() || secret.isBlank()) {
//            throw IamException.unavailable("IAM_IDP_CONFIGURATION. ", "Identity provider service account is not configured.");
//        }
//
//        Map<String, Object> value = parse(send("POST", tokenUrl(), form(Map.of("grant_type", "client_credentials","client_id", client, "client_secret", secret)), "application/x-www-form-urlencoded", null, Set.of(200)));
//
//        if(!"Bearer".equalsIgnoreCase(required(value, "token_type"))) {
//            throw invalidResponse();
//        }
//
//        String candidate = required(value, "access_token");
//        long seconds = positiveSeconds(value, "expires_in");
//
//        try {
//            adminTokenUntil = Instant.now().plusSeconds(Math.max(0, seconds - 15));
//        } catch (DateTimeException | ArithmeticException e) {
//            throw invalidResponse();
//        }
//        adminToken = candidate;
//        return adminToken;
//    }
//
//    private HttpResponse<String> send(String method, String url, String body, String contentType, String bearer, Set<Integer> expected) {
//        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(checked(url)).timeout(props.duration("keycloak-request-timeout", Duration.ofSeconds(5))).header("Accept", "application/json");
//
//        if(bearer != null) {
//            requestBuilder.header("Authorization", "Bearer " + bearer);
//        }
//        if(body != null) {
//            requestBuilder.header("Content-Type", contentType);
//            requestBuilder.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
//        }
//
//        HttpRequest request = requestBuilder.build();
//        try {
//            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
//
//            if (response.body().length() > 1_048_576) throw invalidResponse();
//
//            int code = response.statusCode();
//            if (expected.contains(code)) {
//                return response;
//            }
//
//            // If error occur when call internal, We will implement to map error codes.
//            //  404: Bad Request
//            //  401: Lack of invalid authorization information
//            //  403: Forbidden
//            //  409: Conflict
//            //  502: Bad Gateway : Receive an invalid response from the upstream server.
//            //  503: Service Unavailable : Server can not handle requests from the client (heavy traffic, maintained server).
//            if(code == 401 || code == 403) {
//                if(bearer != null) {
//                    adminToken = null;
//                    throw new IamException(503, "IAM_IDP_ACCESS_DENIED. ", "Identity provider service account authorization failed.", false);
//                }
//                throw new IamException(401, "IAM_IDP_AUTHENTICATION_FAILED. ", "Identity provider authentication failed.", false);
//            }
//
//            if(code == 400 && bearer == null) {
//                throw new IamException(401, "IAM_IDP_AUTHENTICATION_FAILED. ", "Authentication transaction is invalid or expired.", false);
//            }
//
//            if(code == 409) {
//                 throw IamException.conflict("IAM_IDENTITY_CONFLICT. ", "Identity conflicts with an existing account.");
//            }
//
//            if(code == 400) {
//                throw IamException.badRequest("IAM_IDP_POLICY_MISSING. ", "Identity provider rejected the requested change.");
//            }
//
//            if(code == 404) {
//                throw new IamException(502, "IAM_IDP_TARGET_MISSING. ", "Identity provider target is unavailable.", false);
//            }
//
//            throw new IamException(503, "IAM_IDP_UNAVAILABLE. ", "Identity provider is unavailable", false);
//
//        } catch (HttpTimeoutException e) {
//            throw new IamException(504, "IAM_IDP_TIMEOUT. ", "Identity provider outcome could not be confirmed.", false);
//        } catch (InterruptedException e) {
//            Thread.currentThread().interrupt();
//            throw new IamException(503, "IAM_IDP_INTERRUPTED. ", "Identity provider outcome could not be confirmed.", false);
//        } catch (IOException e) {
//            throw new IamException(503, "IAM_IDP_UNAVAILABLE. ", "Identity provider outcome could not be confirmed.", false);
//       }
//    }
//
//    @SuppressWarnings("unchecked")
//    private Map<String, Object> parse(HttpResponse<String> response) {
//        try {
//            return json.readValue(response.body(), Map.class);
//        } catch (Exception e) {
//            throw invalidResponse();
//        }
//    }
//
//    private static long positiveSeconds(Map<String, Object> value, String field) {
//        Object raw = value.get(field);
//        if(!(raw instanceof Number) || !raw.toString().matches("[0-9]+")) {
//            throw invalidResponse();
//        }
//
//        try {
//            long seconds = Long.parseLong(raw.toString());
//            if(seconds < 1) {
//                throw invalidResponse();
//            }
//            return seconds;
//        } catch (NumberFormatException e) {
//            throw invalidResponse();
//        }
//    }
//
//    private Map<String, String> clientForm() {
//        Map<String, String> body = new LinkedHashMap<>();
//        body.put("client-id", props.get("keycloak-client-id", "aresa-iam"));
//        String secret = props.get("keycloak-client-secret", "");
//
//        if(!secret.isEmpty() || !secret.isBlank()) {
//            body.put("client-secret", secret);
//        }
//        return body;
//    }
//
//    private static IamException invalidResponse() {
//        return new IamException(502, "IAM_IDP_INVALID_RESPONSE. ", "Identity provider returned an invalid response.", false);
//    }
//
//    //
//    private static String optional(Map<String, Object> m, String key) {
//        Object v = m.get(key);
//        if(v == null) {
//            return null;
//        }
//        if(!(v instanceof String s) || s.isBlank()) {
//            throw invalidResponse();
//        }
//        return s;
//    }
//
//    private static String required(Map<String, Object> m, String key) {
//        Object value = m.get(key);
//        String s = optional(m, key);
//        if(s == null) {
//            throw invalidResponse();
//        }
//        return s;
//    }
//
//    private static String requireAny(Map<?, ?> m, String key) {
//        Object v = m.get(key);
//        if(!(v instanceof String s) || s.isBlank()) {
//            throw invalidResponse();
//        }
//        return s;
//    }
//
//    private static String form(Map<String, String> values) {
//        return values.entrySet().stream().map(e -> segment(e.getKey()) + "=" + segment((String) e.getValue())).collect(Collectors.joining("&"));
//    }
//
//    private static int effectivePort(URI uri) {
//        return uri.getPort() >= 0 ? uri.getPort() : ("https".equals(uri.getScheme()) ? 443 : 80);
//    }
//
//    private static boolean sameOrigin(URI first, URI second) {
//        return Objects.equals(first.getScheme(), second.getScheme()) && first.getHost() != null && second.getHost() != null
//                && first.getHost().equalsIgnoreCase(second.getHost()) && effectivePort(first) == effectivePort(second);
//    }
//
//    private String tokenUrl() {
//        return issuer(props) + "/protocol/openid-connect/token";
//    }
//
//    private String adminUrl(String suffix) {
//        return props.get("keycloak-base-url", "http://localhost:8081").replaceAll("/+$", "") + "/admin/realms/" + segment(props.get("keycloak-realm", "aresa")) + suffix;
//    }
//
//
//
//
//
//
//}
