-- Run against aresa_rec when deploying the expiry task to an existing database.
CREATE INDEX IF NOT EXISTS job_expiry_idx ON job (application_deadline) WHERE status = 'PUBLISHED';
