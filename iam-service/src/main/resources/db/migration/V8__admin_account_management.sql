ALTER TABLE iam.account
    ADD COLUMN deleted_at timestamptz,
    ADD CONSTRAINT ck_account_deleted_inactive CHECK (deleted_at IS NULL OR status = 'INACTIVE');

ALTER TABLE iam.security_audit_event
    ADD COLUMN actor_account_id varchar(36) REFERENCES iam.account(id) ON DELETE SET NULL,
    ADD COLUMN reason varchar(1000);

CREATE INDEX ix_admin_account_audit ON iam.security_audit_event (account_id, event_id DESC)
    WHERE reason IS NOT NULL;
