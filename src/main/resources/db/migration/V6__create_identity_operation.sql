CREATE TABLE iam.identity_operation (
    operation_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY ,
    account_id VARCHAR(36) ,
    idempotency_key VARCHAR(200) NOT NULL UNIQUE ,
    status status NOT NULL ,
    operation_type operation_type NOT NULL ,
    attempt_count integer NOT NULL ,
    next_retry_at timestampz ,
    created_at timestampz NOT NULL ,
    completed_at timestampz ,

    CONSTRAINT fk_identity_operation_user_entity
        FOREIGN KEY (account_id)
        REFERENCES keycloak.user_entity(id)
        ON DELETE SET NULL
        ON UPDATE CASCADE

);