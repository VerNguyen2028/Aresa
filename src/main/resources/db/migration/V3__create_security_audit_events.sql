
CREATE TABLE iam.security_audit_event (
    event_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY ,
    account_id VARCHAR(36) ,
    event_type VARCHAR(200) NOT NULL ,
    outcome VARCHAR(16) NOT NULL CHECK(outcome IN ('SUCCESS', 'FAILURE', 'UNKNOWN')),
    ip_address inet ,
    occurred_at timestamptz NOT NULL ,

    CONSTRAINT fk_security_audit_event_user_entity
        FOREIGN KEY (account_id)
        REFERENCES keycloak.user_entity(id)
        ON DELETE SET NULL
        ON UPDATE CASCADE
);

-- user_entity is a KeyCloak's predefined table.