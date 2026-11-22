package com.example.oidcbff.web;

import static org.springframework.security.oauth2.client.web.client.RequestAttributeClientRegistrationIdResolver.clientRegistrationId;

import com.example.oidcbff.config.BffProperties;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

/**
 * Demonstrates the BFF pattern: the browser calls a same-origin endpoint with its HttpOnly
 * session cookie, and the backend attaches (and auto-refreshes) the Bearer access_token
 * server-side when calling Keycloak UserInfo or a configured downstream API.
 */
@RestController
public class BffProxyController {

    private final RestClient downstreamRestClient;
    private final ClientRegistrationRepository clientRegistrationRepository;
    private final BffProperties bffProperties;

    public BffProxyController(
            RestClient downstreamRestClient,
            ClientRegistrationRepository clientRegistrationRepository,
            BffProperties bffProperties) {
        this.downstreamRestClient = downstreamRestClient;
        this.clientRegistrationRepository = clientRegistrationRepository;
        this.bffProperties = bffProperties;
    }

    @GetMapping("/api/proxy/userinfo")
    public ResponseEntity<Map<String, Object>> proxyUserInfo(OAuth2AuthenticationToken authentication) {
        String registrationId = authentication.getAuthorizedClientRegistrationId();
        ClientRegistration clientRegistration = clientRegistrationRepository.findByRegistrationId(registrationId);

        String targetUri = resolveTargetUri(clientRegistration);
        if (!StringUtils.hasText(targetUri)) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "missing_target_uri",
                    "message", "No downstream API URL or OIDC UserInfo endpoint is configured."
            ));
        }

        Map<?, ?> body = downstreamRestClient.get()
                .uri(targetUri)
                .attributes(clientRegistrationId(registrationId))
                .retrieve()
                .body(Map.class);

        return ResponseEntity.ok(Map.of(
                "proxiedEndpoint", targetUri,
                "data", body != null ? body : Map.of()
        ));
    }

    private String resolveTargetUri(ClientRegistration clientRegistration) {
        if (StringUtils.hasText(bffProperties.downstream().apiBaseUrl())) {
            return bffProperties.downstream().apiBaseUrl();
        }
        if (clientRegistration != null && clientRegistration.getProviderDetails().getUserInfoEndpoint() != null) {
            return clientRegistration.getProviderDetails().getUserInfoEndpoint().getUri();
        }
        return null;
    }
}
