package com.example.oidcbff;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.oidcbff.domain.AppUserRepository;
import com.example.oidcbff.service.AppUserProvisioningService;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.session.MapSession;
import org.springframework.session.MapSessionRepository;
import org.springframework.session.SessionRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.util.UriComponentsBuilder;

@SpringBootTest(properties = {
        "management.health.redis.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:bff_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@Import(OidcBffDemoApplicationTests.TestBffConfig.class)
public class OidcBffDemoApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InMemoryAuthTxStore authTxStore;

    @Autowired
    private ClientRegistrationRepository clientRegistrationRepository;

    @Autowired
    private AppUserProvisioningService appUserProvisioningService;

    @Autowired
    private AppUserRepository appUserRepository;

    @BeforeEach
    void clearStores() {
        authTxStore.clear();
        appUserRepository.deleteAll();
    }

    static class InMemoryAuthTxStore {
        final Map<String, String> values = new ConcurrentHashMap<>();
        final Map<String, Duration> ttls = new ConcurrentHashMap<>();

        void clear() {
            values.clear();
            ttls.clear();
        }
    }

    @TestConfiguration
    public static class TestBffConfig {

        @Bean
        InMemoryAuthTxStore inMemoryAuthTxStore() {
            return new InMemoryAuthTxStore();
        }

        @Bean
        ClientRegistrationRepository clientRegistrationRepository() {
            ClientRegistration registration = ClientRegistration.withRegistrationId("keycloak")
                    .clientId("demo-bff-app")
                    .clientSecret("test-secret")
                    .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                    .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                    .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                    .scope("openid", "profile", "email")
                    .authorizationUri("https://keycloak.test/realms/demo/protocol/openid-connect/auth")
                    .tokenUri("https://keycloak.test/realms/demo/protocol/openid-connect/token")
                    .jwkSetUri("https://keycloak.test/realms/demo/protocol/openid-connect/certs")
                    .userInfoUri("https://keycloak.test/realms/demo/protocol/openid-connect/userinfo")
                    .userNameAttributeName("sub")
                    .providerConfigurationMetadata(Map.of(
                            "end_session_endpoint",
                            "https://keycloak.test/realms/demo/protocol/openid-connect/logout"))
                    .build();
            return new InMemoryClientRegistrationRepository(registration);
        }

        @Bean
        @Primary
        SessionRepository<MapSession> sessionRepository() {
            return new MapSessionRepository(new ConcurrentHashMap<>());
        }

        @Bean
        @Primary
        RedisConnectionFactory redisConnectionFactory() {
            return mock(RedisConnectionFactory.class);
        }

        @Bean
        @Primary
        @SuppressWarnings("unchecked")
        StringRedisTemplate stringRedisTemplate(InMemoryAuthTxStore store) {
            StringRedisTemplate template = mock(StringRedisTemplate.class);
            ValueOperations<String, String> valueOps = mock(ValueOperations.class);

            when(template.opsForValue()).thenReturn(valueOps);
            doAnswer(inv -> {
                String key = inv.getArgument(0);
                String val = inv.getArgument(1);
                Duration ttl = inv.getArgument(2);
                store.values.put(key, val);
                store.ttls.put(key, ttl);
                return null;
            }).when(valueOps).set(anyString(), anyString(), any(Duration.class));
            when(valueOps.get(anyString())).thenAnswer(inv -> store.values.get(inv.getArgument(0)));
            when(valueOps.getAndDelete(anyString())).thenAnswer(inv -> {
                String key = inv.getArgument(0);
                store.ttls.remove(key);
                return store.values.remove(key);
            });
            when(template.delete(anyString())).thenAnswer(inv -> {
                String key = inv.getArgument(0);
                store.ttls.remove(key);
                return store.values.remove(key) != null;
            });
            return template;
        }
    }

    @Test
    void actuatorHealthProbesArePublicAndUp() throws Exception {
        mockMvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void sessionEndpointReturnsUnauthenticatedAndEmitsXsrfTokenCookie() throws Exception {
        mockMvc.perform(get("/api/session"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false))
                .andExpect(jsonPath("$.loginUrl").value("/oauth2/authorization/keycloak"))
                .andExpect(cookie().exists("XSRF-TOKEN"));
    }

    @Test
    void meEndpointRedirectsBrowserAndReturns401ForJsonRequests() throws Exception {
        mockMvc.perform(get("/api/me").accept(MediaType.TEXT_HTML))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", containsString("/oauth2/authorization/keycloak")));

        mockMvc.perform(get("/api/me").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authorizationEndpointUsesPkceAndRedis5MinuteTxWithTempCookieAndNoAppSession() throws Exception {
        MvcResult result = mockMvc.perform(get("/oauth2/authorization/keycloak"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", allOf(
                        startsWith("https://keycloak.test/realms/demo/protocol/openid-connect/auth"),
                        containsString("code_challenge="),
                        containsString("code_challenge_method=S256"),
                        containsString("state="),
                        containsString("nonce="),
                        containsString("kc_idp_hint=google"),
                        not(containsString("client_secret"))
                )))
                .andReturn();

        List<String> setCookies = result.getResponse().getHeaders(HttpHeaders.SET_COOKIE);
        assertThat(setCookies)
                .anySatisfy(cookie -> assertThat(cookie)
                        .startsWith("OIDC_AUTH_TX=")
                        .contains("HttpOnly")
                        .contains("SameSite=Lax")
                        .contains("Max-Age=300"))
                .noneSatisfy(cookie -> assertThat(cookie).startsWith("APP_SESSION="));

        String txCookie = setCookies.stream()
                .filter(c -> c.startsWith("OIDC_AUTH_TX="))
                .findFirst()
                .orElseThrow();
        String txId = extractCookieValue(txCookie, "OIDC_AUTH_TX");
        String redisKey = "oidc:auth-tx:" + txId;

        assertThat(authTxStore.values).containsKey(redisKey);
        assertThat(authTxStore.ttls.get(redisKey)).isEqualTo(Duration.ofMinutes(5));

        String location = result.getResponse().getHeader(HttpHeaders.LOCATION);
        String stateParam = UriComponentsBuilder.fromUriString(location)
                .build()
                .getQueryParams()
                .getFirst("state");

        assertThat(authTxStore.values.get(redisKey))
                .contains("\"code_verifier\"")
                .contains(stateParam);
    }

    @Test
    void callbackWithoutTempCookieIsRejectedAsLoginCsrf() throws Exception {
        mockMvc.perform(get("/login/oauth2/code/keycloak")
                        .param("code", "fake-code")
                        .param("state", "fake-state"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "/?error=auth_failed"));
    }

    @Test
    void sessionAndMeEndpointsReturnVerifiedOidcIdentityAndRolesWithoutRawTokens() throws Exception {
        OidcIdToken provisionedIdToken = new OidcIdToken(
                "id-token-value",
                Instant.now(),
                Instant.now().plusSeconds(300),
                Map.of(
                        "sub", "user-123",
                        "email", "alice@example.com",
                        "email_verified", true,
                        "name", "Alice Nguyen",
                        "preferred_username", "alice",
                        "identity_provider", "google"
                ));
        appUserProvisioningService.provisionOrUpdate(new DefaultOidcUser(
                List.of(new SimpleGrantedAuthority("OIDC_USER")),
                provisionedIdToken));

        ClientRegistration keycloak = clientRegistrationRepository.findByRegistrationId("keycloak");
        var oidc = oidcLogin()
                .clientRegistration(keycloak)
                .authorities(
                        new SimpleGrantedAuthority("OIDC_USER"),
                        new SimpleGrantedAuthority("ROLE_ADMIN"))
                .idToken(token -> token
                        .subject("user-123")
                        .claim("email", "alice@example.com")
                        .claim("name", "Alice Nguyen")
                        .claim("email_verified", true));

        mockMvc.perform(get("/api/session").with(oidc))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.subject").value("user-123"))
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.name").value("Alice Nguyen"))
                .andExpect(jsonPath("$.appUserId", notNullValue()))
                .andExpect(jsonPath("$.identityProvider").value("google"))
                .andExpect(jsonPath("$.roles", hasItem("ROLE_ADMIN")))
                .andExpect(jsonPath("$.csrfHeaderName").value("X-XSRF-TOKEN"))
                .andExpect(jsonPath("$.csrfParameterName").value("_csrf"))
                .andExpect(jsonPath("$.csrfToken", notNullValue()))
                .andExpect(jsonPath("$.hasAccessToken").value(false))
                .andExpect(jsonPath("$.hasRefreshToken").value(false))
                .andExpect(jsonPath("$.accessToken").doesNotExist())
                .andExpect(jsonPath("$.refreshToken").doesNotExist());

        mockMvc.perform(get("/api/me").with(oidc))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.subject").value("user-123"))
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.appUserId", notNullValue()))
                .andExpect(jsonPath("$.identityProvider").value("google"))
                .andExpect(jsonPath("$.roles", hasItem("ROLE_ADMIN")))
                .andExpect(jsonPath("$.authorities", hasItem("ROLE_ADMIN")))
                .andExpect(jsonPath("$.idTokenClaims.sub").value("user-123"))
                .andExpect(jsonPath("$.accessToken").doesNotExist())
                .andExpect(jsonPath("$.refreshToken").doesNotExist());
    }

    @Test
    void csrfEnforcedOnPostAndLogoutClearsCookiesAndRedirectsToKeycloak() throws Exception {
        ClientRegistration keycloak = clientRegistrationRepository.findByRegistrationId("keycloak");
        var oidc = oidcLogin()
                .clientRegistration(keycloak)
                .idToken(token -> token.subject("user-123"));

        mockMvc.perform(post("/api/token/refresh").with(oidc))
                .andExpect(status().isForbidden());

        MvcResult logoutResult = mockMvc.perform(post("/logout").with(oidc).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(header().string("Location",
                        startsWith("https://keycloak.test/realms/demo/protocol/openid-connect/logout")))
                .andReturn();

        List<String> setCookies = logoutResult.getResponse().getHeaders(HttpHeaders.SET_COOKIE);
        assertThat(setCookies)
                .anySatisfy(c -> assertThat(c).startsWith("APP_SESSION=").contains("Max-Age=0"))
                .anySatisfy(c -> assertThat(c).startsWith("OIDC_AUTH_TX=").contains("Max-Age=0"))
                .anySatisfy(c -> assertThat(c).startsWith("XSRF-TOKEN=").contains("Max-Age=0"));
    }

    private static String extractCookieValue(String setCookieHeader, String cookieName) {
        String prefix = cookieName + "=";
        int start = setCookieHeader.indexOf(prefix) + prefix.length();
        int end = setCookieHeader.indexOf(';', start);
        return end > 0 ? setCookieHeader.substring(start, end) : setCookieHeader.substring(start);
    }
}
