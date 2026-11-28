package com.aresa.iam_service.service;

import com.aresa.iam_service.configuration.IamProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;
import org.springframework.mock.env.MockEnvironment;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthCookiesTest {

    private static AuthCookies cookies(MockEnvironment env) {
        return new AuthCookies(new IamProperties(env));
    }

    @Test
    void defaultAuthCookieIsHttpOnlySecureLaxRootPath() {
        ResponseCookie c = cookies(new MockEnvironment()).authCookie("token", Duration.ofHours(8));
        assertThat(c.toString()).startsWith("ARESA_AUTH=token;")
                .contains("Path=/", "Max-Age=28800", "Secure", "HttpOnly", "SameSite=Lax")
                .doesNotContain("Domain=");
    }

    @Test
    void nameSameSiteAndDomainAreConfigurable() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("iam.auth-cookie.name", "CUSTOM_AUTH")
                .withProperty("iam.auth-cookie.same-site", "strict")
                .withProperty("iam.auth-cookie.domain", "aresa.example");
        AuthCookies c = cookies(env);
        assertThat(c.authCookie("t", Duration.ofMinutes(1)).toString())
                .startsWith("CUSTOM_AUTH=t;").contains("SameSite=Strict", "Domain=aresa.example");
        assertThat(c.transactionCookieName()).isEqualTo("CUSTOM_AUTH_TX");
    }

    @Test
    void clearCookieExpiresImmediately() {
        assertThat(cookies(new MockEnvironment()).clearAuthCookie().toString()).contains("Max-Age=0", "HttpOnly");
    }

    @Test
    void transactionCookieIsAlwaysLaxAndScopedToCallback() {
        MockEnvironment env = new MockEnvironment().withProperty("iam.auth-cookie.same-site", "Strict");
        ResponseCookie c = cookies(env).transactionCookie("b", Duration.ofMinutes(5), "/api/v1/auth/google/callback");
        assertThat(c.toString()).contains("SameSite=Lax", "Path=/api/v1/auth/google/callback", "HttpOnly");
    }

    @Test
    void sameSiteNoneRequiresSecure() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("iam.auth-cookie.same-site", "None")
                .withProperty("iam.cookie-secure", "false");
        assertThatThrownBy(() -> cookies(env)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void invalidSameSiteRejected() {
        assertThatThrownBy(() -> cookies(new MockEnvironment().withProperty("iam.auth-cookie.same-site", "Loose")))
                .isInstanceOf(IllegalStateException.class);
    }
}
