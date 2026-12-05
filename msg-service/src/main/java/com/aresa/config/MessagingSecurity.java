package com.aresa.config;

import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import reactor.core.publisher.Mono;

@Configuration
public class MessagingSecurity {
    @Bean
    SecurityWebFilterChain messagingSecurityChain(ServerHttpSecurity http) {
        return http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .authorizeExchange(auth -> auth
                        .pathMatchers(HttpMethod.GET, "/api/v1/health/ready", "/messaging").permitAll()
                        .pathMatchers("/api/v1/recruitment/**").authenticated()
                        .anyExchange().denyAll())
                .oauth2ResourceServer(auth -> auth.jwt(jwt -> {}))
                .build();
    }

    @Bean
    ReactiveJwtDecoder messagingJwtDecoder(@Value("${JWT_ISSUER_URI:}") String issuer,
            @Value("${JWT_AUDIENCE:aresa-api}") String audience,
            @Value("${JWT_JWK_SET_URI:}") String jwks,
            @Value("${JWT_HMAC_SECRET_BASE64:}") String secret) {
        if (jwks.isBlank() && secret.isBlank()) {
            return token -> Mono.error(new BadJwtException("IAM JWT verification is not configured"));
        }
        if (issuer.isBlank() || audience.isBlank() || jwks.isBlank() == secret.isBlank()) {
            throw new IllegalStateException("Configure IAM issuer, audience and one JWT verification method");
        }

        NimbusReactiveJwtDecoder decoder;
        if (!jwks.isBlank()) {
            decoder = NimbusReactiveJwtDecoder.withJwkSetUri(jwks).build();
        } else {
            byte[] key = Base64.getDecoder().decode(secret.strip());
            if (key.length < 32) throw new IllegalStateException("IAM JWT key is too short");
            decoder = NimbusReactiveJwtDecoder.withSecretKey(new SecretKeySpec(key, "HmacSHA256"))
                    .macAlgorithm(MacAlgorithm.HS256).build();
        }

        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(issuer), jwt -> {
            try {
                String subject = jwt.getSubject();
                if (UUID.fromString(subject).toString().equalsIgnoreCase(subject)
                        && List.copyOf(jwt.getAudience()).contains(audience)
                        && jwt.getExpiresAt() != null && jwt.getExpiresAt().isAfter(Instant.now())
                        && jwt.getClaims().get("roles") instanceof List<?> roles
                        && roles.stream().allMatch(String.class::isInstance)) {
                    return OAuth2TokenValidatorResult.success();
                }
            } catch (RuntimeException invalid) {
                // Reject malformed subjects and claims like other invalid access tokens.
            }
            return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Invalid IAM access token", null));
        }));
        return decoder;
    }
}
