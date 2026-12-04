-- Reference contract for the two-table ORG design. Apply manually to a NEW/confirmed schema.
-- The application validates schema; it never runs this file or changes your database.
CREATE TABLE company_page (
    account_id uuid PRIMARY KEY,
    company_id uuid NOT NULL UNIQUE,
    slug text NOT NULL UNIQUE,
    name text NOT NULL,
    description text,
    industry text,
    location text,
    logo_file_id uuid,
    cover_file_id uuid,
    contact_email text,
    contact_phone text,
    website text,
    follow_enabled boolean NOT NULL,
    messaging_enabled boolean NOT NULL,
    status text NOT NULL,
    verified_at timestamptz,
    deactivated_at timestamptz,
    deactivation_reason text,
    created_by_user_id uuid NOT NULL,
    version bigint NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL
);

CREATE TABLE company_logo (
    file_id uuid PRIMARY KEY,
    png bytea NOT NULL CHECK (octet_length(png) BETWEEN 8 AND 1048576)
);

CREATE TABLE page_verification_request (
    company_id uuid PRIMARY KEY REFERENCES company_page (company_id),
    requested_by_user_id uuid NOT NULL,
    idempotency_key text NOT NULL,
    business_info jsonb NOT NULL,
    evidence jsonb NOT NULL,
    status text NOT NULL,
    reviewed_by_user_id uuid,
    reviewed_at timestamptz,
    decision_reason text,
    version bigint NOT NULL,
    submitted_at timestamptz NOT NULL
);

CREATE INDEX company_page_public_idx ON company_page (name, company_id) WHERE status = 'VERIFIED';
CREATE INDEX page_verification_queue_idx ON page_verification_request (status, submitted_at, company_id);

-- User identifiers reference IAM logically; file identifiers reference MEDIA logically.
-- There are no cross-database foreign keys.
