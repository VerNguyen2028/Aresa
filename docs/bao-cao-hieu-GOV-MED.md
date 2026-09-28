# Báo cáo Database + API — GOV, MED (v2, khớp Cross-Service Contract v1.0)

- **Người thực hiện:** Hiếu
- **Ngày:** 22/09/2026
- **Căn cứ:** arc42 v1.1 (mục 5) + SFS v2.1 + **Cross_Service_Contract_Specification_Aresa v1.0 (18/09/2026)** — bản v2 này viết lại toàn bộ theo đúng tên operation/shape của Cross-Service Contract, thay cho bản v1 (REST tự đặt tên).
- **Stack chung:** Java 21, Spring Boot 3.3.13, PostgreSQL, `ddl-auto: update`, springdoc OpenAPI.
- **Chuẩn response:** vẫn dùng `ApiResponse{code, message, data, correlationId}` chung với FE/NET (mục 2 contract có shape lỗi riêng chi tiết hơn `{code,message,correlationId,traceId,retryable,fieldErrors}` — **CHƯA đổi `ApiResponse` chung của team**, vì đổi sẽ ảnh hưởng FE/NET; cần họp team quyết định trước khi đổi shared class).

> Thay đổi lớn nhất so với v1: contract định nghĩa **operation admin/enforcement của GOV hoàn toàn khác** (không phải CRUD báo cáo đơn giản) và **MED thiếu hẳn phần cốt lõi** — `ReserveFileUsage/FinalizeFileUsage/AbortFileUsage/ReleaseFileUsage/GetOperationStatus` (mục 7) chưa từng được implement ở v1, giờ đã có.

---

## 1. GOV-service (`govdb`, port 8085)

### 1.1. Public API (không thuộc Cross-Service Contract, giữ nguyên từ v1)

| Method + Path | Ghi chú |
|---|---|
| `POST /api/v1/reports` | Submit report — **nay tự mở/gắn `ModerationCase`** để CT-GOV.ListModerationQueue có dữ liệu |
| `GET /api/v1/admin/reports` | Giữ nguyên |

### 1.2. CT-GOV — mục 13 (enforcement và báo cáo)

| Operation (contract) | Endpoint | Trạng thái |
|---|---|---|
| `ListModerationQueue` | `GET /api/v1/gov/moderation-queue?source=` | Đã làm — **chưa** hỗ trợ `contentType` filter và cursor pagination thật |
| `DecideModerationCase` | `POST /api/v1/gov/moderation-cases/{caseId}/decisions` | Đã làm đủ: `expectedVersion` guard (409 nếu sai), `reason` bắt buộc 1-500 khi REMOVE, idempotent theo `CommandContext` |
| `RequestAccountEnforcement` | `POST /api/v1/gov/accounts/{accountId}/enforcement` | Đã làm khung, **GAP: path REST thật của `CT-IAM.EnforceAccountAccess` là GIẢ ĐỊNH** (`iam.service.base-url` + `/internal/v1/iam/enforcement`) — cần người phụ trách IAM xác nhận |
| `GetOperationStatus` | `GET /api/v1/gov/operations/{operationId}` | Đã làm, dùng chung `OperationLog` cho cả 2 operation trên; trả `state=UNKNOWN` thay vì 404 khi không tìm thấy |
| `GetDashboardMetrics` | `GET /api/v1/gov/dashboard-metrics` | **Chỉ `moderationCount` là số thật** (đếm từ DB); `newUsers`/`jobsPublished`/`applicationSuccessRate` trả 0/null vì GOV chưa consume event `AccountRegistered`/`JobPublished`/`ApplicationSubmitted` |
| `RequestReportExport` / `GetExportStatus` | `POST /api/v1/gov/exports`, `GET /api/v1/gov/exports/{exportId}` | Chỉ tạo job `QUEUED`, **chưa có worker sinh XLSX/PDF thật, chưa upload qua MED** |

### 1.3. CT-GOV — mục 12 (admin account browsing): **CHƯA LÀM**

`ListAdminAccounts`, `SearchAdminAccounts`, `GetAdminAccountDetail` **không nằm trong phạm vi v2 này** — dữ liệu account thuộc sở hữu IAM/PRO, GOV chỉ nên proxy/tổng hợp, không tự tạo model account giả. Cần làm sau khi có client gọi IAM/PRO thật.

### 1.4. Idempotency (mục 2 contract)

- Entity `OperationLog` (bảng `operation_log`) đóng vai trò `OperationResult` — lưu trước khi xử lý (`PREPARING`), COMMITTED/ABORTED sau khi xong.
- `IdempotencyService.begin()`: cùng `idempotencyKey` + cùng `payloadHash` → replay (trả lại kết quả cũ, không xử lý lại); khác `payloadHash` → `409 IDEMPOTENCY_CONFLICT`.
- **MVP đơn giản hoá:** unique chỉ theo `idempotencyKey`, chưa gộp thêm `principal/workload + action + target` như contract mô tả đầy đủ ở mục 2 — cần bổ sung khi có ngữ cảnh actor rõ ràng từ gateway.

### 1.5. Entity mới/đổi so với v1

| Entity | Thay đổi |
|---|---|
| `ModerationCase` | + `source` (USER_REPORT/AI_FLAG), `reasonCode`, `reporterSafeRef` |
| `ModerationDecision` | `decisionType` → `action` (KEEP/REMOVE) tách khỏi account; `actionStatus` → `enforcementState`; + `operationId` |
| `AccountEnforcement` | **Mới** — tách riêng khỏi ModerationDecision, đúng LOCK/UNLOCK của CT-IAM |
| `OperationLog` | **Mới** — idempotency store |
| `ExportJob` | **Mới** — thay cho thiết kế SQL cũ, đổi state theo đúng `QUEUED\|RUNNING\|SUCCEEDED\|FAILED` |

---

## 2. MED-service (`meddb`, port 8086)

### 2.1. CT-MED — mục 7 (usage và đối soát): **hoàn toàn mới, chưa có gì ở v1**

| Operation | Endpoint | Ghi chú |
|---|---|---|
| `ReserveFileUsage` | `POST /api/v1/med/file-usages:reserve` | `unique(ownerService, operationId, purpose)`; kiểm `sha256`/`sizeBytes` trong `FileRef` khớp `ObjectVersion` |
| `FinalizeFileUsage` | `POST /api/v1/med/file-usages:finalize` | Retry no-op nếu đã COMMITTED; từ chối nếu đã ABORTED/RELEASED |
| `AbortFileUsage` | `POST /api/v1/med/file-usages:abort` | **Tạo tombstone kể cả khi chưa từng Reserve** (đúng yêu cầu contract); COMMITTED không được Abort |
| `ReleaseFileUsage` | `POST /api/v1/med/file-usages/{usageId}:release` | Guard `expectedUsageVersion` (optimistic lock qua `@Version`); chỉ Release được usage COMMITTED |
| `GetOperationStatus` | `GET /api/v1/med/file-usages/operation-status?ownerService=&operationId=&purpose=` | Trả `NOT_FOUND` (200, không phải 404) nếu chưa từng có |

**Diễn giải cần review:** Finalize/Abort không dùng `OperationLog` riêng như GOV — coi state hiện tại của `FileUsage` (RESERVED/COMMITTED/ABORTED/RELEASED) chính là nguồn idempotency ("retry no-op" theo đúng câu contract). Nếu team muốn tách bạch operationId riêng cho từng bước, cần bàn thêm.

### 2.2. CT-MED — mục 8 (upload/download): viết lại từ v1

| Operation | Endpoint | Thay đổi so với v1 |
|---|---|---|
| `CreateUpload` | `POST /api/v1/med/uploads` | Đổi tên field theo contract (`claimedMime`, `claimedSize`, `resourceContext`); trả `uploadGrant{url,expiresAt}` (placeholder, chưa có SAS thật) |
| `CompleteUpload` | `POST /api/v1/med/uploads/{uploadId}:complete` | **Input đúng theo contract chỉ có `clientChecksum` + `idempotencyKey`, KHÔNG có size** — actualSize phải đọc từ storage thật, MVP tạm dùng lại `claimedSizeBytes` đã lưu lúc CreateUpload (đã ghi rõ GAP trong code) |
| `GetFileState` | `GET /api/v1/med/files/{fileId}/state` | Trả thêm `actualSize`, `detectedMime`, `reasonCode` đúng shape |

**`ReadUsageContent`: KHÔNG implement trong v2.** Cần Azure Blob streaming thật + gọi `AuthorizeFileRead` sang owner (PRO/ORG/REC...) theo thời gian thực — vượt phạm vi MVP hiện tại, để nguyên là GAP.

### 2.3. 🔴 Bug đã sửa: giới hạn CV sai đơn vị

| | v1 (sai) | v2 (đúng theo contract) |
|---|---|---|
| CV | `5*1024*1024` = 5.242.880 byte | **5.000.000 byte** (baseline test 4.999.999/5.000.000/5.000.001) |
| Profile photo | 8*1024*1024 | 8.000.000 byte |
| Company logo | 2*1024*1024 | 2.000.000 byte |
| Featured | 100*1024*1024 | 100.000.000 byte |
| Chatbot doc | 10*1024*1024 | 10.000.000 byte |

Test `MediaUploadServiceTest` đã thêm 2 case đúng biên: `5_000_000` (pass) và `5_000_001` (reject).

### 2.4. Entity mới/đổi

| Entity | Thay đổi |
|---|---|
| `FileObjectStatus` | + `DELETING`, `DELETED` (chưa có endpoint dùng, chỉ khai state machine đủ) |
| `FileObject` | + `ownerService`, `detectedMime`, `claimedSizeBytes` (placeholder); `rejectionReason` → `reasonCode` |
| `FileUsage` | **Mới** — trung tâm mục 7, `usageVersion` dùng `@Version` cho optimistic lock |

---

## 3. Việc CHƯA làm (rõ ràng, không che giấu)

| Việc | Vì sao chưa làm | Cần gì để làm tiếp |
|---|---|---|
| `CT-GOV` mục 12 — ListAdminAccounts/SearchAdminAccounts/GetAdminAccountDetail | Dữ liệu account thuộc IAM/PRO | Client gọi IAM/PRO thật |
| `RequestAccountEnforcement` → IAM thật | Path REST của IAM chưa xác nhận | Người phụ trách IAM confirm route |
| `GetDashboardMetrics` số liệu ngoài moderation | GOV chưa consume event | Consumer cho `AccountRegistered`/`JobPublished`/`ApplicationSubmitted` |
| `RequestReportExport` sinh file thật | Chưa có worker + chưa nối MED | Worker Apache POI/PDFBox + gọi MED upload |
| `ReadUsageContent` (MED) | Cần Blob streaming + RPC `AuthorizeFileRead` thời gian thực | Azure Blob SDK + client gọi owner |
| Upload thật (SAS Azure Blob) | Chưa có credential/storage account | Cấu hình Azure Blob thật |
| Scan ClamAV/Tika/FFmpeg thật | Chưa tích hợp | Container scan riêng theo AS-09 |
| Shared `ApiResponse` khớp shape lỗi contract (`traceId`, `retryable`, `fieldErrors`) | Đổi ảnh hưởng FE/NET | Họp team quyết định |
| Unique idempotency đầy đủ theo `principal+action+target+key` | Chưa có auth principal từ gateway | Tích hợp IAM auth ở gateway trước |
| `mvn test`/`mvn compile` thật | Sandbox không có mạng tới Maven Central | Chạy ở máy có mạng |

## 4. Cách chạy local

Không đổi so với v1 — xem lại `docs/bao-cao-hieu-GOV-MED.md` bản trước hoặc README gốc: `mvn spring-boot:run` trong từng thư mục service, `govdb`/`meddb` cần tạo sẵn trên PostgreSQL local.

### Ví dụ gọi thử CT-MED.ReserveFileUsage sau khi đã CreateUpload+CompleteUpload xong

```bash
curl -X POST "http://localhost:8086/api/v1/med/file-usages:reserve" \
  -H "Content-Type: application/json" \
  -d '{
    "ownerService": "PRO",
    "operationId": "op-abc-123",
    "payloadHash": "deadbeef",
    "file": {"fileId":"<fileId>","fileVersion":"<fileVersion>","sha256":"<sha256>","sizeBytes":1234},
    "purpose": "PRIMARY_CV",
    "proposedResourceId": "profile-1"
  }'
```
