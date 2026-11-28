
CREATE TABLE iam.security_audit_event (
    event_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY ,
    account_id VARCHAR(36) ,
    event_type VARCHAR(200) NOT NULL ,
    outcome VARCHAR(16) NOT NULL CHECK(outcome IN ('SUCCESS', 'FAILURE', 'UNKNOWN')),
    ip_address inet ,
    occurred_at timestamptz NOT NULL
);

-- IAM owns application accounts. The account table is created in V7, so the
-- foreign key is added there instead of depending on Keycloak's private schema.
