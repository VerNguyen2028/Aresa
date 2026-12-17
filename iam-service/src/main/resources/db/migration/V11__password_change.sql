CREATE TABLE iam.password_change (
    account_id varchar(36) PRIMARY KEY REFERENCES iam.account(id) ON DELETE CASCADE,
    session_id varchar(36) NOT NULL,
    email_version bigint NOT NULL,
    sent_at timestamptz NOT NULL DEFAULT now(),
    expires_at timestamptz NOT NULL DEFAULT now() + interval '5 minutes',
    attempts integer NOT NULL DEFAULT 0,
    code_hash varchar(80)
);
