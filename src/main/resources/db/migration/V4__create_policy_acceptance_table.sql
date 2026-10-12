CREATE TABLE account_permission.Policy_Acceptance (
    acceptance_id UUID PRIMARY KEY ,
    account_id UUID ,
    policy_version VARCHAR(20) NOT NULL ,
    accepted_at TIMESTAMP NOT NULL ,
    ip_address inet NOT NULL ,

    CONSTRAINT fk_policy_acceptance_account_id
        FOREIGN KEY (account_id)
        REFERENCES account_permission.Account(account_id)
        ON UPDATE CASCADE
        ON DELETE CASCADE,



    CONSTRAINT uq_policy_acceptance_account_id_policy_version UNIQUE (account_id, policy_version)
);
