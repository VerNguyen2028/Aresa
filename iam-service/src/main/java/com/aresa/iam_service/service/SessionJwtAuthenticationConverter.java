package com.aresa.iam_service.service;

import com.aresa.iam_service.entity.AccountStatus;
import com.aresa.iam_service.repository.AccountRepository;
import com.aresa.iam_service.repository.SessionRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Turns a signature-verified application JWT into an authentication, but only if its server-side session is still
 * active: not revoked, not expired, account ACTIVE and security version unchanged. Authorities come from the
 * database, never from client input.
 */
@Component
public class SessionJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {
    private final SessionRepository sessions;
    private final AccountRepository accounts;

    public SessionJwtAuthenticationConverter(SessionRepository sessions, AccountRepository accounts) {
        this.sessions = sessions;
        this.accounts = accounts;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        String sessionId = jwt.getClaimAsString("sid");
        String accountId = jwt.getSubject();

        SessionRepository.SessionState state = sessions.findState(sessionId)
                .orElseThrow(() -> new InvalidBearerTokenException("Session is not active"));

        if (!state.accountId().equals(accountId)
                || !state.active()
                || !AccountStatus.ACTIVE.name().equals(state.accountStatus())
                || state.securityVersion() != state.accountSecurityVersion()) {
            throw new InvalidBearerTokenException("Session is not active");
        }

        var authorities = accounts.roles(accountId).stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
        return new JwtAuthenticationToken(jwt, authorities, accountId);
    }
}
