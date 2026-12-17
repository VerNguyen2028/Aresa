# Báo cáo ERD của PRO, MSG và NOT

> Phạm vi ban đầu của bộ sơ đồ do Cường phụ trách. Bảng dưới đây đối chiếu các sơ đồ với mã nguồn nhánh `vinh`.

## Phạm vi dữ liệu

| Service | Cổng local trong `start-all.ps1` | Dữ liệu chính |
|---|---:|---|
| PRO | 8081 | Hồ sơ nghề nghiệp và hồ sơ trong danh mục ứng viên |
| MSG | 8085 | Hội thoại, thành viên, tin nhắn và mốc đọc |
| NOT | 8088 | Hộp thư thông báo của từng tài khoản và trạng thái chuyển phát |

Ba service dùng PostgreSQL. Định danh của IAM, ORG và REC được lưu làm tham chiếu khi đi qua ranh giới service. Ví dụ, MSG lưu mã doanh nghiệp và mã hồ sơ ứng tuyển để gọi API phù hợp. Bản demo Compose trong repo chạy MSG với database `aresa_msg`. PRO và NOT chạy riêng theo cấu hình Windows. [Cấu hình Compose](../../docker-compose.yml) · [Khởi động Windows](../../start-all.ps1)

## PRO – hồ sơ nghề nghiệp

| Bảng | Vai trò trong mô hình dữ liệu |
|---|---|
| `profiles` | Một hồ sơ theo `account_id`. Lưu tên, tiêu đề, địa điểm, tham chiếu ảnh và thông tin hồ sơ |
| `experiences`, `education`, `skills`, `certificates` | Danh sách kinh nghiệm, học vấn, kỹ năng và chứng chỉ theo tài khoản |
| `featured`, `field_visibility` | Mục nổi bật và tùy chọn hiển thị theo trường |
| `job_seeking_preferences`, `profile_change_preferences` | Tùy chọn tìm việc và thông báo thay đổi hồ sơ |
| `primary_cv_references` | Tham chiếu CV chính theo tài khoản |
| `candidate_directory` | Hồ sơ dành cho danh mục ứng viên để tra cứu và đề xuất trong mạng lưới |

CV nộp cho một tin thuộc dữ liệu REC và được liên kết với hồ sơ ứng tuyển. Thay đổi tham chiếu CV chính trong PRO là thao tác riêng. [Entity PRO](../../pro-service/src/main/java/com/aresa/entity/) · [Danh mục ứng viên](../../pro-service/src/main/java/com/aresa/adapter/outbound/persistence/CandidateDirectoryListing.java) · [API CV của REC](../rec-api.md#cv-và-thư-mời)

## MSG – hội thoại tuyển dụng

| Bảng | Vai trò trong mô hình dữ liệu |
|---|---|
| `conversations` | Hội thoại trực tiếp hoặc theo ngữ cảnh nghiệp vụ. Hội thoại tuyển dụng mang kiểu `RECRUITING` và dùng `company_id` cùng `candidate_id` để xác định cặp tham gia |
| `participants` | Mỗi tài khoản chỉ có một bản ghi thành viên trong hội thoại. `last_read_seq` lưu số thứ tự tin đã đọc của thành viên |
| `messages` | Nội dung và thứ tự tin nhắn. Khóa duy nhất `(conversation_id, sender_id, client_message_id)` chống ghi trùng khi gửi lại |
| `message_requests`, `handoff_assignments` | Các bảng phục vụ yêu cầu nhắn tin và phân công trong các luồng tương ứng của MSG |

Migration gộp các luồng tuyển dụng cũ theo cặp doanh nghiệp–ứng viên, giữ đường dẫn cũ bằng `merged_into_id` và sắp lại thứ tự tin nhắn trong luồng chung. Ràng buộc duy nhất trên cặp chủ thể của hội thoại còn hoạt động ngăn hai lượt mở đồng thời tạo hai luồng. MSG lưu nội dung trước khi phát sự kiện WebSocket. [Migration MSG](../../msg-service/src/main/resources/recruitment-thread-migration.sql) · [HTTP API MSG](../../msg-service/src/main/java/com/aresa/adapter/inbound/http/RecruitmentMessagingController.java) · [WebSocket MSG](../../msg-service/src/main/java/com/aresa/adapter/inbound/websocket/RecruitmentSocketHub.java)

## NOT – hộp thư thông báo

| Bảng | Vai trò trong mô hình dữ liệu |
|---|---|
| `notifications` | Sự kiện, người nhận, kênh, loại thông báo, tài nguyên liên quan, nội dung và thời điểm đọc |
| `delivery_attempts` | Lưu các lần xử lý chuyển phát theo kênh |
| `channel_preferences` | Tùy chọn thông báo của từng tài khoản |
| `processed_events` | Ghi nhận định danh sự kiện đã xử lý để tránh tiếp nhận trùng |

REC giữ sự kiện tuyển dụng ở database của mình và gửi sang NOT qua HTTP khi bật tích hợp. GOV có thể gửi quyết định kiểm duyệt tới NOT theo cấu hình môi trường. Với thông báo ứng tuyển, màn hình web lấy liên kết theo loại sự kiện và ngữ cảnh người nhận. API của service sở hữu tài nguyên kiểm tra quyền khi mở chi tiết. [Entity NOT](../../not-service/src/main/java/com/aresa/entity/) · [Migration sự kiện REC](../../rec-service/docs/application-notifications.sql) · [Luồng quản trị trên web](../web-va-api.md#quản-trị-hệ-thống)

Xem [bộ sơ đồ và từ điển dữ liệu](README.md) để đối chiếu bản vẽ với các thay đổi kể trên.
