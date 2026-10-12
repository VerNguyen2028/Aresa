CREATE TYPE account_permission.Selected_Personal AS ENUM (
    'PERSONAL', 'ORGANIZATION'
);
CREATE TYPE account_permission.Onboarding_Status AS ENUM (
    'NOT_YET', 'CHECKED'
);

CREATE TABLE account_permission.Onboarding_Statuses (
    account_id UUID PRIMARY KEY,
    selected_personal Selected_Personal,
    status Onboarding_Status NOT NULL,
    profile_operation_id UUID,
    profile_ack_at timestamptz,
    completed_at timestamptz,

    CONSTRAINT fk_onboarding_status_account_id
        FOREIGN KEY (account_id)
        REFERENCES account_permission.Account(account_id)
        ON UPDATE CASCADE
        ON DELETE CASCADE
);