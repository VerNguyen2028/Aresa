package com.aresa.rec.config;

import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        var authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return http.csrf(csrf -> csrf.disable()).cors(cors -> {})
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/v1/health", "/api/v1/health/ready",
                                "/api/v1/jobs", "/api/v1/jobs/{id}").permitAll()
                        .requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(converter))).build();
    }

    @Bean
    JwtDecoder jwtDecoder(@Value("${app.security.issuer-uri:}") String issuer,
            @Value("${app.security.jwk-set-uri:}") String jwks,
            @Value("${app.security.hmac-secret:}") String hmacSecret,
            @Value("${app.security.audience:aresa-api}") String audience) {
        return createJwtDecoder(issuer, jwks, hmacSecret, audience);
    }

    JwtDecoder jwtDecoder(String issuer, String jwks, String audience) {
        return jwtDecoder(issuer, jwks, "", audience);
    }

    private JwtDecoder createJwtDecoder(String issuer, String jwks, String hmacSecret, String audience) {
        if (issuer.isBlank() && jwks.isBlank() && hmacSecret.isBlank()) {
            return token -> { throw new BadJwtException("IAM JWT verification is not configured"); };
        }
        if (issuer.isBlank() || audience.isBlank() || jwks.isBlank() == hmacSecret.isBlank()) {
            throw new IllegalStateException("Configure issuer, audience and exactly one of JWK set URI or HMAC secret");
        }
        NimbusJwtDecoder decoder;
        if (!hmacSecret.isBlank()) {
            byte[] secret;
            try {
                secret = Base64.getDecoder().decode(hmacSecret.strip());
            } catch (IllegalArgumentException exception) {
                throw new IllegalStateException("JWT HMAC secret must be Base64", exception);
            }
            if (secret.length < 32) throw new IllegalStateException("JWT HMAC secret must contain at least 32 bytes");
            decoder = NimbusJwtDecoder.withSecretKey(new SecretKeySpec(secret, "HmacSHA256"))
                    .macAlgorithm(MacAlgorithm.HS256).build();
        } else {
            decoder = NimbusJwtDecoder.withJwkSetUri(jwks).build();
        }
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(issuer), jwt -> {
            boolean valid;
            try {
                valid = jwt.getAudience() != null && jwt.getAudience().contains(audience)
                        && jwt.getExpiresAt() != null && jwt.getExpiresAt().isAfter(Instant.now())
                        && jwt.getSubject() != null && jwt.getSubject().length() == 36;
                UUID.fromString(jwt.getSubject());
                Object roles = jwt.getClaims().get("roles");
                valid &= roles instanceof List<?> values && values.stream().allMatch(String.class::isInstance);
            } catch (RuntimeException exception) {
                valid = false;
            }
            return valid ? OAuth2TokenValidatorResult.success() : OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Invalid audience, account identity or expiry", null));
        }));
        return decoder;
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins}") String origins) {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(Arrays.stream(origins.split(",")).map(String::strip).filter(s -> !s.isEmpty()).toList());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "Idempotency-Key", "X-CV-Name", "X-XSRF-TOKEN", "Accept"));
        cors.setExposedHeaders(List.of("Content-Disposition"));
        cors.setAllowCredentials(true);
        cors.setMaxAge(3600L);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }
}

