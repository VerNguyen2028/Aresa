BEGIN;

-- Existing deployments keep the same event format and allow the recruiter on a selection.
ALTER TABLE interview_event DROP CONSTRAINT IF EXISTS interview_event_check;
ALTER TABLE interview_event ADD CONSTRAINT interview_event_check CHECK (
    (kind = 'INTERVIEW_SELECTED' AND dedupe_key = application_id AND invitation IS NULL AND content IS NULL)
    OR
    (kind = 'INVITATION_SENT' AND invitation IS NOT NULL AND content IS NOT NULL
        AND sender_user_id IS NOT NULL AND octet_length(content) BETWEEN 1 AND 5000000)
);

COMMIT;
