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
| NOT | PostgreSQL theo cấu hình NOT. Bảng `notifications`, `delivery_attempts`, `channel_preferences` và `processed_events` |
| MSG | PostgreSQL `msgdb` mặc định của service hoặc `aresa_msg` trong Compose. Lưu cuộc trò chuyện, thành viên, tin nhắn và mốc đọc |
| NET | PostgreSQL theo cấu hình NET. Lưu các quan hệ theo dõi, kết nối, lời mời và chặn |
| MED | PostgreSQL cho metadata tệp và phiên bản. Nội dung tệp dùng kho lưu trữ được cấu hình trong MED |
| GOV | PostgreSQL theo cấu hình GOV. Bảng `abuse_report`, `moderation_case` và `moderation_decision` |

Tên database ngoài Compose có thể được đặt khác qua cấu hình môi trường. Một cụm PostgreSQL có thể phục vụ nhiều database. Mỗi service sở hữu dữ liệu nghiệp vụ của mình, ví dụ REC tham chiếu doanh nghiệp bằng `company_id` và kiểm tra quyền tuyển dụng qua ORG API.

[Khởi tạo DB Compose](../deploy/demo/init-db.sh) · [Schema IAM](../iam-service/src/main/resources/db/migration/V7__create_oidc_login_tables.sql) · [Schema ORG](../org-service/docs/postgresql-schema.sql) · [Schema REC](../rec-service/docs/postgresql-schema.sql) · [Schema FE](../fe-service/src/main/resources/schema.sql) · [ERD PRO, MSG, NOT](diagrams/BAO-CAO-ERD.md)

## Đăng nhập và xác thực

1. Trang đăng nhập mở luồng OIDC của IAM. IAM tạo giao dịch đăng nhập với `state`, `nonce` và PKCE, rồi chuyển người dùng sang Keycloak.
2. Keycloak xác thực người dùng. Với đăng nhập Google đã cấu hình, Keycloak chuyển sang Google và nhận kết quả xác thực.
3. IAM nhận authorization code ở callback và đổi code với Keycloak. IAM ánh xạ sang tài khoản Aresa, tạo phiên và gửi JWT trong cookie `HttpOnly`.
4. Khi gọi một API bảo vệ qua web, BFF lấy token từ cookie và chuyển tiếp đến service phù hợp. Service kiểm tra token và quyền trên tài nguyên.

**Access token** là thông tin xác thực khi gọi API. **Refresh token** là thông tin dùng tại máy chủ xác thực để xin access token mới. Luồng web hiện hành của Aresa dùng cookie phiên do IAM phát hành. Khi mô tả chức năng làm mới token, đối chiếu cơ chế cụ thể trong code thay vì suy ra từ sơ đồ OAuth chung.

[AuthService.java](../iam-service/src/main/java/com/aresa/iam_service/service/AuthService.java) · [Cookie xác thực](../iam-service/src/main/java/com/aresa/iam_service/service/AuthCookies.java)

Với luồng đăng ký bằng biểu mẫu Keycloak trên Windows, đăng ký cá nhân lẫn doanh nghiệp yêu cầu địa chỉ `@gmail.com` hợp lệ, không có khoảng trắng. Mật khẩu mới có tối thiểu 8 ký tự, gồm chữ và số, không có khoảng trắng. Realm cần bật flow cài provider đăng ký. Bản demo Compose tắt tự đăng ký. Chức năng quên mật khẩu từ Keycloak gửi liên kết khi SMTP của realm được cấu hình. Luồng đổi mật khẩu có OTP trong cài đặt tài khoản là luồng IAM riêng. [Thiết lập Keycloak và IAM](../iam-service/README.md)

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
    R->>D: Lưu hồ sơ, bản chụp tin và sự kiện thông báo trong cùng giao dịch
    R-->>B: 200 và hồ sơ đã tiếp nhận
    B-->>W: Phản hồi để cập nhật giao diện
```

Sơ đồ mô tả lượt nộp mới thành công. REC dùng transaction và khóa cấp bản ghi để xử lý khi có yêu cầu đồng thời. Cùng ứng viên, cùng khóa và cùng nội dung trả hồ sơ cũ. Dùng lại khóa với nội dung khác hoặc nộp khi tin đã đóng có thể trả `409`. Bảng `job_application` có ràng buộc unique trên cặp `applicant_id` và `idempotency_key`. [Luồng REC](../rec-service/src/main/java/com/aresa/rec/application/RecruitmentService.java) · [Schema REC](../rec-service/docs/postgresql-schema.sql)

## Đồng bộ tìm việc

Trong chế độ `rec-api`, Job Search làm mới chỉ mục theo chu kỳ sau khi đọc API REC và ORG. Cấu hình mặc định của chu kỳ là 20 giây và có thể điều chỉnh. Chỉ mục giữ `applicationDeadline` từ REC để danh sách và chi tiết việc làm hiển thị cùng hạn sau khi đồng bộ. Kết quả tìm kiếm có thể chậm hơn dữ liệu nguồn. REC luôn kiểm tra trạng thái tin và hạn nhận hồ sơ khi ứng viên nộp. [Tác vụ làm mới](../job-search-service/app/main.py) · [Cấu hình chu kỳ](../job-search-service/app/config.py)

## Phỏng vấn và thông báo

REC lưu sự kiện ở `interview_event`. Hồ sơ mới tạo thông báo cho tài khoản doanh nghiệp đã tạo tin. Các trạng thái xét hồ sơ, trúng tuyển, từ chối và sự kiện phỏng vấn gửi thông báo cho ứng viên. Lý do từ chối do doanh nghiệp nhập đi kèm thông báo. Thư mời theo đợt lấy các hồ sơ đủ điều kiện theo từng tin và điền tên riêng của từng ứng viên.

Bật `NOT_DELIVERY_ENABLED=true` ở REC và cấu hình cùng `NOT_EVENT_TOKEN` ở REC và NOT để tác vụ nền gửi sự kiện qua HTTP. REC cập nhật trạng thái đã gửi hoặc hẹn thử lại. Cơ sở dữ liệu REC hiện hữu cần cập nhật ràng buộc loại sự kiện bằng [migration thông báo tuyển dụng](../rec-service/docs/application-notifications.sql) sau các migration phỏng vấn và từ chối hồ sơ. [Ghi sự kiện](../rec-service/src/main/java/com/aresa/rec/adapter/out/persistence/PostgresInterviewEvents.java) · [Tác vụ gửi](../rec-service/src/main/java/com/aresa/rec/adapter/in/scheduling/InterviewEventScheduler.java) · [HTTP client của REC](../rec-service/src/main/java/com/aresa/rec/adapter/out/not/NotificationClient.java)

## Hội thoại tuyển dụng

MSG dùng một hội thoại hoạt động cho mỗi cặp doanh nghiệp–ứng viên, kể cả khi ứng viên nộp nhiều vị trí của cùng doanh nghiệp. MSG lưu tin nhắn vào PostgreSQL trước khi phát sự kiện WebSocket. Mốc đã đọc của từng thành viên nằm trong `participants.last_read_seq`. Hộp thư tổng hợp số hội thoại có tin chưa đọc, còn mỗi hội thoại hiển thị số tin chưa đọc của chính hội thoại đó. [Luồng MSG](diagrams/BAO-CAO-ERD.md#msg--hội-thoại-tuyển-dụng)
