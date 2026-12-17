# Aresa REC service

Java 21+, Spring Boot 4.1.2, Spring MVC, Spring Data JPA, Spring Security JWT và PostgreSQL. Service sở hữu dữ liệu tuyển dụng/ứng tuyển trong database `aresa_rec`; không đọc trực tiếp database ORG, IAM hoặc hồ sơ ứng viên.

## Kiến trúc Hexagonal

```text
com.aresa.rec
├── adapter/in/web/         Controller, ánh xạ JWT và lỗi HTTP
├── adapter/in/scheduling/  JobExpiryScheduler
├── adapter/out/persistence/ Spring Data JPA, khóa và phân trang
│   └── entity/            Ánh xạ JPA và chuyển đổi sang thực thể nghiệp vụ
├── adapter/in/web/dto/     Kiểm tra dữ liệu yêu cầu HTTP
├── application/dto/       Dữ liệu đầu vào, đầu ra chung cho các use case
├── domain/model/          Thực thể, trạng thái và quy tắc nghiệp vụ
├── adapter/out/org/        OrgClient, adapter HTTP sang ORG
├── application/           RecruitmentService và transaction nghiệp vụ
│   └── port/               in/RecruitmentUseCases, out/Jobs, Applicants, JobApplications, RecruitmentAccess
├── security/     Actor chứa danh tính và vai trò đã xác thực
├── config/       SecurityConfig
└── exception/    BusinessException
```

HTTP và lịch tự đóng tin cùng gọi inbound port `RecruitmentUseCases`. Nghiệp vụ dùng các outbound port cho lưu trữ và xác nhận quyền tuyển dụng. Spring Data JPA và `OrgClient` triển khai các port này. Các cổng lưu trữ dùng mô hình domain. Adapter persistence giữ ánh xạ JPA, cơ chế khóa và cột version. Xem [kiến trúc chung](../docs/architecture.md).

## Database và cấu hình

1. Tạo database `aresa_rec` và tài khoản backend của bạn. Đối chiếu [docs/postgresql-schema.sql](docs/postgresql-schema.sql) với DDL thiết kế gốc rồi áp dụng thủ công. Nếu đã có bảng `candidate_cv`, áp dụng [cv-library-delete.sql](docs/cv-library-delete.sql) trước khi cập nhật REC. `DELETE /api/v1/me/cvs/{id}` xóa CV khỏi thư viện cá nhân và giữ tệp đã gắn với đơn ứng tuyển.
2. Sao chép `.env.example` thành `.env` trong thư mục `rec-service`, điền `DB_USERNAME`, `DB_PASSWORD` và `DB_NAME`/`DB_HOST`/`DB_PORT` hoặc `DB_URL` đầy đủ.
3. Đặt `ORG_BASE_URL` đến ORG, mặc định `http://127.0.0.1:8082`.
4. Cấu hình JWT issuer, JWK Set URI và audience do IAM cấp. Không lấy user ID/quyền từ body hoặc các header do client tự đặt.

```properties
# .env sử dụng cú pháp Java properties, không thêm export hay dấu nháy.
DB_URL=jdbc:postgresql://localhost:5432/aresa_rec
DB_USERNAME=aresa_rec
DB_PASSWORD=your_database_password
ORG_BASE_URL=http://127.0.0.1:8082
JWT_ISSUER_URI=https://your-iam.example.com
JWT_JWK_SET_URI=https://your-iam.example.com/.well-known/jwks.json
JWT_AUDIENCE=aresa-api
```

`spring.jpa.hibernate.ddl-auto=validate`, `open-in-view=false`, `spring.sql.init.mode=never`: service không tự tạo/sửa bảng, không thực thi script schema. `.env` không được đưa vào Git. Mặc định cổng `8083`; đổi bằng `PORT`.

JWT cần chữ ký hợp lệ, issuer/audience đúng, còn hạn; `sub` là UUID tài khoản IAM, `roles` là mảng `member`, `company`, `admin`. Khi chưa cấu hình xác thực, các API cần danh tính sẽ bị từ chối. Các API public đọc tin đã xuất bản và health vẫn không cần JWT.

```powershell
.\mvnw.cmd test
.\mvnw.cmd package
.\mvnw.cmd spring-boot:run
```

## Hợp đồng REC theo sơ đồ

- `job`: toàn bộ các cột trong sơ đồ, khóa chính `job_id`. `skills` là `text[]`, `screening_questions` là `jsonb`, các mốc thời gian là `timestamptz`, `version` dùng optimistic locking.
- `applicants`: `id` là định danh ứng viên nội bộ REC; `candidate_user_id` UUID duy nhất là tham chiếu logic sang IAM/PRO. Service không lưu lại tên, email hoặc toàn bộ hồ sơ cá nhân ở đây.
- `job_application`: hai FK nội bộ đến `job` và `applicants`, `job_snapshot`/`answers` là JSONB. `company_id`, user ID và file ID là tham chiếu logic đến miền khác, không tạo FK liên database.
- Ràng buộc bổ sung để bảo đảm API retry: `UNIQUE(applicant_id, idempotency_key)`. Script ghi rõ các index phục vụ danh sách/kiểm tra trùng; không thêm bảng nghiệp vụ ngoài ba bảng trong ảnh.
- Trạng thái text được API hiện tại quy ước: tin `DRAFT`, `PUBLISHED`, `CLOSED`, `DELETED`; hồ sơ `SUBMITTED`, `REVIEWING`, `INTERVIEW`, `HIRED`, `REJECTED`, `WITHDRAWN`. `DELETED` gỡ tin khỏi danh sách nhưng giữ bản ghi để bảo toàn lịch sử ứng tuyển.

## API

Các URL dưới đây có tiền tố `/api/v1`. API danh sách nhận `page=0..100000`, `size=1..50`, trả `{items,total,page,size,totalPages}` với sắp xếp thời gian giảm dần và ID làm khóa phụ.

| Method | Đường dẫn                      | Quyền và hành vi                                                            |
| ------ | ------------------------------ | --------------------------------------------------------------------------- |
| GET    | `/health`                      | Public, trạng thái tiến trình                                               |
| GET    | `/health/ready`                | Public, HTTP 200 (`UP`) khi PostgreSQL khả dụng, HTTP 503 (`DOWN`) khi mất kết nối |
| GET    | `/jobs`                        | Public, chỉ tin đang tuyển và chưa hết hạn                                  |
| GET    | `/jobs/{jobId}`                | Public, xem tin đang tuyển/đã đóng; tin nháp hoặc đã xóa trả 404               |
| GET    | `/companies/{companyId}/jobs`  | Nhà tuyển dụng sở hữu doanh nghiệp hoặc admin, doanh nghiệp phải được duyệt |
| POST   | `/companies/{companyId}/jobs`  | Tạo tin `DRAFT`, kiểm tra ORG trước khi ghi                                 |
| PUT    | `/jobs/{jobId}`                | Chỉnh nội dung tin nháp, cần `version`                                      |
| POST   | `/jobs/{jobId}/publish`        | Xuất bản tin nháp, cần mô tả và hạn nhận hồ sơ hợp lệ                       |
| POST   | `/jobs/{jobId}/close`          | Đóng tin, cần `version`, không xóa dữ liệu                                  |
| POST   | `/jobs/{jobId}/renew`          | Mở lại tin đã đóng, giữ hồ sơ cũ; cần hạn mới sau hạn cũ và `version`          |
| POST   | `/jobs/{jobId}/repost`         | Tạo đợt tuyển mới từ tin đã đóng, giữ lịch sử đợt cũ                         |
| DELETE | `/jobs/{jobId}`                | Xóa mềm tin đã đóng, cần `version`; không xóa hồ sơ ứng viên                 |
| POST   | `/jobs/{jobId}/applications`   | Ứng viên nộp hồ sơ; bắt buộc `Idempotency-Key`                              |
| GET    | `/jobs/{jobId}/applications`   | Nhà tuyển dụng có quyền doanh nghiệp hoặc admin; kiểm tra ORG               |
| GET    | `/applications/mine`           | Chỉ hồ sơ của tài khoản ứng viên hiện tại                                   |
| GET    | `/applications/{id}`           | Ứng viên sở hữu hồ sơ hoặc nhà tuyển dụng/admin được ORG cho phép           |
| POST   | `/applications/{id}/withdraw`  | Ứng viên rút hồ sơ của mình, cần `version`                                  |
| PATCH  | `/applications/{id}/shortlist` | Nhà tuyển dụng chọn/bỏ chọn, cần `version`                                  |
| PATCH  | `/applications/{id}/status`    | Nhà tuyển dụng đổi giai đoạn hợp lệ, cần `version`                          |

Hạn kết thúc tuyển bắt buộc khi tạo/sửa tin và phải ở tương lai. REC dừng nhận hồ sơ đúng hạn, ẩn tin hết hạn khỏi danh sách công khai và trả trạng thái `CLOSED` ngay cả khi lịch quét chưa chạy. Tác vụ nền mỗi 30 giây cập nhật trạng thái đóng, `closed_at` theo hạn đã đặt và tăng `version`; tác vụ vẫn chạy khi doanh nghiệp không mở trình duyệt. Máy chủ REC phải đang hoạt động.

Gia hạn/đăng lại gửi `{"version":0,"applicationDeadline":"2027-12-31T16:59:59.999Z"}`. Hạn trong API là thời điểm UTC; giao diện cho chọn ngày và tính hết ngày theo giờ Việt Nam. Gia hạn dùng lại UUID và ngày đăng cũ; đăng lại tạo UUID/ngày đăng mới, không chuyển các hồ sơ cũ sang tin mới. Xóa mềm không hủy khóa ngoại đến tin trong `job_application`.

Database hiện có có thể thêm index bằng [docs/job-expiry-index.sql](docs/job-expiry-index.sql); không cần thêm cột hoặc bảng nghiệp vụ.

Ví dụ body tạo tin (UUID doanh nghiệp nằm trong URL):

```json
{
  "title": "Java Developer",
  "description": "Phát triển API cho nền tảng tuyển dụng.",
  "requirements": "Có kinh nghiệm Java và PostgreSQL.",
  "location": "Đà Nẵng",
  "employmentType": "Full-time",
  "workMode": "Hybrid",
  "skills": ["Java", "Spring Boot"],
  "applicationDeadline": "2027-12-31T16:59:59Z",
  "reapplyPolicy": "AFTER_WITHDRAWAL",
  "screeningQuestions": []
}
```

Khi chỉnh sửa, thêm `"version": 0` với đúng giá trị mới nhất API trả về. Body publish/close: `{"version":0}`. Phiên bản cũ hoặc chuyển trạng thái trái quy tắc trả 409; không có thao tác ghi đè âm thầm.

Kiểm thử PostgreSQL tùy chọn: đặt `REC_POSTGRES_TESTS=1`, nạp các biến `DB_*` của môi trường phát triển rồi chạy Maven test. `JobLifecyclePostgresTests` dùng schema `rec_expiry_test_<UUID>` riêng, tạo các bảng kiểm thử và tự dọn schema khi hoàn tất; tài khoản kiểm thử cần quyền tạo schema. Kiểm thử này dùng PostgreSQL thật và giả lập ORG, không dùng dữ liệu tuyển dụng hiện có.

Ví dụ nộp hồ sơ:

```http
POST /api/v1/jobs/{jobId}/applications
Authorization: Bearer <member-jwt>
Idempotency-Key: 8b5fd94c-c6f6-4583-a2a6-c9ab0872abfd
Content-Type: application/json

{"answers":{}}
```

REC tự xác định ứng viên, công ty, trạng thái, snapshot công việc và thời gian gửi. Không nhận những giá trị này từ client. Header khóa retry chỉ chứa chữ/số và `._:-`, dài tối đa 128 ký tự; khóa có phạm vi toàn bộ hồ sơ của một ứng viên, dùng khóa mới cho ý định nộp mới/công việc khác.

Gửi lại đúng khóa + cùng công việc + cùng answers/CV trả hồ sơ đã có, kể cả tin đã đóng sau đó. Đổi nội dung hoặc công việc với cùng khóa trả 409. Ứng viên bị khóa theo từng hàng trong transaction để xử lý hai request đồng thời; không khóa ghi toàn bộ tin tuyển dụng. Khóa đọc chia sẻ trên tin bảo đảm thao tác đóng tin không vượt qua lượt nộp đang commit.

`NEVER` (mặc định khi reapply policy rỗng) không cho nộp lại nếu từng nộp. `AFTER_WITHDRAWAL` chỉ cho nộp mới khi mọi hồ sơ trước của ứng viên cho tin đó đều đã `WITHDRAWN`; hồ sơ đang xử lý, bị từ chối hoặc đã tuyển không cho nộp lại.

Body rút hồ sơ: `{"version":0,"reason":"Lý do cá nhân"}`; shortlist: `{"version":0,"shortlisted":true}`; đổi giai đoạn: `{"version":0,"status":"REVIEWING"}`. Nhà tuyển dụng không thể tự chuyển hồ sơ thành `WITHDRAWN`. Giai đoạn cuối `HIRED`, `REJECTED`, `WITHDRAWN` không được mở lại; `HIRED`/`REJECTED` không được rút.

## ORG và các ranh giới chưa tích hợp

Mọi thao tác nhà tuyển dụng gọi `GET ORG/api/v1/companies/{companyId}/recruitment-access`, chuyển tiếp Bearer token đã xác thực. ORG kiểm tra sở hữu/admin và trạng thái duyệt. REC chỉ cho phép khi `verified=true` và `canRecruit=true`. Lỗi quyền trả 403; timeout/lỗi ORG trả 503, không bỏ qua kiểm tra. Timeout kết nối 2 giây, đọc 3 giây, không tự retry thao tác.

Lượt nộp mới kiểm tra lại công ty qua public `GET ORG/api/v1/companies/{companyId}`. Đổi trạng thái doanh nghiệp chưa tự đóng các tin `PUBLISHED` đang lưu; danh sách public hiện phản ánh trạng thái tin tại REC, còn nộp mới vẫn kiểm tra trực tiếp ORG.

`screeningQuestions` là mảng JSON tối đa 100 mục; `answers` là object/mảng tối đa 100 mục; mỗi trường tối đa 65536 ký tự JSON. Chưa áp đặt cấu trúc từng câu hỏi vì ảnh database không định nghĩa cấu trúc đó. Snapshot công việc do server tạo tại lần nộp, không thay đổi theo nội dung tin về sau.

CV là metadata tham chiếu, tùy chọn. Khi có `cvFileId`, phải có phiên bản, tên, MIME PDF/DOC/DOCX và dung lượng 1 byte đến 20 MiB. Chưa có FILE service để xác minh quyền sở hữu nội dung file; API này không tải lên hoặc cung cấp link tải file. Trước khi bật dùng CV thật cần nối quyền file vào FILE service.

Chưa tích hợp API vào web/mobile và chưa đồng bộ REC sang chỉ mục `job-search-service`. Không tạo thêm Kafka, gateway, auth server hoặc database của các miền khác trong phạm vi này.

### Các đợt tuyển lại

Với cơ sở dữ liệu đã có bảng `job`, chạy [job-recruitment-rounds.sql](docs/job-recruitment-rounds.sql) trên `aresa_rec` trước khi khởi động REC. Mỗi tin tuyển lại lưu mã của tin gốc vào `original_job_id`. Với dữ liệu cũ, chỉ gán mã gốc sau khi xác nhận quan hệ đăng lại. Tên vị trí không đủ để xác định hai tin cùng đợt tuyển.

Mỗi đợt có danh sách hồ sơ riêng. Nếu ứng viên còn hồ sơ đang xử lý ở một đợt khác của cùng tin, API kiểm tra trả về `alreadyApplied=true` và `otherRound=true`. Gửi đơn mới trả HTTP 409. Khi hồ sơ cũ đã rút, bị từ chối hoặc đã tuyển, ứng viên có thể nộp vào đợt mới. Với chính tin đã nộp, REC vẫn áp dụng `reapplyPolicy`.

### Nhắn tin sau khi xác nhận phỏng vấn

Để gửi thư mời hàng loạt, áp dụng [interview-bulk.sql](docs/interview-bulk.sql) trên `aresa_rec` trước khi cập nhật REC. API `GET /api/v1/jobs/{jobId}/interview-invitations` trả danh sách hồ sơ đang phỏng vấn theo trang và tổng số theo trạng thái gửi. API `POST` cùng đường dẫn nhận nội dung chung, số người nhận đã kiểm tra và `Idempotency-Key`. REC cá nhân hóa lời chào, lưu từng thư trong giao dịch và chuyển thông báo qua NOT với cơ chế thử lại hiện có. Bật `NOT_DELIVERY_ENABLED=true` và cấu hình token chung giữa REC và NOT để chuyển thông báo.

Áp dụng [application-rejection.sql](docs/application-rejection.sql) sau các bản cập nhật thư mời để lưu lý do khi từ chối hồ sơ. `PATCH /api/v1/applications/{id}/status` yêu cầu `reason` khi chuyển sang `REJECTED`. REC chuyển lý do và mã hồ sơ sang NOT qua sự kiện `ApplicationRejected`.

Với cơ sở dữ liệu đã có bảng `interview_event`, chạy [interview-chat.sql](docs/interview-chat.sql) trên `aresa_rec` trước khi nâng cấp REC. MSG gọi API REC để kiểm tra chủ hồ sơ và trạng thái `INTERVIEW` khi ứng viên mở cuộc trò chuyện. Với sự kiện cũ chưa lưu người xác nhận, REC dùng người gửi thư mời hoặc người tạo tin tuyển dụng.

Áp dụng [application-notifications.sql](docs/application-notifications.sql) trên cơ sở dữ liệu REC đã có trước khi cập nhật service. REC gửi thông báo hồ sơ mới cho tài khoản đăng tin, và thông báo Đang xem xét hoặc Đã tuyển cho ứng viên. Chạy lại script khi nâng cấp bản có thông báo rút hồ sơ ứng tuyển. Thông báo rút hồ sơ cũng gửi đến tài khoản đăng tin. Các sự kiện dùng cùng cơ chế chuyển thông báo sang NOT.
