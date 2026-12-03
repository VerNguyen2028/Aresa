# ERD PRO / MSG / NOT — Nhom Cuong

## 1. Thong tin (dien theo mau Aresa)
- Service va team: PRO / MSG / NOT — Nhom Cuong
- Owner va reviewer: Owner Cuong. Reviewer: Tech lead + QA + Security + consumer (FE NET ORG REC MED IAM)
- Phien ban nguon: SFS v1.0 + arc42 v1.1 + branch `cuong` (bao-cao 14/09/2026). DB `prodb/msgdb/notdb`, `ddl-auto:update`, Java 21 Spring Boot 3.3.13
- Pham vi va trang thai: Lat cat theo owner DB. Trang thai: Draft -> xin In review. REC trong mau la minh hoa can review, khong copy FK cua REC.

## 2. Ranh gioi du lieu
- Moi service 1 DB rieng. ERD chi mo ta du lieu thuoc owner + cardinality + constraint.
- ID do service khac cap (IAM user, MED file, ORG company, REC application, FE post) la tham chieu logic UUID. Khong FK vat ly xuyen service, khong join SQL bo qua API owner.

## 3. Loai du lieu
- Du lieu goc: PRO 10 bang (profiles + 9 bang con), MSG 5 bang, NOT 4 bang. Chi tiet xem `*-dictionary.csv`.
- Ban sao/index: hien tai PRO/MSG/NOT chua co projection ra ngoai. `primary_cv_references` chi giu reference, byte do MED giu. Projection khong cap quyen.
- External reference: `avatar/cover/CV/attachment -> MED (RPC GetFileState READY)`, `user -> IAM (OTP emailProof, header X-Account-Id)`, `organization/company -> ORG`, `isConnection/block -> NET`, `post -> FE`, `application -> REC`. Khi owner loi: fail-closed giu du lieu cu + TODO ghi trong code. Khi ban goc bi xoa: an content / tra unavailable, khong xoa lich su lung tung.
- PII va lifecycle: `contact_email, expected_salary, body tin nhan, attachment, title`. Retention TBD (khong giu vo thoi han). Recall giu tombstone + sequence. Khong copy CV/PII that vao repo.

## 4. File
| Service | Mermaid (source of truth) | Dictionary | SVG de phong to | diagrams.net layout sach |
|---|---|---|---|---|
| PRO | `pro-erd.mmd` | `pro-dictionary.csv` | `pro-erd.svg` | `pro-erd.drawio` (cha tren, 9 con hang ngang) |
| MSG | `msg-erd.mmd` | `msg-dictionary.csv` | `msg-erd.svg` | `msg-erd.drawio` (3 con + MESSAGE_REQUESTS dung rieng) |
| NOT | `not-erd.mmd` | `not-dictionary.csv` | `not-erd.svg` | `not-erd.drawio` (1 con + 2 bang dung rieng) |

Quy uoc net nhu anh REC: net dut = FK ngoai PK con (vd PROFILES -> EXPERIENCES), net lien = PK+FK (vd PROFILES -> PRIMARY_CV_REFERENCES / JOB_SEEKING_PREFERENCES, giong APPLICATION_CV).

3 file `*-erd.drawio` da duoc dung lai theo style class diagram:
- Bang rounded, fill `#E8EEF7`, vien `#6C8EBF`; ten bang can giua, cot can trai.
- Net dut `6 4` cho quan he `1 : 0..N`, net lien cho `1 : 0..1`.
- Label cardinality dat tren duong noi, nen trang de khong bi gach dong cat chu.
- `*-erd.svg` duoc xuat tu chinh layout draw.io, khop voi file `.drawio`.
- Noi dung bang/cot giu nguyen 100% tu 3 file `*-erd.mmd`.

<<<<<<< HEAD
## 4b. C4 Level 4 — Code (class diagram tung service)
C4 L4 mo ta class ben trong moi service, chi giu 4 tang loi: **Controller -> Service -> Repository -> Entity** (da bo DTO / Common / Config / Consumer).

| Service | File Mermaid | diagrams.net (layout sach) | SVG | Noi dung chinh |
|---|---|---|---|---|
| PRO | `pro-class.mmd` | `pro-class.drawio` | `pro-class.svg` | 4 controller, 4 service, 10 repository, 10 entity |
| MSG | `msg-class.mmd` | `msg-class.drawio` | `msg-class.svg` | 2 controller (Mono/Flux), 2 service, 5 repository, 5 entity |
| NOT | `not-class.mmd` | `not-class.drawio` | `not-class.svg` | 2 controller, 1 service, 4 repository, 4 entity |

- Mo `*-class.drawio` de xem/chinh layout: o da duoc noi rong co dinh, chu khong tran, cac tang cach nhau 190px.
- Moi tang duoc bao trong mot khung rounded dashed mau rieng (Controller tim, Service xanh duong, Repository vang, Entity xanh la), nhan tang nam goc tren trai.
- Trong moi o: ten class can giua, cac dong thuoc tinh/method can trai de doc nhu code.
- Moi quan he la mot duong dut thang rieng biet (khong gop thanh truc chung): diem xuat/diem vao lech nhau nen nhin ro tung ket noi.
- `*-class.svg` duoc xuat tu chinh layout draw.io nen khop 100% voi file `.drawio`.
- `*-class.mmd` la nguon Mermaid gon de doc/doi chieu; khi paste vao draw.io thi draw.io se tu re-layout nen co the bi chat hon.
- Quy uoc: net dut `-.->` = phu thuoc (controller goi service, service goi repository, repository quan ly entity).
=======
## 4b. C4 Level 4 — Code

Ba sơ đồ mô tả các lớp và interface của PRO, MSG và NOT sau khi chuyển sang [Hexagonal Architecture](../../README.md#kiến-trúc-bên-trong-pro-msg-và-not). Các nhóm trong sơ đồ tương ứng với `adapter.inbound`, `core.port.in`, `core.application`, `core.port.out`, `core.model` và `adapter.outbound.persistence`. Mỗi ô liệt kê các phương thức hoặc thuộc tính tiêu biểu.

| Service | Mermaid | diagrams.net | SVG | Phạm vi |
|---|---|---|---|---|
| PRO | [Mermaid](pro-class.mmd) | [draw.io](pro-class.drawio) | [SVG](pro-class.svg) | 4 adapter đầu vào, 4 use case, 10 port lưu trữ |
| MSG | [Mermaid](msg-class.mmd) | [draw.io](msg-class.drawio) | [SVG](msg-class.svg) | 2 REST controller và 1 WebSocket stub, 2 use case, 5 port lưu trữ |
| NOT | [Mermaid](not-class.mmd) | [draw.io](not-class.drawio) | [SVG](not-class.svg) | 2 REST controller và 1 RabbitMQ consumer, 1 use case, 4 port lưu trữ |

- Adapter đầu vào gọi interface ở `core.port.in`. Service hiện thực interface đó và gọi các interface lưu trữ ở `core.port.out`.
- Spring Data JPA tạo proxy cho các repository kế thừa port lưu trữ. Port sử dụng model trong `core.model`; mỗi service định nghĩa mapping PostgreSQL trong `META-INF/orm.xml`.
- WebSocket của MSG hiện là stub và chưa gọi một use case. Consumer RabbitMQ của NOT gọi chung `NotificationUseCase` với các REST controller.
- Mở file `.drawio` để chỉnh bố cục hoặc dùng SVG để chèn báo cáo. Mermaid giữ cùng các lớp và quan hệ, với bố cục tự động.
>>>>>>> origin/cuong

## 5. Bat bien chinh (map voi code)
- PRO: `UNIQUE(account,name_norm)` cap 50 skill; `featured` cap 10; `UNIQUE(account,school,degree)`; `UNIQUE(account,field)`; 1 CV chinh `PK(account_id)` swap CAS `@Version`; `display/avatar` khong cho SELF; doi email can OTP.
- MSG: `UNIQUE(conv,sender,client_msg)` idempotent; `UNIQUE(conv,account)`; `sequence` don dieu; `mode_version` CAS handoff/claim/return; recall giu tombstone.
- NOT: `UNIQUE(event,recip,channel,tpl)`; `processed_events PK(event_id)` dedupe at-least-once; `UNIQUE(account,group)`; `security` bat buoc; retry max 5 -> DLQ; `SUPPRESSED_TYPES={ConnectionRejected/Withdrawn/Removed, PostBookmarked}`.

## 5b. State machine (map voi code, khong tron business stage voi operation state)

> Quy uoc: `expectedVersion` = CAS (`@Version` hoac `mode_version`); sai version -> 409, khong duoc dao nguoc khi da ghi chu "1 chieu".

**PRO** — hau het la CRUD, chi 4 may trang thai:

| Entity.field | Trang thai | Transition (ai duoc, dieu kien) |
|---|---|---|
| `profiles.active` | `true` -> `false` | PRO MVP khong co code doi (khoa/suspend do IAM/GOV); `viewProfile` thay `false` -> 404. Ghi nhan, khong tu bia transition. |
| `primary_cv_references.status` | `READY` | `swap`/`saveFromDraft` luon giu `READY` + CAS `@Version`; stale -> 409. Chua co state FAILED. |
| `field_visibility.level` | `PUBLIC <-> CONNECTIONS <-> SELF` tu do | Chu ho so, upsert + `visibility_version++`; `display_name/avatar -> SELF` bi 403 (BR-PRO-13). Ap dung ngay request ke tiep. |
| `job_seeking_preferences.audience` | `RECRUITERS <-> PUBLIC <-> HIDDEN` tu do | Chu ho so. Luong chi recruiter (BR-PRO-17). |
| `certificates` het han | Hien thi nhan "da het han", khong doi state | Chi hien thi, khong co transition. |

**MSG** (`ConversationPolicyService`, `MessagingService`):

| Entity.field | Trang thai | Transition |
|---|---|---|
| `conversations.mode` | `HUMAN` (tao moi) -> `HANDOFF_PENDING` via `handoff` (bat ky mode hien tai, can `expectedModeVersion` dung, +1 version **truoc** summary/NOT) -> `HUMAN` via `claim` (admin, CAS, 2 admin chi 1 thang + sinh `HandoffAssignment ACTIVE`) -> `BOT` via `returnToBot` (CAS, output bot cu bi loai). Chu ky BOT->HANDOFF_PENDING->HUMAN->BOT duoc phep lap lai. `CLOSED` chan gui 403 nhung MVP chua co code nao set (cho PO). |
| `message_requests.status` | `PENDING` -> `ACCEPTED` / `REJECTED` via `decide`, chi `to_id`, 1 lan duy nhat; non-PENDING -> 409; reject khong lo ly do (BR-MSG-09). `WITHDRAWN` co trong domain nhung chua co code (gap). |
| `handoff_assignments.status` | `ACTIVE` ngay khi `claim` thanh cong. `PENDING`/`RETURNED` chua co code set (gap, cho AI12 day du). |
| `messages.edited` | `false` -> `true` 1 chieu via `edit`, chi tac gia; window 15m cau hinh nhung chua enforce (TODO). |
| `messages.recalled` | `false` -> `true` 1 chieu via `recall`, chi tac gia; xoa `body`/`attachment_refs`, giu tombstone + `sequence`. Khong un-recall. |

**NOT** (`NotificationService`):

| Entity.field | Trang thai | Transition |
|---|---|---|
| `notifications.status` | `QUEUED` (ingest) -> `READ` via `markRead`, chi chu inbox, goi lai no-op; chi doi khi dang `QUEUED` (FAILED giu nguyen nhung van set `readAt`). `PROVIDER_ACCEPTED`/`FAILED` do worker set (TODO, chua code). |
| `delivery_attempts.status` | `QUEUED` (ingest lan 1 / retry) -> `PROVIDER_ACCEPTED`/`FAILED`/`UNKNOWN` do worker (TODO). `retry` tao attempt moi `n+1`, `n>5` -> 400 chuyen DLQ; giu business `eventId` goc. |
| `channel_preferences.enabled` | `true <-> false` tu do, tru `security -> false` bi 403. |
| `ingest` gate (khong phai state): `SUPPRESSED_TYPES` -> `null` (khong luu); `processed_events` da co -> tra noti cu (idempotent). |

## 5c. Index (PostgreSQL khong tu tao index tren moi cot FK)

> Hien co vat ly: PK + UNIQUE (tu `@Id`/`@UniqueConstraint`, Hibernate `update` tu sinh). Cac index duoi day la **de xuat bo sung theo dung query trong repository** (chua tao o MVP). EXPLAIN chua chay duoc vi DB trong o MVP — chay lenh `EXPLAIN (ANALYZE, BUFFERS)` khi co fixture (muc 7) roi dan output vao day truoc khi Approved.

**PRO** (`prodb`):

| Index de xuat | Phuc vu query | Ly do / selectivity |
|---|---|---|
| `ix_exp_account_start ON experiences(account_id, start_date DESC)` | `findByAccountIdOrderByStartDateDesc` | List theo user + sort san, tranh sort in-memory; `account_id` selectivity cao. |
| `ix_exp_org_current ON experiences(organization_id) WHERE is_current` (partial) | `findByOrganizationIdAndCurrentTrue` (`/companies/{id}/members`) | Chi quet experience dang lam; partial giam kich thuoc index. |
| `ix_edu_account ON education(account_id)`, `ix_cert_account ON certificates(account_id)` | `findByAccountId` | Lookup theo user; bat buoc vi FK khong tu co index. |
| `ix_skill_account_sort ON skills(account_id, sort_order)` | `findByAccountIdOrderBySortOrderAsc` + `countByAccountId` | List keo-tha + dem cap 50. UK `(account,name_norm)` da co san. |
| `ix_feat_account_sort ON featured(account_id, sort_order)` | `findByAccountIdOrderBySortOrderAsc` + `countByAccountId` | Tuong tu skill (cap 10). |
| `ix_vis_account ON field_visibility(account_id)` | `findByAccountId` (+ `findByAccountIdAndFieldName` nho UK `(account,field)` da co) | Nap policy moi lan xem profile. |
| Khong can them | `profiles/job_seeking/cv/change_pref` tra PK `account_id` truc tiep | PK lookup, du nhanh. |

**MSG** (`msgdb`):

| Index de xuat | Phuc vu query | Ly do |
|---|---|---|
| `ix_part_conv ON participants(conversation_id)`, `ix_part_account ON participants(account_id)` | `findByConversationId`, `findByAccountId` (openConversation, search), `existsByConversationIdAndAccountId` (moi send/history) | 2 chieu truy van nong nhat; UK `(conv,account)` co san nhung chi dan dau bang `conversation_id`. |
| `ix_msg_conv_seq ON messages(conversation_id, sequence)` | `history` (`sequence > ? ORDER BY sequence`), `findByConversationIdOrderBySequenceAsc` (search), `countByConversationId` | Cursor pagination + resume reconnect; tranh full scan. UK `(conv,sender,client)` co san cho idempotent. |
| `ix_req_to_status ON message_requests(to_id, status)`, `ix_req_from_to_status ON message_requests(from_id, to_id, status)` | `pendingFor`, `createRequest` (check PENDING) | Inbox request + dedupe request. |
| `ix_conv_company ON conversations(company_id)` | `findByCompanyId` | Scope support-company. |
| `ix_handoff_conv_claimed ON handoff_assignments(conversation_id, claimed_at DESC)` | `findFirstByConversationIdOrderByClaimedAtDesc` | Lay claim moi nhat. |

**NOT** (`notdb`):

| Index de xuat | Phuc vu query | Ly do |
|---|---|---|
| `ix_notif_recip_created ON notifications(recipient_id, created_at DESC)` | `inbox` (`findByRecipientIdOrderByCreatedAtDesc`) | Query chinh, sort san. UK `(event,recip,channel,tpl)` co san cho dedupe. |
| `ix_attempt_notif_no ON delivery_attempts(notification_id, attempt_no DESC)` | `retry` (`findByNotificationIdOrderByAttemptNoDesc`) | Lay attempt moi nhat de tinh `next`. |
| `ix_chanpref_account ON channel_preferences(account_id)` | `listPreferences` (+ lookup `(account,group)` nho UK da co) | Nap preference moi ingest (TODO filter). |
| Khong can them | `processed_events` tra PK `event_id` | Dedupe point lookup. |

## 5d. Transaction (map voi `@Transactional` trong code)

> Toan bo service method dung `@Transactional` mac dinh (READ_COMMITTED, khong override isolation, khong `@Retryable`, khong lock thu cong). Bao dam nhat quan nho UNIQUE + CAS + PK.

| Service | Commit cung nhau (1 transaction) | Khoa / chong race | Isolation / retry / deadlock |
|---|---|---|---|
| PRO | `updateVisibility`: upsert nhieu `FieldVisibility` + `visibility_version++` 1 tx. `swap` CV: doc + check version + ghi 1 tx. Moi CRUD catalog 1 tx. | `@Version` (`profiles`, `primary_cv_references`) — stale `expectedVersion` -> 409, client gui lai. `UNIQUE(account,name_norm)` / cap 50-10 check-then-insert (2 req song song van an toan nho UK, 1 thang 409). Khong khoa theo thu tu (moi tx cham 1 aggregate user). | READ_COMMITTED. Khong retry serialization failure trong code (gap — can trien khai retry huu han o Gateway/client khi gap 409/503). Deadlock kho xay ra vi khong lock nhieu bang cheo nhau. |
| MSG | `claim`: doi `mode` + `modeVersion+1` + sinh `HandoffAssignment ACTIVE` 1 tx. `openConversation`: tao conv + 2 participant 1 tx. `sendMessage`: check dedupe + insert 1 tx. | CAS `mode_version` (sai -> 409). Dedupe `UNIQUE(conv,sender,client)` — retry cung key tra tin cu. `sequence = count+1` **race-prone** (gap da ghi trong code, can sequence/lock khi tai cao). | Nhu PRO. `search`/`history` readOnly. |
| NOT | `ingest`: `Notification + DeliveryAttempt(1) + ProcessedEvent` **1 tx** (ghi nhan inbox truoc khi gui). `retry`: doc max `attempt_no` + insert attempt `n+1` 1 tx. | Dedupe 2 lop: `existsById(eventId)` + `UNIQUE(event,recip,channel,tpl)` — crash truoc/sau ACK deu khong tao inbox doi. Qua 5 lan -> DLQ, khong retry vo han. | Nhu PRO. Consumer rethrow -> nack/DLQ (loi vinh vien khong requeue nong). |

## 5e. Outbox va inbox (giao tiep bat dong bo)

| Service | Outbox | Inbox |
|---|---|---|
| PRO | **Chua co** (TODO `ProfileVisibilityChanged`/`ProfileChanged` cho FE/SRCH trong code). Khi lam: 1 bang `outbox` cung commit voi aggregate, `eventId` = UUID/tx, worker publish + danh dau, broker loi khong rollback. | **Khong co, dung theo mau** (PRO khong consume event — "Khong them inbox neu service khong consume event"). |
| MSG | **Chua co** (TODO `MessageAccepted` + realtime delivery truoc ACK; `HandoffRequested` truoc summary). Topology `RabbitConfig` da khai `domain.events.v1` + queue rieng, chua publish. | **Chua co listener** (`msg.bot-reply.v1` moi khai queue, AI chua gui). Khi lam: inbox dedupe theo `client_message_id`/`mode_version`, replay theo `sequence`, order per-conversation. |
| NOT | Khong can outbox (NOT la consumer cuoi, gui qua provider + `delivery_attempts` lam ledger doi soat; `next_attempt_at` backoff `30s*n`). | **Co**: `@RabbitListener` 2 queue rieng (`not.delivery.v1`, `not.security.v1`, khong chung AI/GOV). Local atomicity = inbox commit truoc ACK; crash 2 phia dedupe duoc. Ordering per-recipient khong dam bao (prefetch 10, concurrency 2-4) — inbox sort theo `createdAt` khi doc. Cleanup: `processed_events` + noti cu giu lai o MVP, retention can PO chot (khong giu vo han). |

## 5f. Lifecycle (soft/hard delete, tombstone, restore)

| Service | Soft / tombstone | Hard delete | Reference cleanup / backup-restore |
|---|---|---|---|
| PRO | `profiles.active=false` (soft, do IAM/GOV; PRO chi doc). | `experiences.delete`, `skills.delete`, `featured.delete`, `primary_cv_references.delete` goi `repository.delete` truc tiep (**hard, khong soft flag**). | Xoa CV/featured/cover: release usage tai MED **sau commit**, khong xoa object REC dang giu (`ApplicationCV` giu nguyen). PII (`contact_email`) xoa cung profile khi IAM xoa user (cho xac nhan lien service). Backup: `pg_dump` theo DB; RPO/RTO cho PO chot; sau restore quyen nhu cu (check `accountId` + visibility, khong cap them). |
| MSG | `messages.recalled=true` = **tombstone**: xoa `body`/`attachment_refs`, giu `id` + `sequence` de history/search khong hoi sinh. Khong un-recall. | Khong co endpoint xoa conversation/message (cho PO quydinh retention). | Attachment MED release khi recall (TODO trong code). Restore: cursor `sequence` + `client_message_id` dedupe nen replay an toan. |
| NOT | Khong xoa noti (inbox lich su). `readAt` danh dau da doc, khong phai delete. | Khong hard delete o MVP. | Retention noti/attempt cu + `processed_events` can PO chot (bao mat vs doi soat). Khong log PII/CV vao consumer (chi `eventId/type`). Sau restore: dedupe chay lai van dung (idempotent). |

## 6. Cach ve bang diagrams.net + xuat ra ngoai (ban dep nhat)
File `.drawio` co san ve dung style anh REC minh hoa: hop bo goc nen `#E8EEF7` vien `#6C8EBF`, ten bang in dam + gach ngang + field viet kieu `PK id / FK account_id`, duong noi **thang 1 mui ten** tu day cha xuong dinh con, **net dut = FK khong thuoc PK cua con** (`1 : 0..N`), **net lien = FK tham gia PK** (`1 : 0..1`, giong APPLICATION_CV). Bang dung rieng khong noi (MESSAGE_REQUESTS, CHANNEL_PREFERENCES, PROCESSED_EVENTS) giong OUTBOX o REC. Mo file la dung ngay, khong can Import Mermaid lai (Import tu dong xep duong cong cheo nhau nen roi).

1. Mo `https://app.diagrams.net` -> Open Existing Diagram -> chon file `.drawio` trong thu muc nay.
2. Neu muon sua: keo tha bang. Quy uoc duong noi giong anh REC: net dut = FK ngoai PK con, net lien = FK trong PK con; mui ten `block` 1 dau o phia con; nhan `1 : 0..N` / `1 : 0..1`.
4. Xuat ban dep (ghi de len file co san):
   - `File -> Export as -> SVG`: bo tick Transparent, Background White, Border 20, Zoom 150%. Tuong tu `Export as -> PNG` Zoom 200% de chen slide.
   - SVG trong thu muc nay render san tu `.mmd` bang mermaid-cli theme mac dinh (ban co mau). Muon dep nhu trong diagrams.net thi export de len.
   - Render lai bang lenh: `npx -y @mermaid-js/mermaid-cli@latest -i docs/diagrams/<ten>-erd.mmd -o docs/diagrams/<ten>-erd.svg`
5. Kiem tra truoc khi nop: diagram khop schema (so bang PRO 10 / MSG 5 / NOT 4), khong FK xuyen service, dictionary du cot.

## 7. Migration va nghiem thu (rut gon theo mau)
- Schema: Hibernate `update` o MVP, chua Flyway. Khi them cot: expand tuong thich -> backfill batch/checkpoint -> moi dat NOT NULL + validate constraint.
- Roll forward fix, khong hua rollback DDL khoi phuc du lieu da xoa.
- Fixture tong hop + edge (trung skill, vuot cap 50/10, retry trung clientMessageId, CAS sai version, retry NOT lan 6, tat group security). Khong PII that.
- Concurrency: submit song song, duplicate key, commit/abort, swap/detele CV. Assert final state trong DB.
- Review: owner Cuong + reviewer DB + QA + Security ky duyet, commit migration + bao cao test.

## 8. Lua chon co chu y (doi ung muc REC trong mau)

> REC chon operation ledger + outbox (ton chi phi doi soat nhung giu ket qua sau timeout). PRO/MSG/NOT chon nhu sau, cho nao chua duoc thi ghi TODO chu khong tu bia:
- PRO giu **reference** (file_id MED) thay vi copy bytes: doi primary khong doi CV trong don cu cua REC; xoa chi release usage sau commit, khong xoa object REC dang giu. `verify_url` sai chi warning van cho luu (giong REC chap nhan link chet la warning).
- PRO **khong mo endpoint endorsement** (`PRO-X01`) vi thieu dac ta — ghi nhan, khong tu bia.
- MSG chon `sequence = count+1` don gian o MVP (race-prone, da ghi TODO thay sequence/lock khi tai cao). Socket chi delivery, history/cursor o DB; client resume theo cursor + dedupe `client_message_id`. Search in-memory MVP, khong day transcript sang SRCH cong khai.
- NOT dedupe 2 lop (`processed_events` + UNIQUE) ton 1 bang phu nhung giu idempotency truoc/sau ACK. `SUPPRESSED_TYPES` cat han reject/withdraw/bookmark theo BR. Nhom `security` bat buoc. Retry giu business `eventId` goc, qua 5 lan vao DLQ thay vi requeue vo han.
- Tat ca: khong FK vat ly xuyen service, khong cascade xoa lich su, khong dung TTL de ket luan trang thai. Bang dung rieng khong noi (`MESSAGE_REQUESTS`, `CHANNEL_PREFERENCES`, `PROCESSED_EVENTS`) giong OUTBOX.
