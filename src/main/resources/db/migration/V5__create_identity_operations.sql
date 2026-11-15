CREATE TABLE iam.identity_operations (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY ,
    account_id VARCHAR(36) NOT NULL ,
    idempotency_key UUID NOT NULL UNIQUE ,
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

    attempt_count int NOT NULL DEFAULT 0 ,
    next_retry_at timestamptz NOT NULL ,
    created_at timestamptz NOT NULL ,
    completed_at timestamptz ,
    updated_at timestamptz NOT NULL ,

    CONSTRAINT fk_identity_operations_user_entity
        FOREIGN KEY (account_id)
        REFERENCES keycloak.user_entity(id)
        ON DELETE SET NULL
        ON UPDATE CASCADE
);