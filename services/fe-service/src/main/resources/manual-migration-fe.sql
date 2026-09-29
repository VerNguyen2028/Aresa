-- FE-owned database only. Outbox entity is auto-created in development.
-- Production: migrate with Flyway, ddl-auto=validate and a separate migration role.
CREATE INDEX IF NOT EXISTS idx_fe_outbox_claim
  ON outbox_events(occurred_at)
  WHERE sent_at IS NULL;
