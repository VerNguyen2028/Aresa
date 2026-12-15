ALTER TABLE candidate_cv ADD COLUMN IF NOT EXISTS deleted_at timestamptz;
