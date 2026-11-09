# BAO CAO CHI TIET ERD 3 SERVICE PRO / MSG / NOT
> Nguoi thuc hien: Cuong — De on va tra loi van dap.
> Can cu: SFS v1.0, arc42 v1.1, code nhanh `cuong` (Java 21, Spring Boot 3.3.13, PostgreSQL, Hibernate `ddl-auto:update`).

---
## 1. TOAN CANH (hoc thuoc doan nay de mo dau)

Du an **Aresa** la mang xa hoi dinh huong nghe nghiep (kieu LinkedIn), kien truc microservices, moi service 1 database PostgreSQL rieng, khong FK vat ly xuyen service. Em phu trach 3 service:

| Service | Port / DB | Nghiep vu 1 cau | So bang |
|---|---|---|---|
| PRO | 8081 / `prodb` | Ho so nghe nghiep + CV + quyen hien thi | 10 |
| MSG | 8082 / `msgdb` | Nhan tin realtime + handoff bot→nguoi | 5 |
| NOT | 8083 / `notdb` | Hop thu thong bao + thu lai delivery | 4 |

File nop trong `docs/diagrams/`: moi service co `.mmd` (Mermaid, source chinh) + `-dictionary.csv` (chi tiet cot) + `.svg` (phong to) + `.drawio` (style anh REC). `templates/` co 2 file mau trong. `README.md` co day du 8 muc theo mau (Entity, Cot, Quan he, Index, State machine, Transaction, Outbox/inbox, Lifecycle) + Bat bien + Migration + Lua chon.

---
## 2. PRO-SERVICE (10 bang) — giai thich tung bang

**Bang me `profiles`**: PK la `account_id` (UUID do IAM cap, moi user 1 dong). Giucot `display_name` (bat buoc, <=100), `headline`, `location`, `contact_email` (PII), `avatar_file_id`/`cover_file_id` (chi luu reference, byte file do MED giu), `active`, `version` (chong ghi de), `updatedAt`.

**6 bang con noi NET DUT `1:0..N`** (con co PK rieng `id`, `account_id` chi la cot thuong):
- `experiences`: kinh nghiem; `company_text` hoac `organization_id` (toi da 1 trang/muc, ORG ref); `is_current=true` thi `end_date=null`; mo ta <=2000.
- `education`: hoc van; UNIQUE(`account_id`,`school_text`,`degree`); `end_year >= start_year`; mo ta <=3000.
- `skills`: ky nang; ten chuan hoa `name_norm` (lowercase) UNIQUE theo user; **toi da 50/ho so**; `sort_order` keo-tha.
- `certificates`: chung chi; `name` <=200 bat buoc; `verify_url` sai chi warning van cho luu.
- `featured`: muc noi bat; type POST|LINK|FILE; **toi da 10**; chi luu reference khong copy noi dung.
- `field_visibility`: quyen tung truong; level PUBLIC|CONNECTIONS|SELF; UNIQUE(`account_id`,`field_name`); cam an hoan toan ten/avatar (ve SELF bi 403).

**3 bang con noi NET LIEN `1:0..1`** (PK con CHINH LA `account_id`, vua PK vua FK):
- `job_seeking_preferences`: trang thai tim viec; luong chi recruiter; audience RECRUITERS|PUBLIC|HIDDEN.
- `primary_cv_references`: **CV chinh duy nhat** — chi giu `file_id` + `file_version` (MED giu bytes); doi primary khong doi CV trong don cu cua REC; swap bang CAS `@Version`.
- `profile_change_preferences`: bat/tat activity (`notify_enabled` mac dinh true; tat van sync index ky thuat, khong fan-out bang tin).

**Tai sao PRO chi giu reference CV ma khong giu file?** De MED chuyen trach scan/quota (PDF/DOCX 5MB), PRO doi reference nguyen tu; don ung tuyen cu giu ban snapshot rieng.

---
## 3. MSG-SERVICE (5 bang)

**Bang me `conversations`**: PK `id`; `type` DIRECT (1-1) | SUPPORT (theo cong ty); `mode` BOT|HANDOFF_PENDING|HUMAN|CLOSED + `mode_version` (CAS chong bot chen loi sau handoff); `company_id` (ORG ref), `application_id` (REC ref, context tuyen dung).

**3 bang con NET DUT `1:0..N`** (PK rieng `id`):
- `participants`: thanh vien + tuy chon hop thu RIENG tung nguoi (`muted`, `archived`, `unread_reminder`, `last_read_seq` chi tien khong lui); UNIQUE(`conversation_id`,`account_id`). Mute khong chan nhan tin.
- `messages`: tin nhan; `sequence` don dieu trong conversation; UNIQUE(`conversation_id`,`sender_id`,`client_message_id`) de gui lai cung key khong trung (idempotent); `body` <=4000; recall = tombstone (xoa body/file, GIU `id` + `sequence` de lich su/search khong hoi sinh).
- `handoff_assignments`: phan cong nguoi that; 2 admin claim chi 1 thang nho CAS `mode_version`.

**Bang dung rieng (khong noi, giong OUTBOX): `message_requests`** — yeu cau nhan tin khi chua duoc nhan truc tiep; PENDING → ACCEPTED/REJECTED (chi nguoi nhan, 1 lan, reject khong lo ly do); accept mo hoi thoai.

**Handoff chay the nao?** `handoff`: mode → HANDOFF_PENDING (+1 version TRUOC khi tom tat/NOT) → `claim`: admin thang CAS → HUMAN + sinh assignment ACTIVE → `return-to-bot`: ve BOT, output bot cu bi loai. Sai `expectedModeVersion` → 409.

---
## 4. NOT-SERVICE (4 bang)

**Bang me `notifications`**: inbox moi user; UNIQUE(`event_id`,`recipient_id`,`channel`,`template_version`) — event trung chi 1 inbox; `channel` EMAIL|INAPP; `status` QUEUED|PROVIDER_ACCEPTED|FAILED|READ; `resource_id` deep-link (mo link thi owner kiem quyen lai, NOT khong cap quyen); khong copy CV/ghi chu noi bo.

**1 bang con NET DUT `1:0..N`: `delivery_attempts`** — tung lan thu gui qua provider (`provider_message_id`, `attempt_no`, `next_attempt_at` backoff 30s*n, `lastError`); qua 5 lan vao DLQ; giu business `eventId` goc (OTP het han khong gui nhu ma moi).

**2 bang dung rieng:** `channel_preferences` (config kenh theo nhom, UNIQUE(`account_id`,`group_name`); nhom `security` BAT BUOC khong cho tat) và `processed_events` (PK `event_id` — dedupe at-least-once: nhan lai event khong tao inbox thu 2; crash truoc/sau ACK deu an toan).

**Luồng ingest:** event vao → loai bi cam (`ConnectionRejected/Withdrawn/Removed`, `PostBookmarked`) tra null → da co `event_id` thi tra noti cu → tao `Notification QUEUED + Attempt(1) + ProcessedEvent` TRONG 1 transaction → worker gui dan. `markRead` chi chu inbox, goi lai no-op.

---
## 5. QUY UOC VE (hoc thuoc de co hoi ve hinh)

- Net **dut** = FK khong thuoc PK cua con (`1:0..N`); net **lien** = FK tham gia PK (`1:0..1`, giong `APPLICATION_CV`); mui ten thang 1 dau phia con; xuat phat tu day cha xuong dinh con.
- ID service khac (IAM user, MED file, ORG company, REC application, FE post) la **tham chieu logic UUID**, khong ve thanh bang, khong FK vat ly, khong join SQL qua mat API owner.
- Bang khong co FK noi bo thi dung rieng (MESSAGE_REQUESTS, CHANNEL_PREFERENCES, PROCESSED_EVENTS) nhu OUTBOX.

---
## 6. CAU HOI CO THE HOI + GOI Y TRA LOI

**Q1: Tai sao moi service 1 DB, sao khong gop chung?**
A: Microservices: team tu chu schema, deploy doc lap, hong 1 DB khong keo ca he thong. Danh doi la khong join xuyen service — giao tiep qua API/event + UUID logic.

**Q2: Tai sao net dut/net lien? Ke ten 3 bang PK+FK.**
A: Dut khi con co PK rieng (account_id la cot thuong). Lien khi PK con dong thoi la FK: `job_seeking_preferences`, `primary_cv_references`, `profile_change_preferences` (PK `account_id`). Da doi chieu tung `@Id` trong entity, 13/13 duong dung.

**Q3: `1:0..N`, `1:0..1`, `1:1 at commit` khac nhau sao?**
A: `0..N` = 0-nhieu con (vd 1 profile 0-50 skills). `0..1` = 0 hoac 1 con (vd toi da 1 CV chinh). `1:1 at commit` (anh REC) = tai thoi diem commit bat buoc co dung 1 con, tao cung transaction — FK khong ep duoc dieu nay nen can transaction guard + test. Ben em khong co vi khong bang nao bat buoc tao cung luc.

**Q4: Chong gui tin trung the nao?**
A: 3 lop: `client_message_id` UNIQUE (retry cung key tra tin cu) + `sequence` don dieu de resume + `mode_version` loai output bot cu. Diem yeu tu nhan: `sequence = count+1` race-prone, da ghi TODO dung sequence/lock.

**Q5: Crash giua chung co mat/mat inbox doi khong?**
A: Khong. NOT `ingest` 1 transaction (noti + attempt + processed), dedupe 2 lop (`existsById` + UNIQUE). Nhan lai event tra noti cu.

**Q6: Recall co xoa han tin khong?**
A: Khong — tombstone: xoa body/file, giu `id` + `sequence` de thu tu lich su va search khong hoi sinh. Khong un-recall.

**Q7: Doi CV chinh co anh huong don cu khong?**
A: Khong. PRO chi doi reference; don cu cua REC giu snapshot rieng. Xoa CV chi release usage MED sau commit.

**Q8: Index nao quan trong nhat? Vi sao FK can index rieng?**
A: PostgreSQL khong tu index cot FK. Quan trong: `messages(conversation_id, sequence)` (cursor history), `notifications(recipient_id, created_at)` (inbox), `participants` 2 chieu. EXPLAIN hen khi co fixture vi DB MVP dang trong.

**Q9: Tai sao nhom security khong tat duoc? Retry qua 5 lan thi sao?**
A: Canh bao bao mat bat buoc (403 neu tat). Retry tao attempt `n+1` backoff 30s*n, qua 5 vao DLQ, giu `eventId` goc.

**Q10: Cho nao trong thiet ke chua xong?**
A: Thang than 4 gap: outbox PRO/MSG (moi TODO topology), `sequence` race, `CLOSED`/`WITHDRAWN`/`RETURNED` chua co code set, EXPLAIN + retention cho PO chot. Tat ca da ghi TODO/gap trong bao cao, khong bia.

---
## 7. FILE DOI CHIEU NHANH

| Can tra loi ve... | Mo file |
|---|---|
| Hinh | `pro/msg/not-erd.drawio` (mo bang diagrams.net) |
| Cot chi tiet | `pro/msg/not-dictionary.csv` |
| Quan he/cardinality | Hinh + `README.md` muc 4 |
| State machine | `README.md` muc 5b |
| Index | `README.md` muc 5c |
| Transaction/outbox/lifecycle | `README.md` muc 5d/5e/5f |
| Migration/nghiem thu | `README.md` muc 7 |
| Lua chon thiet ke | `README.md` muc 8 |
