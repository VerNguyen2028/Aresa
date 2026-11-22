package com.example.oidcbff.web;

import com.example.oidcbff.domain.AppUser;
import com.example.oidcbff.service.AppUserProvisioningService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.client.ClientAuthorizationException;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes BFF session state, verified OIDC identity, and server-side token refresh
 * while keeping raw OAuth2 access/refresh tokens strictly inside the server-side Redis session.
 */
@RestController
public class AuthController {

    private final OAuth2AuthorizedClientRepository authorizedClientRepository;
    private final OAuth2AuthorizedClientManager authorizedClientManager;
    private final AppUserProvisioningService appUserProvisioningService;

    public AuthController(
            OAuth2AuthorizedClientRepository authorizedClientRepository,
            OAuth2AuthorizedClientManager authorizedClientManager,
            AppUserProvisioningService appUserProvisioningService) {
        this.authorizedClientRepository = authorizedClientRepository;
        this.authorizedClientManager = authorizedClientManager;
        this.appUserProvisioningService = appUserProvisioningService;
    }

    @GetMapping("/api/session")
    public Map<String, Object> session(
            Authentication authentication,
            @AuthenticationPrincipal OidcUser oidcUser,
            CsrfToken csrfToken,
            HttpServletRequest request) {

        if (csrfToken != null) {
            csrfToken.getToken();
        }

        if (oidcUser == null) {
            return Map.of(
                    "authenticated", false,
                    "loginUrl", "/oauth2/authorization/keycloak"
            );
        }

        OAuth2AuthorizedClient authorizedClient = loadAuthorizedClient(authentication, request);
        Map<String, Object> response = buildIdentityPayload(authentication, oidcUser, authorizedClient, request);
        if (csrfToken != null) {
            response.put("csrfHeaderName", csrfToken.getHeaderName());
            response.put("csrfParameterName", csrfToken.getParameterName());
            response.put("csrfToken", csrfToken.getToken());
        }
        return response;
    }

    @GetMapping("/api/me")
    public Map<String, Object> me(
            OAuth2AuthenticationToken authentication,
            @AuthenticationPrincipal OidcUser oidcUser,
            HttpServletRequest request) {

        OAuth2AuthorizedClient authorizedClient = loadAuthorizedClient(authentication, request);
        Map<String, Object> response = buildIdentityPayload(authentication, oidcUser, authorizedClient, request);
        response.put("authorities", extractAuthorities(authentication));
        response.put("idTokenClaims", oidcUser.getClaims());
        return response;
    }

    @PostMapping("/api/token/refresh")
    public ResponseEntity<Map<String, Object>> refreshTokens(
            OAuth2AuthenticationToken authentication,
            HttpServletRequest request,
            HttpServletResponse response) {

        String registrationId = authentication.getAuthorizedClientRegistrationId();
        OAuth2AuthorizeRequest authorizeRequest = OAuth2AuthorizeRequest.withClientRegistrationId(registrationId)
                .principal(authentication)
                .attribute(HttpServletRequest.class.getName(), request)
                .attribute(HttpServletResponse.class.getName(), response)
                .build();

        final OAuth2AuthorizedClient authorizedClient;
        try {
            authorizedClient = authorizedClientManager.authorize(authorizeRequest);
        } catch (ClientAuthorizationException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "refreshed", false,
                    "error", ex.getError().getErrorCode()
            ));
        }

        if (authorizedClient == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "refreshed", false,
                    "error", "no_authorized_client"
            ));
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("refreshed", true);
        payload.putAll(buildTokenMetadata(authorizedClient));
        return ResponseEntity.ok(payload);
    }

    private OAuth2AuthorizedClient loadAuthorizedClient(Authentication authentication, HttpServletRequest request) {
        if (authentication instanceof OAuth2AuthenticationToken token) {
            return authorizedClientRepository.loadAuthorizedClient(
                    token.getAuthorizedClientRegistrationId(),
                    authentication,
                    request);
        }
        return null;
    }

    private Map<String, Object> buildIdentityPayload(
            Authentication authentication,
            OidcUser oidcUser,
            OAuth2AuthorizedClient authorizedClient,
            HttpServletRequest request) {

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("authenticated", true);
        payload.put("subject", oidcUser.getSubject());
        payload.put("email", oidcUser.getEmail());
        payload.put("emailVerified", oidcUser.getEmailVerified());
        payload.put("name", oidcUser.getFullName());
        payload.put("preferredUsername", oidcUser.getPreferredUsername());
        payload.put("issuer", oidcUser.getIssuer() != null ? oidcUser.getIssuer().toString() : null);
        payload.put("roles", extractRoles(authentication));
        payload.put("idTokenExpiresAt", oidcUser.getIdToken() != null ? oidcUser.getIdToken().getExpiresAt() : null);
        payload.put("sessionIdPrefix", resolveMaskedSessionId(request));
        Optional<AppUser> appUser = appUserProvisioningService.findByKeycloakSub(oidcUser.getSubject());
        payload.put("appUserId", appUser.map(user -> user.getId().toString()).orElse(null));
        payload.put("identityProvider", appUser.map(AppUser::getIdentityProvider).orElse(null));
        payload.put("appUserCreatedAt", appUser.map(AppUser::getCreatedAt).orElse(null));
        payload.put("appUserLastLoginAt", appUser.map(AppUser::getLastLoginAt).orElse(null));
        payload.putAll(buildTokenMetadata(authorizedClient));
        return payload;
    }

    private Map<String, Object> buildTokenMetadata(OAuth2AuthorizedClient authorizedClient) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        boolean hasAccessToken = authorizedClient != null && authorizedClient.getAccessToken() != null;
        boolean hasRefreshToken = authorizedClient != null && authorizedClient.getRefreshToken() != null;
        metadata.put("hasAccessToken", hasAccessToken);
        metadata.put("hasRefreshToken", hasRefreshToken);
        metadata.put("accessTokenIssuedAt", hasAccessToken ? authorizedClient.getAccessToken().getIssuedAt() : null);
        metadata.put("accessTokenExpiresAt", hasAccessToken ? authorizedClient.getAccessToken().getExpiresAt() : null);
        return metadata;
    }

    private List<String> extractAuthorities(Authentication authentication) {
        if (authentication == null) {
            return List.of();
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .sorted()
                .toList();
    }

    private List<String> extractRoles(Authentication authentication) {
        return extractAuthorities(authentication).stream()
                .filter(authority -> authority.startsWith("ROLE_"))
                .toList();
    }

    private String resolveMaskedSessionId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getId() == null) {
            return null;
        }
        String id = session.getId();
        return id.length() > 8 ? id.substring(0, 8) + "..." : id;
    }
}
