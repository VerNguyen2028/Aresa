LOCK TABLE conversations, participants, messages IN SHARE ROW EXCLUSIVE MODE;

-- A recruitment thread belongs to the candidate participant recorded when REC authorized the conversation.
CREATE TEMP TABLE msg_thread_candidates ON COMMIT DROP AS
SELECT c.id, c.company_id, c.created_at, COALESCE(c.candidate_id, p.account_id) AS candidate_id
FROM conversations c
LEFT JOIN LATERAL (
    SELECT (array_agg(account_id))[1] AS account_id
    FROM participants
    WHERE conversation_id = c.id AND role = 'CANDIDATE'
    HAVING count(*) = 1
) p ON c.candidate_id IS NULL
WHERE c.type = 'RECRUITING' AND c.merged_into_id IS NULL;

-- Retain the oldest thread and keep old IDs as aliases to it.
CREATE TEMP TABLE msg_thread_merge ON COMMIT DROP AS
SELECT id, canonical
FROM (
    SELECT id,
           first_value(id) OVER (pair ORDER BY created_at, id) AS canonical,
           count(*) OVER (pair) AS thread_count
    FROM msg_thread_candidates
    WHERE company_id IS NOT NULL AND candidate_id IS NOT NULL
    WINDOW pair AS (PARTITION BY company_id, candidate_id)
) grouped
WHERE thread_count > 1;

-- Resolve client IDs shared across legacy threads before moving any messages.
WITH collisions AS (
    SELECT m.id, row_number() OVER (
        PARTITION BY t.canonical, m.sender_id, m.client_message_id
        ORDER BY (t.id <> t.canonical), m.created_at, m.id
    ) AS duplicate_number
    FROM messages m JOIN msg_thread_merge t ON t.id = m.conversation_id
)
UPDATE messages m SET client_message_id = gen_random_uuid()
FROM collisions d WHERE m.id = d.id AND d.duplicate_number > 1;

WITH ordered AS (
    SELECT m.id, t.canonical, row_number() OVER (
        PARTITION BY t.canonical ORDER BY m.created_at, m.conversation_id, m.sequence, m.id
    ) AS new_sequence
    FROM messages m JOIN msg_thread_merge t ON t.id = m.conversation_id
)
UPDATE messages m SET conversation_id = o.canonical, sequence = o.new_sequence
FROM ordered o WHERE m.id = o.id;

-- Existing read cursors refer to the old sequence numbers. Let the merged history be read again.
INSERT INTO participants (id, conversation_id, account_id, role, archived, muted, unread_reminder, last_read_seq)
SELECT gen_random_uuid(), t.canonical, p.account_id,
       CASE WHEN bool_or(p.role = 'CANDIDATE') THEN 'CANDIDATE' ELSE 'RECRUITER' END,
       bool_and(p.archived), bool_or(p.muted), bool_or(p.unread_reminder), 0
FROM participants p JOIN msg_thread_merge t ON t.id = p.conversation_id
GROUP BY t.canonical, p.account_id
ON CONFLICT (conversation_id, account_id) DO UPDATE
SET archived = EXCLUDED.archived, muted = EXCLUDED.muted,
    unread_reminder = EXCLUDED.unread_reminder, last_read_seq = EXCLUDED.last_read_seq;

UPDATE conversations c SET merged_into_id = t.canonical
FROM msg_thread_merge t
WHERE t.id <> t.canonical AND (c.id = t.id OR c.merged_into_id = t.id);

UPDATE conversations c SET candidate_id = t.candidate_id
FROM msg_thread_candidates t
WHERE c.id = t.id AND c.candidate_id IS NULL AND t.candidate_id IS NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS msg_recruitment_company_candidate_uq
ON conversations (company_id, candidate_id)
WHERE type = 'RECRUITING' AND merged_into_id IS NULL;
