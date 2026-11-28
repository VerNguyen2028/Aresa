# Các lỗi đã sửa

## Lỗi bạn gặp
- `ConflictingBeanDefinitionException: globalExceptionHandler` – code mình thêm trước đó (`com.aresa.gov`, `com.aresa.med`)
  trùng với bản GOV/MED có sẵn của team (`com.aresa.*`): trùng tên bean, tên entity JPA, endpoint và cả class main.
  → đã chuyển toàn bộ code đó sang `_archive/alt-impl-sfs/` (không còn nằm trong build, vẫn giữ để tham khảo).

## MED không biên dịch được (lỗi có sẵn)
- `MediaController` gọi `initiateUpload()`/`getStatus()` không còn tồn tại trong `MediaUploadService`, và trả sai kiểu → xóa
  `MediaController` + 3 DTO cũ (`InitiateUploadRequest`, `UploadSessionResponse`, `FileStatusResponse`).
- `application.properties` (mình tạo, dùng `${DB_URL}`) đè lên `application.yml` → đã xóa; MED dùng `POSTGRES_USERNAME/POSTGRES_PASSWORD` như GOV.
- `FileRefDto` thiếu constructor không tham số → Jackson không đọc được body của Reserve (luôn lỗi 400). Đã thêm `@NoArgsConstructor @AllArgsConstructor`.
- Reserve: không chặn Reserve đến muộn sau Abort/Release; không kiểm file `READY`; không kiểm `fileVersion` thuộc `fileId`. Đã sửa.
- Finalize: không kiểm `reservationId` thuộc đúng ownerService/operationId. Đã sửa.
- CompleteUpload: retry sau khi file đã READY trả 409 → giờ trả lại kết quả cũ (idempotent). `clientChecksum` giới hạn 64 ký tự (khớp cột DB).

## GOV
- Quyết định kiểm duyệt: không chặn quyết định lần 2 trên case đã CLOSED; báo cáo của case kẹt `PENDING` mãi nên người dùng không báo cáo lại được
  → chặn case đã đóng, và đóng các báo cáo (RESOLVED/DISMISSED) khi ra quyết định. Dùng `saveAndFlush` để bắt xung đột `@Version`.
- `AccountEnforcementService`: bỏ `@Transactional` bao quanh lời gọi HTTP sang IAM; `RestTemplate` có timeout (2s/5s); abort khi validate lỗi.
- Replay một operation chưa COMMITTED (resourceId null) gây NullPointerException → trả 409 rõ ràng.
- `ExportService`: yêu cầu export chưa idempotent (retry tạo job mới) → dùng `IdempotencyService`.
- `ReportService`: thêm advisory lock để hai request đồng thời không tạo báo cáo trùng / hai case OPEN.
- `GlobalExceptionHandler` (cả 2 service): thêm xử lý lỗi unique constraint (409), `@Version` (409), UUID/kiểu tham số sai (400), body hỏng (400), lỗi chung (500 có correlationId).

## Cần bạn tự xử lý
- `application-local.yml` đang chứa mật khẩu `1234ab` ở dạng rõ và đã nằm trong git → nên đổi mật khẩu và bỏ file khỏi git (dùng `.env`).
- `.env` (cạnh pom.xml) cần: `POSTGRES_USERNAME`, `POSTGRES_PASSWORD`; DB phải có sẵn `govdb`, `meddb`.
- Chưa build được trong môi trường của mình (không tải được Maven Central), nên chưa chạy `mvn test`.
