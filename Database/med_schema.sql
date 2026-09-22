-- ============================================================
-- Database: med (Media Service)
-- Bounded context: Vòng đời tài sản tệp
-- Nguồn: arc42 §5.1.11, §8.2, §8.3, §8.9
-- ============================================================

-- ------------------------------------------------------------
-- Extensions
-- ------------------------------------------------------------
CREATE EXTENSION IF NOT EXISTS "pgcrypto"; -- gen_random_uuid()

-- ------------------------------------------------------------
-- Enum types
-- ------------------------------------------------------------
CREATE TYPE upload_session_status AS ENUM ('INITIATED', 'COMPLETED', 'EXPIRED');
CREATE TYPE file_object_status AS ENUM ('UPLOADING', 'QUARANTINED', 'READY', 'REJECTED');
CREATE TYPE scan_result_value AS ENUM ('CLEAN', 'INFECTED', 'PARSE_ERROR', 'UNSUPPORTED');
CREATE TYPE usage_status AS ENUM ('RESERVED', 'COMMITTED', 'RELEASED');
CREATE TYPE cleanup_reason AS ENUM ('EXPIRED_RESERVATION', 'ORPHAN_NO_USAGE', 'ACCOUNT_DELETION');
CREATE TYPE cleanup_job_status AS ENUM ('PENDING', 'RECONCILING', 'DELETED', 'SKIPPED');
CREATE TYPE outbox_status AS ENUM ('PENDING', 'SENT');

-- ============================================================
-- 1. purpose_limit
-- Bảng cấu hình: giới hạn kích thước/MIME theo từng purpose.
-- Không hard-code trong application code.
-- ============================================================
CREATE TABLE purpose_limit (
    purpose             VARCHAR(32) PRIMARY KEY,   -- CV, PROFILE_PHOTO, COMPANY_LOGO, FEATURED, CHATBOT_DOC, MESSAGE_FILE, VERIFICATION_DOC...
    max_size_bytes      BIGINT NOT NULL,
    allowed_mime_types  JSONB NOT NULL,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Seed dữ liệu theo invariant §5.1.11
INSERT INTO purpose_limit (purpose, max_size_bytes, allowed_mime_types) VALUES
    ('CV',               5  * 1024 * 1024, '["application/pdf"]'),
    ('PROFILE_PHOTO',    8  * 1024 * 1024, '["image/jpeg", "image/png"]'),
    ('COMPANY_LOGO',     2  * 1024 * 1024, '["image/jpeg", "image/png", "image/svg+xml"]'),
    ('FEATURED',         100 * 1024 * 1024, '["image/jpeg", "image/png", "video/mp4"]'),
    ('CHATBOT_DOC',      10 * 1024 * 1024, '["application/pdf", "text/plain"]');

-- ============================================================
-- 2. upload_session
-- Phiên upload; client chỉ được ghi vào đúng blob_key (SAS-scoped)
-- được cấp cho phiên này.
-- ============================================================
CREATE TABLE upload_session (
    upload_session_id  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    uploader_id         UUID NOT NULL,
    purpose              VARCHAR(32) NOT NULL REFERENCES purpose_limit(purpose),
    declared_mime        VARCHAR(128) NOT NULL,
    declared_size_bytes  BIGINT NOT NULL,
    blob_key             VARCHAR(512) NOT NULL UNIQUE,
    status                upload_session_status NOT NULL DEFAULT 'INITIATED',
    sas_expires_at        TIMESTAMPTZ NOT NULL,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_upload_session_uploader
    ON upload_session (uploader_id, created_at);

-- ============================================================
-- 3. file_object
-- Aggregate root. State: UPLOADING -> QUARANTINED -> READY/REJECTED.
-- current_version_id trỏ version mới nhất (FK thêm sau khi có
-- bảng object_version).
-- ============================================================
CREATE TABLE file_object (
    file_id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    upload_session_id     UUID NOT NULL REFERENCES upload_session(upload_session_id),
    uploader_id            UUID NOT NULL,
    purpose                 VARCHAR(32) NOT NULL REFERENCES purpose_limit(purpose),
    status                   file_object_status NOT NULL DEFAULT 'UPLOADING',
    current_version_id       UUID,               -- FK thêm sau khi tạo object_version
    rejection_reason          TEXT,
    created_at                 TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at                  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_file_object_upload_session
    ON file_object (upload_session_id);

CREATE INDEX ix_file_object_uploader
    ON file_object (uploader_id, created_at);

CREATE INDEX ix_file_object_status
    ON file_object (status);

-- ============================================================
-- 4. object_version
-- Mỗi lần upload thành công thay thế nội dung tạo một version
-- mới. Usage pin vào version_id cụ thể (AS-02), không pin vào
-- file_id, nên đổi CV chính không đổi file đã nộp trong đơn cũ.
-- ============================================================
CREATE TABLE object_version (
    version_id       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    file_id           UUID NOT NULL REFERENCES file_object(file_id),
    version_no         INT NOT NULL,
    blob_key             VARCHAR(512) NOT NULL UNIQUE,  -- key thực trong Azure Blob Storage
    checksum_sha256       CHAR(64) NOT NULL,
    size_bytes             BIGINT NOT NULL,
    content_type             VARCHAR(128) NOT NULL,       -- MIME xác minh qua chữ ký file, không phải declared_mime
    created_at                 TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (file_id, version_no)
);

CREATE INDEX ix_object_version_file_id
    ON object_version (file_id);

-- Thêm FK ngược từ file_object sau khi object_version tồn tại
ALTER TABLE file_object
    ADD CONSTRAINT fk_file_object_current_version
    FOREIGN KEY (current_version_id) REFERENCES object_version(version_id);

-- ============================================================
-- 5. scan_result
-- Kết quả từng scanner (ClamAV, Tika, FFmpeg, Thumbnailator)
-- trên một version cụ thể. File chỉ chuyển READY khi mọi scan
-- bắt buộc đều CLEAN.
-- ============================================================
CREATE TABLE scan_result (
    scan_id       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    version_id     UUID NOT NULL REFERENCES object_version(version_id),
    scanner         VARCHAR(32) NOT NULL,   -- CLAMAV, TIKA, FFMPEG, THUMBNAILATOR
    result           scan_result_value NOT NULL,
    detail             TEXT,
    scanned_at           TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_scan_result_version_id
    ON scan_result (version_id);

-- ============================================================
-- 6. file_usage_reference
-- Pin file vào một tài nguyên nghiệp vụ cụ thể theo version.
-- Vòng đời: RESERVED (usage-reservations) -> COMMITTED
-- (usage-commit) -> RELEASED (DELETE usages/{id}).
-- ============================================================
CREATE TABLE file_usage_reference (
    usage_id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    version_id                UUID NOT NULL REFERENCES object_version(version_id),
    owner_service                VARCHAR(32) NOT NULL,   -- PRO, REC, ORG, MSG, AI
    resource_id                    UUID NOT NULL,           -- application_id, profile_id, company_id, conversation_id...
    purpose                          VARCHAR(32) NOT NULL,
    status                             usage_status NOT NULL DEFAULT 'RESERVED',
    reserved_at                          TIMESTAMPTZ NOT NULL DEFAULT now(),
    reservation_expires_at                 TIMESTAMPTZ,
    committed_at                              TIMESTAMPTZ,
    released_at                                 TIMESTAMPTZ
);

CREATE INDEX ix_file_usage_reference_version
    ON file_usage_reference (version_id);

CREATE INDEX ix_file_usage_reference_owner_resource
    ON file_usage_reference (owner_service, resource_id);

-- Dùng cho cleanup job đối soát reservation hết hạn
CREATE INDEX ix_file_usage_reference_reserved_pending
    ON file_usage_reference (reservation_expires_at)
    WHERE status = 'RESERVED';

-- ============================================================
-- 7. access_grant
-- Quyền đọc theo NGỮ CẢNH usage cụ thể (không theo file chung).
-- Không có grant hợp lệ thì proxy content không trả nội dung,
-- kể cả khi biết objectId.
-- ============================================================
CREATE TABLE access_grant (
    grant_id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    usage_id             UUID NOT NULL REFERENCES file_usage_reference(usage_id),
    grantee_id             UUID NOT NULL,
    granted_by_service       VARCHAR(32) NOT NULL,
    expires_at                 TIMESTAMPTZ,
    created_at                   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_access_grant_usage_grantee
    ON access_grant (usage_id, grantee_id);

-- ============================================================
-- 8. cleanup_job
-- Ứng viên xóa object: orphan không usage, reservation hết hạn,
-- yêu cầu xóa tài khoản. Phải đối soát (RECONCILING) với owner
-- service trước khi chuyển DELETED, không chỉ dựa TTL.
-- ============================================================
CREATE TABLE cleanup_job (
    job_id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    file_id         UUID NOT NULL REFERENCES file_object(file_id),
    reason           cleanup_reason NOT NULL,
    status             cleanup_job_status NOT NULL DEFAULT 'PENDING',
    reconciled_at        TIMESTAMPTZ,
    scheduled_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    executed_at                TIMESTAMPTZ
);

CREATE INDEX ix_cleanup_job_file_id
    ON cleanup_job (file_id);

CREATE INDEX ix_cleanup_job_pending
    ON cleanup_job (status, scheduled_at)
    WHERE status IN ('PENDING', 'RECONCILING');

-- ============================================================
-- 9. outbox_event (Transactional Outbox — §8.3, §8.9)
-- Phát MediaReady, MediaRejected sau khi commit transaction.
-- ============================================================
CREATE TABLE outbox_event (
    event_id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    aggregate_type      VARCHAR(32) NOT NULL,   -- vd: 'file_object'
    aggregate_id        UUID NOT NULL,
    aggregate_version   BIGINT NOT NULL,
    event_type          VARCHAR(64) NOT NULL,   -- vd: 'MediaReady', 'MediaRejected'
    payload              JSONB NOT NULL,
    status                 outbox_status NOT NULL DEFAULT 'PENDING',
    created_at                TIMESTAMPTZ NOT NULL DEFAULT now(),
    sent_at                     TIMESTAMPTZ
);

CREATE INDEX ix_outbox_event_pending
    ON outbox_event (created_at)
    WHERE status = 'PENDING';

-- ============================================================
-- 10. inbox_event (Consumer dedup — §8.3, §8.9)
-- Nhận commit/release usage, yêu cầu xóa/đóng tài khoản từ
-- PRO/REC/ORG/MSG/AI/IAM.
-- ============================================================
CREATE TABLE inbox_event (
    event_id        UUID NOT NULL,
    source_service    VARCHAR(32) NOT NULL,
    event_type          VARCHAR(64) NOT NULL,
    processed_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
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
-- REVOKE UPDATE, DELETE ON scan_result FROM med_api_role;
-- GRANT SELECT, INSERT ON scan_result TO med_api_role;
