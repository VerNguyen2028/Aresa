CREATE TYPE account_permission.Account_Status AS ENUM (
    'PENDING', 'ACTIVE', 'LOCKED', 'DELETED'
);

CREATE TABLE account_permission.Account (
    account_id UUID PRIMARY KEY,
    normalized_email VARCHAR(50) UNIQUE NOT NULL,
    email_verified TIMESTAMP,
    idp_subject VARCHAR(200) UNIQUE,
    status Account_Status NOT NULL ,
    security_version BIGINT NOT NULL ,
    lifecycle_version BIGINT NOT NULL ,
    created_at TIMESTAMP NOT NULL ,
    updated_at TIMESTAMP NOT NULL
);
