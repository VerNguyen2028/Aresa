package com.aresa.iam_service.service;

import com.aresa.iam_service.configuration.IamProperties;
import com.aresa.iam_service.entity.Account;
import com.aresa.iam_service.entity.IamSession;
import com.aresa.iam_service.exception.IamException;
import com.aresa.iam_service.keycloak.KeycloakIdentityProvider;
import com.aresa.iam_service.port.IdentityProvider;
import com.aresa.iam_service.repository.AccountRepository;
import com.aresa.iam_service.repository.AuthRepository;
import com.aresa.iam_service.repository.AuthRepository.OidcTransaction;
import com.aresa.iam_service.repository.SessionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Backend-for-Frontend orchestration of "Login with Google" through Keycloak (Authorization Code + PKCE + nonce),
 * followed by issuance of the application JWT in an HttpOnly cookie.
 */
@Service
public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final int MAX_STATE_LENGTH = 256;
    private static final int MAX_CODE_LENGTH = 4096;
    private static final String ADMIN_ENTRY = "app:admin";
    private static final String PASSWORD_CHANGE = "app:password:";
    private static final String COMPANY_LOGIN = "app:company-login";
    private static final String COMPANY_REGISTRATION = "app:company-registration";
    private static final String REGISTER_MEMBER_AFTER_LOGOUT = "aresa-register-member";
    private static final String REGISTER_COMPANY_AFTER_LOGOUT = "aresa-register-company";
    private static final String GOOGLE_LOGIN = "app:google-login";
    private static final String GOOGLE_REGISTER = "app:google-register";
    private static final String GOOGLE_COMPANY_REGISTER = "app:google-company-register";
    private static final String GOOGLE_AFTER_LOGOUT = "aresa-google";
    private static final String GOOGLE_REGISTER_AFTER_LOGOUT = "aresa-google-register";
    private static final String GOOGLE_COMPANY_AFTER_LOGOUT = "aresa-google-company";

    public record LoginStart(URI location, ResponseCookie transactionCookie) {}

    public record CallbackRequest(String code, String state, String error, String issuer,
                                  String bindingCookie, String ipAddress, String userAgent) {
        @Override
        public String toString() {
            return "CallbackRequest[redacted]";
        }
    }

    public record CallbackResult(URI location, List<ResponseCookie> cookies, AuthError error) {}

    /** Internal control-flow exception for callback failures; carries only non-sensitive information. */
    static final class AuthFlowException extends RuntimeException {
        final AuthError error;

        AuthFlowException(AuthError error, String detail) {
            super(detail, null, false, false);
            this.error = error;
        }
    }

    private final IamProperties props;
    private final IdentityProvider provider;
    private final AuthRepository auth;
    private final AccountProvisioningService provisioning;
    private final AccountRepository accounts;
    private final SessionRepository sessions;
    private final AppTokenService tokens;
    private final AuthCookies cookies;

    public AuthService(IamProperties props, IdentityProvider provider, AuthRepository auth,
                       AccountProvisioningService provisioning, AccountRepository accounts, SessionRepository sessions,
                       AppTokenService tokens, AuthCookies cookies) {
        this.provider = provider;
        this.props = props;
        this.auth = auth;
        this.provisioning = provisioning;
        this.accounts = accounts;
        this.sessions = sessions;
        this.tokens = tokens;
        this.cookies = cookies;
    }

    // ---------------------------------------------------------------- Phase A: initiate

    public LoginStart startGoogleLogin() {
        return startGoogleLogin("login");
    }

    public LoginStart startGoogleLogin(String entry) {
        return startLogin(entry, null);
    }

    LoginStart startPasswordChange(String accountId) {
        return startLogin("password", accountId);
    }

    private LoginStart startLogin(String entry, String passwordAccount) {
        URI callback = callbackUri();
        boolean hostedLocally = isLocalHostedLogin();
        boolean register = hostedLocally && ("register".equals(entry) || "company".equals(entry));
        boolean admin = hostedLocally && "admin".equals(entry);
        boolean forgot = "forgot".equals(entry);
        boolean verifyEmail = "verify-email".equals(entry);

        String state = CryptoSupport.randomToken();
        String verifier = CryptoSupport.randomToken(); // 32 random bytes -> 43 base64url chars (RFC 7636)
        String nonce = CryptoSupport.randomToken();
        String binding = CryptoSupport.randomToken();
        String challenge = CryptoSupport.s256CodeChallenge(verifier);
        String alias = passwordAccount == null && !forgot && !verifyEmail && (!hostedLocally || usesGoogle(entry)) ? googleAlias() : null;
        Duration ttl = forgot || verifyEmail
                ? props.duration("oidc-email-transaction-ttl", Duration.ofMinutes(30))
                : props.duration("oidc-transaction-ttl", Duration.ofMinutes(5));

        String transactionEntry = passwordAccount != null ? PASSWORD_CHANGE + passwordAccount : switch (entry) {
            case "google-register" -> GOOGLE_REGISTER;
            case "google-company-register" -> GOOGLE_COMPANY_REGISTER;
            case "company-login" -> hostedLocally ? COMPANY_LOGIN : GOOGLE_LOGIN;
            default -> admin ? ADMIN_ENTRY
                    : register && "company".equals(entry) ? COMPANY_REGISTRATION
                    : alias != null ? GOOGLE_LOGIN : null;
        };
        OidcTransaction tx = auth.create(CryptoSupport.sha256(state), CryptoSupport.sha256(binding),
                CryptoSupport.sha256(nonce), verifier, callback.toString(), transactionEntry, ttl);

        URI location = provider.authorizationUri(callback.toString(), state, nonce, challenge, alias,
                hostedLocally && !register && !forgot && !verifyEmail && passwordAccount == null);
        if (passwordAccount != null) {
            location = UriComponentsBuilder.fromUri(location).queryParam("kc_action", "UPDATE_PASSWORD").build(true).toUri();
        } else if (register) {
            location = UriComponentsBuilder.fromUri(location).queryParam("prompt", "create").build(true).toUri();
        } else if (forgot) {
            location = URI.create(location.toASCIIString().replace(
                    "/protocol/openid-connect/auth?", "/protocol/openid-connect/forgot-credentials?"));
        } else if (verifyEmail) {
            location = UriComponentsBuilder.fromUri(location).queryParam("kc_action", "VERIFY_EMAIL").build(true).toUri();
        }
        log.info("OIDC login transaction {} started", tx.id());
        return new LoginStart(location, cookies.transactionCookie(state, binding, ttl, callbackPath(callback)));
    }


    private boolean isLocalHostedLogin() {
        return "127.0.0.1".equals(frontendUrl().getHost())
                && "127.0.0.1".equals(URI.create(KeycloakIdentityProvider.issuer(props)).getHost());
    }

    public List<ResponseCookie> freshLocalLoginCookies(String entry) {
        return isLocalHostedLogin() && List.of("login", "company-login", "admin").contains(entry)
                ? cookies.clearKeycloakBrowserSession(URI.create(KeycloakIdentityProvider.issuer(props)).getRawPath() + "/")
                : List.of();
    }

    private static boolean usesGoogle(String entry) {
        return "google".equals(entry) || "google-register".equals(entry) || "google-company-register".equals(entry);
    }

    public Optional<URI> googleConfigurationError(String entry) {
        if (!usesGoogle(entry) || googleAlias() != null) return Optional.empty();
        return Optional.of(errorRedirect(AuthError.AUTH_GOOGLE_UNCONFIGURED));
    }

    public Optional<URI> signOutBeforeAccountEntry(String entry) {
        if (!isLocalHostedLogin()) return Optional.empty();
        String state = switch (entry) {
            case "register" -> REGISTER_MEMBER_AFTER_LOGOUT;
            case "company" -> REGISTER_COMPANY_AFTER_LOGOUT;
            case "google" -> GOOGLE_AFTER_LOGOUT;
            case "google-register" -> GOOGLE_REGISTER_AFTER_LOGOUT;
            case "google-company-register" -> GOOGLE_COMPANY_AFTER_LOGOUT;
            default -> null;
        };
        if (state == null) return Optional.empty();
        return Optional.of(UriComponentsBuilder
                .fromUriString(KeycloakIdentityProvider.issuer(props))
                .path("/protocol/openid-connect/logout")
                .queryParam("client_id", props.get("keycloak-client-id", "aresa-iam"))
                .queryParam("post_logout_redirect_uri", callbackUri())
                .queryParam("state", state)
                .build().encode().toUri());
    }

    public Optional<LoginStart> resumeAccountEntry(String state) {
        // These markers only open a new registration form. Login still validates a fresh OIDC state and binding cookie.
        if (REGISTER_MEMBER_AFTER_LOGOUT.equals(state) && isLocalHostedLogin()) {
            return Optional.of(startGoogleLogin("register"));
        }
        if (REGISTER_COMPANY_AFTER_LOGOUT.equals(state) && isLocalHostedLogin()) {
            return Optional.of(startGoogleLogin("company"));
        }
        if (googleAlias() != null && isLocalHostedLogin()) {
            if (GOOGLE_AFTER_LOGOUT.equals(state)) return Optional.of(startGoogleLogin("google"));
            if (GOOGLE_REGISTER_AFTER_LOGOUT.equals(state)) return Optional.of(startGoogleLogin("google-register"));
            if (GOOGLE_COMPANY_AFTER_LOGOUT.equals(state)) return Optional.of(startGoogleLogin("google-company-register"));
        }
        return Optional.empty();
    }

    // ---------------------------------------------------------------- Phases C-E: callback

    public CallbackResult completeCallback(CallbackRequest request) {
        URI callback = callbackUri();
        URI frontend = frontendUrl();
        List<ResponseCookie> out = new ArrayList<>();
        out.add(cookies.clearTransactionCookie(request.state(), callbackPath(callback)));

        String txId = null;
        String entry = null;
        try {
            OidcTransaction tx = findTransaction(request.state());
            txId = tx.id();
            entry = tx.providerAlias();
            validateTransaction(request, tx, callback);

            IdentityProvider.Tokens kcTokens = exchange(request.code(), tx);
            IdentityProvider.Identity identity = kcTokens.identity();

            boolean passwordChange = entry != null && entry.startsWith(PASSWORD_CHANGE);
            if (passwordChange && accounts.findByIdentity(identity.issuer(), identity.subject())
                    .filter(account -> (PASSWORD_CHANGE + account.id()).equals(tx.providerAlias())).isEmpty()) {
                throw new AuthFlowException(AuthError.AUTH_ACCOUNT_DISABLED, "password action account mismatch");
            }

            boolean admin = ADMIN_ENTRY.equals(entry);
            boolean company = COMPANY_REGISTRATION.equals(entry) || GOOGLE_COMPANY_REGISTER.equals(entry);
            if (admin && identity.providerAlias() != null) {
                throw new AuthFlowException(AuthError.AUTH_ACCOUNT_DISABLED, "administrator requires local authentication");
            }
            AccountProvisioningService.ProvisionedAccount provisioned = provision(identity, entry, company);
            if (admin && !provisioned.roles().contains("ADMIN")) {
                throw new AuthFlowException(AuthError.AUTH_ACCOUNT_DISABLED, "admin role required");
            }
            if (passwordChange) sessions.revokeAll(provisioned.account().id());
            out.add(issueSession(provisioned, kcTokens, request));

            log.info("OIDC login transaction {} completed for account {}", txId, provisioned.account().id());
            URI destination = passwordChange ? frontend.resolve("/settings") : admin ? frontend.resolve("/admin")
                    : company && provisioned.roles().contains("COMPANY") ? frontend.resolve("/company/settings") : frontend;
            return new CallbackResult(destination, out, null);
        } catch (AuthFlowException e) {
            log.warn("OIDC login transaction {} failed: {} ({})", txId == null ? "-" : txId, e.error, e.getMessage());
            return new CallbackResult(errorRedirect(e.error, entry), out, e.error);
        }
    }

    private OidcTransaction findTransaction(String state) {
        if (state == null || state.isBlank() || state.length() > MAX_STATE_LENGTH) {
            throw new AuthFlowException(AuthError.AUTH_STATE_INVALID, "missing state");
        }
        return auth.findByStateHash(CryptoSupport.sha256(state))
                .orElseThrow(() -> new AuthFlowException(AuthError.AUTH_STATE_INVALID, "unknown state"));
    }

    private void validateTransaction(CallbackRequest request, OidcTransaction tx, URI callback) {
        if (tx.expired()) {
            auth.markFailed(tx.id());
            throw new AuthFlowException(AuthError.AUTH_TRANSACTION_EXPIRED, "transaction expired");
        }
        // The callback must come from the browser that started this transaction.
        if (request.bindingCookie() == null
                || !CryptoSupport.constantEquals(CryptoSupport.sha256(request.bindingCookie()), tx.browserBindingHash())) {
            throw new AuthFlowException(AuthError.AUTH_STATE_INVALID, "browser binding mismatch");
        }
        if (!tx.pending()) {
            throw new AuthFlowException(AuthError.AUTH_REPLAYED, "transaction already " + tx.status());
        }
        if (request.error() != null && !request.error().isBlank()) {
            auth.markFailed(tx.id());
            AuthError error = "access_denied".equals(request.error()) ? AuthError.AUTH_CANCELLED : AuthError.AUTH_PROVIDER_ERROR;
            throw new AuthFlowException(error, "authorization error " + request.error().replaceAll("[^a-z_]", ""));
        }
        // RFC 9207: when Keycloak includes iss in the authorization response it must be our issuer (mix-up defense).
        if (request.issuer() != null && !request.issuer().equals(KeycloakIdentityProvider.issuer(props))) {
            auth.markFailed(tx.id());
            throw new AuthFlowException(AuthError.AUTH_PROVIDER_ERROR, "issuer mismatch in authorization response");
        }
        if (!callback.toString().equals(tx.redirectUri())) {
            auth.markFailed(tx.id());
            throw new AuthFlowException(AuthError.AUTH_CONFIGURATION_ERROR, "redirect URI changed during transaction");
        }
        if (request.code() == null || request.code().isBlank() || request.code().length() > MAX_CODE_LENGTH) {
            auth.markFailed(tx.id());
            throw new AuthFlowException(AuthError.AUTH_CODE_INVALID, "missing authorization code");
        }
        // One-time use: exactly one concurrent callback can consume the transaction.
        if (!auth.consume(tx.id())) {
            throw new AuthFlowException(AuthError.AUTH_REPLAYED, "transaction consumed concurrently");
        }
    }

    private IdentityProvider.Tokens exchange(String code, OidcTransaction tx) {
        try {
            return provider.exchange(code, tx.codeVerifier(), tx.redirectUri(), tx.nonceHash());
        } catch (IamException e) {
            AuthError error = switch (e.code()) {
                case "IAM_IDP_CODE_INVALID" -> AuthError.AUTH_CODE_INVALID;
                case "IAM_IDP_PKCE_FAILED" -> AuthError.AUTH_PKCE_FAILED;
                case "IAM_ID_TOKEN_INVALID" -> AuthError.AUTH_ID_TOKEN_INVALID;
                case "IAM_IDP_CONFIGURATION" -> AuthError.AUTH_CONFIGURATION_ERROR;
                default -> AuthError.AUTH_TOKEN_ENDPOINT_ERROR;
            };
            throw new AuthFlowException(error, e.code());
        }
    }

    private AccountProvisioningService.ProvisionedAccount provision(IdentityProvider.Identity identity,
                                                                    String entry, boolean company) {
        String alias = googleAlias();
        boolean registration = GOOGLE_REGISTER.equals(entry) || GOOGLE_COMPANY_REGISTER.equals(entry);
        boolean googleRoute = registration || GOOGLE_LOGIN.equals(entry) || (alias != null && alias.equals(entry));
        boolean googleIdentity = alias != null && alias.equals(identity.providerAlias());
        try {
            if (googleRoute || identity.providerAlias() != null) {
                if (!googleIdentity || !identity.emailVerified()) {
                    throw new AuthFlowException(AuthError.AUTH_GOOGLE_IDENTITY_REQUIRED, "verified Google login required");
                }
                return registration
                        ? provisioning.registerGoogle(identity, alias, company)
                        : provisioning.loginGoogle(identity, alias);
            }
            return company ? provisioning.provisionCompany(identity) : provisioning.provision(identity);
        } catch (IamException e) {
            if ("IAM_GOOGLE_NOT_REGISTERED".equals(e.code())) {
                throw new AuthFlowException(AuthError.AUTH_GOOGLE_REGISTRATION_REQUIRED, e.code());
            }
            if ("IAM_ACCOUNT_DISABLED".equals(e.code())) {
                throw new AuthFlowException(AuthError.AUTH_ACCOUNT_DISABLED, e.code());
            }
            if ("IAM_ID_TOKEN_INVALID".equals(e.code())) {
                throw new AuthFlowException(AuthError.AUTH_ID_TOKEN_INVALID, e.code());
            }
            throw new AuthFlowException(AuthError.AUTH_PROVISIONING_FAILED, e.code());
        } catch (DataAccessException | IllegalStateException e) {
            log.error("Account provisioning failed: {}", e.getClass().getSimpleName());
            throw new AuthFlowException(AuthError.AUTH_PROVISIONING_FAILED, e.getClass().getSimpleName());
        }
    }

    private ResponseCookie issueSession(AccountProvisioningService.ProvisionedAccount provisioned,
                                        IdentityProvider.Tokens providerTokens, CallbackRequest request) {
        try {
            Account account = provisioned.account();
            Duration ttl = props.duration("session-ttl", Duration.ofHours(8));
            String logoutHint = CryptoSupport.sealLogoutHint(providerTokens.idToken(), props.get("keycloak-client-secret", ""));
            IamSession session = sessions.create(account.id(), providerTokens.identity().sessionId(), account.securityVersion(), ttl,
                    request.ipAddress(), request.userAgent(), logoutHint);
            Instant issuedAt = session.createdAt();
            String jwt = tokens.issue(account.id(), session.id(), provisioned.roles(), issuedAt, session.expiresAt());
            return cookies.authCookie(jwt, Duration.between(issuedAt, session.expiresAt()));
        } catch (IamException | DataAccessException | JwtException e) {
            log.error("Application session creation failed: {}", e.getClass().getSimpleName());
            throw new AuthFlowException(AuthError.AUTH_SESSION_FAILED, e.getClass().getSimpleName());
        }
    }

    // ---------------------------------------------------------------- logout / session

    /**
     * Revokes the application session and terminates the corresponding Keycloak session.
     */
    public List<ResponseCookie> logout(Optional<String> authCookie) {
        authCookie.ifPresent(token -> {
            try {
                Jwt jwt = tokens.decode(token);
                String sessionId = jwt.getClaimAsString("sid");
                String accountId = jwt.getSubject();
                sessions.revokeAndReadLogoutHint(sessionId, accountId).ifPresent(hint -> {
                    try {
                        provider.logout(CryptoSupport.openLogoutHint(hint, props.get("keycloak-client-secret", "")), callbackUri());
                        sessions.clearLogoutHint(sessionId, accountId);
                    } catch (IamException | IllegalStateException e) {
                        log.warn("Keycloak logout failed for an already revoked application session");
                    }
                });
            } catch (JwtException e) {
                // Expired/invalid token: nothing to revoke (its session is expired or never existed).
            }
        });
        return List.of(cookies.clearAuthCookie());
    }

    public Map<String, Object> currentSession(Jwt jwt) {
        Account account = accounts.findById(jwt.getSubject())
                .orElseThrow(() -> IamException.unAuthenticated("IAM_UNAUTHENTICATED", "Session is not active."));
        String currentPolicy = props.get("current-policy", "");
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("accountId", account.id());
        view.put("email", account.email());
        view.put("emailVerified", account.emailVerified());
        view.put("displayName", account.displayName());
        view.put("status", account.status());
        view.put("roles", accounts.roles(account.id()));
        view.put("onboardingComplete", account.onboardingComplete());
        view.put("currentPolicyVersion", currentPolicy);
        view.put("policyAcceptanceRequired", !currentPolicy.equals(account.policyVersion()));
        view.put("sessionExpiresAt", jwt.getExpiresAt() == null ? null : jwt.getExpiresAt().toString());
        return view;
    }

    // ---------------------------------------------------------------- configuration helpers

    private URI callbackUri() {
        return requiredUri("oidc-callback-uri", "IAM_OIDC_CALLBACK_URI");
    }

    private URI frontendUrl() {
        return requiredUri("frontend-url", "IAM_FRONTEND_URL");
    }

    private URI errorRedirect(AuthError error) {
        return errorRedirect(error, null);
    }

    private URI errorRedirect(AuthError error, String entry) {
        if (ADMIN_ENTRY.equals(entry)) {
            return UriComponentsBuilder.fromUri(frontendUrl().resolve("/admin"))
                    .queryParam("auth_error", error.name()).build(true).toUri();
        }
        String configured = props.get("frontend-error-url", "");
        URI base = configured == null || configured.isBlank() ? frontendUrl() : requiredUri("frontend-error-url", "IAM_FRONTEND_ERROR_URL");
        var redirect = UriComponentsBuilder.fromUri(base).replaceQueryParam("auth_error", error.name());
        if (COMPANY_LOGIN.equals(entry)) redirect.replaceQueryParam("role", "company");
        return redirect.build(true).toUri();
    }

    private String googleAlias() {
        String alias = props.get("google-idp-alias", "google");
        return alias == null || alias.isBlank() ? null : alias.trim();
    }

    private URI requiredUri(String key, String env) {
        String value = props.get(key, "");
        try {
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException();
            }
            URI uri = URI.create(value.trim());
            boolean httpsOk = "https".equals(uri.getScheme())
                    || ("http".equals(uri.getScheme()) && props.flag("allow-insecure-http", false));
            if (!uri.isAbsolute() || uri.getHost() == null || uri.getUserInfo() != null || uri.getFragment() != null || !httpsOk) {
                throw new IllegalArgumentException();
            }
            return uri;
        } catch (IllegalArgumentException e) {
            log.error("Configuration iam.{} ({}) is missing or not an absolute https URL", key, env);
            throw IamException.unavailable("IAM_AUTH_CONFIGURATION", "Authentication is not configured.");
        }
    }

    private static String callbackPath(URI callback) {
        String path = callback.getRawPath();
        return path == null || path.isBlank() ? "/" : path;
    }
}
