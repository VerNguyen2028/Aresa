package com.aresa.iam_service.keycloak;

import org.springframework.stereotype.Component;

@Component
public class KeycloakIdentityProvider {
    private final IamProperties props;
    private final ObjectMapper json;

}
