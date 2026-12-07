package com.example.oidcbff.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.oidcbff.config.BffProperties;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.PkceParameterNames;
import org.springframework.security.oauth2.core.oidc.endpoint.OidcParameterNames;
import tools.jackson.databind.ObjectMapper;

class RedisOAuth2AuthorizationRequestRepositoryTest {

    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> valueOperations;
    private Map<String, String> redisStore;
    private Map<String, Duration> redisTtls;
    private BffProperties bffProperties;
    private RedisOAuth2AuthorizationRequestRepository repository;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        redisStore = new ConcurrentHashMap<>();
        redisTtls = new ConcurrentHashMap<>();
        redisTemplate = mock(StringRedisTemplate.class);
        valueOperations = mock(ValueOperations.class);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().doAnswer(inv -> {
            String key = inv.getArgument(0);
            String val = inv.getArgument(1);
            Duration ttl = inv.getArgument(2);
            redisStore.put(key, val);
            redisTtls.put(key, ttl);
            return null;
        }).when(valueOperations).set(anyString(), anyString(), any(Duration.class));
        lenient().when(valueOperations.get(anyString())).thenAnswer(inv -> redisStore.get(inv.getArgument(0)));
        lenient().when(valueOperations.getAndDelete(anyString())).thenAnswer(inv -> {
            String key = inv.getArgument(0);
            redisTtls.remove(key);
            return redisStore.remove(key);
        });
        lenient().when(redisTemplate.delete(anyString())).thenAnswer(inv -> {
            String key = inv.getArgument(0);
            redisTtls.remove(key);
            return redisStore.remove(key) != null;
        });

        bffProperties = new BffProperties(
                new BffProperties.Keycloak("google"),
                new BffProperties.AuthTx("OIDC_AUTH_TX", Duration.ofMinutes(5), "oidc:auth-tx:"),
                new BffProperties.Cookie(true, "Lax"),
                new BffProperties.Downstream("")
        );
        repository = new RedisOAuth2AuthorizationRequestRepository(
                redisTemplate,
                new ObjectMapper(),
                bffProperties);
    }

    @Test
    void saveStoresRequestInRedisWith5MinuteTtlAndSetsHttpOnlySameSiteTempCookie() {
        OAuth2AuthorizationRequest authRequest = sampleAuthRequest("state-123", "verifier-abc", "nonce-xyz");
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        repository.saveAuthorizationRequest(authRequest, request, response);

        List<String> setCookies = response.getHeaders(HttpHeaders.SET_COOKIE);
        assertThat(setCookies).hasSize(1);
        String cookieHeader = setCookies.get(0);
        assertThat(cookieHeader)
                .startsWith("OIDC_AUTH_TX=")
                .contains("HttpOnly")
                .contains("Secure")
                .contains("SameSite=Lax")
                .contains("Max-Age=300")
                .contains("Path=/");

        String txId = extractCookieValue(cookieHeader, "OIDC_AUTH_TX");
        String redisKey = "oidc:auth-tx:" + txId;
        assertThat(redisStore).containsKey(redisKey);
        assertThat(redisTtls.get(redisKey)).isEqualTo(Duration.ofMinutes(5));
        assertThat(redisStore.get(redisKey))
                .contains("verifier-abc")
                .contains("state-123")
                .contains("nonce-xyz");
    }

    @Test
    void loadAndRemovePreservePkceAndNonceAndEnforceOneTimeUse() {
        OAuth2AuthorizationRequest original = sampleAuthRequest("state-123", "verifier-abc", "nonce-xyz");
        MockHttpServletRequest saveRequest = new MockHttpServletRequest();
        MockHttpServletResponse saveResponse = new MockHttpServletResponse();
        repository.saveAuthorizationRequest(original, saveRequest, saveResponse);
        String txId = extractCookieValue(saveResponse.getHeader(HttpHeaders.SET_COOKIE), "OIDC_AUTH_TX");

        MockHttpServletRequest callbackRequest = new MockHttpServletRequest();
        callbackRequest.setParameter("state", "state-123");
        callbackRequest.setCookies(new Cookie("OIDC_AUTH_TX", txId));

        OAuth2AuthorizationRequest loaded = repository.loadAuthorizationRequest(callbackRequest);
        assertThat(loaded).isNotNull();
        assertThat(loaded.getState()).isEqualTo("state-123");
        assertThat(loaded.<String>getAttribute(PkceParameterNames.CODE_VERIFIER)).isEqualTo("verifier-abc");
        assertThat(loaded.<String>getAttribute(OidcParameterNames.NONCE)).isEqualTo("nonce-xyz");
        assertThat(loaded.getAdditionalParameters()).containsEntry(PkceParameterNames.CODE_CHALLENGE_METHOD, "S256");

        MockHttpServletResponse removeResponse = new MockHttpServletResponse();
        OAuth2AuthorizationRequest removed = repository.removeAuthorizationRequest(callbackRequest, removeResponse);
        assertThat(removed).isNotNull();
        assertThat(removed.<String>getAttribute(PkceParameterNames.CODE_VERIFIER)).isEqualTo("verifier-abc");
        assertThat(removeResponse.getHeader(HttpHeaders.SET_COOKIE))
                .contains("OIDC_AUTH_TX=")
                .contains("Max-Age=0");
        assertThat(redisStore).isEmpty();

        // Replay attempt with the same cookie must return null because GETDEL already consumed it.
        MockHttpServletResponse replayResponse = new MockHttpServletResponse();
        assertThat(repository.removeAuthorizationRequest(callbackRequest, replayResponse)).isNull();
    }

    @Test
    void rejectsMissingTempCookieOrMismatchedStateAgainstLoginCsrf() {
        OAuth2AuthorizationRequest original = sampleAuthRequest("expected-state", "verifier-abc", "nonce-xyz");
        MockHttpServletRequest saveRequest = new MockHttpServletRequest();
        MockHttpServletResponse saveResponse = new MockHttpServletResponse();
        repository.saveAuthorizationRequest(original, saveRequest, saveResponse);
        String txId = extractCookieValue(saveResponse.getHeader(HttpHeaders.SET_COOKIE), "OIDC_AUTH_TX");

        // Case 1: Missing temp cookie (victim clicked attacker's callback link)
        MockHttpServletRequest noCookieReq = new MockHttpServletRequest();
        noCookieReq.setParameter("state", "expected-state");
        assertThat(repository.loadAuthorizationRequest(noCookieReq)).isNull();
        assertThat(repository.removeAuthorizationRequest(noCookieReq, new MockHttpServletResponse())).isNull();
        verify(valueOperations, never()).getAndDelete(anyString());

        // Case 2: Mismatched state parameter
        MockHttpServletRequest wrongStateReq = new MockHttpServletRequest();
        wrongStateReq.setCookies(new Cookie("OIDC_AUTH_TX", txId));
        wrongStateReq.setParameter("state", "tampered-state");
        assertThat(repository.loadAuthorizationRequest(wrongStateReq)).isNull();
        assertThat(repository.removeAuthorizationRequest(wrongStateReq, new MockHttpServletResponse())).isNull();
    }

    @Test
    void saveNullDeletesExistingTransactionAndExpiresCookie() {
        OAuth2AuthorizationRequest original = sampleAuthRequest("state-123", "verifier-abc", "nonce-xyz");
        MockHttpServletResponse saveResponse = new MockHttpServletResponse();
        repository.saveAuthorizationRequest(original, new MockHttpServletRequest(), saveResponse);
        String txId = extractCookieValue(saveResponse.getHeader(HttpHeaders.SET_COOKIE), "OIDC_AUTH_TX");

        MockHttpServletRequest clearRequest = new MockHttpServletRequest();
        clearRequest.setCookies(new Cookie("OIDC_AUTH_TX", txId));
        MockHttpServletResponse clearResponse = new MockHttpServletResponse();

        repository.saveAuthorizationRequest(null, clearRequest, clearResponse);

        assertThat(redisStore).isEmpty();
        assertThat(clearResponse.getHeader(HttpHeaders.SET_COOKIE))
                .contains("OIDC_AUTH_TX=")
                .contains("Max-Age=0");
    }

    @Test
    void handlesCorruptRedisJsonGracefully() {
        redisStore.put("oidc:auth-tx:bad-tx", "{not-valid-json");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("OIDC_AUTH_TX", "bad-tx"));

        assertThat(repository.loadAuthorizationRequest(request)).isNull();
        assertThat(repository.removeAuthorizationRequest(request, new MockHttpServletResponse())).isNull();
    }

    private static OAuth2AuthorizationRequest sampleAuthRequest(String state, String codeVerifier, String nonce) {
        return OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri("https://keycloak.test/realms/demo/protocol/openid-connect/auth")
                .clientId("demo-bff-app")
                .redirectUri("http://localhost:8081/login/oauth2/code/keycloak")
                .scope("openid", "profile", "email")
                .state(state)
                .additionalParameters(Map.of(
                        PkceParameterNames.CODE_CHALLENGE, "hashed-challenge",
                        PkceParameterNames.CODE_CHALLENGE_METHOD, "S256",
                        OidcParameterNames.NONCE, "hashed-nonce",
                        "kc_idp_hint", "google"
                ))
                .attributes(Map.of(
                        PkceParameterNames.CODE_VERIFIER, codeVerifier,
                        OidcParameterNames.NONCE, nonce,
                        "registration_id", "keycloak"
                ))
                .authorizationRequestUri("https://keycloak.test/realms/demo/protocol/openid-connect/auth?state=" + state)
                .build();
    }

    private static String extractCookieValue(String setCookieHeader, String cookieName) {
        String prefix = cookieName + "=";
        int start = setCookieHeader.indexOf(prefix) + prefix.length();
        int end = setCookieHeader.indexOf(';', start);
        return end > 0 ? setCookieHeader.substring(start, end) : setCookieHeader.substring(start);
    }
}
