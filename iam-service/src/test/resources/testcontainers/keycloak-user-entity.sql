-- Emulates the part of Keycloak's schema that IAM migrations V3-V6 reference (keycloak.user_entity.id).
CREATE SCHEMA IF NOT EXISTS keycloak;
CREATE TABLE IF NOT EXISTS keycloak.user_entity (id VARCHAR(36) PRIMARY KEY);
