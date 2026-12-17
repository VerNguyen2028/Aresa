#!/usr/bin/env bash
set -eu

psql -X -v ON_ERROR_STOP=1 -U postgres -d postgres <<'SQL'
\getenv gov_pass DEMO_GOV_DB_PASSWORD
SELECT format('CREATE ROLE aresa_gov LOGIN PASSWORD %L', :'gov_pass')
    WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'aresa_gov') \gexec
SELECT 'CREATE DATABASE aresa_gov OWNER aresa_gov'
    WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'aresa_gov') \gexec
REVOKE CONNECT ON DATABASE aresa_gov FROM PUBLIC;
SQL

psql -X -v ON_ERROR_STOP=1 -U postgres -d aresa_org -c 'SET ROLE aresa_org' -f /demo/org-verification-documents.sql
psql -X -v ON_ERROR_STOP=1 -U postgres -d aresa_org -c 'SET ROLE aresa_org' -f /demo/org-verification-notices.sql
