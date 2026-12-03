CREATE TABLE iam.google_registration (
    account_id VARCHAR(36) NOT NULL REFERENCES iam.account(id) ON DELETE CASCADE,
    provider_alias VARCHAR(128) NOT NULL,
    registered_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (account_id, provider_alias)
);
