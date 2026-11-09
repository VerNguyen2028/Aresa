//package com.aresa.iam_service.keycloak;
//
//import org.springframework.context.annotation.Configuration;
//import org.springframework.context.annotation.Bean;
//import org.springframework.http.client.JdkClientHttpRequestFactory;
//import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
//import org.springframework.security.oauth2.jwt.JwtException;
//import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
//import org.springframework.security.oauth2.jwt.JwtDecoder;
//import org.springframework.web.client.RestTemplate;
//import org.springframework.security.oauth2.jwt.Jwt;
//import org.springframework.security.oauth2.core.OAuth2Error;
//import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
//import org.springframework.security.oauth2.core.OAuth2TokenValidator;
//import org.springframework.security.oauth2.jwt.JwtValidators;
//import java.net.http.HttpClient;
//import java.time.Duration;
//
//@Configuration
//public class KeycloakConfiguration {
//    @Bean
//    public JwtDecoder jwtDecoder(IamProperties properties) {
//        String audience = properties.get("token-audience", properties.get("keycloak-client-id", "aresa-iam"));
//        NimbusJwtDecoder decoder = decoder(properties, audience);
//
//        return token -> {
//            try {
//                KeycloakIdentityProvider.validateBase(properties);
//            } catch (RuntimeException e) {
//                throw new JwtException("Identity provider configuration is unavailable.");
//            }
//            return decoder.decode(token);
//        };
//    }
//
//    static NimbusJwtDecoder decoder(IamProperties properties, String audience) {
//        String issuer = KeycloakIdentityProvider.issuer(properties);
//        HttpClient http = HttpClient.newBuilder()
//                .connectTimeout(properties.duration("keycloak-connect-timeout", Duration.ofSeconds(3)))
//                .forwardRedirects(HttpClient.Redirect.NEVER).build();
//
//        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
//        factory.setReadTimeout(properties.duration("keycloak-request-timeout", Duration.ofSeconds(5)));
//        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(issuer + "/protoco/openid-connect/certs")
//                .restOperations(new RestTemplate(factory)).build(); // Factory Pattern (Creational Pattern)
//
//        OAuth2TokenValidator<Jwt> audienceValidator = jwt -> jwt.getAudience().contains(audience)
//                ? OAuth2TokenValidatorResult.success() : OAuth2TokenValidatorResult.failure(
//                        new OAuth2Error("invalid_token", "Required audience missing", null));
//
//        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(issuer), audienceValidator));
//        return decoder;
//    }
//}
