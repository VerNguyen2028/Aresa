package com.aresa.iam_service.service;

/**
 * Non-sensitive error codes returned to the frontend (as {@code ?auth_error=CODE}) when the login callback fails.
 */
public enum AuthError {
    AUTH_GOOGLE_UNCONFIGURED,
    AUTH_GOOGLE_IDENTITY_REQUIRED,
    AUTH_GOOGLE_REGISTRATION_REQUIRED,
    AUTH_CANCELLED,             // user cancelled at Google/Keycloak (OAuth error=access_denied)
    AUTH_PROVIDER_ERROR,        // Keycloak/Google returned another OAuth error
    AUTH_STATE_INVALID,         // missing/unknown state or browser binding mismatch (login CSRF)
    AUTH_TRANSACTION_EXPIRED,   // transaction TTL elapsed
    AUTH_REPLAYED,              // transaction already consumed/failed (callback replay)
    AUTH_CODE_INVALID,          // Keycloak rejected the authorization code (invalid_grant)
    AUTH_PKCE_FAILED,           // Keycloak rejected the code_verifier
    AUTH_TOKEN_ENDPOINT_ERROR,  // token endpoint unavailable / invalid response
    AUTH_ID_TOKEN_INVALID,      // ID token failed signature/claims/nonce validation
    AUTH_ACCOUNT_DISABLED,      // application account is INACTIVE or LOCKED
    AUTH_PROVISIONING_FAILED,   // account lookup/creation failed
    AUTH_SESSION_FAILED,        // app session / JWT / cookie creation failed
    AUTH_CONFIGURATION_ERROR    // backend misconfiguration (client credentials, redirect URI...)
}
