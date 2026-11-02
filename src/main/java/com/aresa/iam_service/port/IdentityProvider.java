package com.aresa.iam_service.port;

import java.net.URI;
import java.time.Instant;
import java.util.Optional;

public interface IdentityProvider {
    record Identity(String issuer, String subject, String email, boolean emailVerified,
                    String displayName, String sessionId, Instant authTime) {}
    record Tokens(String accessToken, String refreshToken, String idToken, long expiresIn, Identity identity) {
        @Override public String toString() {
            return "Tokens[redacted]"; 
        }
    }

    URI authorizationUri(String redirectUri, String state, String nonce, String codeChallenge, String providerAlias, boolean reauth);
    Tokens exchange(String code, String verifier, String redirectUri, String expectedNonce);
    Tokens refresh(String refreshToken);
    String createUser(String email, String password, String displayName, String operatedId);
//    void setPassword(String subject, String password);
//    void updateEmail(String subject, String email);
//    void setEmailVerified(String subject, String email, boolean verified);
//    void setEnabled(String subject, boolean enabled);
//    void revokeSession(String providerSessionId);
//    void logoutAll(String subject);
//    Optional<Identity> findByOperation(String operationId);
}
