# Báo cáo Database + API — FE, NET

- **Người thực hiện:** Nguyễn Văn Thạnh
- **Ngày cập nhật:** 29/09/2026
- **Căn cứ:** arc42 *Kiến trúc Mạng xã hội nghề nghiệp* (phần FE/NET, luồng tích hợp); *Service Functional Specification* (UC-FE-01–17, UC-NET-01–13); *Cross Service Contract Specification Aresa* (CT-FE, CT-NET và event E09/E10); *Tài liệu đặc tả yêu cầu phần mềm* (quy tắc BR-FE, BR-NET).
- **Mã nguồn đối chiếu:** `Aresa-thanh(4).zip` (bản người thực hiện cung cấp). Nội dung bên dưới mô tả **những gì hiện có trong mã nguồn**, không đồng nhất API đã viết với nghiệp vụ đã nghiệm thu toàn bộ.
- **Stack chung:** Java 21, Spring Boot 3.3.13, Maven, Spring Data JPA/Hibernate, PostgreSQL (mỗi service sở hữu database riêng), Spring Validation, springdoc OpenAPI (`/swagger-ui.html`), RabbitMQ relay dạng tùy chọn.
- **Cấu hình database tại môi trường lab:** `ddl-auto: update`; có SQL bổ sung index thủ công. Chưa dùng Flyway tự động hoặc cấu hình triển khai production.
- **Principal tạm thời:** lấy từ `X-User-Id`. Header này **chưa được xác thực** khi chạy hai service độc lập; cần IAM/Gateway bảo vệ trước khi đưa ra môi trường thật.
- **Quy ước dữ liệu:** FE sở hữu `fedb`, NET sở hữu `netdb`. Các `userId`, `postId` dùng giữa service là tham chiếu logic, không tạo khóa ngoại xuyên database.
- **Lưu ý về response:** FE hiện dùng `ApiResponse{code,message,data,correlationId}`; NET hiện dùng `ApiResponse{success,data,error}`. Hai định dạng **chưa đồng nhất** theo quy ước API toàn hệ thống, dù phần dữ liệu `data` có thể được phía FE đọc. Cần chốt và đồng bộ contract trước kiểm thử tích hợp.

---

## 1. FE-service — Content and Feed (`fedb`, port 8084)

Nguồn: arc42 phần FE; SFS UC-FE-01–13, UC-FE-15 và các quy tắc liên quan đến phạm vi hiển thị, kiểm duyệt nội dung, phân trang bảng tin. FE lưu bài viết, quyền xem, reaction, comment và lựa chọn cá nhân (save/hide); quan hệ kết nối được hỏi từ **NET**, không sao chép bảng kết nối sang `fedb`.

### 1.1. Database — 8 bảng

| Bảng | Entity | Ý nghĩa nghiệp vụ | Khóa / ràng buộc chính |
|---|---|---|---|
| `posts` | `Post` | Bài viết, bài nháp và bài đăng lại (phần nội dung của wrapper) | PK `id`; `author_id`; `state` = DRAFT/PUBLISHED/REMOVED; `edited`; `@Version`; `published_at` và thời gian tạo/sửa |
| `post_audiences` | `PostAudience` | Phạm vi hiển thị riêng cho từng bài | PK `id`; unique `post_id`; `audience_type` = PUBLIC/CONNECTIONS/SELF; thiếu bản ghi phải từ chối quyền xem |
| `comments` | `Comment` | Bình luận và trả lời thông qua `parent_id` | PK `id`; `post_id`, `author_id`; `state` = ACTIVE/REMOVED; `@Version`; xóa mềm |
| `reactions` | `Reaction` | Một người có một loại reaction đang hoạt động trên mỗi bài | PK `id`; unique `(post_id, user_id)`; các loại LIKE/CELEBRATE/SUPPORT/LOVE/INSIGHTFUL |
| `saved_posts` | `SavedPost` | Dấu lưu bài viết của riêng người dùng | PK `id`; unique `(user_id, post_id)`; việc lưu **không** cấp thêm quyền xem |
| `hidden_posts` | `HiddenPost` | Ẩn bài viết khỏi feed cá nhân | PK `id`; unique `(user_id, post_id)`; lưu lý do tùy chọn; không xóa bài gốc |
| `repost_references` | `RepostReference` | Liên kết bài đăng lại với bài nguồn | PK `id`; unique `repost_post_id`; `source_post_id`; phải kiểm tra quyền trên wrapper **và** nguồn |
| `outbox_events` | `OutboxEvent` | Sự kiện nghiệp vụ chờ gửi đi sau commit | PK `id`; `routing_key`, JSON `envelope`, `occurred_at`, `lease_until`, `sent_at`, `attempts` |

**Luồng lưu trữ:** `Controller → Service → Repository → fedb`. `PostAccessService` là tầng kiểm tra quyền dùng lại ở API đọc nội dung và thao tác tương tác; `NetworkClientService` gọi NET với timeout kết nối/đọc cấu hình được. `OutboxWriter` ghi sự kiện trong cùng giao dịch FE.

**Điểm ràng buộc hiện tại:** `@Version` kiểm soát cập nhật bài viết; phản ứng/lưu/ẩn có unique constraint. Tệp `src/main/resources/manual-migration-fe.sql` tạo index hỗ trợ relay outbox; **chưa** được chạy tự động như Flyway migration.

### 1.2. API — 3 controller, 17 endpoint

Prefix chung `/api/v1`; các route dưới đây là những endpoint **thực sự khai báo trong `Aresa-thanh(4).zip`**. Tham chiếu SFS chỉ chỉ ra nghiệp vụ liên quan, không có nghĩa tất cả điều kiện chấp nhận đã được tích hợp.

**PostController — tạo, đọc, sửa, xóa và đăng lại:**

| Method + Path | Xử lý nghiệp vụ trong mã nguồn | SFS |
|---|---|---|
| `POST /posts` | Tạo DRAFT hoặc PUBLISHED, đồng thời lưu audience. PUBLISHED bị `PublishingGuard` từ chối mặc định vì chưa xác minh IAM/GOV/MED; cờ demo chỉ dành cho lab cô lập. | FE-01, FE-02, FE-04 |
| `GET /posts/{id}` | Đọc bài sau `PostAccessService`: owner, PUBLIC/CONNECTIONS/SELF, block từ NET; nếu là repost, kiểm quyền đệ quy cả bài nguồn. | FE-07, FE-15 |
| `PATCH /posts/{id}` | Chỉ tác giả sửa; kiểm `expectedVersion` nếu request có gửi; bản PUBLISHED đi qua `PublishingGuard` trước khi đổi nội dung. | FE-03, FE-04 |
| `DELETE /posts/{id}` | Chỉ tác giả xóa mềm (`REMOVED`), đồng giao dịch ghi outbox `PostRemoved` dạng tombstone. | FE-05, E10 |
| `POST /posts/{id}/reposts` | Kiểm quyền tương tác với bài nguồn; tạo bài wrapper + audience + `RepostReference`; publish vẫn bị guard mặc định. | FE-15 |

**FeedController — bảng tin và phân trang:**

| Method + Path | Xử lý nghiệp vụ trong mã nguồn | SFS |
|---|---|---|
| `GET /feed` | Đọc tối đa 50 bài thông qua hàm phân trang nội bộ; loại bài đã ẩn, kiểm quyền của từng bài, sắp xếp theo thời gian/id. | FE-06, FE-07 |
| `GET /feed/scroll?cursor=&size=` | Phân trang keyset bằng cursor Base64 URL-safe (thời điểm + postId), `size` từ 1–50; trả `items`, `nextCursor`, `hasMore`; quét tối đa 500 bản ghi mỗi lần. | FE-08 |

**EngagementController — reaction, lưu/ẩn bài, bình luận:**

| Method + Path | Xử lý nghiệp vụ trong mã nguồn | SFS |
|---|---|---|
| `PUT /posts/{postId}/reaction` | Tạo hoặc đổi reaction của người dùng theo loại đã định nghĩa; nghiệp vụ gọi lớp kiểm quyền tương tác. | FE-12 |
| `DELETE /posts/{postId}/reaction` | Bỏ reaction của chính mình. | FE-12 |
| `PUT /me/saved-posts/{postId}` | Lưu bài cho principal; không biến bài riêng tư thành công khai. | FE-10 |
| `GET /me/saved-posts` | Trả danh sách bài đã lưu mà người dùng vẫn có quyền xem ở thời điểm đọc. | FE-09 |
| `DELETE /me/saved-posts/{postId}` | Bỏ lưu bài của principal. | FE-10 |
| `PUT /me/hidden-posts/{postId}` | Ẩn bài khỏi feed cá nhân, nhận `reason` tùy chọn. | FE-11 |
| `POST /posts/{postId}/comments` | Thêm bình luận hoặc reply; kiểm tra quyền thao tác và điều kiện của bình luận cha. | FE-13 |
| `GET /posts/{postId}/comments` | Lấy bình luận của bài sau kiểm tra quyền đọc bài. | FE-13, FE-07 |
| `PATCH /comments/{commentId}` | Sửa bình luận theo `UpdateCommentRequest`, kiểm tra quyền sở hữu. | FE-13 |
| `DELETE /comments/{commentId}` | Xóa mềm bình luận của chính mình. | FE-13 |

**Hạ tầng và luồng tích hợp (không tính là REST endpoint):** FE gọi `GET /api/v1/network/{userId}/relationship` ở NET để xác minh connected/block; timeout không được chuyển thành quyền PUBLIC. `OutboxWriter` lưu `PostRemoved` (`feed.post.removed.v1`) cùng giao dịch xóa bài. `RabbitOutboxRelay` chỉ chạy nếu `OUTBOX_PUBLISHER_ENABLED=true`, dùng exchange `domain.events.v1`, lease + `SKIP LOCKED` và publisher confirm; cần broker, binding và consumer idempotent được thiết lập riêng.

**Giới hạn hiện tại:** Chưa có adapter thật để đối soát IAM, GOV và MED, nên PUBLISHED/repost/sửa bài đã xuất bản mặc định bị chặn; chưa có idempotency đầy đủ cho thao tác tạo bài, attachment usage, feed Redis/AI và API chia sẻ liên kết chuyên biệt. Không coi demo-bypass là đường chạy production.

---

## 2. NET-service — Professional Network (`netdb`, port 8080)

Nguồn: arc42 phần NET; SFS UC-NET-01–13; Cross Service Contract CT-NET và sự kiện E09. NET là **service sở hữu quan hệ mạng lưới nghề nghiệp**, không phải API Gateway; FE và các service khác truy vấn facts hoặc nhận event, không sửa trực tiếp bảng trong `netdb`.

### 2.1. Database — 6 bảng

| Bảng | Entity | Ý nghĩa nghiệp vụ | Khóa / ràng buộc chính |
|---|---|---|---|
| `connection_invitations` | `ConnectionInvitation` | Lời mời từ sender đến receiver | PK `id`; `status` = PENDING/ACCEPTED/REJECTED/WITHDRAWN; `pair_low_id`, `pair_high_id`; `@Version`; index tìm theo sender/receiver |
| `connections` | `Connection` | Quan hệ hai chiều đã chấp nhận | PK `id`; `user_low_id`, `user_high_id` chuẩn hóa; unique theo cặp; `@Version` |
| `connection_pairs` | `ConnectionPair` | Bản ghi khóa/phiên bản cho mọi thao tác cạnh tranh trên cùng cặp thành viên | PK `id`; unique `(low_user_id, high_user_id)`; `version` tăng khi thay đổi quan hệ |
| `follow_edges` | `FollowEdge` | Theo dõi USER hoặc COMPANY | PK `id`; unique `(follower_id, target_type, target_id)`; `target_type` = USER/COMPANY |
| `block_edges` | `BlockEdge` | Quan hệ chặn dùng để từ chối lời mời/follow và cung cấp fact quyền | PK `id`; unique `(blocker_id, blocked_user_id)`; **mới có lưu trữ và kiểm tra**, chưa có API công khai block/unblock |
| `outbox_events` | `OutboxEvent` | Sự kiện nghiệp vụ chờ relay | PK `id`; `routing_key`, JSON `envelope`, thời gian/lease và số lần gửi |

**Canonical pair:** với hai ID, tạo `(lowUserId, highUserId)` theo thứ tự ổn định. `InvitationPairLockService` khóa hàng `connection_pairs` bằng `SELECT ... FOR UPDATE` trước các thao tác cạnh tranh, sau đó truy vấn/trạng thái invitation mới được xác minh. Tệp `manual-migration-net.sql` có index duy nhất **chỉ cho lời mời PENDING** theo cặp chuẩn hóa; phải xử lý dữ liệu lịch sử trùng trước khi chạy thủ công.

### 2.2. API — 3 controller, 14 endpoint

Prefix chung `/api/v1`. Các route quyết định invitation yêu cầu tham số `expectedVersion` của trạng thái đã đọc gần nhất.

**ConnectionController — lời mời và kết nối:**

| Method + Path | Xử lý nghiệp vụ trong mã nguồn | SFS |
|---|---|---|
| `POST /connections/invitations` | Khóa canonical pair, kiểm block/kết nối/lời mời PENDING. Nếu có lời mời ngược chiều thì trả lời mời đó để người dùng chấp nhận **rõ ràng**, không tự accept. | NET-01, NET-07 |
| `POST /connections/invitations/{id}/accept?expectedVersion=` | Chỉ receiver; khóa pair, đọc lại trạng thái, kiểm version và block, tạo `Connection`, chuyển ACCEPTED, tăng version của pair và ghi outbox `ConnectionAccepted` trong cùng transaction. | NET-02, NET-08, E09 |
| `POST /connections/invitations/{id}/reject?expectedVersion=` | Chỉ receiver chuyển PENDING → REJECTED; không phát event thông báo từ chối. | NET-03 |
| `POST /connections/invitations/{id}/withdraw?expectedVersion=` | Chỉ sender chuyển PENDING → WITHDRAWN, khóa giống accept để tránh quyết định đồng thời lệch trạng thái. | NET-04 |
| `GET /connections/invitations/received` | Danh sách lời mời PENDING đang nhận. **Chưa** có bộ lọc lịch sử/trạng thái/thời gian/cursor đầy đủ. | NET-05 (một phần) |
| `GET /connections/invitations/sent` | Danh sách lời mời PENDING đã gửi. | NET-05 (một phần) |
| `GET /connections/page?page=&size=` | Danh sách kết nối phân trang offset (`page ≥ 0`, `size` 1–100). | NET-11 (một phần) |
| `GET /connections` | Danh sách kết nối của principal hiện tại, chưa hỗ trợ tìm kiếm đầy đủ. | NET-11 (một phần) |
| `DELETE /connections/{id}` | Chỉ thành viên của connection được xóa; khóa pair, đọc lại, xóa quan hệ và tăng version; không phát sự kiện disconnect chưa duyệt. | NET-06 |

**FollowController — theo dõi:**

| Method + Path | Xử lý nghiệp vụ trong mã nguồn | SFS |
|---|---|---|
| `PUT /follows/{type}/{targetId}` | Theo dõi USER/COMPANY, chặn self-follow USER, kiểm block với USER và unique để tránh cạnh trùng. | NET-09 (một phần) |
| `DELETE /follows/{type}/{targetId}` | Bỏ theo dõi USER/COMPANY. Hợp đồng `desiredState` idempotent của CT-NET chưa tích hợp đầy đủ. | NET-09 (một phần) |

**NetworkQueryController — facts về mạng lưới:**

| Method + Path | Xử lý nghiệp vụ trong mã nguồn | SFS |
|---|---|---|
| `GET /network/{userId}/mutual` | Trả ID kết nối chung sau kiểm tra block. | NET-10 (một phần) |
| `GET /network/{userId}/stats` | Trả `connectionCount`; chưa triển khai đủ mọi chỉ số quan hệ. | NET-10 (một phần) |
| `GET /network/{userId}/relationship` | Trả `targetUserId`, `connected`, `following`, `blocked`; đây là route FE hiện đang gọi để xác minh quyền. | NET-07, NET-10 (facts) |

**Hạ tầng và luồng tích hợp (không tính là REST endpoint):** `OutboxWriter` ghi `ConnectionAccepted` (`network.connection.accepted.v1`) theo envelope `eventId/eventType/schemaVersion/aggregateVersion/payload`. `RabbitOutboxRelay` có cơ chế lease, `SKIP LOCKED` và publisher confirm nhưng mặc định tắt. NET **không** tự phát notification cho reject, withdraw hoặc disconnect khi chưa có hợp đồng sự kiện được duyệt.

**Giới hạn hiện tại:** Chưa có kiểm tra tài khoản/giới hạn lời mời trực tiếp từ IAM, ledger `Idempotency-Key`, API block/unblock theo policy được duyệt, suggestions/hidden suggestions và gRPC `BatchRelationshipFacts`. Các sự kiện và consumer liên service vẫn cần kiểm thử end-to-end, nhất là định dạng sự kiện với NOT của Cường.

---

## Phụ lục

- **Swagger:** FE `http://localhost:8084/swagger-ui.html` · NET `http://localhost:8080/swagger-ui.html`.
- **Chạy local:** tạo hai database `fedb` và `netdb` trên PostgreSQL; khai báo `POSTGRES_PASSWORD`; tại từng thư mục `services/fe-service` và `services/net-service` chạy `mvn spring-boot:run`. FE cần NET để kiểm tra quyền đối với bài viết của người khác; cả hai chưa xác thực header người dùng nếu không đặt sau IAM/Gateway.
- **Database migration:** cấu hình lab dùng Hibernate `ddl-auto: update`; sau khi backup và kiểm tra dữ liệu, chạy riêng `manual-migration-fe.sql` trên `fedb` và `manual-migration-net.sql` trên `netdb` để có các index thủ công. Không chạy các script này trên production khi chưa rà soát migration/rollback.
- **Kiểm thử đã có trong mã nguồn:** FE có `PostAccessServiceTest`, `PublishingGuardTest`; NET có `InvitationServiceTest`, `NetworkQueryServiceTest`. **Việc có mã kiểm thử không chứng minh chúng đã chạy đạt trên bản ZIP hiện tại.** Hãy chạy `mvn clean test` riêng từng service và kiểm thử tích hợp với PostgreSQL/RabbitMQ trước khi nghiệm thu.
- **Xử lý lỗi:** FE ánh xạ Validation→400, Forbidden→403, Missing→404, Conflict→409, Dependency unavailable→503. NET ánh xạ các nhóm lỗi nghiệp vụ 400/403/404/409 và lỗi còn lại 500. Định dạng `ApiResponse` và propagation `correlationId` giữa FE/NET hiện chưa thống nhất theo chuẩn chung; cần điều chỉnh cả hai service, không sửa riêng trong báo cáo.
- **Hợp đồng chưa hoàn thiện:** IAM/JWT và quyền gọi nội bộ; CT-GOV/MED cho publish; outbox relay đang opt-in, chưa có consumer inbox idempotent được xác minh; event E09 với NOT cần mapping và test contract; NET invitation notification đang HOLD theo contract; thiếu một số API/branch của SFS đã nêu trong từng section. Không khẳng định hệ thống đã đáp ứng trọn bộ arc42/SFS/SRS chỉ từ mã nguồn hiện có.
- **Tài liệu căn cứ trong repository:** `docs/Documents/arc42_Kien_truc_Mang_xa_hoi_nghe_nghiep.md`, `docs/Documents/Cross_Service_Contract_Specification_Aresa.md`, `docs/Documents/Service_Functional_Specification.md`, `docs/Documents/TÀI LIỆU ĐẶC TẢ YÊU CẦU PHẦN MỀM.md`.
- **Phạm vi báo cáo:** tổng hợp cấu trúc database và API theo cách trình bày của báo cáo Cường (thông tin chung → mỗi service gồm Database + API → Phụ lục). Báo cáo này cập nhật theo bản `Aresa-thanh(4).zip` ngày 29/09/2026; giữ các báo cáo ngày 15/09 và 22/09 như lịch sử phát triển.
