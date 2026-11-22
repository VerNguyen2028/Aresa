-- Initializes separate PostgreSQL roles and databases for Keycloak and the Spring Boot BFF.
CREATE USER keycloak WITH PASSWORD 'keycloak';
ALTER DATABASE keycloak OWNER TO keycloak;

\connect keycloak
ALTER SCHEMA public OWNER TO keycloak;
GRANT ALL ON SCHEMA public TO keycloak;

CREATE USER bff_app WITH PASSWORD 'bff_app';
CREATE DATABASE app_db OWNER bff_app;

\connect app_db
ALTER SCHEMA public OWNER TO bff_app;
GRANT ALL ON SCHEMA public TO bff_app;
