package com.aresa.iam_service.auth;

import org.springframework.context.annotation.Profile;

import com.aresa.iam_service.exception.IamException;
import com.aresa.iam_service.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import com.aresa.iam_service.service.AuthCookies;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseCookie;


@RestController
//@Profile("!no-db")
@RequestMapping("/api/v1")
public class AuthController {
    private final AuthService auth;

    private final AuthCookies cookies;

    public AuthController(AuthService auth, AuthCookies cookies) {
        this.auth = auth;
        this.cookies = cookies;
//        this.reauth = reauth;
//        this.access = access;
    }

//    public record AuthorizationRequest(@NotBlank @Pattern(regexp = "LOGIN|REGISTER") String intent,
//                                       @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}") String codeChallenge,
//                                       @NotBlank @Size(max = 2048) String redirectUri,
//                                       @Size(max = 128) String providerAlias) {
//    }

    // ------------------------------------------------------------------ Google login via Keycloak (BFF)

    /**
     * Phase A. Must be opened by top-level browser navigation (not fetch/XHR): responds 302 to Keycloak and sets the
     * HttpOnly login-transaction binding cookie.
     */
    @GetMapping("/auth/google")
    public ResponseEntity<Void> google(@RequestParam(defaultValue = "login") String entry, HttpServletRequest request) {
        var redirect = auth.googleConfigurationError(entry).or(() -> auth.signOutBeforeAccountEntry(entry));
        if (redirect.isPresent()) {
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(redirect.get())
                    .cacheControl(CacheControl.noStore())
                    .build();
        }
        List<ResponseCookie> browserCookies = cookies.read(request, cookies.authCookieName()).isEmpty()
                ? auth.freshLocalLoginCookies(entry) : List.of();
        return redirectToHostedForm(auth.startGoogleLogin(entry), browserCookies);
    }

    private ResponseEntity<Void> redirectToHostedForm(AuthService.LoginStart start, List<ResponseCookie> browserCookies) {
        ResponseEntity.BodyBuilder response = ResponseEntity.status(HttpStatus.FOUND)
                .location(start.location())
                .header(HttpHeaders.SET_COOKIE, start.transactionCookie().toString())
                .cacheControl(CacheControl.noStore());
        browserCookies.forEach(cookie -> response.header(HttpHeaders.SET_COOKIE, cookie.toString()));
        return response.build();
    }

    /**
     * Phases C-E. Keycloak redirect_uri. Always answers 302 to the frontend: on success with the ARESA_AUTH cookie,
     * on failure with {@code ?auth_error=CODE}. No token ever appears in the URL or body.
     */
    @GetMapping("/auth/google/callback")
    public ResponseEntity<Void> googleCallback(@RequestParam(name = "code", required = false) String code,
                                               @RequestParam(name = "state", required = false) String state,
                                               @RequestParam(name = "error", required = false) String error,
                                               @RequestParam(name = "iss", required = false) String issuer,
                                               HttpServletRequest request) {
        if (code == null && error == null && issuer == null) {
            var next = auth.resumeAccountEntry(state);
            if (next.isPresent()) return redirectToHostedForm(next.get(), List.of());
        }
        AuthService.CallbackResult result = auth.completeCallback(new AuthService.CallbackRequest(
                code, state, error, issuer,
                cookies.read(request, cookies.transactionCookieName(state))
                        .or(() -> cookies.read(request, cookies.transactionCookieName())).orElse(null),
                request.getRemoteAddr(),
                request.getHeader(HttpHeaders.USER_AGENT)));

        ResponseEntity.BodyBuilder response = ResponseEntity.status(HttpStatus.FOUND)
                .location(result.location())
                .cacheControl(CacheControl.noStore())
                .header("Referrer-Policy", "no-referrer"); // do not leak code/state to the frontend via Referer
        result.cookies().forEach(c -> response.header(HttpHeaders.SET_COOKIE, c.toString()));
        return response.build();
    }

    /** Requires the CSRF header (X-XSRF-TOKEN). Revokes the server-side session and clears the cookie. */
    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        ResponseEntity.HeadersBuilder<?> response = ResponseEntity.noContent();
        auth.logout(cookies.read(request, cookies.authCookieName()))
                .forEach(c -> response.header(HttpHeaders.SET_COOKIE, c.toString()));
        return response.build();
    }

    /** Current authenticated session as seen by the backend (the frontend cannot read the HttpOnly JWT). */
    @GetMapping("/auth/session")
    public Map<String, Object> session(@AuthenticationPrincipal Jwt jwt) {
        return auth.currentSession(jwt);
    }

    /** CSRF token for SPAs (works cross-origin with credentials); send it back as the given header on mutations. */
    @GetMapping("/auth/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName(), "token", token.getToken());
    }

    public record LoginRequest(@NotBlank @Size(max = 8192) String authorizationCode,
                               @NotBlank @Pattern(regexp = "[A-Za-z0-9._~-]{43,128}") String codeVerifier,
                               @NotBlank @Size(max = 256) String state,
                               @NotBlank @Size(max = 2048) String redirectUri) {
        @Override
        public String toString() {
            return "Login Request[reacted]";
        }
    }

    public record OAuthRegistrationRequest(@NotBlank @Size(max = 128) String policyVersion,
                                           @NotNull @AssertTrue Boolean accepted) {
    }

    public record ReauthRequest(
            @NotBlank @Pattern(regexp = "PASSWORD_CHANGE|EMAIL_CHANGE|DEACTIVATE|ERASE") String purpose,
            @NotBlank @Pattern(regexp = "[1-9][0-9]{0,18}") String targetVersion,
            @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}") String codeChallenge,
            @NotBlank @Size(max = 2048) String redirectUri,
            @Email @Size(max = 320) String newEmail) {
    }

    public record ReauthCompleteRequest(@NotBlank String flowId,
                                        @NotBlank @Size(max = 8192) String authorizationCode,
                                        @NotBlank @Pattern(regexp = "[A-Za-z0-9._~-]{43,128}") String codeverifier,
                                        @NotBlank @Size(max = 256) String state) {

        @Override
        public String toString() {
            return "ReauthCompleteRequest[reacted]";
        }
    }

//    @PostMapping("/auth/authorization")
//    public Map<String, Object> authorization(@Valid @RequestBody AuthorizationRequest body, HttpServletRequest request, HttpServletResponse response) {
//        return auth.authorize(body.intent(), body.codeChallenge(), body.redirectUri(), body.providerAlias(), request, response);
//    }

    // POST /auth/authorization (client-supplied PKCE verifier) was replaced by GET /auth/google: the verifier,
    // state and nonce are now generated and stored server-side only.
}

//    @PostMapping("/auth/login")
//    public Map<String, Object> login(@Valid @RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
//        return auth.login(body.authorizationCode(), body.codeVerifier(), body.state(), body.redirectURI(), request, response);
//    }
//
//    @PostMapping("/auth/refresh")
//    public Map<String, Object> refresh(HttpServletRequest request, HttpServletResponse response) {
//        return auth.refresh(request, response);
//    }
//
//    @PostMapping("/auth/oauth-registration")
//    @ResponseStatus(HttpStatus.CREATED)
//    public Map<String, Object> register(@AuthenticationPrincipal Jwt jwt, @RequestHeader("Idempotency-Key") String key,
//                                        @Valid @RequestBody OAuthRegistrationRequest body,
//                                        HttpServletRequest request,
//                                        HttpServletResponse response) {
//        return auth.oauthRegistration(jwt, body.policyVersion(), body.accepted(), key, request, response);
//    }
//
//    @PostMapping("me/reauth")
//    @ResponseStatus(HttpStatus.CREATED)
//    public Map<String, Object> reauth(@AuthenticationPrincipal Jwt jwt,
//                                      @Valid @RequestBody ReauthRequest body,
//                                      HttpServletRequest request,
//                                      HttpServletResponse response) {
//        return reauth.start(access.require(jwt, "REAUTH"),
//                            body.purpose(),
//                            version(body.targetVersion()),
//                            body.codeChallenge(),
//                            body.redirectUri(),
//                            body.newEmail(), request, response);
//    }
//
//    @PostMapping("/me/reauth/complete")
//    public Map<String, Object> complete(@AuthenticationPrincipal Jwt jwt,
//                                        @Valid @RequestBody ReauthCompleteRequest body,
//                                        HttpServletRequest request,
//                                        HttpServletResponse response) {
//        return reauth.complete(access.require(jwt, "REAUTH"),
//                               body.flowId(),
//                               body.authorizationCode(),
//                               body.codeVerifier(),
//                               body.state(), request, response);
//    }
//
//    private static final long version(String value) {
//        try {
//            return Long.parseLong(value);
//        } catch (NumberFormatException e) {
//            throw IamException.badRequest("IAM_VERSION_INVALID", "Version is outside supported range");
//        }
//    }
//}
