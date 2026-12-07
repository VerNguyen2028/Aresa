package com.example.oidcbff.web;

import com.example.oidcbff.domain.AppUser;
import com.example.oidcbff.security.AppRoleExtractor;
import com.example.oidcbff.security.KeycloakOidcUserService;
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
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUserAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;

/**
 * Authenticates admin (or standard username/password) login forms directly via Keycloak's
 * Resource Owner Password Credentials grant on the server side and issues the standard Redis
 * {@code APP_SESSION} cookie identical to interactive OIDC login.
 */
@RestController
public class PasswordAuthController {

    private static final String KEYCLOAK_REGISTRATION_ID = "keycloak";

    private final ClientRegistrationRepository clientRegistrationRepository;
    private final OAuth2AuthorizedClientRepository authorizedClientRepository;
    private final KeycloakOidcUserService keycloakOidcUserService;
    private final AppUserProvisioningService appUserProvisioningService;
    private final ObjectMapper objectMapper;
    private final SecurityContextRepository securityContextRepository =
            new HttpSessionSecurityContextRepository();
    private final Map<String, JwtDecoder> decoders = new ConcurrentHashMap<>();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    public PasswordAuthController(
            ClientRegistrationRepository clientRegistrationRepository,
            OAuth2AuthorizedClientRepository authorizedClientRepository,
            KeycloakOidcUserService keycloakOidcUserService,
            AppUserProvisioningService appUserProvisioningService,
            ObjectMapper objectMapper) {
        this.clientRegistrationRepository = clientRegistrationRepository;
        this.authorizedClientRepository = authorizedClientRepository;
        this.keycloakOidcUserService = keycloakOidcUserService;
        this.appUserProvisioningService = appUserProvisioningService;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/api/v1/auth/login")
    @SuppressWarnings("unchecked")
    public ResponseEntity<Map<String, Object>> login(
            @RequestBody(required = false) LoginRequest body,
            HttpServletRequest request,
            HttpServletResponse response) {

        if (body == null || !StringUtils.hasText(body.email()) || !StringUtils.hasText(body.password())) {
            return problem(HttpStatus.BAD_REQUEST, "Vui lòng nhập đầy đủ email và mật khẩu.");
        }

        ClientRegistration registration = clientRegistrationRepository.findByRegistrationId(KEYCLOAK_REGISTRATION_ID);
        if (registration == null || !StringUtils.hasText(registration.getProviderDetails().getTokenUri())) {
            return problem(HttpStatus.SERVICE_UNAVAILABLE, "Dịch vụ đăng nhập IAM chưa được cấu hình.");
        }

        Map<String, Object> tokenPayload;
        try {
            tokenPayload = exchangePasswordGrant(registration, body.email().trim(), body.password());
        } catch (InvalidCredentialsException ex) {
            return problem(HttpStatus.UNAUTHORIZED, "Email hoặc mật khẩu chưa đúng.");
        } catch (Exception ex) {
            return problem(HttpStatus.SERVICE_UNAVAILABLE, "Không thể kết nối dịch vụ xác thực Keycloak.");
        }

        String accessTokenValue = asString(tokenPayload.get("access_token"));
        String idTokenValue = asString(tokenPayload.get("id_token"));
        if (!StringUtils.hasText(accessTokenValue) || !StringUtils.hasText(idTokenValue)) {
            return problem(HttpStatus.BAD_GATEWAY, "Phản hồi token từ Keycloak không hợp lệ.");
        }

        OidcIdToken idToken;
        try {
            idToken = decodeIdToken(registration, idTokenValue);
        } catch (JwtException ex) {
            return problem(HttpStatus.UNAUTHORIZED, "Không thể xác minh danh tính đăng nhập.");
        }

        Set<GrantedAuthority> baseAuthorities = Set.of(new OidcUserAuthority(idToken));
        OidcUser oidcUser = keycloakOidcUserService.mapAndProvision(
                idToken,
                null,
                accessTokenValue,
                registration.getClientId(),
                baseAuthorities);

        AppUser appUser = appUserProvisioningService.findByKeycloakSub(oidcUser.getSubject())
                .orElseGet(() -> appUserProvisioningService.provisionOrUpdate(oidcUser));
        if (!appUser.isActive()) {
            return problem(HttpStatus.FORBIDDEN, "Tài khoản này đang bị khóa hoặc đã ngừng hoạt động.");
        }

        OAuth2AuthenticationToken authToken = new OAuth2AuthenticationToken(
                oidcUser,
                oidcUser.getAuthorities(),
                registration.getRegistrationId());

        List<String> appRoles = AppRoleExtractor.extractAppRoles(authToken, appUser);
        boolean adminEntry = "admin".equalsIgnoreCase(body.entry());
        if (adminEntry && !appRoles.contains("ADMIN")) {
            return problem(HttpStatus.FORBIDDEN, "Tài khoản này không có quyền quản trị hệ thống.");
        }
        if (!adminEntry && appRoles.contains("ADMIN")) {
            return problem(HttpStatus.FORBIDDEN, "Vui lòng đăng nhập tài khoản quản trị tại /admin.");
        }

        HttpSession existing = request.getSession(false);
        if (existing != null) {
            existing.invalidate();
        }
        request.getSession(true);

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authToken);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        saveAuthorizedClient(registration, authToken, tokenPayload, accessTokenValue, request, response);

        List<String> frontendRoles = toFrontendRoles(appRoles);
        String email = StringUtils.hasText(oidcUser.getEmail()) ? oidcUser.getEmail() : body.email().trim();
        String name = StringUtils.hasText(oidcUser.getFullName())
                ? oidcUser.getFullName()
                : StringUtils.hasText(oidcUser.getPreferredUsername())
                        ? oidcUser.getPreferredUsername()
                        : email;

        Map<String, Object> user = new LinkedHashMap<>();
        user.put("id", appUser.getId().toString());
        user.put("name", name);
        user.put("email", email);
        user.put("roles", frontendRoles);
        return ResponseEntity.ok(Map.of("user", user));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> exchangePasswordGrant(
            ClientRegistration registration,
            String username,
            String password) throws Exception {

        StringBuilder form = new StringBuilder();
        form.append("grant_type=password");
        form.append("&client_id=").append(encode(registration.getClientId()));
        if (StringUtils.hasText(registration.getClientSecret())) {
            form.append("&client_secret=").append(encode(registration.getClientSecret()));
        }
        form.append("&username=").append(encode(username));
        form.append("&password=").append(encode(password));
        form.append("&scope=").append(encode("openid profile email"));

        HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(registration.getProviderDetails().getTokenUri()))
                .timeout(Duration.ofSeconds(5))
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_FORM_URLENCODED_VALUE)
                .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .POST(HttpRequest.BodyPublishers.ofString(form.toString()))
                .build();

        HttpResponse<String> httpResponse = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
        if (httpResponse.statusCode() == 400 || httpResponse.statusCode() == 401) {
            throw new InvalidCredentialsException();
        }
        if (httpResponse.statusCode() < 200 || httpResponse.statusCode() >= 300) {
            throw new IllegalStateException("Keycloak token endpoint returned " + httpResponse.statusCode());
        }
        return objectMapper.readValue(httpResponse.body(), Map.class);
    }

    private OidcIdToken decodeIdToken(ClientRegistration registration, String rawIdToken) {
        String jwkSetUri = registration.getProviderDetails().getJwkSetUri();
        if (!StringUtils.hasText(jwkSetUri)) {
            throw new JwtException("Missing jwkSetUri in Keycloak client registration");
        }
        JwtDecoder decoder = decoders.computeIfAbsent(jwkSetUri, uri -> {
            NimbusJwtDecoder built = NimbusJwtDecoder.withJwkSetUri(uri).build();
            String issuerUri = registration.getProviderDetails().getIssuerUri();
            if (StringUtils.hasText(issuerUri)) {
                built.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuerUri));
            }
            return built;
        });
        Jwt jwt = decoder.decode(rawIdToken);
        return new OidcIdToken(
                jwt.getTokenValue(),
                jwt.getIssuedAt() != null ? jwt.getIssuedAt() : Instant.now(),
                jwt.getExpiresAt() != null ? jwt.getExpiresAt() : Instant.now().plusSeconds(300),
                jwt.getClaims());
    }

    private void saveAuthorizedClient(
            ClientRegistration registration,
            OAuth2AuthenticationToken authToken,
            Map<String, Object> tokenPayload,
            String accessTokenValue,
            HttpServletRequest request,
            HttpServletResponse response) {
        Instant issuedAt = Instant.now();
        long expiresIn = tokenPayload.get("expires_in") instanceof Number n ? Math.max(1L, n.longValue()) : 300L;
        OAuth2AccessToken accessToken = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER,
                accessTokenValue,
                issuedAt,
                issuedAt.plusSeconds(expiresIn),
                registration.getScopes());
        String refreshTokenValue = asString(tokenPayload.get("refresh_token"));
        OAuth2RefreshToken refreshToken = StringUtils.hasText(refreshTokenValue)
                ? new OAuth2RefreshToken(refreshTokenValue, issuedAt)
                : null;
        OAuth2AuthorizedClient authorizedClient = new OAuth2AuthorizedClient(
                registration,
                authToken.getName(),
                accessToken,
                refreshToken);
        authorizedClientRepository.saveAuthorizedClient(authorizedClient, authToken, request, response);
    }

    private static List<String> toFrontendRoles(List<String> appRoles) {
        List<String> roles = new ArrayList<>();
        for (String role : appRoles) {
            switch (role) {
                case "ADMIN" -> roles.add("admin");
                case "COMPANY" -> roles.add("company");
                default -> {
                    if (!roles.contains("member")) roles.add("member");
                }
            }
        }
        if (roles.isEmpty()) {
            roles.add("member");
        }
        return roles;
    }

    private static ResponseEntity<Map<String, Object>> problem(HttpStatus status, String detail) {
        return ResponseEntity.status(status).body(Map.of(
                "status", status.value(),
                "detail", detail));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String asString(Object value) {
        return value instanceof String s ? s : null;
    }

    public record LoginRequest(String email, String password, String entry) {
    }

    private static final class InvalidCredentialsException extends RuntimeException {
    }
}
