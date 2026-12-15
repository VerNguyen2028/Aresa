BEGIN;

ALTER TABLE job ADD COLUMN IF NOT EXISTS original_job_id uuid REFERENCES job(job_id);
CREATE INDEX IF NOT EXISTS job_original_job_idx ON job (original_job_id) WHERE original_job_id IS NOT NULL;

COMMIT;
