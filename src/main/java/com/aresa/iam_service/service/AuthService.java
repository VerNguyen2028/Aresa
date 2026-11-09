package com.aresa.iam_service.service;

import org.springframework.context.annotation.Profile;

import com.aresa.iam_service.exception.IamException;
//import com.aresa.iam_service.repository.AuthRepository;
import org.springframework.stereotype.Service;
import com.aresa.iam_service.configuration.IamProperties;
import com.aresa.iam_service.port.IdentityProvider;
import java.util.Map;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Set;
import java.time.Duration;


@Service
//@Profile("!no-db")
public class AuthService {
    private final IamProperties props;
    private final IdentityProvider provider;
//    private final AuthRepository auth;

    public AuthService(IamProperties props, IdentityProvider provider) {
        this.provider = provider;
        this.props = props;
//        this.auth = auth;
    }

    public Map<String, Object> authorize(String intent, String codeVerifier, String redirectUri, String providerAlias,
                                         HttpServletRequest request, HttpServletResponse response) {


        if(!Set.of("REGISTER", "LOGIN").contains(intent)) {
            throw IamException.badRequest("IAM_INTENT_VALID. ", "Authentication intent is valid.");
        }

        String binding = CryptoSupport.randomToken();
        String state = CryptoSupport.randomToken();
        String codeChallenge = CryptoSupport.s256CodeChallenge(codeVerifier);


        Duration ttl = props.duration("oidc-transaction-ttl", Duration.ofMinutes(5));
        String url = provider.authorizationUri(redirectUri, state, codeChallenge, providerAlias, false).toString();
        // Call send to request the keycloak.
        return Map.of("authorizationUrl", url);
    }

}
