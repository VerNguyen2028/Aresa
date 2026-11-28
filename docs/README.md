# gov-service và med-service theo kiến trúc Hexagonal

## Cấu trúc (giống nhau cho cả hai service, gốc `com.aresa.gov` / `com.aresa.med`)

```
domain/                 Java thuần: không Spring, JPA, Lombok
  model/                Thực thể, giá trị, enum (có quy tắc nghiệp vụ)
  exception/            Lỗi nghiệp vụ (không biết gì về HTTP)
application/            Điều phối nghiệp vụ
  port/in/              CỔNG VÀO: interface use case + command + view
  port/out/             CỔNG RA: interface kho lưu trữ / dịch vụ ngoài
  *Service.java         Hiện thực use case (chỉ dùng @Service, @Transactional)
adapter/in/web/         Adapter HTTP: controller, DTO, ApiResponse, GlobalExceptionHandler
adapter/out/persistence Adapter JPA/PostgreSQL: entity, Spring Data, mapper, khóa advisory
adapter/out/storage     (med) Adapter kho tệp: hiện là placeholder, sau thay bằng Azure Blob
config/                 (med) Bean Clock
```

Quy tắc phụ thuộc: `adapter -> application -> domain` (chỉ một chiều). Được ép bằng
`HexagonalArchitectureTest` (quét import; thêm `import org.springframework...` vào domain là test đỏ).

## Ánh xạ từ bản cũ

| Bản cũ (`com.aresa`) | Bản mới |
|---|---|
| `controller/*Controller` | `adapter/in/web/*Controller` (chỉ đổi DTO <-> command/view) |
| `service/ReportService`, `MediaUploadService` | `application/*Service` + `port/in` + `port/out` |
| `entity/*` (JPA + nghiệp vụ lẫn nhau) | `domain/model/*` (nghiệp vụ) + `adapter/out/persistence/*Entity` (lưu trữ) |
| `repository/*Repository` | `adapter/out/persistence/*Jpa` (nội bộ adapter) + `Jpa*` hiện thực cổng ra |
| `exception/*` | `domain/exception/*` + `adapter/in/web/GlobalExceptionHandler` |
| `dto/*`, `common/ApiResponse` | `adapter/in/web/dto/*`, `adapter/in/web/ApiResponse` |

Tên bảng, tên cột, đường dẫn API và thông báo lỗi giữ nguyên, nên không phải đổi DB hay frontend.

## Quy tắc nghiệp vụ nay nằm trong domain
- gov: `AbuseReport.submit` (lý do không rỗng), `ModerationCase.openFor`, `ReportTargetType/ReportStatus.parse`.
- med: `FilePurpose` (giới hạn byte theo mục đích, CV = 5.000.000), `FileObject.startUpload`
  (kiểm giới hạn), `requireUploading`, `reject`, `markReady`.

## Phát hiện: bản trong zip không biên dịch được
Mã tham chiếu các lớp không có trong zip, nên mình bổ sung:
- gov: `ReportSource`, `ModerationAction`, `EnforcementState`, `IdempotencyConflictException`.
  `ModerationAction` chỉ có `REMOVE` (được nêu trong comment CT-GOV) và `DISMISS`; `DecisionType`/`DecisionActionStatus`
  (không dùng ở đâu) được thay bằng hai enum trên. **Hãy đối chiếu với CT-GOV.**
- med: toàn bộ DTO (`CreateUploadRequest`, các response), `IdempotencyConflictException`, và **controller**
  (bản gốc không có endpoint nào). Đường dẫn theo SFS MED-X01: `POST /api/v1/media/uploads`,
  `POST /api/v1/media/uploads/{id}/complete`, `GET /api/v1/media/{id}/status`.

## Thay đổi hành vi nhỏ
- med: `claimedSize` phải > 0 ở DTO, và số âm bị từ chối ở domain (bản gốc cho qua).
- gov: `reasonCode` được `trim()` ở controller.
- gov: `moderation_decision` vẫn còn entity (giữ schema) nhưng chưa có cổng/use case, giống bản gốc (chưa có
  service xử lý case).
- `case_id` / `file_id` được ánh xạ thêm một cột chỉ đọc để đọc ra không bị lỗi lazy.

## Chưa kiểm chứng / còn thiếu
- Đã chạy: biên dịch + test của `domain` và `application` (gov 11/11, med 14/14, dùng bản giả của Spring/JUnit),
  cùng kiểm tra cú pháp toàn bộ adapter.
- **Chưa chạy**: `mvn test` thật và khởi động Spring (sandbox không tới được Maven Central). Hãy chạy
  `mvn -q test` rồi chạy thử container; rủi ro chủ yếu nằm ở adapter JPA.
- Application vẫn dùng `@Service`/`@Transactional` của Spring (cách làm thực dụng, giống org-service); muốn thuần hơn thì
  bọc giao dịch trong adapter.
- Chưa làm: Spring Security/kiểm token, đọc `reporterId`/uploader từ principal, Flyway, quét/lưu tệp thật.
