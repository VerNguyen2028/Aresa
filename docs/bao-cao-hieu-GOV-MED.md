# Báo cáo Database + API — GOV, MED

- **Người thực hiện:** Hiếu
- **Ngày:** 22/09/2026
- **Căn cứ:** arc42 v1.1 (mục 5) + Service Functional Specification v1.0
- **Stack chung:** Java 21, Spring Boot 3.3.13, PostgreSQL, `ddl-auto: update` trong cấu hình MVP, springdoc OpenAPI.
- **Chuẩn response:** `ApiResponse{code, message, data, correlationId}` (dùng chung file `common/ApiResponse.java` với FE/NET).
- **Principal hiện tại:** GOV và MED nhận `reporterId`/`uploaderId` trực tiếp trong body request; việc xác thực token và kiểm quyền đầy đủ thuộc gateway/IAM, chưa triển khai trong hai service này.

> Phạm vi hiện tại là MVP/skeleton, đi sâu hơn FE/NET ở phần entity vì GOV/MED có domain model rõ trong SRS. Chưa có: Flyway migration, virus scan thật (ClamAV/Tika), Azure Blob Storage thật, outbox/inbox relay, KPI projection, export job, access grant theo usage.

---

## 1. GOV-service — Moderation and Reporting (`govdb`, port 8085)

### 1.1. Database — 3 entity JPA chính, Hibernate tự tạo bảng

| Entity | Bảng | Vai trò |
|---|---|---|
| `AbuseReport` | `abuse_report` | Báo cáo vi phạm từ thành viên |
| `ModerationCase` | `moderation_case` | Gom report thành case xử lý; dùng `@Version` (JPA optimistic locking) thay cho `expected_version` |
| `ModerationDecision` | `moderation_decision` | Quyết định của case, theo dõi `actionStatus` PENDING/APPLIED/FAILED |

Quan hệ: `AbuseReport (N) -> ModerationCase (1)`, `ModerationDecision (N) -> ModerationCase (1)`.

**Chưa có trong MVP:** `ContentRuleVersion`, `AdminAudit`, `KpiProjection`, `ExportJob`, `outbox_event`/`inbox_event` — đã thiết kế ở bản SQL trước đó nhưng chưa chuyển thành entity vì chưa có UC gọi tới.

**Invariant xử lý ở tầng service (chưa ép được bằng Hibernate `ddl-auto`):** mỗi người chỉ có 1 báo cáo đang chờ cho cùng 1 đối tượng — kiểm tra bằng query `findByReporterIdAndTargetTypeAndTargetIdAndStatus` trước khi lưu, ném `ConflictException` nếu đã tồn tại. Muốn ép cứng ở DB cần thêm partial unique index qua Flyway migration.

### 1.2. API — 1 controller, 2 endpoint

Không có prefix `/api/v1` chung kiểu FE — path khai báo trực tiếp trong `@PostMapping`/`@GetMapping`.

| Method + Path | Xử lý nghiệp vụ gì | Lỗi có thể trả |
|---|---|---|
| `POST /api/v1/reports` | Validate `targetType` (POST/COMPANY), kiểm tra báo cáo PENDING trùng, lưu `AbuseReport` status PENDING | `400 VALIDATION_ERROR` (thiếu field/targetType sai), `409 STATE_CONFLICT` (đã có báo cáo đang chờ) |
| `GET /api/v1/admin/reports?status=` | Liệt kê báo cáo, lọc theo status nếu có | `400 VALIDATION_ERROR` (status không hợp lệ) |

Luồng xử lý:

```text
ReportController -> ReportService.createReport() -> kiểm tra PENDING trùng -> AbuseReportRepository.save() -> ApiResponse.created(data)
```

**Không expose `reporterId`** trong `ReportResponse` — giữ đúng invariant "danh tính người báo cáo không tiết lộ cho tác giả".

### 1.3. Giới hạn hiện tại của GOV

- Chưa có endpoint tạo/xem `ModerationCase` và `ModerationDecision` (mới có entity + repository, chưa có controller).
- Chưa forward action thực thi (khóa account, gỡ bài) sang IAM/ORG/FE — `targetService`/`actionStatus` mới là field, chưa có luồng gọi.
- Chưa giới hạn 3 báo cáo công ty/người/24h (UC-ORG04) — cần thêm query đếm theo cửa sổ thời gian.

---

## 2. MED-service — Media Service (`meddb`, port 8086)

### 2.1. Database — 2 entity JPA chính

| Entity | Bảng | Vai trò |
|---|---|---|
| `FileObject` | `file_object` | Aggregate root, state UPLOADING → QUARANTINED → READY/REJECTED |
| `ObjectVersion` | `object_version` | Mỗi lần upload thành công tạo 1 version, pin theo `versionNo` |

**Chưa có trong MVP:** `ScanResult`, `FileUsageReference`, `AccessGrant`, `CleanupJob`, `purpose_limit` (đang là `Map` hằng số trong `MediaUploadService`, không phải bảng cấu hình), `outbox_event`/`inbox_event`.

### 2.2. API — 1 controller, 3 endpoint

| Method + Path | Xử lý nghiệp vụ gì | Lỗi có thể trả |
|---|---|---|
| `POST /api/v1/media/uploads` | Kiểm tra `purpose` hợp lệ + `declaredSizeBytes` không vượt giới hạn, tạo `FileObject` status UPLOADING, sinh `blobKey` | `400 VALIDATION_ERROR` (purpose sai hoặc vượt giới hạn) |
| `POST /api/v1/media/uploads/{fileId}/complete` | Kiểm tra lại size thật, tạo `ObjectVersion`, chuyển `FileObject` sang READY; nếu vượt giới hạn thì chuyển REJECTED kèm lý do (không throw exception, trả 200 với status REJECTED) | `404 RESOURCE_UNAVAILABLE` (không tìm thấy file), `409 STATE_CONFLICT` (file không ở trạng thái UPLOADING) |
| `GET /api/v1/media/{fileId}/status` | Trả trạng thái hiện tại + `currentVersionId`/`rejectionReason` | `404 RESOURCE_UNAVAILABLE` |

Luồng xử lý:

```text
MediaController -> MediaUploadService.initiateUpload() -> kiểm tra purpose_limit -> FileObjectRepository.save() -> ApiResponse.created(data)
MediaController -> MediaUploadService.completeUpload() -> kiểm tra lại size -> ObjectVersionRepository.save() + FileObject.status=READY -> ApiResponse.ok(data)
```

### 2.3. Giới hạn hiện tại của MED

- **Không có scan thật** (ClamAV/Tika/FFmpeg) — `completeUpload` chỉ kiểm tra lại `sizeBytes`, coi như luôn CLEAN nếu trong giới hạn.
- **Không có Azure Blob Storage thật** — `blobKey` chỉ là chuỗi định danh, chưa cấp SAS token thật, chưa có upload byte thật.
- **Chưa có access control theo usage** — `GET /media/{id}/status` hiện không kiểm tra quyền người gọi.
- **`purpose_limit` hard-code trong service**, chưa tách bảng cấu hình như thiết kế SQL trước đó.
- **Chưa có `FileUsageReference`** — nghĩa là invariant AS-02 (đổi CV chính không đổi file đã nộp) chưa có chỗ để enforce, vì chưa có khái niệm "usage" gắn với application/company/...

---

## 3. Xử lý lỗi và test

### 3.1. Response và exception

GOV và MED copy nguyên `ApiResponse`, `BadRequestException`, `ForbiddenException`, `ConflictException`, `ResourceNotFoundException`, `GlobalExceptionHandler` từ FE-service để đồng bộ format lỗi toàn team (`code`, `message`, `correlationId`).

`ForbiddenException` hiện chưa được ném ở đâu trong GOV/MED (chờ tích hợp IAM để biết ai được phép gọi endpoint nào).

### 3.2. Unit test

| Service | Test | Nội dung |
|---|---|---|
| GOV | `ReportServiceTest` | Tạo report thành công khi chưa có PENDING trùng; ném `ConflictException` khi đã có PENDING trùng |
| MED | `MediaUploadServiceTest` | Ném `BadRequestException` khi declaredSizeBytes vượt giới hạn CV; chuyển READY khi size hợp lệ |

Test đặt tại:

```text
services/gov-service/src/test/java/com/aresa/service/ReportServiceTest.java
services/med-service/src/test/java/com/aresa/service/MediaUploadServiceTest.java
```

**Lưu ý:** chưa chạy được `mvn test` thật trong môi trường soạn thảo (không có mạng tới Maven Central) — cần bạn tự chạy lại ở máy có mạng trước khi merge.

---

## 4. Cách chạy local

### Chuẩn bị

- JDK 21, Maven 3.9+, PostgreSQL đang chạy.
- Tạo 2 database trống:

  ```sql
  CREATE DATABASE govdb;
  CREATE DATABASE meddb;
  ```

- Copy `.env.example` thành `.env` trong mỗi thư mục service (theo mẫu chung của team) và điền `POSTGRES_PASSWORD`.

### Chạy GOV

```bash
cd services/gov-service
mvn spring-boot:run
```

GOV chạy tại `http://localhost:8085`.

### Chạy MED

```bash
cd services/med-service
mvn spring-boot:run
```

MED chạy tại `http://localhost:8086`.

### Kiểm tra nhanh

```bash
curl -X POST http://localhost:8085/api/v1/reports \
  -H "Content-Type: application/json" \
  -d '{"reporterId":"11111111-1111-1111-1111-111111111111","targetType":"POST","targetId":"22222222-2222-2222-2222-222222222222","reasonCode":"SPAM"}'

curl http://localhost:8085/api/v1/admin/reports

curl -X POST http://localhost:8086/api/v1/media/uploads \
  -H "Content-Type: application/json" \
  -d '{"uploaderId":"11111111-1111-1111-1111-111111111111","purpose":"CV","declaredMime":"application/pdf","declaredSizeBytes":1048576}'
```

---

## Phụ lục

- **Swagger:** GOV `http://localhost:8085/swagger-ui.html` · MED `http://localhost:8086/swagger-ui.html`
- **Database:** GOV cấu hình `govdb` (3 entity: AbuseReport, ModerationCase, ModerationDecision); MED cấu hình `meddb` (2 entity: FileObject, ObjectVersion).
- **Chưa làm trong MVP:** ContentRuleVersion/AdminAudit/KpiProjection/ExportJob (GOV); ScanResult/FileUsageReference/AccessGrant/CleanupJob/purpose_limit table (MED); outbox/inbox relay cho cả hai; xác thực IAM; Flyway; build/test thật do sandbox không có mạng Maven.
