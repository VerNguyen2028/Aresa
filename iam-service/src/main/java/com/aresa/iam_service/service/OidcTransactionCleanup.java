package com.aresa.iam_service.service;

import com.aresa.iam_service.repository.AuthRepository;
import com.aresa.iam_service.repository.SessionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Duration;

/** Periodically deletes expired OIDC transactions (they are already unusable once expired). */
@Configuration
@EnableScheduling
@ConditionalOnProperty(prefix = "iam", name = "oidc-transaction-cleanup-enabled", havingValue = "true", matchIfMissing = true)
public class OidcTransactionCleanup {
    private static final Logger log = LoggerFactory.getLogger(OidcTransactionCleanup.class);
    private final AuthRepository auth;
    private final SessionRepository sessions;

    public OidcTransactionCleanup(AuthRepository auth, SessionRepository sessions) {
        this.auth = auth;
        this.sessions = sessions;
    }

    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "${iam.oidc-transaction-cleanup-interval:PT15M}")
    public void purge() {
        try {
            int deleted = auth.deleteExpired(Duration.ofHours(1));
            sessions.clearExpiredLogoutHints();
            if (deleted > 0) {
                log.debug("Deleted {} expired OIDC transactions", deleted);
            }
        } catch (RuntimeException e) {
            log.warn("OIDC transaction cleanup failed: {}", e.getClass().getSimpleName());
        }
    }
}
