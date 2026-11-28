-- Google (via Keycloak) OIDC login: application accounts, roles, OIDC transactions and app sessions.
-- Column sets follow the existing domain records: entity.Account, entity.IamSession and AuthRepository.Flow.

-- Application account. Linked to the Keycloak identity by the stable (issuer, subject) pair, never by email.
CREATE TABLE iam.account (
    id                  VARCHAR(36)  PRIMARY KEY,
    issuer              VARCHAR(512) NOT NULL,
    subject             VARCHAR(255) NOT NULL,
    email               VARCHAR(320),
    email_verified      BOOLEAN      NOT NULL DEFAULT FALSE,
    status              VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE', 'LOCKED')),
    security_version    BIGINT       NOT NULL DEFAULT 1 CHECK (security_version >= 1),
    email_version       BIGINT       NOT NULL DEFAULT 1 CHECK (email_version >= 1),
    onboarding_complete BOOLEAN      NOT NULL DEFAULT FALSE,
    policy_version      VARCHAR(128),
    policy_accepted_at  timestamptz,
    display_name        VARCHAR(255),
    local_credential    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at          timestamptz  NOT NULL DEFAULT now(),
    updated_at          timestamptz  NOT NULL DEFAULT now(),

    -- Guarantees a single account per Keycloak identity, also under concurrent callbacks.
    CONSTRAINT uq_account_identity UNIQUE (issuer, subject),
    CHECK ((policy_version IS NULL) = (policy_accepted_at IS NULL))
);

-- Application roles. Owned by IAM; never populated from client input or the Google profile.
CREATE TABLE iam.account_role (
    account_id VARCHAR(36) NOT NULL REFERENCES iam.account(id) ON DELETE CASCADE,
    role       VARCHAR(64) NOT NULL CHECK (role ~ '^[A-Z][A-Z0-9_]{0,63}$'),
    granted_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (account_id, role)
);

ALTER TABLE iam.security_audit_event
    ADD CONSTRAINT fk_security_audit_event_account
    FOREIGN KEY (account_id)
    REFERENCES iam.account(id)
    ON DELETE SET NULL
    ON UPDATE CASCADE;

ALTER TABLE iam.outbox_events
    ADD CONSTRAINT fk_outbox_event_account FOREIGN KEY (account_id)
    REFERENCES iam.account(id) ON DELETE CASCADE ON UPDATE CASCADE;

ALTER TABLE iam.identity_operations
    ADD CONSTRAINT fk_identity_operations_account FOREIGN KEY (account_id)
    REFERENCES iam.account(id) ON DELETE CASCADE ON UPDATE CASCADE;

ALTER TABLE iam.identity_operation
    ADD CONSTRAINT fk_identity_operation_account FOREIGN KEY (account_id)
    REFERENCES iam.account(id) ON DELETE SET NULL ON UPDATE CASCADE;

-- Server-side Client -> Keycloak authorization transaction (state + PKCE + nonce + browser binding).
-- state, nonce and the browser binding cookie are stored only as SHA-256 hashes.
-- code_verifier must be stored in clear because it is sent to the token endpoint; rows live minutes only.
CREATE TABLE iam.oidc_transaction (
    id                   VARCHAR(36)   PRIMARY KEY,
    state_hash           CHAR(64)      NOT NULL UNIQUE,
    browser_binding_hash CHAR(64)      NOT NULL,
    nonce_hash           CHAR(64)      NOT NULL,
    code_verifier        VARCHAR(128)  NOT NULL,
    redirect_uri         VARCHAR(2048) NOT NULL,
    provider_alias       VARCHAR(128),
    status               VARCHAR(16)   NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'CONSUMED', 'FAILED')),
    created_at           timestamptz   NOT NULL DEFAULT now(),
    expires_at           timestamptz   NOT NULL,
    consumed_at          timestamptz,

    CHECK (expires_at > created_at),
    CHECK ((status = 'PENDING') = (consumed_at IS NULL))
);

CREATE INDEX ix_oidc_transaction_expires_at ON iam.oidc_transaction (expires_at);

-- Application session backing the ARESA_AUTH JWT cookie (revocable server-side).
CREATE TABLE iam.session (
    id                  VARCHAR(36)  PRIMARY KEY,
    account_id          VARCHAR(36)  NOT NULL REFERENCES iam.account(id) ON DELETE CASCADE,
    provider_session_id VARCHAR(255),
    created_at          timestamptz  NOT NULL DEFAULT now(),
    last_seen_at        timestamptz  NOT NULL DEFAULT now(),
    expires_at          timestamptz  NOT NULL,
    revoked_at          timestamptz,
    security_version    BIGINT       NOT NULL,
    ip_address          VARCHAR(45),
    browser             VARCHAR(512),

    CHECK (expires_at > created_at)
);

CREATE INDEX ix_session_account_id ON iam.session (account_id);
CREATE INDEX ix_session_expires_at ON iam.session (expires_at);
