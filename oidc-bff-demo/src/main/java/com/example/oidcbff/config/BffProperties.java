package com.example.oidcbff.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

/**
 * Strongly-typed configuration properties for the OIDC BFF security and proxy layer.
 */
@ConfigurationProperties(prefix = "app.bff")
public record BffProperties(
        Keycloak keycloak,
        AuthTx authTx,
        Cookie cookie,
        Downstream downstream) {

    public BffProperties {
        keycloak = keycloak != null ? keycloak : new Keycloak(null);
        authTx = authTx != null ? authTx : new AuthTx(null, null, null);
        cookie = cookie != null ? cookie : new Cookie(false, null);
        downstream = downstream != null ? downstream : new Downstream(null);
    }

    public record Keycloak(String idpHint) {
        public Keycloak {
            idpHint = idpHint != null ? idpHint : "google";
        }
    }

    public record AuthTx(String cookieName, Duration ttl, String redisKeyPrefix) {
        public AuthTx {
            cookieName = StringUtils.hasText(cookieName) ? cookieName : "OIDC_AUTH_TX";
            ttl = (ttl != null && !ttl.isNegative() && !ttl.isZero()) ? ttl : Duration.ofMinutes(5);
            redisKeyPrefix = StringUtils.hasText(redisKeyPrefix) ? redisKeyPrefix : "oidc:auth-tx:";
        }
    }

    public record Cookie(boolean secure, String sameSite) {
        public Cookie {
            sameSite = StringUtils.hasText(sameSite) ? sameSite : "Lax";
        }
    }

    public record Downstream(String apiBaseUrl) {
        public Downstream {
            apiBaseUrl = apiBaseUrl != null ? apiBaseUrl : "";
        }
    }
}
