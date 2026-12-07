package com.aresa.config;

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
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        var roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);

        return http.csrf(csrf -> csrf.disable()).cors(cors -> {})
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/v1/health", "/api/v1/health/ready").permitAll()
                        .requestMatchers(HttpMethod.POST, "/internal/notifications/ingest",
                                "/internal/notifications/security-deliveries").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/notifications/{id}/retry").hasAnyRole("ADMIN", "admin")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${CORS_ALLOWED_ORIGINS:https://aresa.tech,https://www.aresa.tech,http://localhost:3000,http://127.0.0.1:3000}") String origins) {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(Arrays.stream(origins.split(",")).map(String::strip).filter(s -> !s.isEmpty()).toList());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-XSRF-TOKEN", "Accept"));
        cors.setAllowCredentials(true);
        cors.setMaxAge(3600L);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }

    @Bean
    JwtDecoder decoder(@Value("${app.notification.jwt-issuer}") String issuer,
                       @Value("${app.notification.jwt-audience}") String audience,
                       @Value("${app.notification.jwk-set-uri}") String jwks,
                       @Value("${app.notification.jwt-hmac-secret}") String secret) {
        if (jwks.isBlank() && secret.isBlank()) {
            return token -> { throw new BadJwtException("IAM JWT verification is not configured"); };
        }
        if (issuer.isBlank() || audience.isBlank() || jwks.isBlank() == secret.isBlank()) {
            throw new IllegalStateException("Configure IAM issuer, audience and exactly one JWT verification method");
        }
        NimbusJwtDecoder decoder;
        if (secret.isBlank()) {
            decoder = NimbusJwtDecoder.withJwkSetUri(jwks).build();
        } else {
            byte[] key = Base64.getDecoder().decode(secret.strip());
            if (key.length < 32) throw new IllegalStateException("IAM JWT key is too short");
            decoder = NimbusJwtDecoder.withSecretKey(new SecretKeySpec(key, "HmacSHA256"))
                    .macAlgorithm(MacAlgorithm.HS256).build();
        }
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(issuer), jwt -> {
            try {
                String subject = jwt.getSubject();
                if (subject.length() == 36 && UUID.fromString(subject).toString().equalsIgnoreCase(subject)
                        && jwt.getAudience().contains(audience)
                        && jwt.getExpiresAt() != null && jwt.getExpiresAt().isAfter(Instant.now())
                        && jwt.getClaims().get("roles") instanceof List<?> claim && claim.stream().allMatch(String.class::isInstance)) {
                    return OAuth2TokenValidatorResult.success();
                }
            } catch (RuntimeException invalid) {
                // Treat malformed identities the same as validation failures below.
            }
            return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Invalid IAM access token", null));
        }));
        return decoder;
    }
}
