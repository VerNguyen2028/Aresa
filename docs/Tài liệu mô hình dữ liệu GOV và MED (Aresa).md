# Tài liệu mô hình dữ liệu GOV và MED (Aresa)

Nguồn: các entity JPA trong `gov-service` và `med-service` (gói `com.aresa.entity`). Tài liệu mô tả từng bảng, quan hệ giữa các bảng, kiểu và ràng buộc của từng cột, cùng mục đích sử dụng.

## 1. Quy ước đọc tài liệu

| Ký hiệu | Ý nghĩa |
| --- | --- |
| PK | Khóa chính |
| FK | Khóa ngoại vật lý trong cùng service (có ràng buộc ở DB) |
| UK | Ràng buộc unique |
| ref (IAM ref, MED ref, FE·ORG ref) | Tham chiếu sang service khác, chỉ lưu UUID, không có FK vật lý |
| soft ref | Tham chiếu trong cùng service nhưng cố tình không đặt FK |
| Nét đứt trên ERD | FK không thuộc PK của bảng con |
| Nét liền trên ERD | FK tham gia PK của bảng con (hai service này không có trường hợp nào) |

Kiểu dữ liệu ghi theo ánh xạ JPA: `UUID` = uuid, `varchar(n)` = chuỗi giới hạn n ký tự, `TEXT` = chuỗi không giới hạn độ dài, `OffsetDateTime` = timestamp có múi giờ, `Long` = bigint. Các cột enum đều lưu dạng chuỗi (`EnumType.STRING`). Cột "Null" cho biết cột có cho phép giá trị rỗng hay không.

---

## 2. GOV (gov-service)

### 2.1 Mục đích

GOV xử lý kiểm duyệt nội dung và quản trị tài khoản: nhận báo cáo vi phạm từ thành viên, gom thành case, ghi quyết định kiểm duyệt, yêu cầu khóa hoặc mở khóa tài khoản, và xuất báo cáo. Việc thi hành thực tế nằm ở service khác (FE hoặc ORG gỡ bài, IAM khóa tài khoản); GOV lưu bản ghi quyết định trước rồi mới gọi sang service đó, để có thể đối soát khi mất phản hồi.

### 2.2 Danh sách bảng

| Bảng | Vai trò |
| --- | --- |
| `moderation_case` | Gom các báo cáo về cùng một đối tượng thành một case xử lý; cũng là item của hàng đợi kiểm duyệt (ListModerationQueue) |
| `abuse_report` | Báo cáo vi phạm do thành viên gửi (POST /reports) |
| `moderation_decision` | Quyết định kiểm duyệt trên một case (giữ hoặc gỡ nội dung) |
| `account_enforcement` | Yêu cầu khóa hoặc mở khóa tài khoản, gửi sang IAM |
| `operation_log` | Sổ idempotency dùng chung cho DecideModerationCase và RequestAccountEnforcement |
| `export_job` | Công việc xuất báo cáo (PDF hoặc XLSX) |

### 2.3 Quan hệ giữa các bảng

| Từ | Đến | Cột liên kết | Số lượng | Loại |
| --- | --- | --- | --- | --- |
| `moderation_case` | `abuse_report` | `abuse_report.case_id` | 1 : 0..N | FK vật lý, nullable (báo cáo chưa gom vào case thì `case_id` rỗng) |
| `moderation_case` | `moderation_decision` | `moderation_decision.case_id` | 1 : 0..N | FK vật lý, not null |
| `operation_log` | `moderation_decision` | `operation_log.id` với `moderation_decision.operation_id` | 1 : 0..1 | Liên kết logic, không có FK. Chỉ có khi action = REMOVE |
| `operation_log` | `account_enforcement` | `operation_log.id` với `account_enforcement.enforcement_operation_id` | 1 : 0..1 | Liên kết logic, không có FK |
| `account_enforcement` | IAM | `account_id` | N : 1 | Tham chiếu ngoài (IAM ref) |
| `export_job` | MED | `usage_id` | N : 0..1 | Tham chiếu ngoài (MED ref), chưa dùng trong MVP |

`account_enforcement` và `export_job` không có quan hệ FK với bảng nào khác trong GOV.

### 2.4 Chi tiết từng bảng

#### 2.4.1 `moderation_case`

Mục đích: một case đại diện cho một đối tượng bị báo cáo (bài đăng hoặc công ty), gom nhiều báo cáo về cùng đối tượng. Cột `version` dùng khóa lạc quan, chính là `expectedVersion` trong lệnh DecideModerationCase.

| Cột | Kiểu | Null | Ràng buộc | Mục đích |
| --- | --- | --- | --- | --- |
| `id` | UUID | Không | PK, tự sinh | Mã case |
| `target_type` | varchar(32), enum `ReportTargetType` | Không |  | Loại đối tượng bị báo cáo: POST hoặc COMPANY |
| `target_id` | UUID | Không | FE·ORG ref | Mã đối tượng bị báo cáo (bài đăng thuộc FE, công ty thuộc ORG) |
| `status` | varchar(32), enum `CaseStatus` | Không | Mặc định OPEN | Trạng thái case: OPEN, IN\_REVIEW, CLOSED |
| `source` | varchar(32), enum `ReportSource` | Không | Mặc định USER\_REPORT | Nguồn mở case: USER\_REPORT hoặc AI\_FLAG. Giá trị ALL chỉ dùng làm bộ lọc ở ListModerationQueue, không lưu trong DB |
| `reason_code` | varchar(64) | Có |  | Lý do đại diện để hiển thị trong hàng đợi, lấy từ báo cáo đầu tiên mở case |
| `reporter_safe_ref` | varchar(64) | Có |  | Tham chiếu an toàn, không lộ `reporterId` thật. MVP để trống cho USER\_REPORT |
| `evidence_ref` | UUID | Có | MED ref | Tham chiếu tới file bằng chứng bên MED |
| `version` | Long | Không | `@Version` | Số phiên bản khóa lạc quan, tương ứng `expectedVersion` |
| `opened_at` | OffsetDateTime | Không | Tự gán lúc tạo, không cập nhật | Thời điểm mở case |
| `closed_at` | OffsetDateTime | Có |  | Thời điểm đóng case |

#### 2.4.2 `abuse_report`

Mục đích: lưu từng báo cáo vi phạm riêng lẻ do thành viên gửi. `reporter_id` không được lộ cho tác giả nội dung bị báo cáo; việc ẩn danh xử lý ở tầng service hoặc controller (không trả `reporterId` ra ngoài), không phải ràng buộc của entity.

| Cột | Kiểu | Null | Ràng buộc | Mục đích |
| --- | --- | --- | --- | --- |
| `id` | UUID | Không | PK, tự sinh | Mã báo cáo |
| `reporter_id` | UUID | Không | IAM ref | Người gửi báo cáo |
| `target_type` | varchar(32), enum `ReportTargetType` | Không |  | Loại đối tượng bị báo cáo: POST hoặc COMPANY |
| `target_id` | UUID | Không |  | Mã đối tượng bị báo cáo |
| `reason_code` | varchar(64) | Không |  | Mã lý do vi phạm |
| `description` | TEXT | Có |  | Mô tả thêm của người báo cáo |
| `status` | varchar(32), enum `ReportStatus` | Không | Mặc định PENDING | Trạng thái: PENDING, IN\_REVIEW, RESOLVED, DISMISSED |
| `case_id` | UUID | Có | FK tới `moderation_case.id` | Case mà báo cáo được gom vào |
| `created_at` | OffsetDateTime | Không | Tự gán lúc tạo, không cập nhật | Thời điểm gửi báo cáo |

Lưu ý: quy tắc "mỗi người chỉ có một báo cáo đang chờ cho cùng một đối tượng" hiện được kiểm ở `ReportService`, không phải ở DB, vì Hibernate `ddl-auto` không tạo được partial unique index (điều kiện `WHERE status='PENDING'`). Muốn ép ở tầng DB cần bổ sung Flyway migration.

#### 2.4.3 `moderation_decision`

Mục đích: kết quả của DecideModerationCase (CT-GOV mục 13). `enforcement_state` theo dõi việc FE thực thi gỡ bài (FE là owner của POST và COMPANY). Với action = REMOVE, bắt buộc có `reason` dài 1 đến 500 ký tự; kiểm ở `ModerationDecisionService`, không ở entity.

| Cột | Kiểu | Null | Ràng buộc | Mục đích |
| --- | --- | --- | --- | --- |
| `id` | UUID | Không | PK, tự sinh | Mã quyết định |
| `case_id` | UUID | Không | FK tới `moderation_case.id` | Case được quyết định |
| `decided_by` | UUID | Không | IAM ref | Người kiểm duyệt đưa ra quyết định |
| `action` | varchar(16), enum `ModerationAction` | Không |  | Hành động: KEEP (giữ) hoặc REMOVE (gỡ) |
| `reason` | varchar(500) | Có |  | Lý do quyết định, bắt buộc khi REMOVE |
| `enforcement_state` | varchar(16), enum `EnforcementState` | Không | Mặc định PENDING | Trạng thái thi hành: PENDING, APPLIED, FAILED |
| `operation_id` | varchar(64) | Có | Liên kết logic với `operation_log.id` | Bằng `CommandContext.operationId` của lệnh gửi cho FE, chỉ có khi action = REMOVE |
| `decided_at` | OffsetDateTime | Không | Tự gán lúc tạo, không cập nhật | Thời điểm ra quyết định |
| `applied_at` | OffsetDateTime | Có |  | Thời điểm thi hành xong |

#### 2.4.4 `account_enforcement`

Mục đích: kết quả của RequestAccountEnforcement (CT-GOV mục 13). GOV lưu bản ghi này trước khi gọi `CT-IAM.EnforceAccountAccess`, để đối soát được khi mất phản hồi (nguyên tắc "lưu operation trước rồi mới gọi").

| Cột | Kiểu | Null | Ràng buộc | Mục đích |
| --- | --- | --- | --- | --- |
| `id` | UUID | Không | PK, tự sinh | Bằng `decisionId` |
| `account_id` | UUID | Không | IAM ref | Tài khoản bị tác động |
| `action` | varchar(16), enum `AccountAction` | Không |  | LOCK hoặc UNLOCK |
| `reason` | varchar(500) | Có |  | Lý do; bắt buộc 1 đến 500 ký tự khi LOCK (kiểm ở service) |
| `expected_version` | Long | Không |  | `securityVersion` của IAM mà bên gọi tin là hiện tại; GOV chỉ chuyển tiếp, không tự kiểm |
| `state` | varchar(16), enum `EnforcementState` | Không | Mặc định PENDING | PENDING, APPLIED, FAILED |
| `enforcement_operation_id` | varchar(64) | Có | Liên kết logic với `operation_log.id` | Bằng `operationId` gửi trong `CommandContext` khi gọi IAM |
| `decided_by` | UUID | Không | IAM ref | Người ra quyết định |
| `decided_at` | OffsetDateTime | Không | Tự gán lúc tạo, không cập nhật | Thời điểm ra quyết định |
| `applied_at` | OffsetDateTime | Có |  | Thời điểm thi hành xong |

#### 2.4.5 `operation_log`

Mục đích: sổ idempotency dùng chung, khớp `CommandContext`, `OperationResult` và `CT-*.GetOperationStatus` (mục 2 của contract). Chỉ có `id` không tự sinh: do bên gọi cấp trong `CommandContext`.

| Cột | Kiểu | Null | Ràng buộc | Mục đích |
| --- | --- | --- | --- | --- |
| `id` | UUID | Không | PK, không tự sinh | Bằng `operationId` do bên gọi cấp |
| `idempotency_key` | varchar(128) | Không | UK | Khóa idempotency |
| `payload_hash` | varchar(64) | Không |  | Mã băm nội dung yêu cầu, dùng để phát hiện cùng khóa nhưng khác nội dung |
| `state` | varchar(16), enum `OperationState` | Không | Mặc định PREPARING | PREPARING, COMMITTED, ABORTED |
| `resource_id` | varchar(64) | Có |  | Mã tài nguyên kết quả của thao tác |
| `error_code` | varchar(64) | Có |  | Mã lỗi khi thao tác thất bại |
| `created_at` | OffsetDateTime | Không | Tự gán lúc tạo, không cập nhật | Thời điểm tạo |
| `updated_at` | OffsetDateTime | Không | Tự cập nhật | Thời điểm cập nhật gần nhất |

Lưu ý: MVP chỉ unique theo `idempotency_key`. Contract yêu cầu unique theo bộ đầy đủ (principal hoặc workload, action, target, key); cần bổ sung khi tầng gateway có đủ bối cảnh actor, action, target.

#### 2.4.6 `export_job`

Mục đích: theo dõi công việc xuất báo cáo (RequestReportExport, GetExportStatus; CT-GOV mục 13).

| Cột | Kiểu | Null | Ràng buộc | Mục đích |
| --- | --- | --- | --- | --- |
| `id` | UUID | Không | PK, tự sinh | Bằng `exportId` |
| `format` | varchar(8), enum `ExportFormat` | Không |  | Định dạng: PDF hoặc XLSX |
| `state` | varchar(16), enum `ExportState` | Không | Mặc định QUEUED | QUEUED, RUNNING, SUCCEEDED, FAILED |
| `usage_id` | UUID | Có | MED ref | Gắn khi export xong và đã tải file kết quả lên qua MED. Chưa làm trong MVP |
| `requested_by` | UUID | Không | IAM ref | Người yêu cầu xuất |
| `created_at` | OffsetDateTime | Không | Tự gán lúc tạo, không cập nhật | Thời điểm yêu cầu |

### 2.5 Các enum của GOV

| Enum | Giá trị | Dùng ở |
| --- | --- | --- |
| `ReportTargetType` | POST, COMPANY | `abuse_report.target_type`, `moderation_case.target_type` |
| `ReportStatus` | PENDING, IN\_REVIEW, RESOLVED, DISMISSED | `abuse_report.status` |
| `CaseStatus` | OPEN, IN\_REVIEW, CLOSED | `moderation_case.status` |
| `ReportSource` | USER\_REPORT, AI\_FLAG | `moderation_case.source` |
| `ModerationAction` | KEEP, REMOVE | `moderation_decision.action` |
| `AccountAction` | LOCK, UNLOCK | `account_enforcement.action` |
| `EnforcementState` | PENDING, APPLIED, FAILED | `moderation_decision.enforcement_state`, `account_enforcement.state` (dùng chung) |
| `OperationState` | PREPARING, COMMITTED, ABORTED | `operation_log.state` |
| `ExportFormat` | PDF, XLSX | `export_job.format` |
| `ExportState` | QUEUED, RUNNING, SUCCEEDED, FAILED | `export_job.state` |

### 2.6 Các cột trùng nhau (denormalize có chủ ý)

- `abuse_report` và `moderation_case` cùng có `target_type`, `target_id`, `reason_code`. Copy sẵn vào case để hàng đợi kiểm duyệt không phải join sang báo cáo. Đổi lại, DB không ép hai bên khớp nhau và chưa có ràng buộc "một đối tượng chỉ có một case đang mở".
- `moderation_decision` và `account_enforcement` có bộ cột gần giống (`action`, `reason`, `decided_by`, `decided_at`, `applied_at`, trạng thái thi hành dùng chung `EnforcementState`) vì cùng một mẫu xử lý: ghi quyết định, gọi service khác thi hành, đánh dấu APPLIED hoặc FAILED. Hai bảng khác nhau ở đối tượng bị tác động và bên thi hành nên được giữ riêng.

---

## 3. MED (med-service)

### 3.1 Mục đích

MED quản lý tệp (media): nhận upload, lưu từng phiên bản của tệp, và theo dõi việc các service khác dùng tệp nào (đặt chỗ, chốt, hủy, giải phóng). Phiên bản của tệp được ghim vào từng lần sử dụng, nên đổi CV chính không làm thay đổi tệp đã nộp trong đơn ứng tuyển cũ (AS-02).

### 3.2 Danh sách bảng

| Bảng | Vai trò |
| --- | --- |
| `file_object` | Aggregate root: một tệp logic và trạng thái vòng đời của nó |
| `object_version` | Mỗi lần upload thành công tạo một phiên bản mới của tệp |
| `file_usage` | Bản ghi sử dụng tệp: ReserveFileUsage, FinalizeFileUsage, AbortFileUsage, ReleaseFileUsage (CT-MED mục 7) |

### 3.3 Quan hệ giữa các bảng

| Từ | Đến | Cột liên kết | Số lượng | Loại |
| --- | --- | --- | --- | --- |
| `file_object` | `object_version` | `object_version.file_id` | 1 : 0..N | FK vật lý, not null |
| `object_version` | `file_usage` | `file_usage.file_version_id` | 0..1 : 0..N | FK vật lý, nullable (null khi là tombstone Abort trực tiếp) |
| `file_object` | `file_usage` | `file_usage.file_id` | 0..1 : 0..N | FK vật lý, nullable (null khi là tombstone) |
| `file_object` | `object_version` | `file_object.current_version_id` | 1 : 0..1 | Soft ref, không có FK: trỏ tới phiên bản mới nhất, cố tình dùng UUID thô để tránh vòng tham chiếu hai chiều |
| `file_object` | IAM | `uploader_id` | N : 1 | Tham chiếu ngoài (IAM ref) |

Tất cả FK ở MED đều không thuộc PK của bảng con.

### 3.4 Chi tiết từng bảng

#### 3.4.1 `file_object`

Mục đích: aggregate root. Trạng thái chạy UPLOADING, QUARANTINED, rồi READY hoặc REJECTED; DELETING và DELETED dành cho vòng đời xóa (MVP chưa có endpoint xóa, chỉ khai enum để state machine đủ theo contract).

| Cột | Kiểu | Null | Ràng buộc | Mục đích |
| --- | --- | --- | --- | --- |
| `id` | UUID | Không | PK, tự sinh | Mã tệp |
| `uploader_id` | UUID | Không | IAM ref | Người tải lên |
| `purpose` | varchar(32) | Không |  | Mục đích sử dụng tệp (khai lúc CreateUpload) |
| `owner_service` | varchar(32) | Có |  | Service sở hữu, khai lúc CreateUpload; dùng đối chiếu khi ReserveFileUsage |
| `claimed_size_bytes` | Long | Có |  | Kích thước client khai báo lúc CreateUpload. Chỉ là placeholder MVP; production phải đọc kích thước thật từ Azure Blob metadata ở CompleteUpload, không tin số này |
| `status` | varchar(32), enum `FileObjectStatus` | Không | Mặc định UPLOADING | UPLOADING, QUARANTINED, READY, REJECTED, DELETING, DELETED |
| `current_version_id` | UUID | Có | Soft ref, không FK | Phiên bản mới nhất của tệp |
| `detected_mime` | varchar(128) | Có |  | MIME xác minh qua chữ ký tệp (khác `claimedMime` lúc CreateUpload). MVP: sao chép từ `contentType` client gửi |
| `reason_code` | TEXT | Có |  | Lý do (ví dụ khi bị REJECTED) |
| `created_at` | OffsetDateTime | Không | Tự gán lúc tạo, không cập nhật | Thời điểm tạo |
| `updated_at` | OffsetDateTime | Không | Tự cập nhật | Thời điểm cập nhật gần nhất |

#### 3.4.2 `object_version`

Mục đích: mỗi lần upload thành công tạo một phiên bản mới. `file_usage` ghim vào `version_id` cụ thể.

| Cột | Kiểu | Null | Ràng buộc | Mục đích |
| --- | --- | --- | --- | --- |
| `id` | UUID | Không | PK, tự sinh | Mã phiên bản |
| `file_id` | UUID | Không | FK tới `file_object.id` | Tệp mà phiên bản thuộc về |
| `version_no` | Integer | Không |  | Số thứ tự phiên bản |
| `blob_key` | varchar(512) | Không | UK | Khóa của blob trong kho lưu trữ |
| `checksum_sha256` | varchar(64) | Không |  | Mã băm SHA-256 của nội dung |
| `size_bytes` | Long | Không |  | Kích thước thực tế (byte) |
| `content_type` | varchar(128) | Không |  | Kiểu nội dung (MIME) |
| `created_at` | OffsetDateTime | Không | Tự gán lúc tạo, không cập nhật | Thời điểm tạo |

#### 3.4.3 `file_usage`

Mục đích: theo dõi vòng đời sử dụng tệp. Vòng đời: RESERVED, COMMITTED, RELEASED; hoặc RESERVED, ABORTED (tombstone, chặn Reserve đến trễ cho cùng `owner_service` + `operation_id` + `purpose`). RELEASED và ABORTED đều là trạng thái cuối. Không xóa theo TTL của reservation: dọn dẹp phải đối soát với owner trước khi chuyển ABORTED (worker đối soát chưa làm trong MVP).

Unique `(owner_service, operation_id, purpose)` là đúng key idempotency của contract cho Reserve. Không dùng `resource_id` vì chỉ có ở bước Finalize.

| Cột | Kiểu | Null | Ràng buộc | Mục đích |
| --- | --- | --- | --- | --- |
| `id` | UUID | Không | PK, tự sinh | Bằng `reservationId` và `usageId`, dùng xuyên suốt vòng đời |
| `owner_service` | varchar(16) | Không | UK 3 cột | Service sở hữu việc sử dụng: IAM, PRO, ORG, REC, MED, NET, FE, MSG, SRCH, AI, NOT, GOV |
| `operation_id` | varchar(128) | Không | UK 3 cột | Idempotency key phía owner |
| `purpose` | varchar(64) | Không | UK 3 cột | Mục đích sử dụng |
| `payload_hash` | varchar(64) | Không |  | Mã băm nội dung yêu cầu Reserve |
| `file_id` | UUID | Có | FK tới `file_object.id` | Tệp được đặt chỗ; null nếu là tombstone Abort tạo khi chưa từng Reserve |
| `file_version_id` | UUID | Có | FK tới `object_version.id` | Phiên bản cố định tại thời điểm Reserve; null nếu là tombstone Abort trực tiếp |
| `proposed_resource_id` | varchar(128) | Có |  | Mã tài nguyên owner đề xuất lúc Reserve |
| `resource_id` | varchar(128) | Có | Owner ref | Mã tài nguyên của owner, gán ở bước Finalize |
| `grant_id` | varchar(128) | Có |  | Mã cấp quyền truy cập tệp |
| `usage_state` | varchar(16), enum `UsageState` | Không | Mặc định RESERVED | RESERVED, COMMITTED, ABORTED, RELEASED |
| `usage_version` | Long | Có | `@Version` | Số phiên bản khóa lạc quan |
| `commit_proof_ref` | varchar(256) | Có |  | Bằng chứng khi chốt (Finalize) |
| `abort_proof_ref` | varchar(256) | Có |  | Bằng chứng khi hủy (Abort) |
| `removal_proof_ref` | varchar(256) | Có |  | Bằng chứng khi owner gỡ tệp (Release) |
| `reserved_at` | OffsetDateTime | Không | Tự gán lúc tạo, không cập nhật | Thời điểm đặt chỗ |
| `finalized_at` | OffsetDateTime | Có |  | Thời điểm chốt |
| `aborted_at` | OffsetDateTime | Có |  | Thời điểm hủy |
| `released_at` | OffsetDateTime | Có |  | Thời điểm giải phóng |

### 3.5 Các enum của MED

| Enum | Giá trị | Dùng ở |
| --- | --- | --- |
| `FileObjectStatus` | UPLOADING, QUARANTINED, READY, REJECTED, DELETING, DELETED | `file_object.status` |
| `UsageState` | RESERVED, COMMITTED, ABORTED, RELEASED | `file_usage.usage_state` |

---

## 4. Liên kết giữa GOV, MED và các service khác

Các liên kết dưới đây chỉ là tham chiếu bằng UUID hoặc mã, không có FK vật lý.

| Cột | Bảng | Trỏ tới | Ghi chú |
| --- | --- | --- | --- |
| `target_id` | `abuse_report`, `moderation_case` | FE (bài đăng) hoặc ORG (công ty), theo `target_type` | Đối tượng bị báo cáo |
| `reporter_id` | `abuse_report` | IAM | Không được lộ ra ngoài |
| `decided_by` | `moderation_decision`, `account_enforcement` | IAM | Người kiểm duyệt |
| `account_id` | `account_enforcement` | IAM | Tài khoản bị khóa hoặc mở khóa |
| `expected_version` | `account_enforcement` | IAM `securityVersion` | GOV chỉ chuyển tiếp |
| `requested_by` | `export_job` | IAM | Người yêu cầu xuất |
| `evidence_ref` | `moderation_case` | MED (`file_usage.id`) | File bằng chứng |
| `usage_id` | `export_job` | MED (`file_usage.id`) | File kết quả xuất |
| `uploader_id` | `file_object` | IAM | Người tải lên |
| `owner_service` + `resource_id` | `file_usage` | Service owner (IAM, PRO, ORG, REC, ...) | Tài nguyên sử dụng tệp |

Ghi chú: việc `evidence_ref` và `export_job.usage_id` trỏ tới `file_usage.id` suy ra từ ghi chú "gắn khi export xong và đã upload file kết quả qua MED" và từ cách MED dùng `usageId`; nên đối chiếu lại với CT-MED nếu cần tài liệu chính thức.

## 5. Các điểm còn thiếu ở tầng DB (ghi nhận từ code)

- Chưa có partial unique index cho `abuse_report` (mỗi người chỉ một báo cáo PENDING cho cùng đối tượng); hiện kiểm ở `ReportService`.
- `operation_log` chỉ unique theo `idempotency_key`; contract yêu cầu bộ khóa đầy đủ hơn.
- Chưa có ràng buộc "một đối tượng chỉ có một case đang mở" ở `moderation_case`.
- `claimed_size_bytes` và `detected_mime` ở `file_object` mới là placeholder MVP, chưa xác minh thật.
- Worker đối soát `file_usage` chưa làm; chưa có endpoint xóa file (DELETING, DELETED).
- Không có bảng outbox ở GOV hay MED trong code hiện tại.
