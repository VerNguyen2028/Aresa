# Tham chiếu API REC

REC quản lý tin tuyển dụng, hồ sơ ứng tuyển, CV và thư mời phỏng vấn. Đường dẫn trong bảng bỏ qua tiền tố `/api/v1` khi gọi trực tiếp REC. Khi gọi qua Next.js, dùng tiền tố `/api/services/rec`. ID trong path có kiểu UUID.

## Tin tuyển dụng

| Phương thức và đường dẫn | Path | Query hoặc body |
|---|---|---|
| `GET /jobs` | — | Query `page`, `size` |
| `GET /jobs/{id}` | ID tin | — |
| `GET /companies/{companyId}/jobs` | ID doanh nghiệp | Query `page`, `size`, `listing=ALL\|ACTIVE\|HISTORY` |
| `GET /companies/{companyId}/jobs/{id}` | ID doanh nghiệp và tin | Chi tiết tin trong phạm vi doanh nghiệp |
| `POST /companies/{companyId}/jobs` | ID doanh nghiệp | JSON nội dung tin |
| `PUT /jobs/{id}` | ID tin | JSON nội dung tin và `version` |
| `POST /jobs/{id}/publish` | ID tin | JSON `version` |
| `POST /jobs/{id}/close` | ID tin | JSON `version` |
| `POST /jobs/{id}/pause` | ID tin | JSON `version` |
| `POST /jobs/{id}/reopen` | ID tin | JSON `version`, `applicationDeadline` nếu cần đổi hạn |
| `POST /jobs/{id}/renew` | ID tin | JSON `applicationDeadline` và `version` |
| `POST /jobs/{id}/repost` | ID tin | JSON `applicationDeadline` và `version` |
| `DELETE /jobs/{id}` | ID tin | JSON `version` |

DTO nội dung tin gồm `title`, `description`, `requirements`, `location`, `employmentType`, `workMode`, `skills`, `applicationDeadline`, `reapplyPolicy`, `screeningQuestions` và `version`. Các trường bắt buộc trên DTO là `title`, `skills`, `applicationDeadline` và `screeningQuestions`. Luồng cập nhật còn kiểm tra `version` hiện tại trong nghiệp vụ. [JobController.java](../rec-service/src/main/java/com/aresa/rec/adapter/in/web/JobController.java) · [JobContentRequest.java](../rec-service/src/main/java/com/aresa/rec/adapter/in/web/dto/JobContentRequest.java)

## Hồ sơ ứng tuyển

| Phương thức và đường dẫn | Path | Query, body hoặc header |
|---|---|---|
| `POST /jobs/{jobId}/applications` | ID tin | Body `answers` và thông tin CV nếu có. Header `Idempotency-Key` bắt buộc |
| `GET /jobs/{jobId}/applications` | ID tin | Query `page`, `size` |
| `GET /jobs/{jobId}/applications/export` | ID tin | Query `hiredOnly`. Trả CSV tất cả hồ sơ hoặc chỉ hồ sơ đã tuyển |
| `GET /applications/{id}/interview-contact` | ID hồ sơ | Lấy thông tin liên hệ dùng cho cuộc trò chuyện phỏng vấn |
| `GET /jobs/{jobId}/application-status` | ID tin | — |
| `GET /applications/mine` | — | Query `page`, `size` |
| `GET /applications/{id}` | ID hồ sơ | — |
| `POST /applications/{id}/withdraw` | ID hồ sơ | Body `version` và `reason` nếu có |
| `PATCH /applications/{id}/shortlist` | ID hồ sơ | Body `version`, `shortlisted` |
| `PATCH /applications/{id}/status` | ID hồ sơ | Body `version`, `status`, `reason` bắt buộc khi `REJECTED` và tối đa 2.000 ký tự |

`answers` là trường bắt buộc. Frontend đặt `applicationDetails` và `screeningAnswers` bên trong trường này. `applicationDetails.preferredLocations` lấy địa điểm công bố trên tin hoặc gửi mảng rỗng nếu tin chưa có địa điểm. Khi ứng viên chọn CV đã lưu, body gửi thêm `cvFileId`, `cvFileVersion`, `cvFileName`, `cvMimeType` và `cvSizeBytes`. Trạng thái hồ sơ gồm `SUBMITTED`, `REVIEWING`, `INTERVIEW`, `HIRED`, `REJECTED` và `WITHDRAWN`. Quyền và trạng thái hiện tại quyết định bước chuyển hợp lệ. [ApplicationController.java](../rec-service/src/main/java/com/aresa/rec/adapter/in/web/ApplicationController.java) · [ApplyRequest.java](../rec-service/src/main/java/com/aresa/rec/adapter/in/web/dto/ApplyRequest.java) · [Màn hình ứng tuyển](../frontend/src/features/api-applications.tsx)

## CV và thư mời

| Phương thức và đường dẫn | Path | Body hoặc header |
|---|---|---|
| `GET /me/cvs` | — | Danh sách CV lấy theo tài khoản trong JWT |
| `POST /me/cvs` | — | Tệp nhị phân trong body. Header `X-CV-Name` và `Content-Type: application/octet-stream` |
| `GET /me/cvs/{id}/content` | ID CV | — |
| `DELETE /me/cvs/{id}` | ID CV | Xóa mục khỏi thư viện CV của ứng viên |
| `GET /applications/{id}/cv` | ID hồ sơ | — |
| `GET /applications/{id}/interview-invitations/latest` | ID hồ sơ | — |
| `POST /applications/{id}/interview-invitations` | ID hồ sơ | Body `multipart/form-data` gồm `details` và `file`. Header `Idempotency-Key` kiểu UUID |
| `GET /jobs/{jobId}/interview-invitations` | ID tin | Query `page`, `size`. Xem danh sách hồ sơ đủ điều kiện theo tin |
| `POST /jobs/{jobId}/interview-invitations` | ID tin | JSON `details`, `expectedRecipients`. Header `Idempotency-Key` kiểu UUID. Trả `202` và số thư được đưa vào hàng đợi |
| `GET /me/interview-invitations/{id}` | ID thư mời | — |
| `GET /me/interview-invitations/{id}/attachment` | ID thư mời | — |

`details` của thư mời có `subject`, `startsAt`, `format`, `location`, `meetingUrl`, `contact` và `message`. Dữ liệu bắt buộc phụ thuộc vào hình thức phỏng vấn, ví dụ phỏng vấn trực tuyến cần liên kết, còn phỏng vấn trực tiếp cần địa điểm. [CandidateCvController.java](../rec-service/src/main/java/com/aresa/rec/adapter/in/web/CandidateCvController.java) · [InterviewController.java](../rec-service/src/main/java/com/aresa/rec/adapter/in/web/InterviewController.java) · [InterviewService.java](../rec-service/src/main/java/com/aresa/rec/application/InterviewService.java)

## Xác thực, phân trang và mã phản hồi

- Các endpoint bảo vệ nhận `Authorization: Bearer <token>` khi gọi trực tiếp. Với luồng web, BFF thêm header này từ cookie phiên. `GET /api/v1/jobs` và `GET /api/v1/jobs/{id}` được cho phép đọc công khai ở REC. Web có thể áp dụng điều kiện truy cập riêng.
- Phân trang backend bắt đầu từ `page=0`. `size` mặc định là `10`, riêng danh sách phỏng vấn theo tin mặc định `20`. Giới hạn là `50`. Ví dụ, web gửi `size=20` với `GET /applications/mine`.
- Nộp hồ sơ thành công trả `200`. Tạo tin, đăng lại tin, tải CV lên và gửi thư mời thành công trả `201`. Xóa tin hoặc xóa CV khỏi thư viện thành công trả `204`. API lấy thư mời mới nhất cũng dùng `204` khi chưa có thư.
- `400` dùng cho yêu cầu không hợp lệ. `401` dùng khi thiếu hoặc sai thông tin xác thực. `403` dùng khi thiếu quyền. `409` dùng cho xung đột như hồ sơ đã nộp, tin đã đóng, sai phiên bản hoặc dùng lại khóa nộp cho nội dung khác.

[Cấu hình quyền REC](../rec-service/src/main/java/com/aresa/rec/config/SecurityConfig.java) · [Swagger UI](http://127.0.0.1:8083/swagger-ui.html) · [OpenAPI JSON](http://127.0.0.1:8083/v3/api-docs)
