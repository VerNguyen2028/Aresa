# Dữ liệu và các luồng xử lý

## Dữ liệu do từng service quản lý

| Thành phần | Nơi lưu và dữ liệu chính |
|---|---|
| Keycloak | Trong Compose, PostgreSQL database `aresa_keycloak` lưu dữ liệu xác thực của Keycloak |
| IAM | Trong Compose, PostgreSQL database `aresa_iam`. Schema `iam` có `account`, `account_role`, `session` và `oidc_transaction` |
| ORG | PostgreSQL `aresa_org`. Bảng `company_page`, `company_logo` và `page_verification_request` |
| REC | PostgreSQL `aresa_rec`. Bảng `job`, `applicants`, `job_application`, `candidate_cv` và `interview_event` |
| Job Search | LanceDB phục vụ tra cứu. Với `CATALOG_SOURCE=rec-api`, chỉ mục được dựng từ tin công khai của REC và thông tin doanh nghiệp do ORG cung cấp |
| FE | PostgreSQL `aresa_feed` theo mặc định trong cấu hình local. Bảng `feed_post`, `feed_reaction` và `feed_comment` |
| PRO | PostgreSQL `aresa_pro` theo mặc định, có thể đổi qua cấu hình. Lưu hồ sơ nghề nghiệp, kinh nghiệm, học vấn, kỹ năng và tùy chọn hồ sơ |
| NOT | PostgreSQL `aresa_not` theo mặc định, có thể đổi qua cấu hình. Lưu thông báo và trạng thái đọc của người nhận |
| MSG | PostgreSQL `msgdb` theo cấu hình service. Lưu cuộc trò chuyện và tin nhắn |

Tên database ngoài Compose có thể được đặt khác qua cấu hình môi trường. Một cụm PostgreSQL có thể phục vụ nhiều database. Mỗi service sở hữu dữ liệu nghiệp vụ của mình, ví dụ REC tham chiếu doanh nghiệp bằng `company_id` và kiểm tra quyền tuyển dụng qua ORG API.

[Khởi tạo DB Compose](../deploy/demo/init-db.sh) · [Schema IAM](../iam-service/src/main/resources/db/migration/V7__create_oidc_login_tables.sql) · [Schema ORG](../org-service/docs/postgresql-schema.sql) · [Schema REC](../rec-service/docs/postgresql-schema.sql) · [Schema FE](../fe-service/src/main/resources/schema.sql) · [ERD PRO, MSG, NOT](diagrams/BAO-CAO-ERD.md)

## Đăng nhập và xác thực

1. Trang đăng nhập mở luồng OIDC của IAM. IAM tạo giao dịch đăng nhập với `state`, `nonce` và PKCE, rồi chuyển người dùng sang Keycloak.
2. Keycloak xác thực người dùng. Với đăng nhập Google đã cấu hình, Keycloak chuyển sang Google và nhận kết quả xác thực.
3. IAM nhận authorization code ở callback và đổi code với Keycloak. IAM ánh xạ sang tài khoản Aresa, tạo phiên và gửi JWT trong cookie `HttpOnly`.
4. Khi gọi một API bảo vệ qua web, BFF lấy token từ cookie và chuyển tiếp đến service phù hợp. Service kiểm tra token và quyền trên tài nguyên.

**Access token** là thông tin xác thực khi gọi API. **Refresh token** là thông tin dùng tại máy chủ xác thực để xin access token mới. Luồng web hiện hành của Aresa dùng cookie phiên do IAM phát hành. Khi mô tả chức năng làm mới token, đối chiếu cơ chế cụ thể trong code thay vì suy ra từ sơ đồ OAuth chung.

[AuthService.java](../iam-service/src/main/java/com/aresa/iam_service/service/AuthService.java) · [Cookie xác thực](../iam-service/src/main/java/com/aresa/iam_service/service/AuthCookies.java)

## Nộp hồ sơ và kiểm tra trùng

```mermaid
sequenceDiagram
    participant W as Web React
    participant B as Next.js BFF
    participant R as REC
    participant O as ORG
    participant D as PostgreSQL REC
    W->>B: POST hồ sơ qua BFF, kèm cookie và Idempotency-Key
    B->>R: POST hồ sơ, kèm Bearer JWT
    R->>D: Khóa ứng viên và kiểm tra lượt nộp cũ
    R->>D: Đọc trạng thái và hạn nộp của tin
    R->>O: Kiểm tra doanh nghiệp đủ điều kiện tuyển dụng
    R->>D: Lưu hồ sơ và bản chụp thông tin tin tuyển dụng
    R-->>B: 200 và hồ sơ đã tiếp nhận
    B-->>W: Phản hồi để cập nhật giao diện
```

Sơ đồ mô tả lượt nộp mới thành công. REC dùng transaction và khóa cấp bản ghi để xử lý khi có yêu cầu đồng thời. Cùng ứng viên, cùng khóa và cùng nội dung trả hồ sơ cũ. Dùng lại khóa với nội dung khác hoặc nộp khi tin đã đóng có thể trả `409`. Bảng `job_application` có ràng buộc unique trên cặp `applicant_id` và `idempotency_key`. [Luồng REC](../rec-service/src/main/java/com/aresa/rec/application/RecruitmentService.java) · [Schema REC](../rec-service/docs/postgresql-schema.sql)

## Đồng bộ tìm việc

Trong chế độ `rec-api`, Job Search làm mới chỉ mục theo chu kỳ sau khi đọc API REC và ORG. Cấu hình mặc định của chu kỳ là 20 giây và có thể điều chỉnh. Kết quả tìm kiếm có thể chậm hơn dữ liệu nguồn. REC luôn kiểm tra trạng thái tin và hạn nhận hồ sơ khi ứng viên nộp. [Tác vụ làm mới](../job-search-service/app/main.py) · [Cấu hình chu kỳ](../job-search-service/app/config.py)

## Phỏng vấn và thông báo

REC ghi sự kiện vào `interview_event` khi ứng viên được chuyển sang phỏng vấn hoặc doanh nghiệp gửi thư mời. Khi bật `NOT_DELIVERY_ENABLED`, tác vụ nền của REC gửi các sự kiện chờ tới NOT qua HTTP. REC đánh dấu đã gửi khi thành công hoặc hẹn lần thử lại khi lỗi. NOT lưu thông báo cho người nhận và cung cấp API đọc hộp thư. Đường chuyển tiếp này là luồng hiện có trong code của REC. [Ghi sự kiện](../rec-service/src/main/java/com/aresa/rec/adapter/out/persistence/PostgresInterviewEvents.java) · [Tác vụ gửi](../rec-service/src/main/java/com/aresa/rec/adapter/in/scheduling/InterviewEventScheduler.java) · [HTTP client của REC](../rec-service/src/main/java/com/aresa/rec/adapter/out/not/NotificationClient.java)
