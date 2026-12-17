-- Reference contract transcribed from the provided REC diagram; apply manually to aresa_rec.
-- No service runs this script or creates/updates the production schema automatically.
CREATE TABLE job (
    job_id uuid PRIMARY KEY,
    original_job_id uuid REFERENCES job(job_id),
    company_id uuid NOT NULL,
    created_by_user_id uuid NOT NULL,
    title text NOT NULL,
    description text,
    requirements text,
    location text,
    employment_type text,
    work_mode text,
    skills text[] NOT NULL DEFAULT '{}',
    application_deadline timestamptz,
    status text NOT NULL,
    reapply_policy text,
    screening_questions jsonb NOT NULL DEFAULT '[]',
    published_at timestamptz,
    closed_at timestamptz,
    version bigint NOT NULL DEFAULT 0,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL
);

CREATE TABLE applicants (
    id uuid PRIMARY KEY,
    candidate_user_id uuid NOT NULL UNIQUE
);

CREATE TABLE job_application (
    id uuid PRIMARY KEY,
    job_id uuid NOT NULL REFERENCES job(job_id),
    company_id uuid NOT NULL,
    applicant_id uuid NOT NULL REFERENCES applicants(id),
    idempotency_key text NOT NULL,
    status text NOT NULL,
    job_snapshot jsonb NOT NULL,
    answers jsonb NOT NULL,
    cv_file_id uuid,
    cv_file_version text,
    cv_file_name text,
    cv_mime_type text,
    cv_size_bytes bigint,
    is_shortlisted boolean NOT NULL DEFAULT false,
    shortlisted_by_user_id uuid,
    shortlisted_at timestamptz,
    submitted_at timestamptz NOT NULL,
    withdrawn_at timestamptz,
    withdraw_reason text,
    version bigint NOT NULL DEFAULT 0,
    updated_at timestamptz NOT NULL,
    CONSTRAINT job_application_idempotency_uq UNIQUE (applicant_id, idempotency_key)
);

-- Additional integrity/index requirements for the API behavior, not extra business tables.
CREATE INDEX job_original_job_idx ON job (original_job_id) WHERE original_job_id IS NOT NULL;
CREATE INDEX job_public_updated_idx ON job (updated_at DESC, job_id DESC) WHERE status = 'PUBLISHED';
CREATE INDEX job_company_updated_idx ON job (company_id, updated_at DESC, job_id DESC);
CREATE INDEX job_expiry_idx ON job (application_deadline) WHERE status = 'PUBLISHED';
CREATE INDEX application_applicant_submitted_idx ON job_application (applicant_id, submitted_at DESC, id DESC);
CREATE INDEX application_job_submitted_idx ON job_application (job_id, submitted_at DESC, id DESC);
CREATE INDEX application_duplicate_idx ON job_application (applicant_id, job_id, status);

-- company_id, created_by_user_id, candidate_user_id, shortlisted_by_user_id and cv_file_id
-- reference other service domains logically; never create foreign keys across service databases.

-- Immutable CV files for the local REC attachment adapter.
CREATE TABLE IF NOT EXISTS candidate_cv (
    file_id uuid PRIMARY KEY,
    owner_user_id uuid NOT NULL,
    file_name varchar(255) NOT NULL,
    mime_type varchar(100) NOT NULL,
    size_bytes int NOT NULL CHECK (size_bytes BETWEEN 1 AND 5000000),
    content bytea NOT NULL CHECK (octet_length(content) = size_bytes),
    created_at timestamptz NOT NULL DEFAULT now()
);
-- Retain submitted attachments outside the candidate's active library.
ALTER TABLE candidate_cv ADD COLUMN IF NOT EXISTS deleted_at timestamptz;
CREATE INDEX IF NOT EXISTS candidate_cv_owner_latest
    ON candidate_cv (owner_user_id, created_at DESC, file_id DESC);

-- Interview letters and transactional event delivery from REC to NOT.
CREATE TABLE IF NOT EXISTS interview_event (
    id uuid PRIMARY KEY,
    application_id uuid NOT NULL REFERENCES job_application (id),
    kind text NOT NULL,
    dedupe_key uuid NOT NULL,
    sender_user_id uuid,
    created_at timestamptz NOT NULL,
    retry_at timestamptz NOT NULL DEFAULT now(),
    delivered_at timestamptz,
    invitation jsonb,
    content bytea,
    rejection_reason varchar(2000),
    UNIQUE (application_id, kind, dedupe_key),
    CONSTRAINT interview_event_check CHECK (
        (kind = 'INTERVIEW_SELECTED' AND dedupe_key = application_id
            AND invitation IS NULL AND content IS NULL)
        OR
        (kind = 'INVITATION_SENT' AND invitation IS NOT NULL AND sender_user_id IS NOT NULL
            AND (content IS NULL OR octet_length(content) BETWEEN 1 AND 5000000))
        OR
        (kind IN ('APPLICATION_SUBMITTED', 'APPLICATION_REVIEWING', 'APPLICATION_HIRED', 'APPLICATION_WITHDRAWN')
            AND dedupe_key = application_id AND sender_user_id IS NOT NULL
            AND invitation IS NULL AND content IS NULL AND rejection_reason IS NULL)
        OR
        (kind = 'APPLICATION_REJECTED' AND dedupe_key = application_id AND sender_user_id IS NOT NULL
            AND invitation IS NULL AND content IS NULL AND rejection_reason IS NOT NULL
            AND length(btrim(rejection_reason)) > 0)
    )
);

CREATE INDEX IF NOT EXISTS interview_event_retry_idx
    ON interview_event (retry_at, created_at, id) WHERE delivered_at IS NULL;

-- Include applications already in the interview stage when this schema is first applied.
INSERT INTO interview_event (id, application_id, kind, dedupe_key, created_at)
SELECT gen_random_uuid(), id, 'INTERVIEW_SELECTED', id, updated_at
FROM job_application
WHERE status = 'INTERVIEW'
ON CONFLICT (application_id, kind, dedupe_key) DO NOTHING;
