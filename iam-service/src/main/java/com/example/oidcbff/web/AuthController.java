package com.example.oidcbff.web;

import com.example.oidcbff.config.BffProperties;
import com.example.oidcbff.domain.AppUser;
import com.example.oidcbff.security.AppRoleExtractor;
import com.example.oidcbff.service.AppUserProvisioningService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.ClientAuthorizationException;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.util.StringUtils;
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
    private final ClientRegistrationRepository clientRegistrationRepository;
    private final BffProperties bffProperties;
    private final HttpClient logoutHttpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    public AuthController(
            OAuth2AuthorizedClientRepository authorizedClientRepository,
            OAuth2AuthorizedClientManager authorizedClientManager,
            AppUserProvisioningService appUserProvisioningService,
            ClientRegistrationRepository clientRegistrationRepository,
            BffProperties bffProperties) {
        this.authorizedClientRepository = authorizedClientRepository;
        this.authorizedClientManager = authorizedClientManager;
        this.appUserProvisioningService = appUserProvisioningService;
        this.clientRegistrationRepository = clientRegistrationRepository;
        this.bffProperties = bffProperties;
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

        Optional<AppUser> appUserOpt = appUserProvisioningService.findByKeycloakSub(oidcUser.getSubject());
        if (appUserOpt.isPresent() && !appUserOpt.get().isActive()) {
            return Map.of(
                    "authenticated", false,
                    "locked", true,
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

    @PostMapping("/api/logout")
    public ResponseEntity<Map<String, Object>> apiLogout(
            Authentication authentication,
            HttpServletRequest request,
            HttpServletResponse response) {
        revokeKeycloakSession(authentication, request);

        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();

        expireCookie(response, "APP_SESSION", true);
        expireCookie(response, bffProperties.authTx().cookieName(), true);
        expireCookie(response, "XSRF-TOKEN", false);

        return ResponseEntity.ok(Map.of("loggedOut", true));
    }

    private void revokeKeycloakSession(Authentication authentication, HttpServletRequest request) {
        if (!(authentication instanceof OAuth2AuthenticationToken oauthToken)) {
            return;
        }
        try {
            OAuth2AuthorizedClient authorizedClient = loadAuthorizedClient(oauthToken, request);
            if (authorizedClient == null || authorizedClient.getRefreshToken() == null) {
                return;
            }
            ClientRegistration registration = clientRegistrationRepository
                    .findByRegistrationId(oauthToken.getAuthorizedClientRegistrationId());
            if (registration == null) {
                return;
            }
            String endSessionEndpoint = resolveEndSessionEndpoint(registration);
            if (!StringUtils.hasText(endSessionEndpoint)) {
                return;
            }
            StringBuilder form = new StringBuilder();
            form.append("client_id=").append(URLEncoder.encode(registration.getClientId(), StandardCharsets.UTF_8));
            if (StringUtils.hasText(registration.getClientSecret())) {
                form.append("&client_secret=")
                        .append(URLEncoder.encode(registration.getClientSecret(), StandardCharsets.UTF_8));
            }
            form.append("&refresh_token=")
                    .append(URLEncoder.encode(authorizedClient.getRefreshToken().getTokenValue(), StandardCharsets.UTF_8));

            HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(endSessionEndpoint))
                    .timeout(Duration.ofSeconds(3))
                    .header(HttpHeaders.CONTENT_TYPE, "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form.toString()))
                    .build();
            logoutHttpClient.send(httpRequest, HttpResponse.BodyHandlers.discarding());
        } catch (Exception ignored) {
            // Best-effort backchannel logout: local session and cookies are still cleared.
        }
    }

    private String resolveEndSessionEndpoint(ClientRegistration registration) {
        Map<String, Object> metadata = registration.getProviderDetails().getConfigurationMetadata();
        if (metadata != null && metadata.get("end_session_endpoint") instanceof String endpoint
                && StringUtils.hasText(endpoint)) {
            return endpoint;
        }
        if (metadata != null && metadata.get("issuer") instanceof String issuer
                && StringUtils.hasText(issuer)) {
            return issuer.replaceAll("/$", "") + "/protocol/openid-connect/logout";
        }
        String authUri = registration.getProviderDetails().getAuthorizationUri();
        if (StringUtils.hasText(authUri) && authUri.endsWith("/auth")) {
            return authUri.substring(0, authUri.length() - "/auth".length()) + "/logout";
        }
        return null;
    }

    private void expireCookie(HttpServletResponse response, String name, boolean httpOnly) {
        ResponseCookie cookie = ResponseCookie.from(name, "")
                .httpOnly(httpOnly)
                .secure(bffProperties.cookie().secure())
                .sameSite(bffProperties.cookie().sameSite())
                .path("/")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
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
        Optional<AppUser> appUser = appUserProvisioningService.findByKeycloakSub(oidcUser.getSubject());
        payload.put("roles", extractRoles(authentication));
        payload.put("appRoles", AppRoleExtractor.extractAppRoles(authentication, appUser.orElse(null)));
        payload.put("idTokenExpiresAt", oidcUser.getIdToken() != null ? oidcUser.getIdToken().getExpiresAt() : null);
        payload.put("sessionIdPrefix", resolveMaskedSessionId(request));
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
