BEGIN;

ALTER TABLE interview_event ADD COLUMN IF NOT EXISTS rejection_reason varchar(2000);
ALTER TABLE interview_event DROP CONSTRAINT IF EXISTS interview_event_check;
ALTER TABLE interview_event ADD CONSTRAINT interview_event_check CHECK (
    (kind = 'INTERVIEW_SELECTED' AND dedupe_key = application_id AND invitation IS NULL AND content IS NULL)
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
);

COMMIT;
