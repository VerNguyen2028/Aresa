package com.example.oidcbff.security;

import com.example.oidcbff.config.BffProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;
import org.springframework.web.util.WebUtils;
import tools.jackson.databind.ObjectMapper;

/**
 * Stores OAuth2/OIDC login transactions (state, nonce, PKCE code_verifier) in Redis with a short TTL
 * and binds each transaction to an HttpOnly, SameSite=Lax temporary browser cookie to mitigate Login CSRF
 * and support horizontal scaling across multiple AKS pods.
 */
@Component
public class RedisOAuth2AuthorizationRequestRepository
        implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

    private static final int TX_ID_BYTE_LENGTH = 32;

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final BffProperties bffProperties;
    private final SecureRandom secureRandom = new SecureRandom();

    public RedisOAuth2AuthorizationRequestRepository(
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            BffProperties bffProperties) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.bffProperties = bffProperties;
    }

    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
        Assert.notNull(request, "request cannot be null");
        String txId = resolveTxId(request);
        if (!StringUtils.hasText(txId)) {
            return null;
        }
        String json = redisTemplate.opsForValue().get(redisKey(txId));
        return deserializeAndValidateState(json, request);
    }

    @Override
    public void saveAuthorizationRequest(
            OAuth2AuthorizationRequest authorizationRequest,
            HttpServletRequest request,
            HttpServletResponse response) {
        Assert.notNull(request, "request cannot be null");
        Assert.notNull(response, "response cannot be null");

        if (authorizationRequest == null) {
            String existingTxId = resolveTxId(request);
            if (StringUtils.hasText(existingTxId)) {
                redisTemplate.delete(redisKey(existingTxId));
            }
            expireTempCookie(response);
            return;
        }

        String txId = generateTxId();
        Duration ttl = bffProperties.authTx().ttl();
        String json = objectMapper.writeValueAsString(StoredAuthRequest.from(authorizationRequest));
        redisTemplate.opsForValue().set(redisKey(txId), json, ttl);

        ResponseCookie cookie = buildTempCookie(txId, ttl);
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(
            HttpServletRequest request,
            HttpServletResponse response) {
        Assert.notNull(request, "request cannot be null");
        Assert.notNull(response, "response cannot be null");

        String txId = resolveTxId(request);
        expireTempCookie(response);

        if (!StringUtils.hasText(txId)) {
            return null;
        }

        // Atomic get-and-delete ensures the login transaction is strictly one-time-use (anti-replay).
        String json = redisTemplate.opsForValue().getAndDelete(redisKey(txId));
        OAuth2AuthorizationRequest authRequest = deserializeAndValidateState(json, request);
        if (authRequest != null) {
            Object entry = authRequest.getAttribute("aresa_entry");
            if (entry instanceof String s && StringUtils.hasText(s)) {
                request.setAttribute("aresa_entry", s);
            }
            Object next = authRequest.getAttribute("aresa_next");
            if (next instanceof String s && StringUtils.hasText(s)) {
                request.setAttribute("aresa_next", s);
            }
        }
        return authRequest;
    }

    private OAuth2AuthorizationRequest deserializeAndValidateState(String json, HttpServletRequest request) {
        if (!StringUtils.hasText(json)) {
            return null;
        }

        final StoredAuthRequest stored;
        try {
            stored = objectMapper.readValue(json, StoredAuthRequest.class);
        } catch (RuntimeException ex) {
            return null;
        }

        if (stored == null) {
            return null;
        }

        String callbackState = request.getParameter("state");
        if (StringUtils.hasText(callbackState) && !Objects.equals(callbackState, stored.state())) {
            return null;
        }

        return stored.toAuthorizationRequest();
    }

    private String resolveTxId(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, bffProperties.authTx().cookieName());
        return cookie != null ? cookie.getValue() : null;
    }

    private String redisKey(String txId) {
        return bffProperties.authTx().redisKeyPrefix() + txId;
    }

    private void expireTempCookie(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, buildTempCookie("", Duration.ZERO).toString());
    }

    private ResponseCookie buildTempCookie(String value, Duration maxAge) {
        return ResponseCookie.from(bffProperties.authTx().cookieName(), value)
                .httpOnly(true)
                .secure(bffProperties.cookie().secure())
                .sameSite(bffProperties.cookie().sameSite())
                .path("/")
                .maxAge(maxAge)
                .build();
    }

    private String generateTxId() {
        byte[] bytes = new byte[TX_ID_BYTE_LENGTH];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    record StoredAuthRequest(
            String authorizationUri,
            String clientId,
            String redirectUri,
            Set<String> scopes,
            String state,
            Map<String, Object> additionalParameters,
            Map<String, Object> attributes,
            String authorizationRequestUri) {

        static StoredAuthRequest from(OAuth2AuthorizationRequest authRequest) {
            return new StoredAuthRequest(
                    authRequest.getAuthorizationUri(),
                    authRequest.getClientId(),
                    authRequest.getRedirectUri(),
                    new LinkedHashSet<>(authRequest.getScopes()),
                    authRequest.getState(),
                    new LinkedHashMap<>(authRequest.getAdditionalParameters()),
                    new LinkedHashMap<>(authRequest.getAttributes()),
                    authRequest.getAuthorizationRequestUri()
            );
        }

        OAuth2AuthorizationRequest toAuthorizationRequest() {
            return OAuth2AuthorizationRequest.authorizationCode()
                    .authorizationUri(authorizationUri)
                    .clientId(clientId)
                    .redirectUri(redirectUri)
                    .scopes(scopes != null ? scopes : Collections.emptySet())
                    .state(state)
                    .additionalParameters(additionalParameters != null ? additionalParameters : Collections.emptyMap())
                    .attributes(attributes != null ? attributes : Collections.emptyMap())
                    .authorizationRequestUri(authorizationRequestUri)
                    .build();
        }
    }
}
