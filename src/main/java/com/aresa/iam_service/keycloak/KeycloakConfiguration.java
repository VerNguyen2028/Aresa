package com.aresa.iam_service.keycloak;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Bean;

@Configuration
public class KeycloakConfiguration {
    @Bean public JwtDecoder jwtDecoder(IamProperties properties) {
        
    }
    
}
