CREATE TABLE iam.identity_operation (
    operation_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY ,
    account_id VARCHAR(36) ,
    idempotency_key VARCHAR(200) NOT NULL UNIQUE ,
    -- The enum types "status"/"operation_type" never existed; use the same value sets as V5.
    status VARCHAR(36) NOT NULL CHECK(status IN ('PENDING', 'RUNNING', 'RECONCILING', 'SUCCEEDED', 'FAILED')) ,
    operation_type VARCHAR(36) NOT NULL CHECK(operation_type IN (
        'REGISTER' ,
        'PASSWORD_RESET' ,
        'PASSWORD_CHANGE' ,
        'EMAIL_CHANGE' ,
        'EMAIL_VERIFY' ,
        'SESSION_REVOKE' ,
        'ONBOARDING' ,
        'DEACTIVATE'
    )) ,
    attempt_count integer NOT NULL ,
    next_retry_at timestamptz ,
    created_at timestamptz NOT NULL ,
    completed_at timestamptz ,

    CONSTRAINT fk_identity_operation_user_entity
        FOREIGN KEY (account_id)
        REFERENCES keycloak.user_entity(id)
        ON DELETE SET NULL
        ON UPDATE CASCADE

);