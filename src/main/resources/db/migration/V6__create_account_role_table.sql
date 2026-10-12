--! Create Database --
-- CREATE DATABASE IAM;

--! Create schema --
-- CREATE SCHEMA Account_Permission;
-- CREATE SCHEMA Session_Security;
-- CREATE SCHEMA LifeCycle_Reconciliation;

--! Create table --





CREATE TABLE account_permission.Account_Role
(
    account_id UUID,
    role_id    UUID,

    PRIMARY KEY (account_id, role_id),

    CONSTRAINT fk_account_role_account_id
        FOREIGN KEY (account_id)
            REFERENCES account_permission.Account(account_id)
            ON DELETE CASCADE
            ON UPDATE CASCADE,

    CONSTRAINT fk_account_role_role_id
        FOREIGN KEY (role_id)
            REFERENCES account_permission.Role(role_id)
            ON DELETE CASCADE
            ON UPDATE CASCADE
);




