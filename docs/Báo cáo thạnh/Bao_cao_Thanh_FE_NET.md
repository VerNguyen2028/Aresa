# Báo cáo Database + API — FE, NET

- **Người thực hiện:** Nguyễn Văn Thạnh
- **Ngày cập nhật:** 23/11/2026
- **Căn cứ:** arc42 *Kiến trúc Mạng xã hội nghề nghiệp* (phần FE/NET, luồng tích hợp); *Service Functional Specification* (UC-FE-01–17, UC-NET-01–13); *Cross Service Contract Specification Aresa* (CT-FE, CT-NET và event E09/E10); *Tài liệu đặc tả yêu cầu phần mềm* (quy tắc BR-FE, BR-NET).

- **Stack chung:** Java 21, Spring Boot 3.3.13, Maven, Spring Data JPA/Hibernate, PostgreSQL (mỗi service sở hữu database riêng), Spring Validation, springdoc OpenAPI (`/swagger-ui.html`), RabbitMQ relay dạng tùy chọn.
- **Cấu hình database tại môi trường lab:** `ddl-auto: update`; có SQL bổ sung index thủ công. Chưa dùng Flyway tự động hoặc cấu hình triển khai production.
- **Principal tạm thời:** lấy từ `X-User-Id`. Header này **chưa được xác thực** khi chạy hai service độc lập; cần IAM/Gateway bảo vệ trước khi đưa ra môi trường thật.
- **Quy ước dữ liệu:** FE sở hữu `fedb`, NET sở hữu `netdb`. Các `userId`, `postId` dùng giữa service là tham chiếu logic, không tạo khóa ngoại xuyên database.
- **Kiến trúc hiện tại:** FE và NET đã được tổ chức lại theo hướng Hexagonal Architecture ở 23/11/2026. Đây chưa phải phân tách thuần: một số application package còn phụ thuộc framework hoặc adapter; chi tiết ở mục kiến trúc bên dưới.
- **Response envelope:** FE và NET dùng cùng cấu trúc `ApiResponse{code,message,data,correlationId}`. Cần giữ cấu trúc này đồng bộ khi thay đổi contract.

---

## Tổ chức theo hướng Hexagonal Architecture của FE và NET

Aresa dùng kiến trúc microservices ở cấp hệ thống. Bên trong FE và NET, package đã được sắp xếp theo các thành phần Ports and Adapters:

```text
Inbound adapter → Input port → Application service → Output port → Outbound adapter
     HTTP/RabbitMQ       Use case       Domain logic      Store/Client     JPA/HTTP/RabbitMQ
```

### Các package chính

- `domain`: model, enum và exception; tuy nhiên domain model của FE như `Post`, `Comment`, `Reaction` vẫn mang annotation JPA nên chưa độc lập hoàn toàn với persistence;
- `application/port/in`: interface use case phía vào;
- `application/port/out`: interface truy cập persistence, HTTP, messaging và persistence context;
- `application/service`: hiện thực use case; một số service NET vẫn dùng Spring `@Transactional`, còn `ConnectionService` và port tương ứng dùng Spring `Page`/`Pageable`;
- `adapter/in/web`: REST controller và DTO request/response;
- `adapter/in/messaging`: RabbitMQ consumer của FE;
- `adapter/out/persistence`: JPA repository, entity và implementation của output port;
- `adapter/out/http`: HTTP client FE→NET;
- `adapter/out/messaging`: RabbitMQ relay/outbox publisher;
- `adapter/config`: Spring wiring, RabbitMQ và cấu hình infrastructure.

Việc sắp xếp package tạo ranh giới dễ nhận biết giữa use case và adapter, nhưng hướng phụ thuộc chưa hoàn toàn tuân thủ Hexagonal Architecture. Cụ thể, 18 file trong `application` của NET hiện import trực tiếp kiểu từ `adapter` (bao gồm persistence entity và DTO web); cần chuyển các kiểu dùng chung vào domain/application hoặc mapping tại adapter để loại bỏ phụ thuộc ngược. FE hiện không có import `com.aresa.adapter.*` từ package `application`, nhưng các entity trong `domain` vẫn phụ thuộc JPA. Do đó báo cáo mô tả đây là quá trình chuyển đổi theo hướng Hexagonal, chưa khẳng định domain/application đã độc lập hoàn toàn khỏi framework/infrastructure.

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

**Luồng xử lý theo các package hiện tại:** `REST/Messaging Adapter → Input Port → Application Service → Output Port → JPA/HTTP/RabbitMQ Adapter → fedb/netdb/broker`. Đây là mô hình tổ chức mong muốn; ranh giới chưa sạch hoàn toàn do các phụ thuộc framework/adapter được ghi nhận tại phần kiến trúc ở đầu báo cáo. `PostAccessService` là application service kiểm tra quyền dùng lại ở API đọc nội dung và tương tác; `NetworkClientService` hiện là HTTP outbound adapter gọi NET với timeout đã cấu hình. `OutboxWriter` ghi sự kiện trong cùng transaction FE.

**Điểm ràng buộc hiện tại:** `@Version` kiểm soát cập nhật bài viết/bình luận; reaction, lưu và ẩn dùng UNIQUE tổ hợp; `post_audiences.post_id` và `repost_references.repost_post_id` là UNIQUE một cột. Các ID nối giữa những bảng FE là tham chiếu logic (String), mã JPA hiện tại không khai báo quan hệ ORM hoặc FK SQL. Tệp `src/main/resources/manual-migration-fe.sql` tạo index hỗ trợ relay outbox; **chưa** được chạy tự động như Flyway migration.

### 1.2. API — 3 controller, 17 endpoint

Prefix chung `/api/v1`; các route dưới đây là những endpoint thực sự khai báo trong mã nguồn FE/NET tại bản cập nhật 23/11/2026. Tham chiếu SFS chỉ chỉ ra nghiệp vụ liên quan, không có nghĩa tất cả điều kiện chấp nhận đã được tích hợp.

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
| `GET /feed` | Gọi cùng hàm phân trang nội bộ, trả tối đa 50 bài; loại bài đã ẩn, kiểm quyền và tra NET facts **theo lô** cho tối đa 100 tác giả trong mỗi batch; sắp xếp thời gian/id. | FE-06, FE-07 |
| `GET /feed/scroll?cursor=&size=` | Phân trang keyset theo thời điểm/id bằng cursor Base64 URL-safe; `size` từ 1–50; quét tối đa 500 bản ghi/lần. Đã sửa `hasMore` khi đầy trang nhưng batch chưa quét hết; trạng thái này chỉ cho biết **có thể** còn bản ghi để phân trang, không bảo đảm còn bài đủ quyền xem. | FE-08 |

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

**Hạ tầng và luồng tích hợp (không tính là REST endpoint):** FE ưu tiên gọi `POST /api/v1/network/relationships/batch` tới NET cho danh sách tác giả trong một batch feed; `NetworkClientService` khử trùng target, giới hạn 100 ID, xác minh `success=true`, đủ item, đúng target và không trùng trước khi sử dụng. Đối với tác giả bài nguồn của repost không có trong dữ liệu nạp trước, `PostAccessService` gọi dự phòng `GET /api/v1/network/{userId}/relationship`; phải kiểm tra quyền xem cả bài repost và toàn bộ chuỗi bài nguồn. Nếu NET trả thiếu/sai thông tin hoặc không phản hồi, FE từ chối mặc định (fail-closed), không chuyển thành quyền PUBLIC. `OutboxWriter` lưu `PostRemoved` (`feed.post.removed.v1`) cùng giao dịch xóa bài. `RabbitOutboxRelay` chỉ chạy nếu `OUTBOX_PUBLISHER_ENABLED=true`, dùng exchange `domain.events.v1`, lease + `SKIP LOCKED` và publisher confirm; cần broker, binding và consumer idempotent được thiết lập riêng.

**Chỉnh sửa phân trang và kiểm quyền:** Sử dụng facts NET theo từng request, không cache thành quyền lâu dài; `FeedService` không lặp một HTTP request trên mỗi tác giả. Header người xem rỗng bị từ chối. Khi batch kết thúc sớm nhưng vẫn còn phần tử chưa quét, cursor/`hasMore` được bảo toàn nhằm tránh bỏ sót bài.

**Giới hạn hiện tại:** Chưa có adapter thật để đối soát IAM, GOV và MED, nên PUBLISHED/repost/sửa bài đã xuất bản mặc định bị chặn; chưa có idempotency đầy đủ cho thao tác tạo bài, attachment usage, feed Redis/AI và API chia sẻ liên kết chuyên biệt. Không coi demo-bypass là đường chạy production.

---

## 2. NET-service — Professional Network (`netdb`, port 8080)

Nguồn: arc42 phần NET; SFS UC-NET-01–13; Cross Service Contract CT-NET và sự kiện E09. NET là **service sở hữu quan hệ mạng lưới nghề nghiệp**, không phải API Gateway; FE và các service khác truy vấn facts hoặc nhận event, không sửa trực tiếp bảng trong `netdb`.

### 2.1. Database — 6 bảng

| Bảng | Entity | Ý nghĩa nghiệp vụ | Khóa / ràng buộc chính |
|---|---|---|---|
| `connection_invitations` | `ConnectionInvitation` | Lời mời từ sender đến receiver | PK `id`; `status` = PENDING/ACCEPTED/REJECTED/WITHDRAWN; `pair_low_id`, `pair_high_id`; `@Version`; index tìm theo sender/receiver; partial UNIQUE trên `(pair_low_id, pair_high_id)` khi PENDING **sau migration thủ công** |
| `connections` | `Connection` | Quan hệ hai chiều đã chấp nhận | PK `id`; `user_low_id`, `user_high_id` chuẩn hóa; unique theo cặp; `@Version` |
| `connection_pairs` | `ConnectionPair` | Bản ghi khóa/phiên bản cho mọi thao tác cạnh tranh trên cùng cặp thành viên | PK `id`; unique `(low_user_id, high_user_id)`; `version` tăng khi đổi facts USER, do ứng dụng quản lý (**không** dùng `@Version`) |
| `follow_edges` | `FollowEdge` | Theo dõi USER hoặc COMPANY | PK `id`; unique `(follower_id, target_type, target_id)`; `target_type` = USER/COMPANY |
| `block_edges` | `BlockEdge` | Quan hệ chặn dùng để từ chối lời mời/follow và cung cấp fact quyền | PK `id`; unique `(blocker_id, blocked_user_id)`; **mới có lưu trữ và kiểm tra**, chưa có API công khai block/unblock |
| `outbox_events` | `OutboxEvent` | Sự kiện nghiệp vụ chờ relay | PK `id`; `routing_key`, JSON `envelope`, thời gian/lease và số lần gửi |

**Canonical pair:** với hai ID, tạo `(lowUserId, highUserId)` theo thứ tự ổn định. `InvitationPairLockService` khóa hàng `connection_pairs` bằng `SELECT ... FOR UPDATE` trước các thao tác cạnh tranh, sau đó truy vấn/trạng thái invitation mới được xác minh. Tệp `manual-migration-net.sql` có index duy nhất **chỉ cho lời mời PENDING** theo cặp chuẩn hóa; phải xử lý dữ liệu lịch sử trùng trước khi chạy thủ công.

### 2.2. API — 3 controller, 15 endpoint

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
| `PUT /follows/{type}/{targetId}` | Theo dõi USER/COMPANY, chặn self-follow và block USER. **Idempotent:** trả cạnh đang có nếu đã follow, không chèn trùng/không tăng version lần hai. USER khóa canonical pair; COMPANY dùng PostgreSQL transaction-scoped advisory lock theo follower-company. | NET-09 (một phần) |
| `DELETE /follows/{type}/{targetId}` | Bỏ theo dõi USER/COMPANY, trả HTTP 204 ngay cả khi cạnh không tồn tại; chỉ tăng version cặp USER khi đã xóa cạnh thật. Hợp đồng `Idempotency-Key`/ledger riêng chưa triển khai. | NET-09 (một phần) |

**NetworkQueryController — facts về mạng lưới:**

| Method + Path | Xử lý nghiệp vụ trong mã nguồn | SFS |
|---|---|---|
| `GET /network/{userId}/mutual` | Trả ID kết nối chung sau kiểm tra block. | NET-10 (một phần) |
| `GET /network/{userId}/stats` | Trả `connectionCount`; chưa triển khai đủ mọi chỉ số quan hệ. | NET-10 (một phần) |
| `GET /network/{userId}/relationship` | Trả `targetUserId`, `connected`, `following`, `blocked`, `version`; giữ tương thích với API đơn của FE khi cần kiểm tra bài nguồn. | NET-07, NET-10 (facts) |
| `POST /network/relationships/batch` | Nhận `{ "targetIds": ["u2", "u3"] }` (1–100 ID) và `X-User-Id`. Trả `items[]` gồm `targetUserId`, `pair {lowUserId,highUserId}`, `connected`, `blocked`, `following`, `version`; loại target trùng, dùng giao dịch đọc `REPEATABLE_READ`. Là REST batch facts, **chưa phải** gRPC hoặc truy vấn bulk SQL. | NET-07, NET-10; CT-NET (REST adapter) |

**Đồng bộ quan hệ:** invitation và follow(USER) sử dụng hàng `connection_pairs` đã khóa; follow(COMPANY) dùng advisory lock trong giao dịch. `connection_pairs.version` là dữ liệu phiên bản hiện hành của cặp người dùng; với cặp chưa tạo, API trả giá trị khởi đầu 1. API batch đọc một snapshot ở isolation `REPEATABLE_READ` nhưng NET vẫn gọi repository theo từng cặp, chưa tối ưu bulk SQL.

**Hạ tầng và luồng tích hợp (không tính là REST endpoint):** `OutboxWriter` ghi `ConnectionAccepted` (`network.connection.accepted.v1`) theo envelope `eventId/eventType/schemaVersion/aggregateVersion/payload`. `RabbitOutboxRelay` có cơ chế lease, `SKIP LOCKED` và publisher confirm nhưng mặc định tắt. NET **không** tự phát notification cho reject, withdraw hoặc disconnect khi chưa có hợp đồng sự kiện được duyệt.

**Giới hạn hiện tại:** Chưa có kiểm tra tài khoản/giới hạn lời mời trực tiếp từ IAM, ledger `Idempotency-Key`, API block/unblock theo policy được duyệt, suggestions/hidden suggestions và **gRPC** `BatchRelationshipFacts` (mới có REST batch facts). Các sự kiện và consumer liên service vẫn cần kiểm thử end-to-end, nhất là định dạng sự kiện với NOT của Cường.


---

## 3. Đối chiếu ERD FE và NET đã chỉnh sửa

ERD chỉnh sửa nằm tại `docs/Báo cáo thạnh/ERD_FE_NET_sua.drawio` (mở bằng diagrams.net). Tài liệu `HUONG_DAN_ERD_FE_NET.md` mô tả cách mở, các nhóm UNIQUE và migration. Bản sửa **không thêm bảng**: FE giữ 8 bảng trong `fedb`, NET giữ 6 bảng trong `netdb`.

### 3.1. ERD FE (`fedb`): 8 bảng

| Bảng | Ràng buộc cần thể hiện | Ghi chú đối chiếu |
|---|---|---|
| `posts` | PK `id`; JPA `@Version` | Bài gốc hoặc wrapper repost; `author_id` là IAM reference |
| `post_audiences` | UNIQUE `post_id` | Mỗi bài có tối đa một audience |
| `repost_references` | UNIQUE `repost_post_id` | `source_post_id` nối logic về `posts.id` |
| `comments` | PK `id`; JPA `@Version` | `parent_id` tự tham chiếu logic |
| `reactions` | UNIQUE `(post_id, user_id)` | Một reaction đang hoạt động / người dùng / bài |
| `saved_posts` | UNIQUE `(user_id, post_id)` | Không tự cấp quyền xem bài |
| `hidden_posts` | UNIQUE `(user_id, post_id)` | Chỉ ẩn tại feed cá nhân |
| `outbox_events` | PK `id`; index claim thủ công | Bảng riêng thuộc `fedb` |

### 3.2. ERD NET (`netdb`): 6 bảng

| Bảng | Ràng buộc cần thể hiện | Ghi chú đối chiếu |
|---|---|---|
| `connection_pairs` | UNIQUE `(low_user_id, high_user_id)` | Canonical pair; `version` do ứng dụng quản lý, không phải JPA `@Version` |
| `connection_invitations` | JPA `@Version`; partial UNIQUE `(pair_low_id, pair_high_id)` khi PENDING | Partial UNIQUE có **chỉ sau** khi backup, backfill/khử trùng dữ liệu cũ và chạy `manual-migration-net.sql` |
| `connections` | UNIQUE `(user_low_id, user_high_id)`; JPA `@Version` | Quan hệ đã chấp nhận hai chiều |
| `follow_edges` | UNIQUE `(follower_id, target_type, target_id)` | Dùng chung cấu trúc USER và COMPANY |
| `block_edges` | UNIQUE `(blocker_id, blocked_user_id)` | Đã hỗ trợ kiểm quyền nhưng chưa mở API block/unblock |
| `outbox_events` | PK `id`; index claim thủ công | Bảng độc lập với bảng outbox cùng tên của FE |

**Quy tắc vẽ:** các đường nối trên ERD là liên kết **logic qua chuỗi ID**, không khẳng định các FK/`@ManyToOne` đã được cài đặt. Không có FK xuyên service tới IAM/ORG. API batch và thao tác follow idempotent sử dụng bảng hiện hành, **không yêu cầu migration thêm bảng**.

---

## 4. Thay đổi mã nguồn và đối chiếu kiểm thử

| Hạng mục | Trạng thái tại bản cập nhật 23/11/2026 | Mã nguồn liên quan |
|---|---|---|
| Kiến trúc FE/NET | Đã sắp xếp theo hướng Hexagonal; còn phụ thuộc Spring trong application, JPA trong FE domain và phụ thuộc application→adapter ở NET | Hai service trong `services/fe-service` và `services/net-service` |
| FE — đọc relationship theo lô | Có REST client gửi tối đa 100 ID, kiểm `success`, số lượng, target và bản ghi trùng; lỗi NET làm fail-closed | `NetworkClientService`, `NetworkClientServiceTest` |
| FE — phân trang feed | Đã chỉnh nhánh trang đủ `size` nhưng còn bài chưa quét; 100 bài/batch, tối đa 500 bài/quét | `FeedService`, `FeedServiceTest` |
| FE — kiểm quyền repost | Kiểm quyền của wrapper và bài nguồn, dùng facts nạp sẵn và fallback đơn khi thiếu target | `PostAccessService`, `PostAccessServiceTest` |
| NET — REST batch facts | Thêm `POST /api/v1/network/relationships/batch`, snapshot `REPEATABLE_READ` | `NetworkQueryController`, `NetworkQueryService`, `NetworkBatchControllerTest`, `NetworkQueryServiceTest` |
| NET — follow/unfollow | Lặp PUT trả edge hiện hành; DELETE luôn 204, thay đổi version đúng lúc; khóa pair USER/advisory COMPANY | `FollowController`, `FollowService`, `FollowServiceTest` |
| ERD/migration | Giữ 14 bảng, sửa chú thích UNIQUE và partial UNIQUE PENDING; migration thủ công, **chưa** tự chạy | `ERD_FE_NET_sua.drawio`, `manual-migration-fe.sql`, `manual-migration-net.sql` |

### 4.1. Cách kiểm tra tại máy cá nhân

Điều kiện: JDK 21, Maven 3.9+, PostgreSQL và hai database riêng `fedb`, `netdb`. NET phục vụ FE tại `http://localhost:8080`; FE tại `http://localhost:8084`. Dùng `.env.example` của từng service làm căn cứ cấu hình. Chạy NET trước FE khi kiểm thử luồng feed.

```bat
cd services\net-service
mvn clean test
mvn spring-boot:run
```

Mở terminal thứ hai từ thư mục gốc Aresa:

```bat
cd services\fe-service
mvn clean test
mvn spring-boot:run
```

Hoặc chạy `test-fe-net.cmd` tại gốc dự án để thực thi hai bộ test lần lượt. Swagger: NET `http://localhost:8080/swagger-ui.html`, FE `http://localhost:8084/swagger-ui.html`. Ví dụ gọi REST batch trong môi trường lab đã cô lập:

```bat
curl -X POST http://localhost:8080/api/v1/network/relationships/batch ^
  -H "Content-Type: application/json" -H "X-User-Id: user-1" ^
  -d "{\"targetIds\":[\"user-2\",\"user-3\"]}"
```

**Kết quả Maven test đã chạy sau chuyển Hexagonal Architecture:**

| Service | Test | Failure | Error | Skipped | Kết quả |
|---|---:|---:|---:|---:|---|
| `net-service` | 28 | 0 | 0 | 1 | Pass |
| `fe-service` | 29 | 0 | 0 | 1 | Pass |

Các lệnh `mvn test` của FE và NET kết thúc thành công. Các bước integration bằng PostgreSQL thực tế, RabbitMQ và browser/UI chưa được ghi là đã chạy nếu chưa có kết quả end-to-end tương ứng.

### 4.2. Rủi ro và phần việc còn thiếu

1. `X-User-Id` chưa có IAM/Gateway xác thực và ràng buộc danh tính; hai service chỉ an toàn trong môi trường demo nội bộ có kiểm soát.
2. `PublishingGuard` đang giữ cơ chế fail-closed khi chưa kết nối IAM/GOV/MED. Cờ `DEMO_BYPASS_EXTERNAL_CHECKS=true` chỉ dành cho môi trường bài lab biệt lập.
3. Ranh giới Hexagonal chưa thuần: NET application còn import các kiểu adapter và dùng Spring transaction/pagination; FE domain model vẫn mang JPA annotation. Cần tách domain model khỏi persistence entity, chuyển framework-specific pagination/transaction ra adapter hoặc application boundary phù hợp, và đưa DTO web khỏi application.
4. `OUTBOX_PUBLISHER_ENABLED` mặc định `false` ở cả hai service; `CONSUMER_ENABLED` mặc định `false` ở FE. Relay/consumer đã có implementation nhưng không chạy nếu không bật cấu hình và cung cấp broker phù hợp.
5. Dữ liệu NET cũ có thể thiếu canonical pair hoặc có lời mời PENDING trùng; phải sao lưu, kiểm tra/khử trùng rồi mới chạy `manual-migration-net.sql`. Với production cần migration được duyệt, rollback và `ddl-auto=validate`.
6. REST batch facts đã triển khai nhưng gRPC batch, bulk SQL, kiểm soát quota, xác thực đối tượng từ IAM và hợp đồng NOT vẫn còn là công việc tiếp theo.

---

## Phụ lục — nguồn đối chiếu và lịch sử

- **Mã nguồn:** `services/fe-service` và `services/net-service` trong bản sửa dựa trên `Aresa-thanh(6).zip` ngày 29/09/2026; bản gốc lưu tại file ZIP nguồn.
- **ERD:** `docs/Báo cáo thạnh/ERD_FE_NET_sua.drawio`; hai ảnh `ERD_FE_xem_truoc.png` và `ERD_NET_xem_truoc.png` chỉ để xem, ưu tiên file Draw.io khi cập nhật hình và tên cột.
- **Các tài liệu đặc tả:** `docs/Documents/arc42_Kien_truc_Mang_xa_hoi_nghe_nghiep.md`; `Service_Functional_Specification.md`; `Cross_Service_Contract_Specification_Aresa.md`; `TÀI LIỆU ĐẶC TẢ YÊU CẦU PHẦN MỀM (1).md`.
- **Lịch sử:** báo cáo ngày 15/09/2026 phản ánh skeleton; báo cáo ngày 22/09/2026 phản ánh FE/NET chuyển sang DB thật và nghiệp vụ hiện có. Bản cập nhật ngày 23/11/2026 bổ sung kiến trúc Hexagonal và kết quả Maven test của FE/NET; không thay thế các báo cáo lịch sử.
