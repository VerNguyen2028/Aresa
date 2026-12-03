package com.aresa.iam_service.service;

import com.aresa.iam_service.configuration.IamProperties;
import com.aresa.iam_service.entity.Account;
import com.aresa.iam_service.entity.AccountStatus;
import com.aresa.iam_service.exception.IamException;
import com.aresa.iam_service.port.IdentityProvider.Identity;
import com.aresa.iam_service.repository.AccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Finds or creates the application account for a verified Keycloak identity (issuer + subject).
 */
@Service
public class AccountProvisioningService {
    private static final Logger log = LoggerFactory.getLogger(AccountProvisioningService.class);

    public record ProvisionedAccount(Account account, List<String> roles, boolean created) {}

    private final AccountRepository accounts;
    private final String defaultRole;

    public AccountProvisioningService(AccountRepository accounts, IamProperties props) {
        this.accounts = accounts;
        String role = props.get("default-role", "USER");
        this.defaultRole = role == null ? "" : role.trim();
        if (!defaultRole.isEmpty() && !defaultRole.matches("[A-Z][A-Z0-9_]{0,63}")) {
            throw new IllegalStateException("iam.default-role must match [A-Z][A-Z0-9_]{0,63}");
        }
    }

    @Transactional
    public ProvisionedAccount provision(Identity identity) {
        return provision(identity, defaultRole);
    }

    @Transactional
    public ProvisionedAccount provisionCompany(Identity identity) {
        return provision(identity, "COMPANY");
    }

    @Transactional
    public ProvisionedAccount registerGoogle(Identity identity, String alias, boolean company) {
        ProvisionedAccount account = provision(identity, company ? "COMPANY" : defaultRole);
        accounts.registerGoogle(account.account().id(), alias);
        return account;
    }

    @Transactional
    public ProvisionedAccount loginGoogle(Identity identity, String alias) {
        Account account = accounts.findByIdentity(identity.issuer(), identity.subject())
                .filter(existing -> accounts.hasGoogleRegistration(existing.id(), alias))
                .orElseThrow(() -> IamException.forbidden("IAM_GOOGLE_NOT_REGISTERED", "Google account must be registered first."));
        return complete(account, identity, false);
    }

    private ProvisionedAccount provision(Identity identity, String initialRole) {
        if (identity.issuer() == null || identity.subject() == null || identity.subject().isBlank()) {
            throw new IamException(401, "IAM_ID_TOKEN_INVALID", "Identity token is invalid.", false);
        }

        boolean created = false;
        Account account = accounts.findByIdentity(identity.issuer(), identity.subject()).orElse(null);

        if (account == null) {
            String id = UUID.randomUUID().toString();
            // ON CONFLICT DO NOTHING: a concurrent callback for the same identity waits on the unique index
            // and then re-reads the row committed by the winner instead of creating a duplicate.
            created = accounts.insertIfAbsent(id, identity.issuer(), identity.subject(), identity.email(),
                    identity.emailVerified(), identity.displayName());
            if (created && !initialRole.isEmpty()) {
                accounts.grantRole(id, initialRole);
            }
            account = accounts.findByIdentity(identity.issuer(), identity.subject())
                    .orElseThrow(() -> new IllegalStateException("Provisioned account not found"));
        }

        return complete(account, identity, created);
    }

    private ProvisionedAccount complete(Account account, Identity identity, boolean created) {
        if (!AccountStatus.ACTIVE.name().equals(account.status())) {
            throw IamException.forbidden("IAM_ACCOUNT_DISABLED", "Account access is blocked.");
        }

        if (!created) {
            // Profile attributes only; roles and status are owned by IAM and never taken from the IdP profile.
            accounts.updateProfile(account.id(), identity.email(), identity.emailVerified(), identity.displayName());
            account = accounts.findById(account.id()).orElseThrow();
        }

        if (created) {
            log.info("Provisioned application account {}", account.id());
        }
        return new ProvisionedAccount(account, accounts.roles(account.id()), created);
    }
}
