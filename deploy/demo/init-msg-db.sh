#!/usr/bin/env bash
set -eu

psql -X -v ON_ERROR_STOP=1 -U postgres -d postgres <<'SQL'
\getenv msg_pass DEMO_MSG_DB_PASSWORD
SELECT format('CREATE ROLE aresa_msg LOGIN PASSWORD %L', :'msg_pass')
    WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'aresa_msg') \gexec
SELECT 'CREATE DATABASE aresa_msg OWNER aresa_msg'
    WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'aresa_msg') \gexec
REVOKE CONNECT ON DATABASE aresa_msg FROM PUBLIC;
SQL
