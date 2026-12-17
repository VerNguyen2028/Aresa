CREATE TABLE IF NOT EXISTS verification_notice_queue (
    event_id uuid PRIMARY KEY,
    company_id uuid NOT NULL,
    recipient_id uuid NOT NULL,
    title text NOT NULL,
    reason text NOT NULL,
    retry_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS verification_notice_due_idx ON verification_notice_queue (retry_at);
