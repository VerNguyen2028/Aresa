package com.aresa.iam_service.service;

import com.aresa.iam_service.configuration.IamProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseCookie;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Builds and reads the HttpOnly authentication cookies. Name, SameSite, Domain and Secure are configurable
 * (iam.auth-cookie.*, iam.cookie-secure).
 */
@Component
public class AuthCookies {
    private static final Set<String> SAME_SITE = Set.of("Lax", "Strict", "None");

    private final String name;
    private final String sameSite;
    private final String domain;
    private final boolean secure;

    public AuthCookies(IamProperties props) {
        this.name = props.get("auth-cookie.name", "ARESA_AUTH");
        this.sameSite = normalizeSameSite(props.get("auth-cookie.same-site", "Lax"));
        String d = props.get("auth-cookie.domain", "");
        this.domain = d == null || d.isBlank() ? null : d.trim();
        this.secure = props.flag("cookie-secure", true);

        if (!name.matches("[A-Za-z0-9_-]{1,64}")) {
            throw new IllegalStateException("iam.auth-cookie.name must match [A-Za-z0-9_-]{1,64}");
        }
        if ("None".equals(sameSite) && !secure) {
            throw new IllegalStateException("SameSite=None requires Secure cookies (iam.cookie-secure=true)");
        }
    }

    public String authCookieName() {
        return name;
    }

    public String transactionCookieName() {
        return name + "_TX";
    }

    public String transactionCookieName(String state) {
        return state == null ? transactionCookieName() : transactionCookieName() + "_" + CryptoSupport.sha256(state);
    }

    public ResponseCookie authCookie(String token, Duration maxAge) {
        return base(name, token, "/", domain, sameSite).maxAge(maxAge).build();
    }

    public ResponseCookie clearAuthCookie() {
        return base(name, "", "/", domain, sameSite).maxAge(Duration.ZERO).build();
    }

    /**
     * Browser binding for the login transaction. Host-only, scoped to the callback path and always SameSite=Lax:
     * Keycloak redirects back with a cross-site top-level GET, for which Lax (but not Strict) sends the cookie.
     */
    public ResponseCookie transactionCookie(String state, String value, Duration maxAge, String callbackPath) {
        return base(transactionCookieName(state), value, callbackPath, null, "Lax").maxAge(maxAge).build();
    }

    public ResponseCookie clearTransactionCookie(String state, String callbackPath) {
        return base(transactionCookieName(state), "", callbackPath, null, "Lax").maxAge(Duration.ZERO).build();
    }

    public List<ResponseCookie> clearKeycloakBrowserSession(String realmPath) {
        return List.of(
                base("KEYCLOAK_IDENTITY", "", realmPath, null, "Lax").maxAge(Duration.ZERO).build(),
                base("KEYCLOAK_SESSION", "", realmPath, null, "Lax").httpOnly(false).maxAge(Duration.ZERO).build());
    }

    /** CSRF double-submit cookie (readable by the SPA, sent back in the X-XSRF-TOKEN header). */
    public CookieCsrfTokenRepository csrfTokenRepository() {
        CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookiePath("/");
        repository.setCookieCustomizer(c -> {
            c.secure(secure).sameSite(sameSite);
            if (domain != null) {
                c.domain(domain);
            }
        });
        return repository;
    }

    public Optional<String> read(HttpServletRequest request, String cookieName) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }
        for (Cookie cookie : cookies) {
            if (cookieName.equals(cookie.getName()) && cookie.getValue() != null && !cookie.getValue().isBlank()) {
                return Optional.of(cookie.getValue());
            }
        }
        return Optional.empty();
    }

    private ResponseCookie.ResponseCookieBuilder base(String cookieName, String value, String path, String cookieDomain, String site) {
        ResponseCookie.ResponseCookieBuilder builder = ResponseCookie.from(cookieName, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite(site)
                .path(path);
        if (cookieDomain != null) {
            builder.domain(cookieDomain);
        }
        return builder;
    }

    private static String normalizeSameSite(String value) {
        String v = value == null ? "" : value.trim();
        String normalized = v.isEmpty() ? "" : Character.toUpperCase(v.charAt(0)) + v.substring(1).toLowerCase();
        if (!SAME_SITE.contains(normalized)) {
            throw new IllegalStateException("iam.auth-cookie.same-site must be Lax, Strict or None");
        }
        return normalized;
    }
}
