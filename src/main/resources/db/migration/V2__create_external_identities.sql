
CREATE TABLE account_permission.External_Identity (
    external_identity_id UUID PRIMARY KEY,
    account_id UUID NOT NULL,
    provider VARCHAR(50) NOT NULL,
    subject VARCHAR(200) NOT NULL,
    linked_at TIMESTAMP NOT NULL,

    CONSTRAINT fk_external_identity_account_id
        FOREIGN KEY (account_id)
        REFERENCES account_permission.Account(account_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,

    CONSTRAINT uq_external_identity_provider_subject UNIQUE (provider, subject)
);