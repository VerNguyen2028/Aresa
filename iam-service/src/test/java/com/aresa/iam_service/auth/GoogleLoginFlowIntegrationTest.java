package com.aresa.iam_service.auth;

import com.aresa.iam_service.port.IdentityProvider;
import com.aresa.iam_service.service.AccountProvisioningService;
import com.aresa.iam_service.support.IntegrationTestSupport;
import com.aresa.iam_service.support.StubKeycloak;
import com.aresa.iam_service.support.StubKeycloak.Scenario;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class GoogleLoginFlowIntegrationTest extends IntegrationTestSupport {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired AccountProvisioningService provisioning;

    private record Started(URI authorizationUrl, Map<String, String> params, Cookie txCookie) {
        String state() { return params.get("state"); }
    }

    @AfterEach
    void reset() {
        KEYCLOAK.scenario(Scenario.NORMAL);
    }

    // ------------------------------------------------------------------ happy path

    @Test
    void fullGoogleLoginIssuesHttpOnlyCookieAndProvisionsAccount() throws Exception {
        String subject = UUID.randomUUID().toString();
        Started started = start();

        // Phase A: redirect to Keycloak with state/PKCE/nonce, Google hint, and no client secret.
        assertThat(started.authorizationUrl().toString()).startsWith(KEYCLOAK.issuer() + "/protocol/openid-connect/auth?");
        assertThat(started.params()).containsEntry("client_id", StubKeycloak.CLIENT_ID)
                .containsEntry("response_type", "code")
                .containsEntry("scope", "openid profile email")
                .containsEntry("redirect_uri", CALLBACK_URI)
                .containsEntry("code_challenge_method", "S256")
                .containsEntry("kc_idp_hint", "google")
                .containsKeys("state", "nonce", "code_challenge")
                .doesNotContainKeys("client_secret", "code_verifier");
        // The transaction is persisted server-side; state is stored hashed only.
        assertThat(jdbc.queryForObject("SELECT count(*) FROM iam.oidc_transaction WHERE state_hash = encode(sha256(?::bytea), 'hex')",
                Integer.class, started.state())).isEqualTo(1);

        MockHttpServletResponse callback = callback(started, KEYCLOAK.authorize(started.authorizationUrl(), subject, "user@example.com"));

        // Phase E: redirect to frontend with the HttpOnly app cookie; no token in URL.
        assertThat(callback.getStatus()).isEqualTo(302);
        assertThat(callback.getHeader("Location")).isEqualTo(FRONTEND_URL);
        String setCookie = authSetCookie(callback);
        assertThat(setCookie).contains("HttpOnly", "Secure", "SameSite=Lax", "Path=/", "Max-Age=");
        assertThat(callback.getHeaders("Set-Cookie")).anyMatch(h -> h.startsWith(started.txCookie().getName() + "=;") && h.contains("Max-Age=0"));
        assertThat(callback.getContentAsString()).isEmpty();

        // Account linked by (issuer, subject) with the default role, onboarding/policy pending.
        Map<String, Object> account = jdbc.queryForMap("SELECT * FROM iam.account WHERE issuer = ? AND subject = ?", KEYCLOAK.issuer(), subject);
        assertThat(account.get("status")).isEqualTo("ACTIVE");
        assertThat(account.get("onboarding_complete")).isEqualTo(false);
        assertThat(account.get("policy_version")).isNull();
        assertThat(jdbc.queryForList("SELECT role FROM iam.account_role WHERE account_id = ?", String.class, account.get("id")))
                .containsExactly("USER");
        assertThat(jdbc.queryForObject("SELECT status FROM iam.oidc_transaction WHERE state_hash = encode(sha256(?::bytea), 'hex')",
                String.class, started.state())).isEqualTo("CONSUMED");

        // Cookie authenticates subsequent requests.
        mvc.perform(get("/api/v1/auth/session").secure(true).cookie(authCookie(setCookie)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(account.get("id")))
                .andExpect(jsonPath("$.roles[0]").value("USER"))
                .andExpect(jsonPath("$.policyAcceptanceRequired").value(true));
    }

    @Test
    void googleLoginRequiresPriorRegistration() throws Exception {
        String subject = UUID.randomUUID().toString();
        Started first = start("google");
        assertError(callback(first, KEYCLOAK.authorize(first.authorizationUrl(), subject, "qa@example.com")),
                "AUTH_GOOGLE_REGISTRATION_REQUIRED");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM iam.account WHERE subject = ?", Integer.class, subject))
                .isZero();

        login(subject);
        Started later = start("google");
        MockHttpServletResponse response = callback(later,
                KEYCLOAK.authorize(later.authorizationUrl(), subject, "qa@example.com"));
        assertThat(authSetCookie(response)).contains("HttpOnly");
    }

    @Test
    void returningUserKeepsAccountAndExistingRoles() throws Exception {
        String subject = UUID.randomUUID().toString();
        login(subject);
        String accountId = jdbc.queryForObject("SELECT id FROM iam.account WHERE subject = ?", String.class, subject);
        jdbc.update("INSERT INTO iam.account_role (account_id, role) VALUES (?, 'ADMIN')", accountId);

        login(subject);

        assertThat(jdbc.queryForObject("SELECT count(*) FROM iam.account WHERE subject = ?", Integer.class, subject)).isEqualTo(1);
        assertThat(jdbc.queryForList("SELECT role FROM iam.account_role WHERE account_id = ? ORDER BY role", String.class, accountId))
                .containsExactly("ADMIN", "USER");
    }

    @Test
    void concurrentProvisioningCreatesSingleAccount() throws Exception {
        String subject = UUID.randomUUID().toString();
        IdentityProvider.Identity identity = new IdentityProvider.Identity(KEYCLOAK.issuer(), subject, "c@example.com", true, "C", "sid", null, null);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Callable<String>> calls = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                calls.add(() -> provisioning.provision(identity).account().id());
            }
            List<String> ids = new ArrayList<>();
            for (Future<String> f : pool.invokeAll(calls)) {
                ids.add(f.get());
            }
            assertThat(ids).allMatch(ids.get(0)::equals);
        } finally {
            pool.shutdownNow();
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM iam.account WHERE subject = ?", Integer.class, subject)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM iam.account_role r JOIN iam.account a ON a.id = r.account_id WHERE a.subject = ?",
                Integer.class, subject)).isEqualTo(1);
    }

    // ------------------------------------------------------------------ state / transaction errors

    @Test
    void twoTabsCanCompleteIndependentTransactions() throws Exception {
        Started first = start();
        Started second = start();
        assertThat(first.txCookie().getName()).isNotEqualTo(second.txCookie().getName());
        String code = KEYCLOAK.authorize(first.authorizationUrl(), UUID.randomUUID().toString(), "first@example.com");
        var result = mvc.perform(get("/api/v1/auth/google/callback").secure(true).cookie(first.txCookie(), second.txCookie())
                .param("code", code).param("state", first.state())).andReturn().getResponse();
        assertThat(result.getHeader("Location")).isEqualTo(FRONTEND_URL);
        assertThat(result.getHeaders("Set-Cookie")).noneMatch(header -> header.startsWith(second.txCookie().getName() + "="));
        assertThat(callback(second, KEYCLOAK.authorize(second.authorizationUrl(), UUID.randomUUID().toString(), "second@example.com"))
                .getHeader("Location")).isEqualTo(FRONTEND_URL);
    }

    @Test
    void replayedCallbackIsRejected() throws Exception {
        Started started = start();
        String code = KEYCLOAK.authorize(started.authorizationUrl(), UUID.randomUUID().toString(), "r@example.com");
        assertThat(callback(started, code).getHeader("Location")).isEqualTo(FRONTEND_URL);

        MockHttpServletResponse replay = callback(started, code);
        assertError(replay, "AUTH_REPLAYED");
    }

    @Test
    void missingBrowserBindingCookieIsRejected() throws Exception {
        Started started = start();
        String code = KEYCLOAK.authorize(started.authorizationUrl(), UUID.randomUUID().toString(), "x@example.com");
        MockHttpServletResponse response = mvc.perform(get("/api/v1/auth/google/callback").secure(true)
                .param("code", code).param("state", started.state())).andReturn().getResponse();
        assertError(response, "AUTH_STATE_INVALID");
    }

    @Test
    void unknownOrMissingStateIsRejected() throws Exception {
        Started started = start();
        assertError(mvc.perform(get("/api/v1/auth/google/callback").secure(true).cookie(started.txCookie())
                .param("code", "c").param("state", "forged-state")).andReturn().getResponse(), "AUTH_STATE_INVALID");
        assertError(mvc.perform(get("/api/v1/auth/google/callback").secure(true).cookie(started.txCookie())
                .param("code", "c")).andReturn().getResponse(), "AUTH_STATE_INVALID");
    }

    @Test
    void expiredTransactionIsRejected() throws Exception {
        Started started = start();
        String code = KEYCLOAK.authorize(started.authorizationUrl(), UUID.randomUUID().toString(), "e@example.com");
        jdbc.update("UPDATE iam.oidc_transaction SET created_at = now() - interval '20 minutes', expires_at = now() - interval '1 minute' "
                + "WHERE state_hash = encode(sha256(?::bytea), 'hex')", started.state());
        assertError(mvc.perform(get("/api/v1/auth/google/callback").secure(true)
                .param("code", code).param("state", started.state())).andReturn().getResponse(), "AUTH_TRANSACTION_EXPIRED");
    }

    @Test
    void userCancellationAndProviderErrorsAreMapped() throws Exception {
        Started cancelled = start();
        assertError(mvc.perform(get("/api/v1/auth/google/callback").secure(true).cookie(cancelled.txCookie())
                .param("error", "access_denied").param("state", cancelled.state())).andReturn().getResponse(), "AUTH_CANCELLED");
        assertThat(jdbc.queryForObject("SELECT status FROM iam.oidc_transaction WHERE state_hash = encode(sha256(?::bytea), 'hex')",
                String.class, cancelled.state())).isEqualTo("FAILED");

        Started failed = start();
        assertError(mvc.perform(get("/api/v1/auth/google/callback").secure(true).cookie(failed.txCookie())
                .param("error", "temporarily_unavailable").param("state", failed.state())).andReturn().getResponse(), "AUTH_PROVIDER_ERROR");
    }

    // ------------------------------------------------------------------ token endpoint / ID token errors

    @Test
    void invalidAuthorizationCodeIsRejected() throws Exception {
        Started started = start();
        assertError(callback(started, "not-a-real-code"), "AUTH_CODE_INVALID");
    }

    @Test
    void pkceVerifierMismatchIsRejected() throws Exception {
        Started started = start();
        String code = KEYCLOAK.authorize(started.authorizationUrl(), UUID.randomUUID().toString(), "p@example.com");
        jdbc.update("UPDATE iam.oidc_transaction SET code_verifier = ? WHERE state_hash = encode(sha256(?::bytea), 'hex')",
                "tampered-verifier-tampered-verifier-tampered-verifier", started.state());
        assertError(callback(started, code), "AUTH_PKCE_FAILED");
    }

    @Test
    void tokenEndpointFailureIsReported() throws Exception {
        KEYCLOAK.scenario(Scenario.SERVER_ERROR);
        Started started = start();
        assertError(callback(started, KEYCLOAK.authorize(started.authorizationUrl(), UUID.randomUUID().toString(), "t@example.com")),
                "AUTH_TOKEN_ENDPOINT_ERROR");
    }

    @Test
    void invalidIdTokensAreRejected() throws Exception {
        for (Scenario scenario : List.of(Scenario.BAD_SIGNATURE, Scenario.WRONG_AUDIENCE, Scenario.EXPIRED,
                Scenario.WRONG_NONCE, Scenario.ACCESS_TOKEN_AS_ID_TOKEN)) {
            KEYCLOAK.scenario(scenario);
            String subject = UUID.randomUUID().toString();
            Started started = start();
            MockHttpServletResponse response = callback(started, KEYCLOAK.authorize(started.authorizationUrl(), subject, "i@example.com"));
            assertError(response, "AUTH_ID_TOKEN_INVALID");
            assertThat(jdbc.queryForObject("SELECT count(*) FROM iam.account WHERE subject = ?", Integer.class, subject))
                    .as(scenario.name()).isZero();
        }
    }

    @Test
    void disabledAccountCannotLogIn() throws Exception {
        String subject = UUID.randomUUID().toString();
        String cookie = login(subject);
        jdbc.update("UPDATE iam.account SET status = 'LOCKED' WHERE subject = ?", subject);

        // Existing session is cut off immediately...
        mvc.perform(get("/api/v1/auth/session").secure(true).cookie(authCookie(cookie))).andExpect(status().isUnauthorized());
        // ...and a new login is refused.
        Started started = start();
        assertError(callback(started, KEYCLOAK.authorize(started.authorizationUrl(), subject, "d@example.com")), "AUTH_ACCOUNT_DISABLED");
    }

    // ------------------------------------------------------------------ authenticated endpoints, CSRF and logout

    @Test
    void sessionEndpointRequiresValidCookie() throws Exception {
        mvc.perform(get("/api/v1/auth/session").secure(true)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/session").secure(true).cookie(new Cookie("ARESA_AUTH", "forged.jwt.value")))
                .andExpect(status().isUnauthorized());

        String token = authCookie(login(UUID.randomUUID().toString())).getValue();
        String tampered = token.substring(0, token.length() - 4) + (token.endsWith("AAAA") ? "BBBB" : "AAAA");
        mvc.perform(get("/api/v1/auth/session").secure(true).cookie(new Cookie("ARESA_AUTH", tampered)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRequiresCsrfRevokesSessionAndClearsCookie() throws Exception {
        Cookie auth = authCookie(login(UUID.randomUUID().toString()));

        // Without CSRF token: rejected.
        mvc.perform(post("/api/v1/auth/logout").secure(true).cookie(auth)).andExpect(status().isForbidden());

        MvcResult csrf = mvc.perform(get("/api/v1/auth/csrf").secure(true)).andExpect(status().isOk()).andReturn();
        Cookie xsrfCookie = csrf.getResponse().getCookie("XSRF-TOKEN");
        assertThat(xsrfCookie).isNotNull();
        String token = com.jayway.jsonpath.JsonPath.read(csrf.getResponse().getContentAsString(), "$.token");

        MockHttpServletResponse logout = mvc.perform(post("/api/v1/auth/logout").secure(true)
                        .cookie(auth, xsrfCookie).header("X-XSRF-TOKEN", token))
                .andExpect(status().isNoContent()).andReturn().getResponse();
        assertThat(logout.getHeaders("Set-Cookie")).anyMatch(h -> h.startsWith("ARESA_AUTH=;") && h.contains("Max-Age=0") && h.contains("HttpOnly"));

        // The JWT is still unexpired, but its server-side session is revoked.
        mvc.perform(get("/api/v1/auth/session").secure(true).cookie(auth)).andExpect(status().isUnauthorized());
    }

    @Test
    void staleCookieDoesNotBlockStartingANewLogin() throws Exception {
        mvc.perform(get("/api/v1/auth/google").secure(true).cookie(new Cookie("ARESA_AUTH", "expired.or.invalid")))
                .andExpect(status().isFound());
    }

    @Test
    void lockingAnAccountRequiresAdminAndCsrfAndRevokesItsSession() throws Exception {
        String adminSubject = UUID.randomUUID().toString();
        Cookie admin = authCookie(login(adminSubject));
        jdbc.update("INSERT INTO iam.account_role (account_id, role) SELECT id, 'ADMIN' FROM iam.account WHERE subject = ?",
                adminSubject);
        String memberSubject = UUID.randomUUID().toString();
        Cookie member = authCookie(login(memberSubject));
        String memberId = jdbc.queryForObject("SELECT id FROM iam.account WHERE subject = ?", String.class, memberSubject);
        String path = "/api/v1/admin/accounts/" + memberId + "/status";
        String body = """
                {"action":"LOCK","version":1,"reason":"Test admin decision"}
                """;
        mvc.perform(get("/api/v1/admin/accounts").secure(true).cookie(member))
                .andExpect(status().isForbidden());
        mvc.perform(patch(path).secure(true).cookie(admin).contentType("application/json").content(body))
                .andExpect(status().isForbidden());

        var csrf = mvc.perform(get("/api/v1/auth/csrf").secure(true)).andExpect(status().isOk()).andReturn().getResponse();
        String token = com.jayway.jsonpath.JsonPath.read(csrf.getContentAsString(), "$.token");
        mvc.perform(patch(path).secure(true).cookie(admin, csrf.getCookie("XSRF-TOKEN"))
                        .header("X-XSRF-TOKEN", token).contentType("application/json").content(body))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/auth/session").secure(true).cookie(member))
                .andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForObject("SELECT reason FROM iam.security_audit_event WHERE account_id = ?", String.class, memberId))
                .isEqualTo("Test admin decision");
    }

    // ------------------------------------------------------------------ helpers

    private Started start() throws Exception {
        return start("google-register");
    }

    private Started start(String entry) throws Exception {
        MockHttpServletResponse response = mvc.perform(get("/api/v1/auth/google").param("entry", entry).secure(true))
                .andExpect(status().isFound()).andReturn().getResponse();
        URI location = URI.create(response.getHeader("Location"));
        String txHeader = response.getHeaders("Set-Cookie").stream().filter(h -> h.startsWith("ARESA_AUTH_TX_")).findFirst().orElseThrow();
        assertThat(txHeader).contains("HttpOnly", "Secure", "SameSite=Lax", "Path=/api/v1/auth/google/callback");
        String[] cookie = txHeader.substring(0, txHeader.indexOf(';')).split("=", 2);
        return new Started(location, StubKeycloak.query(location.getRawQuery()), new Cookie(cookie[0], cookie[1]));
    }

    private MockHttpServletResponse callback(Started started, String code) throws Exception {
        return mvc.perform(get("/api/v1/auth/google/callback").secure(true).cookie(started.txCookie())
                        .param("code", code).param("state", started.state()).param("iss", KEYCLOAK.issuer()))
                .andReturn().getResponse();
    }

    /** Runs a full login and returns the ARESA_AUTH Set-Cookie header. */
    private String login(String subject) throws Exception {
        Started started = start();
        MockHttpServletResponse response = callback(started, KEYCLOAK.authorize(started.authorizationUrl(), subject, subject + "@example.com"));
        assertThat(response.getHeader("Location")).isEqualTo(FRONTEND_URL);
        return authSetCookie(response);
    }

    private static String authSetCookie(MockHttpServletResponse response) {
        return response.getHeaders("Set-Cookie").stream().filter(h -> h.startsWith("ARESA_AUTH=") && !h.startsWith("ARESA_AUTH=;"))
                .findFirst().orElseThrow(() -> new AssertionError("ARESA_AUTH cookie not set"));
    }

    private static Cookie authCookie(String setCookieHeader) {
        return new Cookie("ARESA_AUTH", setCookieHeader.substring("ARESA_AUTH=".length(), setCookieHeader.indexOf(';')));
    }

    private static void assertError(MockHttpServletResponse response, String code) {
        assertThat(response.getStatus()).isEqualTo(302);
        assertThat(response.getHeader("Location")).isEqualTo(FRONTEND_ERROR_URL + "?auth_error=" + code);
        assertThat(response.getHeaders("Set-Cookie")).noneMatch(h -> h.startsWith("ARESA_AUTH=") && !h.startsWith("ARESA_AUTH=;"));
    }
}
