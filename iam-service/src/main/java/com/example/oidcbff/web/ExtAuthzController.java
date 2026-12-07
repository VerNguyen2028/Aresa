package com.example.oidcbff.web;

import com.example.oidcbff.domain.AppUser;
import com.example.oidcbff.security.AppRoleExtractor;
import com.example.oidcbff.security.InternalJwtService;
import com.example.oidcbff.service.AppUserProvisioningService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.WebUtils;

/**
 * Internal Envoy Gateway External Authorization ({@code extAuth}) endpoint.
 * Validates the {@code APP_SESSION} Redis cookie, enforces auth on protected routes,
 * allows explicit public GET routes (while stripping spoofed identity headers),
 * and mints short-lived internal HS256 JWTs for {@code org-service}/{@code rec-service}.
 */
@RestController
public class ExtAuthzController {

    private static final String EXT_AUTHZ_PREFIX = "/internal/ext-authz";
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");
    private static final Pattern SVC_PREFIX_PATTERN = Pattern.compile("^/svc/[^/]+(/.*)?$");
    private static final Pattern UUID_SEGMENT =
            Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    private static final Pattern HEALTH_PATTERN =
            Pattern.compile("^/(?:actuator/health(?:/.*)?|api/v1/health(?:/.*)?|health(?:/.*)?)$");
    private static final Pattern PUBLIC_COMPANY_BY_ID_PATTERN =
            Pattern.compile("^/api/v1/companies/" + UUID_SEGMENT.pattern() + "/?$");
    private static final Pattern PUBLIC_COMPANY_LOGO_PATTERN =
            Pattern.compile("^/api/v1/companies/logos/" + UUID_SEGMENT.pattern() + "/?$");
    private static final Pattern PUBLIC_JOBS_ITEM_PATTERN =
            Pattern.compile("^/api/v1/jobs/[^/]+/?$");
    private static final Pattern PUBLIC_PROFILE_PATTERN =
            Pattern.compile("^/api/v1/profiles/" + UUID_SEGMENT.pattern() + "/?$");
    private static final Pattern PUBLIC_CANDIDATE_PORTRAIT_PATTERN =
            Pattern.compile("^/api/v1/candidate-directory/" + UUID_SEGMENT.pattern() + "/portrait/?$");
    private static final Pattern PUBLIC_POSTS_PATTERN =
            Pattern.compile("^/api/v1/posts/" + UUID_SEGMENT.pattern() + "(?:/comments)?/?$");

    private final AppUserProvisioningService appUserProvisioningService;
    private final InternalJwtService internalJwtService;

    public ExtAuthzController(
            AppUserProvisioningService appUserProvisioningService,
            InternalJwtService internalJwtService) {
        this.appUserProvisioningService = appUserProvisioningService;
        this.internalJwtService = internalJwtService;
    }

    @RequestMapping({EXT_AUTHZ_PREFIX, EXT_AUTHZ_PREFIX + "/**"})
    public ResponseEntity<?> checkAuth(
            Authentication authentication,
            @AuthenticationPrincipal OidcUser oidcUser,
            HttpServletRequest request) {

        if (authentication != null
                && !(authentication instanceof AnonymousAuthenticationToken)
                && authentication.isAuthenticated()
                && oidcUser != null) {
            AppUser appUser = appUserProvisioningService.findByKeycloakSub(oidcUser.getSubject())
                    .orElseGet(() -> appUserProvisioningService.provisionOrUpdate(oidcUser));
            if (!appUser.isActive()) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of(
                                "status", 403,
                                "error", "forbidden",
                                "detail", "Tài khoản đang bị khóa hoặc đã ngừng hoạt động."
                        ));
            }
            if (!hasValidCsrf(request)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of(
                                "status", 403,
                                "error", "invalid_csrf",
                                "detail", "Thiếu hoặc sai mã xác thực CSRF (X-XSRF-TOKEN)."
                        ));
            }
            UUID userId = appUser.getId();
            String email = oidcUser.getEmail() != null ? oidcUser.getEmail() : "";
            String displayName = StringUtils.hasText(oidcUser.getFullName())
                    ? oidcUser.getFullName()
                    : (StringUtils.hasText(appUser.getFullName())
                            ? appUser.getFullName()
                            : (appUser.getPreferredUsername() != null ? appUser.getPreferredUsername() : ""));
            List<String> roles = AppRoleExtractor.extractAppRoles(authentication, appUser);

            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Account-Id", userId.toString());
            headers.set("X-User-Id", userId.toString());
            headers.set("X-User-Email", email);
            headers.set("X-User-Roles", String.join(",", roles));
            if (internalJwtService.isEnabled()) {
                headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + internalJwtService.mintToken(userId, email, displayName, roles));
            }
            return ResponseEntity.ok().headers(headers).build();
        }

        String normalizedPath = extractNormalizedPath(request.getRequestURI());
        if (isPublicRequest(request.getMethod(), normalizedPath)) {
            // Explicitly blank out identity/Authorization headers so Envoy overwrites any spoofed client headers.
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Account-Id", "");
            headers.set("X-User-Id", "");
            headers.set("X-User-Email", "");
            headers.set("X-User-Roles", "");
            headers.set(HttpHeaders.AUTHORIZATION, "");
            return ResponseEntity.ok().headers(headers).build();
        }

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "status", 401,
                        "error", "unauthorized",
                        "detail", "Vui lòng đăng nhập để tiếp tục."
                ));
    }

    private static boolean hasValidCsrf(HttpServletRequest request) {
        String method = request.getMethod();
        if (method != null && SAFE_METHODS.contains(method.toUpperCase())) {
            return true;
        }
        Cookie csrfCookie = WebUtils.getCookie(request, "XSRF-TOKEN");
        String cookieToken = csrfCookie != null ? csrfCookie.getValue() : null;
        String headerToken = request.getHeader("X-XSRF-TOKEN");
        if (!StringUtils.hasText(cookieToken) || !StringUtils.hasText(headerToken)) {
            return false;
        }
        return MessageDigest.isEqual(
                cookieToken.trim().getBytes(StandardCharsets.UTF_8),
                headerToken.trim().getBytes(StandardCharsets.UTF_8));
    }

    private static String extractNormalizedPath(String requestUri) {
        String path = requestUri != null ? requestUri : "/";
        if (path.startsWith(EXT_AUTHZ_PREFIX)) {
            path = path.substring(EXT_AUTHZ_PREFIX.length());
        }
        if (path.isEmpty()) {
            path = "/";
        }
        path = path.replaceAll("/+", "/");
        Matcher svcMatcher = SVC_PREFIX_PATTERN.matcher(path);
        if (svcMatcher.matches()) {
            String stripped = svcMatcher.group(1);
            path = (stripped != null && !stripped.isEmpty()) ? stripped : "/";
        }
        return path;
    }

    private static boolean isPublicRequest(String method, String path) {
        if ("OPTIONS".equalsIgnoreCase(method)) {
            return true;
        }
        if (!"GET".equalsIgnoreCase(method) && !"HEAD".equalsIgnoreCase(method)) {
            return false;
        }
        if (HEALTH_PATTERN.matcher(path).matches()) {
            return true;
        }
        if ("/api/v1/companies".equals(path)
                || "/api/v1/companies/".equals(path)
                || PUBLIC_COMPANY_BY_ID_PATTERN.matcher(path).matches()
                || PUBLIC_COMPANY_LOGO_PATTERN.matcher(path).matches()) {
            return true;
        }
        if ("/api/v1/jobs".equals(path)
                || "/api/v1/jobs/".equals(path)
                || "/api/v1/jobs/suggestions".equals(path)
                || "/api/v1/jobs/suggestions/".equals(path)
                || PUBLIC_JOBS_ITEM_PATTERN.matcher(path).matches()) {
            return true;
        }
        if ("/api/v1/feed".equals(path)
                || "/api/v1/feed/".equals(path)
                || PUBLIC_POSTS_PATTERN.matcher(path).matches()
                || "/messaging".equals(path)
                || "/messaging/".equals(path)) {
            return true;
        }
        return PUBLIC_PROFILE_PATTERN.matcher(path).matches()
                || PUBLIC_CANDIDATE_PORTRAIT_PATTERN.matcher(path).matches();
    }
}
