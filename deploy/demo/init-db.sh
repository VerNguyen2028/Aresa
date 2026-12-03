#!/usr/bin/env bash
(
  set -eu
  psql -X -v ON_ERROR_STOP=1 -U postgres -d postgres \
    -v iam_pass="$DEMO_IAM_DB_PASSWORD" -v org_pass="$DEMO_ORG_DB_PASSWORD" \
    -v rec_pass="$DEMO_REC_DB_PASSWORD" -v kc_pass="$DEMO_KEYCLOAK_DB_PASSWORD" <<'SQL'
CREATE ROLE aresa_iam LOGIN PASSWORD :'iam_pass';
CREATE ROLE aresa_org LOGIN PASSWORD :'org_pass';
CREATE ROLE aresa_rec LOGIN PASSWORD :'rec_pass';
CREATE ROLE aresa_keycloak LOGIN PASSWORD :'kc_pass';
CREATE DATABASE aresa_iam OWNER aresa_iam;
CREATE DATABASE aresa_org OWNER aresa_org;
CREATE DATABASE aresa_rec OWNER aresa_rec;
CREATE DATABASE aresa_keycloak OWNER aresa_keycloak;
REVOKE CONNECT ON DATABASE aresa_iam, aresa_org, aresa_rec, aresa_keycloak FROM PUBLIC;
SQL
  psql -X -v ON_ERROR_STOP=1 -U postgres -d aresa_org -c 'SET ROLE aresa_org' -f /demo/org-schema.sql
  psql -X -v ON_ERROR_STOP=1 -U postgres -d aresa_rec -c 'SET ROLE aresa_rec' -f /demo/rec-schema.sql
  psql -X -v ON_ERROR_STOP=1 -U postgres -d postgres -f /demo/seed.sql
)
