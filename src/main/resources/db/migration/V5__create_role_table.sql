CREATE TABLE account_permission.Role (
    role_id UUID PRIMARY KEY ,
    code VARCHAR(20) UNIQUE NOT NULL ,
    name VARCHAR(20) UNIQUE
);