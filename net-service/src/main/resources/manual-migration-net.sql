-- Run on NET-owned database ONLY, after backing up and cleaning duplicate PENDING pairs.
-- JPA ddl-auto update creates connection_pairs and outbox_events in the lab configuration.
-- Production: own this DDL in a reviewed Flyway migration using a migration-only DB role.
-- Legacy rows only: prior data uses UUID/ASCII IDs (verify before applying).
UPDATE connection_invitations
 SET pair_low_id=LEAST(sender_id COLLATE "C", receiver_id COLLATE "C"),
     pair_high_id=GREATEST(sender_id COLLATE "C", receiver_id COLLATE "C")
 WHERE pair_low_id IS NULL OR pair_high_id IS NULL;
-- Future rows are normalized in Java; the database indexes the stored canonical pair.
CREATE UNIQUE INDEX IF NOT EXISTS uk_pending_invitation_pair
 ON connection_invitations(pair_low_id, pair_high_id)
 WHERE status='PENDING';
CREATE INDEX IF NOT EXISTS idx_net_outbox_claim
  ON outbox_events(occurred_at)
  WHERE sent_at IS NULL;
-- hidden_connection_suggestions (UC-NET-13) được JPA ddl-auto tạo kèm unique (user_id, target_user_id);
-- production: đưa DDL bảng này vào Flyway migration cùng các bảng khác.

-- idempotency_records: bảng do Hibernate (ddl-auto=update) tự tạo; unique (principal_id, action, target, idempotency_key) nằm trong entity.
