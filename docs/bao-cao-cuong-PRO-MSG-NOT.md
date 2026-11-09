# Báo cáo Database + API — PRO, MSG, NOT 

- **Người thực hiện:** Cường
- **Ngày:** 14/09/2026
- **Căn cứ:** arc42 v1.1 (mục 5) + Service Functional Specification v1.0
- **Stack chung:** Java 21, Spring Boot 3.3.13, PostgreSQL (mỗi service 1 database riêng), `ddl-auto: update` (Hibernate tự sinh bảng, không dùng Flyway ở giai đoạn MVP)
- **Chuẩn chung 3 service:** `ApiResponse{code, message, data, correlationId}`, `GlobalExceptionHandler` (VALIDATION_ERROR 400, UNAUTHENTICATED 401, FORBIDDEN/RESOURCE_UNAVAILABLE 403/404, STATE_CONFLICT/DUPLICATE 409, DEPENDENCY_UNAVAILABLE 503, OPERATION_PENDING 202), `spring-boot-starter-validation`, springdoc (`/swagger-ui.html`), principal lấy từ header `X-Account-Id` (Gateway xác minh, service kiểm quyền tiếp)
- **Quy ước ownership:** không ghi DB chéo service, không FK xuyên service; `accountId/companyId` ở service khác chỉ là tham chiếu logic (UUID)

---

## 1. PRO-service — Member Profile (`prodb`, port 8081)

Nguồn: arc42 §5.1.2 · SFS §5 (UC-PRO-01→15, UC-AI05, UC-ORG03). Spring MVC.

### 1.1. Database — 10 bảng

| Bảng | Entity | Ý nghĩa nghiệp vụ | Khóa / ràng buộc chính |
|---|---|---|---|
| `profiles` | `Profile` | Hồ sơ nghề nghiệp, mỗi `account_id` một dòng | PK `account_id` (UUID); `display_name` ≤100 bắt buộc; `headline` ≤220; `avatar_file_id`, `cover_file_id` là reference sang MED; `active`; `@Version` chống ghi đè; `updatedAt` tự chạm |
| `experiences` | `Experience` | Kinh nghiệm làm việc | PK `id`; `account_id` + `title` bắt buộc; `company_text` hoặc `organization_id` (tối đa 1 trang/mục); `is_current=true` thì bỏ `end_date`; `description` ≤2000 |
| `education` | `Education` | Học vấn | PK `id`; unique `(account_id, school_text, degree)`; `description` ≤3000; `start_year ≤ end_year` |
| `skills` | `Skill` | Kỹ năng, tối đa 50/hồ sơ | PK `id`; unique `(account_id, name_norm)` (tên chuẩn hóa lowercase chống trùng); `sort_order` (kéo-thả); `endorse_count` |
| `certificates` | `Certificate` | Chứng chỉ | PK `id`; `name` ≤200 bắt buộc; `issuer`, `issue_date`, `expiry_date`/`no_expiry`, `credential_id`, `verify_url` (URL sai chỉ warning, vẫn cho lưu) |
| `featured` | `FeaturedReference` | Mục nổi bật đầu hồ sơ, tối đa 10, lưu reference không copy nội dung | PK `id`; `type` = POST\|LINK\|FILE; `post_id`/`url`/`file_id` tùy loại; `sort_order` |
| `field_visibility` | `FieldVisibility` | Quyền hiển thị từng trường | PK `id`; unique `(account_id, field_name)`; `level` = PUBLIC\|CONNECTIONS\|SELF; `visibility_version` tăng mỗi lần đổi |
| `job_seeking_preferences` | `JobSeekingPreference` | Trạng thái tìm việc; lương chỉ nội bộ recruiter | PK `account_id`; `enabled`, `desired_role`, `expected_salary`, `location`, `work_mode`, `available_from`, `audience` = RECRUITERS\|PUBLIC\|HIDDEN (mặc định RECRUITERS) |
| `primary_cv_references` | `PrimaryCvReference` | **CV chính duy nhất** — PRO chỉ giữ reference, byte file do MED giữ | PK `account_id`; `file_id` + `file_version` bắt buộc; `status` (READY); `@Version` (swap nguyên tử); đổi primary không đổi CV trong đơn cũ của REC |
| `profile_change_preferences` | `ProfileChangePreference` | Bật/tắt activity hồ sơ ra mạng lưới | PK `account_id`; `notify_enabled` mặc định BẬT |

### 1.2. API — 4 controller, 22 endpoint

Prefix chung `/api/v1`. Mô tả nghiệp vụ copy từ JavaDoc/`@Operation` trong code.

**ProfileController — hồ sơ + quyền + tìm việc:**

| Method + Path | Xử lý nghiệp vụ gì | SFS |
|---|---|---|
| `GET /profiles/{accountId}` | Xem hồ sơ: tải profile + lọc `contactEmail`/`headline`/`location` theo visibility và quan hệ kết nối (BR-PRO-01); hồ sơ ẩn/suspended trả không khả dụng | PRO-01 |
| `PATCH /me/profile` | Sửa hồ sơ của chính mình: kiểm `expectedVersion`, đổi contact email bắt buộc có OTP proof của IAM, không đụng email đăng nhập | PRO-02 |
| `PUT /me/profile/visibility` | Đổi quyền từng trường: ghi nguyên tử map field→level, chặn ẩn hoàn toàn tên/avatar (BR-PRO-13), áp dụng ngay cho request mới | PRO-11 |
| `GET /me/profile/preview?audience=` | Xem trước hồ sơ như người lạ/kết nối thấy: dùng chung policy engine, trả `preview=true`, không cấp quyền sửa | PRO-12 |
| `PUT /me/profile/change-preference` | Bật/tắt activity hồ sơ: tắt thì vẫn đồng bộ index kỹ thuật nhưng không fan-out bảng tin | PRO-13 |
| `PUT /me/job-seeking` | Đặt trạng thái tìm việc: lương chỉ recruiter; audience recruiter thì ẩn nhãn với kết nối thường (BR-PRO-17) | PRO-15 |

**CatalogController — kinh nghiệm/học vấn/kỹ năng/chứng chỉ/featured:**

| Method + Path | Xử lý nghiệp vụ gì | SFS |
|---|---|---|
| `GET /me/experiences` | Liệt kê kinh nghiệm: cả mục nhập tay lẫn mục gắn trang doanh nghiệp | PRO-05 |
| `POST /me/experiences` | Thêm kinh nghiệm: kiểm ngày tháng + mô tả 2000 ký tự, `current` thì bỏ `endDate` | PRO-05 |
| `PUT /me/experiences/{id}` | Sửa kinh nghiệm: chỉ chủ sở hữu, giữ liên kết tổ chức cũ nếu không gửi mới | PRO-05 |
| `DELETE /me/experiences/{id}` | Xóa kinh nghiệm: server chỉ xóa của đúng chủ | PRO-05 |
| `GET /me/skills` | Liệt kê kỹ năng theo thứ tự ưu tiên kéo-thả | PRO-07 |
| `POST /me/skills` | Thêm kỹ năng: chặn trùng tên chuẩn hóa + chặn vượt 50 (hai request đồng thời chỉ một thắng) | PRO-07 |
| `DELETE /me/skills/{id}` | Xóa kỹ năng của chính mình | PRO-07 |
| `GET /me/education` | Liệt kê học vấn | PRO-06 |
| `POST /me/education` | Thêm học vấn: kiểm năm học + mô tả 3000 ký tự | PRO-06 |
| `GET /me/certificates` | Liệt kê chứng chỉ (hết hạn vẫn hiện nhãn đã hết hạn) | PRO-08 |
| `POST /me/certificates` | Thêm chứng chỉ: tên 200 ký tự, URL sai chỉ warning vẫn cho lưu | PRO-08 |
| `GET /me/featured` | Liệt kê featured đầu hồ sơ | PRO-10 |
| `POST /me/featured` | Thêm featured: chặn mục thứ 11, link chết là warning, bài gốc mất quyền thì ẩn nội dung | PRO-10 |
| `DELETE /me/featured/{id}` | Gỡ featured, release file usage tại MED sau commit | PRO-10 |

**AvatarController — ảnh (SFS PRO-03/04):**

| Method + Path | Xử lý nghiệp vụ gì |
|---|---|
| `PUT /me/profile/avatar/{fileId}` | Đổi avatar: xác nhận usage READY tại MED (JPG/PNG/GIF tĩnh ≤8MB + scan) rồi swap, lỗi giữ ảnh cũ |
| `PUT /me/profile/cover/{fileId}` | Đổi cover: kiểm 8MB tại MED; chọn ảnh thư viện không tạo upload mới |

**CvController — CV chính + draft AI + internal:**

| Method + Path | Xử lý nghiệp vụ gì | SFS |
|---|---|---|
| `GET /me/cv` | Xem CV chính: chỉ chủ hồ sơ (recruiter chỉ nhận qua đơn ứng tuyển), bytes do MED giữ | PRO-14 |
| `PUT /me/cv` | Thay CV chính PDF/DOCX 5MB: kiểm READY tại MED rồi swap reference nguyên tử, stale version báo conflict | PRO-14 |
| `DELETE /me/cv` | Xóa CV chính: release usage của mình, không xóa CV trong đơn đã nộp | PRO-14 |
| `POST /me/cv/from-draft` | Lưu CV từ draft AI đã duyệt: AI không tự ghi, giữ bản gốc trừ khi chọn ghi đè | AI05 |
| `POST /internal/profiles/visible-batch` | Internal: trả DTO tối thiểu được phép cho FE/SRCH, không gửi CV vào index (stub, chuyển gRPC theo arc42 §5.7) | — |
| `POST /internal/profiles/cv-use-grants` | Internal: chỉ cấp reference được ứng viên cho phép dùng nộp đơn (stub) | — |
| `GET /companies/{id}/members` | Xem nhân viên công ty: chỉ experience `current`, pageSize ≤50, ẩn profile hạn chế | ORG03 |

> `PRO-X01` (endorsement kỹ năng, SFS-OI-13) chưa đủ đặc tả nên chưa mở endpoint — ghi nhận, không tự bịa.

---

## 2. MSG-service — Messaging (`msgdb`, port 8082)

Nguồn: arc42 §5.1.7 + §5.6 · SFS §10 (UC-MSG-01→11, UC-AI11/12, UC-JA11). Spring WebFlux + JPA truyền thống: **mọi call JPA blocking đều bọc `Mono.fromCallable(...).subscribeOn(jpaScheduler)`** qua `JpaExecutorConfig` (`jpaExecutor` bounded core 10/max 20/queue 100 + `jpaScheduler`), không block event-loop.

### 2.1. Database — 5 bảng

| Bảng | Entity | Ý nghĩa nghiệp vụ | Khóa / ràng buộc chính |
|---|---|---|---|
| `conversations` | `Conversation` | Hội thoại DIRECT 1-1 hoặc SUPPORT theo công ty; SUPPORT mang mode BOT\|HANDOFF_PENDING\|HUMAN\|CLOSED + `mode_version` chống bot chen lời sau handoff | PK `id`; `type` (DIRECT/SUPPORT); `mode` + `mode_version`; `company_id`, `application_id` (context tuyển dụng); `@Version` |
| `participants` | `Participant` | Thành viên hội thoại + tùy chọn hộp thư **riêng từng người** | PK `id`; unique `(conversation_id, account_id)`; `role`; `archived`, `muted`, `unread_reminder` (reminder cá nhân, không rút receipt đã gửi), `last_read_seq` đơn điệu |
| `messages` | `Message` | Tin nhắn, `sequence` đơn điệu trong conversation | PK `id`; unique `(conversation_id, sender_id, client_message_id)` (gửi lại cùng key không trùng); `body` ≤4000; `attachment_refs`; `edited`, `recalled` (recall giữ tombstone + sequence, xóa body/file); `mode_version` (loại kết quả bot cũ) |
| `message_requests` | `MessageRequest` | Yêu cầu nhắn tin khi chưa được nhắn trực tiếp | PK `id`; `from_id`, `to_id`, `intro` ≤500; `status` = PENDING\|ACCEPTED\|REJECTED\|WITHDRAWN |
| `handoff_assignments` | `HandoffAssignment` | Phân công hỗ trợ người thật (claim compare-and-set, hai admin chỉ một thắng) | PK `id`; `conversation_id`, `assignee_id`; `status` = PENDING\|ACTIVE\|RETURNED; `claimedAt` |

### 2.2. API — 2 controller, 12 endpoint REST (+ WebSocket)

**MessagingController — hội thoại + tin nhắn (trả `Mono`/`Flux`):**

| Method + Path | Xử lý nghiệp vụ gì | SFS |
|---|---|---|
| `POST /conversations` | Mở hội thoại: kiểm quyền gửi rồi mở hoặc tái dùng DM đã có đúng 2 participant (BR-MSG-01, không tạo trùng cặp) | MSG-01, JA11 |
| `POST /conversations/{id}/messages` | Gửi tin văn bản/link/file: kiểm participant/mode hiện tại, persist + outbox **trước ACK**, retry cùng `clientMessageId` trả tin cũ | MSG-02 |
| `GET /conversations/{id}/messages?afterSeq=` | Đọc lịch sử theo cursor sequence: kiểm participant, chặn file ngoài quyền; reconnect resume đúng thứ tự (quyền đọc tách quyền gửi — BR-MSG-03) | MSG-03 |
| `GET /messages/search?q=` | Tìm tin: giới hạn conversation của mình **trước** snippet, tin recalled ẩn text cũ, không đẩy transcript sang search công khai | MSG-04 |
| `POST /messages/{id}/edit` | Sửa tin: chỉ tác giả, quá window cấu hình (`app.messaging.edit-window-minutes=15`) bị chặn, gắn nhãn edited | MSG-10 |
| `POST /messages/{id}/recall` | Thu hồi tin: xóa body/file hiển thị, giữ tombstone + sequence, search/reconnect không hồi sinh nội dung | MSG-10 |

**PolicyController — request + preference + handoff:**

| Method + Path | Xử lý nghiệp vụ gì | SFS |
|---|---|---|
| `POST /message-requests` | Gửi request nhắn tin: bị chặn thì từ chối, pending cũ trả lại ID, chưa mở quyền gửi trực tiếp | MSG-07 |
| `GET /message-requests/pending` | Xem request chờ nhận của mình | MSG-09 |
| `POST /message-requests/{id}/decision` | Accept/reject: chỉ người nhận; accept mở hội thoại nguyên tử; reject không lộ lý do cho người gửi (BR-MSG-09) | MSG-09 |
| `POST /conversations/{id}/preferences` | Tùy chọn per-user: mute không chặn nhận tin, unread không rút receipt, archive per-user, `readSeq` đơn điệu | MSG-05/06 |
| `POST /conversations/{id}/handoff` | Chuyển bot→người chờ: tăng `modeVersion` **trước** tóm tắt/NOT; output bot cũ bị từ chối | AI11 |
| `POST /conversations/{id}/claim` | Admin nhận hỗ trợ: compare-and-set `modeVersion` (hai admin chỉ một thắng); admin ngoài page không đọc lịch sử | AI12 |
| `POST /conversations/{id}/return-to-bot` | Trả về bot: cấp version mới, kết quả phiên bot cũ không được commit | AI12 |

**Realtime (không hiện trên Swagger vì không phải REST):** `WSS /messaging` qua `WebSocketConfig` + `MessagingSocketHandler` (stub MVP: handshake vé ngắn hạn TODO theo AS-14, history/cursor vẫn ở DB, client resume theo cursor + dedupe `messageId`). Hạ tầng event: `RabbitConfig` (`domain.events.v1`, queue `msg.delivery.v1` + `msg.bot-reply.v1`, JSON converter, queue riêng không dùng chung với NOT/AI); Redis `spring.data.redis` cho registry/presence (TODO).

---

## 3. NOT-service — Notification (`notdb`, port 8083)

Nguồn: arc42 §5.1.10 · SFS §13 (NOT-X01/X02/X03; chưa có UC gốc trong SRS). Spring MVC + `@RabbitListener` (manual ACK, prefetch 10, concurrency 2–4).

### 3.1. Database — 4 bảng

| Bảng | Entity | Ý nghĩa nghiệp vụ | Khóa / ràng buộc chính |
|---|---|---|---|
| `notifications` | `Notification` | Inbox thông báo (EMAIL/INAPP), **không copy CV/ghi chú nội bộ** | PK `id`; unique `(event_id, recipient_id, channel, template_version)` (event trùng chỉ một inbox); `type`, `resource_id`, `title` ≤500; `status` = QUEUED\|PROVIDER_ACCEPTED\|FAILED\|READ; `readAt` |
| `delivery_attempts` | `DeliveryAttempt` | Từng lần thử gửi qua provider + callback đối soát (timeout provider không chứng minh chưa gửi) | PK `id`; `notification_id`; `provider_message_id`; `status` = QUEUED\|PROVIDER_ACCEPTED\|FAILED\|UNKNOWN; `attempt_no`; `next_attempt_at` (backoff); `lastError` |
| `channel_preferences` | `ChannelPreference` | Cấu hình kênh theo nhóm của từng user; nhóm `security` bắt buộc, không cho tắt | PK `id`; unique `(account_id, group_name)`; `enabled`; `@Version` |
| `processed_events` | `ProcessedEvent` | Event đã xử lý để dedupe at-least-once (nhận lại không tạo inbox thứ hai) | PK `event_id`; `event_type`; `processedAt` |

### 3.2. API — 2 controller (7 endpoint) + 2 consumer

**NotificationController — inbox + preference + retry:**

| Method + Path | Xử lý nghiệp vụ gì | SFS |
|---|---|---|
| `GET /me/notifications` | Xem inbox của chính mình; mở deep-link thì owner kiểm quyền lại (bài xóa trả unavailable) | X03 |
| `PATCH /me/notifications/{id}/read` | Đánh dấu đã đọc: chỉ chủ inbox, gọi lại no-op | X03 |
| `GET /me/notification-preferences` | Xem preference kênh của mình | X03 |
| `PUT /me/notification-preferences` | Đổi preference theo nhóm đã duyệt; nhóm `security` bắt buộc không cho tắt | X03 |
| `POST /notifications/{id}/retry` | Gửi lại delivery lỗi: giữ business `eventId` gốc, quá 5 lần vào DLQ; OTP hết hạn không gửi như mã mới | X02 |

**InternalNotificationController — API nội bộ:**

| Method + Path | Xử lý nghiệp vụ gì | SFS |
|---|---|---|
| `POST /internal/notifications/security-deliveries` | Nhận lệnh cảnh báo bảo mật từ IAM (eventId + địa chỉ cũ/mới): queue ưu tiên, lỗi gửi không rollback credential | X01 |
| `POST /internal/notifications/ingest` | Nhận event nghiệp vụ chung: dedupe `eventId`, loại event bị cấm (reject/withdraw/unfriend/bookmark — BR-NET-03/04/06, BR-FE-10), lưu inbox rồi worker gửi dần | X01 |

**Consumer (`NotificationConsumer`, queue riêng `not.delivery.v1` + `not.security.v1`, không dùng chung với AI/GOV):** manual ACK sau commit inbox; crash trước/sau ACK đều dedupe được; lỗi schema/quyền vĩnh viễn vào DLQ (không requeue nóng); chỉ log `eventId`/`eventType`, không log nội dung nhạy cảm.

---

## Phụ lục

- **Swagger:** PRO `http://localhost:8081/swagger-ui.html` · MSG `http://localhost:8082/swagger-ui.html` · NOT `http://localhost:8083/swagger-ui.html`
- **Chạy local:** mỗi service `cd <tên-service>` → `mvn spring-boot:run`; `.env` chứa `POSTGRES_PASSWORD` đặt cùng thư mục service (đã gitignore, xem `.env.example`); DB `prodb/msgdb/notdb` tạo trống, Hibernate tự sinh bảng
- **Chưa làm trong MVP (ghi nhận, không tự bịa):** `PRO-X01` endorsement; kiểm quyền live sang IAM/ORG/NET, MED file READY, AI draft/result (đang stub fail-closed `TODO` chờ team khác có code); outbox/inbox full, gRPC facts (§5.7), Flyway; các ngưỡng hiệu năng/retention NFR-E (chờ PO chốt OI)
