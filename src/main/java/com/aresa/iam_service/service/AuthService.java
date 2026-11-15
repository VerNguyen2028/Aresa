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
        URI callback = callbackUri();
        frontendUrl(); // fail before redirecting the user if the post-login destination is not configured

        String state = CryptoSupport.randomToken();
        String verifier = CryptoSupport.randomToken(); // 32 random bytes -> 43 base64url chars (RFC 7636)
        String nonce = CryptoSupport.randomToken();
        String binding = CryptoSupport.randomToken();
        String challenge = CryptoSupport.s256CodeChallenge(verifier);
        String alias = googleAlias();
        Duration ttl = props.duration("oidc-transaction-ttl", Duration.ofMinutes(5));

        OidcTransaction tx = auth.create(CryptoSupport.sha256(state), CryptoSupport.sha256(binding),
                CryptoSupport.sha256(nonce), verifier, callback.toString(), alias, ttl);

        URI location = provider.authorizationUri(callback.toString(), state, nonce, challenge, alias, false);
        log.info("OIDC login transaction {} started", tx.id());
        return new LoginStart(location, cookies.transactionCookie(binding, ttl, callbackPath(callback)));
    }

    // ---------------------------------------------------------------- Phases C-E: callback

    public CallbackResult completeCallback(CallbackRequest request) {
        URI callback = callbackUri();
        URI frontend = frontendUrl();
        List<ResponseCookie> out = new ArrayList<>();
        out.add(cookies.clearTransactionCookie(callbackPath(callback)));

        String txId = null;
        try {
            OidcTransaction tx = validateTransaction(request, callback);
            txId = tx.id();

            IdentityProvider.Tokens kcTokens = exchange(request.code(), tx);
            IdentityProvider.Identity identity = kcTokens.identity();

            AccountProvisioningService.ProvisionedAccount provisioned = provision(identity);
            out.add(issueSession(provisioned, identity, request));

            log.info("OIDC login transaction {} completed for account {}", txId, provisioned.account().id());
            return new CallbackResult(frontend, out, null);
        } catch (AuthFlowException e) {
            log.warn("OIDC login transaction {} failed: {} ({})", txId == null ? "-" : txId, e.error, e.getMessage());
            return new CallbackResult(errorRedirect(e.error), out, e.error);
        }
    }

    private OidcTransaction validateTransaction(CallbackRequest request, URI callback) {
        String state = request.state();
        if (state == null || state.isBlank() || state.length() > MAX_STATE_LENGTH) {
            throw new AuthFlowException(AuthError.AUTH_STATE_INVALID, "missing state");
        }
        OidcTransaction tx = auth.findByStateHash(CryptoSupport.sha256(state))
                .orElseThrow(() -> new AuthFlowException(AuthError.AUTH_STATE_INVALID, "unknown state"));

        // Browser binding: the callback must come from the browser that started the transaction (login CSRF).
        if (request.bindingCookie() == null
                || !CryptoSupport.constantEquals(CryptoSupport.sha256(request.bindingCookie()), tx.browserBindingHash())) {
            throw new AuthFlowException(AuthError.AUTH_STATE_INVALID, "browser binding mismatch");
        }
        if (!tx.pending()) {
            throw new AuthFlowException(AuthError.AUTH_REPLAYED, "transaction already " + tx.status());
        }
        if (tx.expired()) {
            auth.markFailed(tx.id());
            throw new AuthFlowException(AuthError.AUTH_TRANSACTION_EXPIRED, "transaction expired");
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
        return tx;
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

    private AccountProvisioningService.ProvisionedAccount provision(IdentityProvider.Identity identity) {
        try {
            return provisioning.provision(identity);
        } catch (IamException e) {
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
                                        IdentityProvider.Identity identity, CallbackRequest request) {
        try {
            Account account = provisioned.account();
            Duration ttl = props.duration("session-ttl", Duration.ofHours(8));
            IamSession session = sessions.create(account.id(), identity.sessionId(), account.securityVersion(), ttl,
                    request.ipAddress(), request.userAgent());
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
     * Revokes the server-side session referenced by the cookie (if it is a valid app token) and clears the cookie.
     */
    public List<ResponseCookie> logout(Optional<String> authCookie) {
        authCookie.ifPresent(token -> {
            try {
                Jwt jwt = tokens.decode(token);
                if (sessions.revoke(jwt.getClaimAsString("sid"), jwt.getSubject())) {
                    log.info("Session {} revoked by logout", jwt.getClaimAsString("sid"));
                }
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
        String configured = props.get("frontend-error-url", "");
        URI base = configured == null || configured.isBlank() ? frontendUrl() : requiredUri("frontend-error-url", "IAM_FRONTEND_ERROR_URL");
        return UriComponentsBuilder.fromUri(base).replaceQueryParam("auth_error", error.name()).build(true).toUri();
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
