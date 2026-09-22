-- ============================================================
-- Database: gov (Moderation and Reporting Service)
-- Bounded context: An toàn nền tảng và giám sát quản trị
-- Nguồn: arc42 §5.1.12, §8.2, §8.3, §8.9
-- ============================================================

-- ------------------------------------------------------------
-- Extensions
-- ------------------------------------------------------------
CREATE EXTENSION IF NOT EXISTS "pgcrypto"; -- gen_random_uuid()

-- ------------------------------------------------------------
-- Enum types
-- ------------------------------------------------------------
CREATE TYPE report_target_type AS ENUM ('POST', 'COMPANY');
CREATE TYPE report_status AS ENUM ('PENDING', 'IN_REVIEW', 'RESOLVED', 'DISMISSED');
CREATE TYPE case_status AS ENUM ('OPEN', 'IN_REVIEW', 'CLOSED');
CREATE TYPE decision_type AS ENUM ('REMOVE_CONTENT', 'LOCK_ACCOUNT', 'DEACTIVATE_COMPANY', 'WARN', 'DISMISS');
CREATE TYPE decision_action_status AS ENUM ('PENDING', 'APPLIED', 'FAILED');
CREATE TYPE export_type AS ENUM ('XLSX', 'PDF');
CREATE TYPE export_job_status AS ENUM ('PENDING', 'RUNNING', 'DONE', 'FAILED');
CREATE TYPE outbox_status AS ENUM ('PENDING', 'SENT');

-- ============================================================
-- 1. abuse_report
-- Báo cáo vi phạm từ thành viên (POST /reports).
-- reporter_id không được lộ cho tác giả nội dung bị báo cáo.
-- ============================================================
CREATE TABLE abuse_report (
    report_id       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reporter_id     UUID NOT NULL,
    target_type     report_target_type NOT NULL,
    target_id       UUID NOT NULL,
    reason_code     VARCHAR(64) NOT NULL,
    description     TEXT,
    status          report_status NOT NULL DEFAULT 'PENDING',
    case_id         UUID,                   -- FK thêm sau khi tạo moderation_case
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Mỗi người chỉ có 1 báo cáo đang chờ cho cùng một đối tượng
CREATE UNIQUE INDEX ux_abuse_report_pending
    ON abuse_report (reporter_id, target_type, target_id)
    WHERE status = 'PENDING';

-- Hỗ trợ đếm rate-limit báo cáo công ty: tối đa 3 lần/người/trang/24h (UC-ORG04)
CREATE INDEX ix_abuse_report_rate_window
    ON abuse_report (reporter_id, target_type, target_id, created_at);

CREATE INDEX ix_abuse_report_case_id
    ON abuse_report (case_id);

-- ============================================================
-- 2. moderation_case
-- Gom một/nhiều report thành một case xử lý.
-- expected_version dùng cho optimistic concurrency khi 2 admin
-- cùng thao tác trên một case.
-- ============================================================
CREATE TABLE moderation_case (
    case_id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    target_type         report_target_type NOT NULL,
    target_id           UUID NOT NULL,
    status              case_status NOT NULL DEFAULT 'OPEN',
    evidence_ref        UUID,               -- tham chiếu FileObject tại MED
    expected_version    BIGINT NOT NULL DEFAULT 1,
    opened_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    closed_at           TIMESTAMPTZ
);

CREATE INDEX ix_moderation_case_target
    ON moderation_case (target_type, target_id);

-- Thêm FK ngược từ abuse_report sau khi moderation_case tồn tại
ALTER TABLE abuse_report
    ADD CONSTRAINT fk_abuse_report_case
    FOREIGN KEY (case_id) REFERENCES moderation_case(case_id);

-- ============================================================
-- 3. moderation_decision
-- Quyết định cuối cùng của case. action_status theo dõi việc
-- thực thi ở service sở hữu (IAM/ORG/FE) qua ACK bất đồng bộ.
-- ============================================================
CREATE TABLE moderation_decision (
    decision_id     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    case_id         UUID NOT NULL REFERENCES moderation_case(case_id),
    decided_by      UUID NOT NULL,          -- admin actor (ACT-05)
    decision_type   decision_type NOT NULL,
    internal_note   TEXT,                   -- không gửi cho reporter
    action_status   decision_action_status NOT NULL DEFAULT 'PENDING',
    target_service  VARCHAR(32),            -- IAM / ORG / FE
    decided_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    applied_at      TIMESTAMPTZ
);

CREATE INDEX ix_moderation_decision_case_id
    ON moderation_decision (case_id);

-- ============================================================
-- 4. content_rule_version
-- Bộ quy tắc kiểm duyệt theo phiên bản, không sửa rule cũ đã
-- áp dụng cho case đang mở.
-- ============================================================
CREATE TABLE content_rule_version (
    rule_version_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    version_no      INT NOT NULL,
    rules           JSONB NOT NULL,
    effective_from  TIMESTAMPTZ NOT NULL,
    created_by      UUID NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (version_no)
);

-- ============================================================
-- 5. admin_audit
-- Append-only. Không cho UPDATE/DELETE (thực thi bằng trigger
-- hoặc quyền DB REVOKE UPDATE, DELETE).
-- ============================================================
CREATE TABLE admin_audit (
    audit_id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id        UUID NOT NULL,
    action          VARCHAR(64) NOT NULL,
    resource_type   VARCHAR(32) NOT NULL,
    resource_id     UUID NOT NULL,
    before_state    JSONB,
    after_state     JSONB,
    reason          TEXT,
    occurred_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_admin_audit_resource
    ON admin_audit (resource_type, resource_id);

CREATE INDEX ix_admin_audit_actor
    ON admin_audit (actor_id, occurred_at);

-- ============================================================
-- 6. kpi_projection
-- Read-model eventual-consistent, populate bởi consumer đọc
-- event tối thiểu (ReportCreated, AccountRegistered,
-- JobPublished, ApplicationSubmitted...). Không dùng cho
-- quyết định nghiệp vụ.
-- ============================================================
CREATE TABLE kpi_projection (
    metric_name     VARCHAR(64) NOT NULL,
    period_start    TIMESTAMPTZ NOT NULL,
    period_end      TIMESTAMPTZ NOT NULL,
    value           NUMERIC NOT NULL DEFAULT 0,
    watermark_at    TIMESTAMPTZ NOT NULL,
    computed_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (metric_name, period_start)
);

-- ============================================================
-- 7. export_job
-- Theo dõi tác vụ xuất XLSX (Apache POI SXSSF) / PDF (PDFBox).
-- File kết quả lưu qua MED, chỉ giữ tham chiếu tại đây.
-- ============================================================
CREATE TABLE export_job (
    job_id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    requested_by    UUID NOT NULL,
    export_type     export_type NOT NULL,
    status          export_job_status NOT NULL DEFAULT 'PENDING',
    media_file_ref  UUID,               -- tham chiếu FileObject tại MED
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at    TIMESTAMPTZ
);

CREATE INDEX ix_export_job_requested_by
    ON export_job (requested_by, created_at);

-- ============================================================
-- 8. outbox_event (Transactional Outbox — §8.3, §8.9)
-- Ghi cùng transaction với state; relay publish sau commit
-- bằng lease + SKIP LOCKED.
-- ============================================================
CREATE TABLE outbox_event (
    event_id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    aggregate_type      VARCHAR(32) NOT NULL,   -- vd: 'moderation_case'
    aggregate_id        UUID NOT NULL,
    aggregate_version   BIGINT NOT NULL,
    event_type          VARCHAR(64) NOT NULL,   -- vd: 'ModerationActionRequested'
    payload             JSONB NOT NULL,
    status              outbox_status NOT NULL DEFAULT 'PENDING',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    sent_at             TIMESTAMPTZ
);

-- Dùng cho relay claim batch bằng lease + SKIP LOCKED
CREATE INDEX ix_outbox_event_pending
    ON outbox_event (created_at)
    WHERE status = 'PENDING';

-- ============================================================
-- 9. inbox_event (Consumer dedup — §8.3, §8.9)
-- Nhận ReportCreated, AccountRegistered, JobPublished,
-- ApplicationSubmitted và kết quả thực thi từ IAM/ORG/FE.
-- ============================================================
CREATE TABLE inbox_event (
    event_id        UUID NOT NULL,
    source_service  VARCHAR(32) NOT NULL,
    event_type      VARCHAR(64) NOT NULL,
    processed_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (event_id)
);

CREATE INDEX ix_inbox_event_type
    ON inbox_event (event_type, processed_at);

-- ============================================================
-- Quyền DB (role DDL vs role DML, theo §7.9.2 / §7.9.3)
-- ------------------------------------------------------------
-- Ví dụ minh họa; role thực tế cấp qua Key Vault + External
-- Secrets Operator, không hard-code trong migration.
-- ============================================================
-- REVOKE UPDATE, DELETE ON admin_audit FROM gov_api_role;
-- GRANT SELECT, INSERT ON admin_audit TO gov_api_role;
