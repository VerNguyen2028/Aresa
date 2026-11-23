Đặc tả chức năng

**Theo từng service**

	

| TRẠNG THÁI Đề xuất SFS 2.1 |  | OWNER Nhóm dự án TBD |  | CẬP NHẬT 18 tháng 9 năm 2026 |
| :---- | :---- | :---- | :---- | :---- |

	

| Biên soạn | Software Architect |
| :---- | :---- |
| **Review** | PO và service owners TBD |
| **Tài liệu** | SRS 14 09 2026 và arc42 2.2 |
| **Phạm vi** | Mạng xã hội nghề nghiệp 12 microservice |

# **1 Mục đích và cách sử dụng**

Phiên bản 2 bổ sung những gì: danh mục third-party và infrastructure dependency của từng service; binding theo 126 workflow chỉ rõ nhánh tương tác và pattern phù hợp; 17 hợp đồng tích hợp tại §2.5 quy định I/O, sync/async, transaction, lỗi/phục hồi, security và observability. §17.4 ghi đối chiếu SRS hiện tại và các TBD cần xác nhận; không đổi 12 service boundary. Đầu mỗi trang có nhãn phiên bản và tóm tắt bổ sung.

Tài liệu mô tả workflow nghiệp vụ và service chịu trách nhiệm cho nền tảng mạng xã hội định hướng nghề nghiệp trong 12 microservice của arc42 2.2; đối chiếu hiện hành có 119 UC, gồm 110 UC trong ma trận gốc và 9 UC-ADM bổ sung tại §18.2. Developer dùng từng workflow để thiết kế application handler, database transaction, API và kiểm thử; QA dùng các tiêu chí nghiệm thu để lập test case. Các workflow hỗ trợ được ghi riêng bằng mã X và trạng thái đề xuất.

Phiên bản SFS 2.1 ngày 18 tháng 9 năm 2026\. Trạng thái: đề xuất kỹ thuật để review nghiệp vụ; chưa là bằng chứng phần mềm đã triển khai hoặc kiểm thử đạt. Người chịu trách nhiệm phê duyệt nghiệp vụ và cá nhân owner từng service: TBD. Các yêu cầu có sẵn được giữ theo SRS, còn interface, tên trạng thái kỹ thuật và cơ chế xử lý phân tán là thiết kế đề xuất dựa trên arc42.

Thứ tự căn cứ: SRS hiện hành → đặc tả use case và tài liệu dự án → arc42 2.2 cho phân chia trách nhiệm và cơ chế kỹ thuật → đề xuất SFS có nhãn. SRS có mục lục và hình cũ không đồng nhất; mã UC và tên workflow là locator chính. Không thêm Payment, Ads, LMS hoặc Groups từ các mục cũ. Không sử dụng actor “Hệ thống bên ngoài” để tách các phép kiểm tra nội bộ REC thành một service mới.

### **1.1 Cách đọc một workflow**

Mỗi mã SFS gắn một UC có sẵn hoặc một workflow hỗ trợ. Phần nghiệp vụ nêu actor, trigger, tiền điều kiện, luồng chính, thay thế, ngoại lệ, ràng buộc và hậu điều kiện từ SRS. Phần thiết kế triển khai nêu interface logic, payload, transaction, cộng tác và tiêu chí kiểm thử bổ sung. Các bước UI trong luồng SRS là trách nhiệm frontend; bước kiểm tra, ghi dữ liệu và side effect thuộc backend được chỉ rõ ở phần triển khai.

Một include use case là hàm/application handler dùng chung nếu cùng owner; không mặc định tạo endpoint public cho nó. Ví dụ ValidateApplication, CreateConnection và AuthorizePost không được gọi để vượt qua use case cha. Một workflow có thể có nhiều endpoint; nhiều điểm vào UI có thể sử dụng cùng command, như follow từ trang công ty và menu bài viết đều do NET sở hữu.

Endpoint có tiền tố /me lấy principal từ phiên đã xác minh. Các đường dẫn trong tài liệu là hợp đồng logic đề xuất, chưa phải OpenAPI hoặc Protobuf đã build. Public routes dùng tiền tố /api/v1 khi hiện thực. Interface nội bộ được chuyển thành gRPC theo arc42 §5.7; tên REST minh họa của bản kiến trúc không tạo thêm một API thứ hai bắt buộc.

### **1.2 Tình trạng các nguồn**

SRS hiện tại được xuất read-only từ Google Docs ngày 14 09 2026, lưu SRS\_2026-09-14\_reference.docx; SHA-256 d393766f4b8eb48b5b9e62b60c7fd620e7c8f611803185ef399bf240c3ae37b9. Snapshot 14 09 là mốc lịch sử. Đọc lại SRS trên Google Docs ngày 18 09 2026 ghi nhận 119 bảng UC, gồm UC-ADM-01–09 và FR-ADM-001–009. Không coi các tên file/CSV của lần xuất cũ là artifact hiện hành đã được xác minh; §18.2 bổ sung truy vết và kiểm thử. Bản cập nhật sửa arc42/SFS trong project, không sửa SRS hoặc template gốc.

Mỗi workflow giữ mã FR thực tế của SRS; không tự tạo FR để lấp khoảng trống. Một FR có thể xuất hiện ở nhiều UC, và một UC có thể dẫn tới nhiều acceptance criteria. Mã X là định danh đặc tả bổ sung, không phải FR mới. Ảnh/sơ đồ đã được arc42 đối chiếu được dùng như căn cứ thứ cấp qua arc42; không coi đó là một lần xác minh mới trên trình duyệt ở bản SFS này.

# **2 Hợp đồng chung khi hiện thực service**

### **2.1 Quyền và ownership**

ACT-01 là khách chưa đăng nhập; ACT-02 là thành viên; ACT-03 là ứng viên; ACT-04 là quản trị trang với quyền theo company; ACT-05 là quản trị nền tảng với quyền được phân công; ACT-06 là tích hợp ngoài hệ thống. Một người có thể mang nhiều vai trò. ACT-04 không có quyền trên tất cả công ty; ACT-05 không mặc định được đọc mọi CV, tin nhắn hoặc minh chứng.

Gateway xác thực bước đầu; service vẫn kiểm actor, action, ownership, company scope, trạng thái và privacy trước trả dữ liệu hoặc ghi thay đổi. Không tin userId/companyId/role do client tự khai. CompanyId của Application được suy từ Job mà REC sở hữu. Các consumer nhận cả workload identity và purpose hợp lệ; không tái sử dụng token người dùng vô thời hạn cho tác vụ nền.

IAM sở hữu quyền truy cập tài khoản; Keycloak là thành phần IdP bên trong context này, giữ credential. PRO sở hữu hồ sơ và primary CV reference; ORG sở hữu PageMembership và verification; REC sở hữu Job, Application, criteria và trạng thái tuyển dụng; NET sở hữu connection/follow/block và hidden people suggestions; FE sở hữu post/engagement/feed; MSG sở hữu transcript, receipts và handoff mode; AI sở hữu draft/result/knowledge; SRCH chỉ giữ chỉ mục; MED giữ byte/version/usage; NOT giữ inbox/delivery; GOV giữ case/decision/report projection.

Đóng tài khoản/trang và đổi quyền được kiểm qua owner. Kiểm quyền đồng bộ không tạo transaction toàn cục: request mới sau thu hồi phải bị chặn; xử lý request/stream đang chạy cần chốt semantics OI-03 và cơ chế fence tương ứng trước phát hành.

### **2.2 Dữ liệu và mã lỗi chung**

Các ID là opaque string không mang quyền. Timestamp lưu UTC phía server, frontend định dạng theo múi giờ người xem. Các limit “MB” giữ đúng giá trị SRS; cách đổi byte theo hệ thập phân hay nhị phân cần chốt trong SFS-OI-03 để client và server cùng kiểm. Không tự đặt thêm max length hoặc enum nghiệp vụ còn thiếu.

Command có khả năng gửi lại nhận idempotencyKey hoặc clientOperationId theo principal \+ action \+ resource. Cùng key và cùng payload trả kết quả đã lưu; cùng key khác payload trả conflict. Resource unique constraint vẫn bảo vệ khi client đổi key, ví dụ candidate/job hoặc canonical connection pair. Thao tác PUT/DELETE biểu diễn trạng thái đích; click toggle trên UI được chuyển thành trạng thái rõ ràng, tránh retry đảo ngược dữ liệu.

Update cạnh tranh dùng expectedVersion; response trả version mới. Lỗi logic gồm VALIDATION\_ERROR, UNAUTHENTICATED, FORBIDDEN hoặc RESOURCE\_UNAVAILABLE, STATE\_CONFLICT, DUPLICATE\_OPERATION, DEPENDENCY\_UNAVAILABLE và OPERATION\_PENDING. Đây là mã đề xuất. REST tương ứng 400, 401, 403/404, 409, 409, 503 và 202; cùng key cùng payload trả kết quả thành công cũ thay vì lỗi trùng. Lỗi quota có thể dùng 429\. Error response gồm code, message an toàn, fieldErrors, retryable và correlationId; không chứa stack trace hoặc dữ liệu ngoài quyền.

POST trả 201 khi resource đã commit, 202 khi chỉ tiếp nhận công việc bền vững; đọc thành công trả 200; command không body có thể trả 204\. Không dùng HTTP status để suy rằng email đã tới người nhận hoặc AI đã hoàn thành. REST/gRPC mapping chi tiết theo arc42 §8.8. Endpoint thực tế cần OpenAPI/Protobuf với required/type/enum trước code; SFS quy định ý nghĩa nghiệp vụ, không thay hợp đồng machine-readable.

### **2.3 Transaction và các tác vụ sau commit**

Mỗi owner chỉ ghi database của mình. Các invariant cần nguyên tử đặt trong một transaction local: Job và Application tại REC; VerificationRequest và verified flag tại ORG; canonical connection và trạng thái invitation tại NET. Không mở database transaction để giữ khóa trong suốt một cuộc gọi gRPC chậm. External facts được lấy trước; invariant local được kiểm lại dưới lock/version ở bước ghi. Điều kiện xuyên owner đòi hỏi tính chặt hơn phải dùng grant/fence hoặc saga được đặc tả, không gọi RPC rồi khẳng định nguyên tử toàn cục.

Domain state và outbox ghi cùng transaction. Relay phát ít nhất một lần; consumer SQL ghi inbox và projection cùng transaction rồi ACK. Consumer OpenSearch hoặc email provider dùng quy trình riêng vì không có atomicity chung. Event envelope đề xuất gồm eventId, eventType, schemaVersion, aggregateId, aggregateVersion, occurredAt, producer, correlationId, causationId, companyId nếu cần và payload tối thiểu. Không để CV, email challenge plaintext hoặc ghi chú nội bộ trên topic đọc rộng.

Kết quả timeout là chưa rõ, không mặc định rollback. Client/worker truy operation trước retry hoặc compensation. Version cũ không ghi đè state mới; tombstone ngăn replay làm sống dữ liệu đã xóa. Quota/rate limit nghiệp vụ chưa có con số xác nhận được quản lý bằng policy version, không lấy ví dụ SRS thành mặc định đã được duyệt.

### **2.4 Tiêu chí nghiệm thu áp dụng chung**

AC-C01: Với principal thiếu quyền hoặc sai tenant, khi gọi command/read thì không có thay đổi dữ liệu và không lộ content, count, snippet hoặc file ngoài quyền. AC-C02: Với command lặp cùng key/payload sau mất response, kết quả vẫn cùng resourceId và không có side effect nghiệp vụ thứ hai. AC-C03: Với expectedVersion cũ, update trả conflict và giữ phiên bản đã commit.

AC-C04: Khi broker dừng sau transaction, outbox còn pending và side effect được phục hồi sau broker hoạt động; domain resource không mất. AC-C05: Khi consumer chết trước/sau ACK, nhận lại event không tăng counter hoặc ghi history logic hai lần. AC-C06: Khi quyền bị thu hồi trước request mới, cache hoặc index cũ không cấp quyền. AC-C07: Log/trace không chứa token, OTP, CV, chat body, evidence hoặc internal note. AC-C08: Với job async, worker lỗi phải đưa task vào trạng thái có thể truy vết; không hiển thị completed trước ghi kết quả.

Các AC này là yêu cầu kiểm thử thiết kế, chưa được thực thi. Mỗi workflow bổ sung AC riêng bên dưới. Kiểm thử độc lập dùng stub đúng contract cho dependency; integration test sau đó phải kiểm lại bằng service thật, gồm các lỗi mà stub thường bỏ qua. NFR-E01 đến E20 trong arc42 §10 vẫn áp dụng; các ngưỡng p95/tải/retention đề xuất không trở thành cam kết đã đạt.

### **2.5 Hợp đồng tích hợp và pattern dùng theo điều kiện**

Bản 2.0 ngày 14 09 2026 bổ sung binding theo từng flow. Các mục P dưới đây là một phần của đặc tả: flow chỉ áp dụng ID được liệt kê và nhánh ghi rõ. Tên API/event tiếp tục là đề xuất ở phần Interface/Cộng tác; không tạo tên vendor API, enum hoặc timeout mới từ ví dụ. External component khác microservice nội bộ. PostgreSQL/telemetry là baseline chung; Keycloak/Azure Blob Storage/Email/Model chỉ được caller sở hữu adapter trực tiếp sử dụng.

P-ENTRY — Gateway và quyền truy cập. Tại biên REST/WSS, Envoy chuyển request với correlationId; service tự kiểm token issuer/audience/expiry và quyền đối tượng qua IAM/owner, không tin role/companyId từ payload. JWT kiểm bằng khóa đã tin cậy; issuer/JWKS route và lịch rotation cần chốt theo token issuer (TBD), không giả định mọi handler gọi Keycloak. RPC facts có deadline và workload identity; lỗi quyền là fail-closed. Không retry lệnh chưa có idempotency key. API Gateway không nằm trên gRPC/event nội bộ; chưa có BFF riêng trong baseline.

P-DB — Transaction local và observability. Đọc/ghi đúng database owner, DB role tối thiểu và connection pool hữu hạn; không cross-service SQL. Trong transaction ghi kiểm version/unique và lưu kết quả idempotency cùng thay đổi nghiệp vụ; rollback toàn phần nếu commit thất bại. Timeout commit là UNKNOWN: đọc operation bằng key trước quyết định retry. Không giữ lock khi gọi external I/O. Read timeout trả lỗi tạm thời, không biến thành không có dữ liệu. SQL timeout/pool budget TBD theo NFR. Mỗi interaction tạo span với dependency, operation, outcome, duration, attempt và traceId; export OTLP qua Collector với buffer hữu hạn, lỗi telemetry không rollback nghiệp vụ. Log không chứa OTP/token/CV/chat/evidence/email đầy đủ; business audit bắt buộc lưu trong DB, không thay bằng log best effort.

P-OUT — Transactional Outbox và Eventual Consistency. Tại commit nghiệp vụ ghi state và outbox(eventId, aggregateId, aggregateVersion, schemaVersion, correlationId, payload tối thiểu) trong cùng transaction PostgreSQL. Sau commit relay dùng RabbitMQ persistent publish, mandatory routing và publisher confirm; chỉ đánh dấu sent sau confirm và không có return. Timeout/mất ACK giữ pending vì có thể đã publish; gửi lại cùng eventId. Broker lỗi không rollback nghiệp vụ đã lưu. Queue retry/backoff theo §8.9 (5s/30s/2m, tối đa 5 lần là đề xuất cần chốt), DLQ có alert và replay cùng identity; không retry lỗi validation vĩnh viễn. Consumer SQL ghi inbox unique(consumer,eventId), state và outbox trong một transaction rồi ACK; duplicate là no-op. Không gán event mới nếu workflow chưa có contract trong phần Cộng tác; payload/routing còn SFS-OI-07.

P-IDP — Keycloak qua IAM adapter. IAM dùng OIDC cho login/reauth và Admin API cho provisioning/credential/lifecycle theo hợp đồng cần chốt. Gửi proof hoặc subject và thuộc tính tối thiểu theo thao tác; nhận subject/token hoặc kết quả quản trị, không đọc DB Keycloak. Credential chỉ đi qua TLS và không ghi log/outbox. Trước mutation external, IAM lưu operationId, action, payload hash không chứa mật khẩu, pending target và security fence cần thiết; gọi ngoài transaction; sau kết quả lưu mapping/security version và operation status. Timeout có thể đã đổi dữ liệu: đối soát subject/state trước retry, không lưu plaintext password để worker tự gửi lại. Nếu không thể xác minh credential change, giữ chặn phiên và yêu cầu reauth/reconciliation; không khẳng định thành công. OIDC login sai credential là lỗi vĩnh viễn không retry; transient đọc idempotent có bounded retry/circuit breaker. Deadline/retry budget và proof giữa adapter–IdP TBD. Workload Admin API chỉ có quyền realm cần thiết; OAuth liên kết cùng email phải có proof, không auto-merge.

P-EMAIL — NOT gửi Email Provider. Sau khi consume event/lệnh hợp lệ, NOT transaction ghi inbox, notification, delivery và dedup key; ACK sau commit. Worker kiểm preference/địa chỉ/mục đích hiện hành, ghi attempt trước gọi provider HTTPS đồng bộ trong worker; toàn workflow là async. Gửi recipient, template version và biến tối thiểu; nhận provider messageId/accepted hoặc lỗi. Lưu request identity, providerId, attempt/outcome/nextRetry sau gọi; accepted chưa có nghĩa delivered. Timeout là UNKNOWN: dùng provider idempotency/status nếu hợp đồng hỗ trợ, nếu không có thì đối soát theo khả năng provider và policy duplicate-risk TBD trước retry; không tuyên bố exactly once với ACS Email. 429/5xx áp backoff+jitter/budget/circuit breaker; địa chỉ/template sai không retry mù. Hết hạn challenge thì bỏ delivery cũ, người dùng yêu cầu challenge mới. Callback chỉ xử lý nếu signature/replay contract được chốt; cập nhật trạng thái idempotent, không cho event cũ hạ trạng thái. Email secrets dùng workload identity/config được cấp; không đưa OTP plaintext lên domain topic dùng chung. IAM vẫn consume challenge, NOT không xác minh email.

P-CACHE — Redis Cache Aside cho feed. Sau authorization sơ bộ, FE đọc candidate IDs/cursor theo viewer, policy/visibility version và feed version; hit vẫn hydrate và kiểm quyền current tại owner trước serialize. Miss tính từ nguồn/projection được phép rồi SET cache TTL+jitter; chỉ cache dữ liệu có thể dựng lại, không ghi quyền hay bản duy nhất của bài. Redis là sync, ngoài transaction DB. Timeout/circuit open: bypass với concurrency và DB budget hữu hạn, quá budget trả retryable error; không trả cached private payload chưa kiểm. Mutation commit trước, invalidation sau commit; mất invalidation được giới hạn bởi TTL và owner check. Singleflight chống stampede là tùy tải, không distributed lock cho invariant nghiệp vụ. TTL/key/pool/timeout là cấu hình TBD, quan sát hit/miss/lag/fallback/permission-filter.

P-SOCKET — Redis cho phân phối realtime. Sau MSG commit message/receipt/mode event, delivery worker nhận tác vụ có inbox/dedup và tra connection registry Redis bằng participant/session để xác định pod/connection; nhận routing metadata, không lấy transcript. Push tới kết nối còn quyền qua WSS; Pub/Sub wake-up nếu chọn chỉ là tín hiệu có thể mất. Redis gọi sync trong worker, delivery tổng thể async. Registry heartbeat/TTL, TTL và reconnect budget TBD; lỗi Redis không mất message hoặc rollback ACK persist. Client reconnect/resume theo DB sequence và dedup messageId/version; không suy delivered/read từ ACK RabbitMQ hoặc Redis. Chỉ thiết bị có quyền xác nhận receipt, không phát lại nội dung sau revoke. Ghi delivery attempt/sequence cần thiết trong MSG DB; connection metadata tạm ở Redis. Theo dõi active sockets, resume gap, routing failure, backlog và drop do quyền.

P-SEARCH — OpenSearch query và owner hydration. Sau validate query/filter/pageSize và scope, SRCH gọi OpenSearch sync với query đã chuẩn hóa, index alias và cursor, nhận candidate IDs, score/version. Không serialize snippet/count nhạy cảm trước owner authorization/hydration. PostgreSQL srch chỉ giữ checkpoint/cấu hình projection, không là dữ liệu chủ. Index timeout/unavailable: UC-JOB01 dùng fallback REC có giới hạn như SFS hiện có; nhánh gợi ý công ty có thể báo tạm không khả dụng và cho nhập text, không tự mở search công khai. Query timeout/circuit breaker/bounded retry cho read; budget/page cursor schema TBD. Không gửi token/CV/transcript vào index hay log query riêng tư. Credential index theo SRCH, TLS; quan sát index lag, rejected query, candidate/filter ratio và fallback.

P-INDEX — Index projection và idempotent rebuild. Worker SRCH consume event đã được owner cho phép index, đọc snapshot tối thiểu nếu cần và gửi upsert/delete OpenSearch với aggregateVersion, nhận item-level result. OpenSearch và PostgreSQL không có transaction chung: upsert/version-guard trước, chỉ ghi checkpoint/inbox và ACK sau thành công; crash sau index trước inbox thì replay no-op. Bulk một phần lỗi phải giữ lại từng item thất bại, không ACK cả batch. Delete giữ tombstone/version để event cũ không phục hồi dữ liệu. Transient retry/backoff/DLQ; mapping/schema sai dừng item và alert, không bỏ lỗi. Rebuild alias mới từ snapshot+watermark, catch up delta rồi đổi alias; snapshot contract/retention TBD. Không index email/CV riêng tư để phục vụ admin khi chưa có contract. Theo dõi watermark lag, tombstone, bulk errors và replay.

P-MODEL — AI task và model adapter. Sau guard principal/company/purpose và xác nhận input version, AI lưu task, input references/version/hash, model/prompt policy version và outbox trong PostgreSQL. Worker consume với inbox rồi lấy dữ liệu tối thiểu được phép, gọi model sync/stream trong worker ngoài transaction. Gửi nội dung đã giảm dữ liệu và schema output; nhận output, usage/provider requestId hoặc lỗi. Validate schema/căn cứ, kiểm input/mode version và quyền trước commit result; output không tự sửa CV/JD/stage. Lưu result/provenance/task status và outbox hoàn tất trong một transaction. Timeout/429/5xx retry bounded+jitter theo deadline task, circuit breaker và concurrency/cost budget; retry có thể tính phí lần nữa, chỉ dùng provider dedup nếu đã xác nhận. Hủy/late/stale result không overwrite. Không fallback bằng nhận xét AI bịa; trả pending/failed hoặc kết quả cũ được gắn version và còn quyền theo policy. Provider/model, timeout/cost/retention/region/consent TBD; feature xử lý dữ liệu thật chưa bật khi policy chưa duyệt. Secret chỉ tại AI adapter; prompt không phải instruction có quyền gọi tool, không log dữ liệu đầu vào.

P-EMBED — Embedding và pgvector. Chỉ khi nhánh retrieval/matching/ingestion đã được chọn: sau lấy nội dung được phép và chuẩn hóa/chunk, AI gọi embedding model local hoặc endpoint sync trong worker, gửi text tối thiểu và model version; nhận vector/dimension hoặc lỗi. Không mặc định embedding là một network service hay cùng vendor LLM. Validate dimension/model version, lưu vector cùng sourceId/sourceVersion/chunkId/tenant/purpose trong PostgreSQL ai (pgvector). Không trộn model khác version trong cùng index; query vector phải cùng model và lọc tenant/purpose trước retrieval, kiểm nguồn current trước dùng. Hash+version chống embedding trùng, unique job/chunk/model; worker retry idempotent, timeout không đánh dấu index ready. Chỉ publish knowledge ready sau tất cả chunk bắt buộc commit. Source delete/ACL change làm loại vector, tombstone chống replay; giữ vector cũ chỉ khi đúng quyền/version. Fallback matching theo quy tắc chỉ khi đã duyệt, nếu chưa thì unavailable/unknown. API/model/dimension/batch size/timeout/rebuild policy TBD; không gửi embedding ra SRCH công khai.

P-FILE — Private Object Storage và scan. MED transaction tạo upload session/object key/purpose/owner/expected size và trạng thái pending trước cấp user delegation SAS ngắn hạn chỉ cho blob tạm và quyền ghi cần thiết; SAS không thay kiểm giới hạn dung lượng tại MED; client upload byte trực tiếp theo grant, MED không coi callback client là bằng chứng READY. MED kiểm kích thước thực tế, loại nội dung, checksum và blob version bất biến tại storage trước khi nhận xử lý; file vượt giới hạn bị từ chối và dọn theo policy, không thành READY. Quarantine và outbox scan task được lưu cùng transaction. Worker gọi Azure Blob Storage GET theo version, scan ClamAV và parse trong sandbox có CPU/memory/deadline/egress limits; nhận clean/infected/error và metadata. Chỉ clean \+ parse hợp lệ mới transaction READY cùng outbox FileReady; infected là rejected, scan timeout là pending/retry rồi failed theo policy, không coi sạch. Provider call sync trong worker, scan workflow async. Retry cùng upload/task/version; timeout PUT tra object metadata trước cấp upload mới, không tự ghép object khác. Azure Blob Storage/scan timeout budget và byte convention TBD. Blob container private, quyền Entra Workload ID riêng MED, không anonymous access; signed grant không cấp GET hoặc quyền tài nguyên nghiệp vụ. Theo dõi upload mismatch, quarantine age, scan error/retry và file-state transitions.

P-READFILE — Download qua MED proxy. Sau nhận usageId/principal/purpose, MED đọc file state/version/hold và gọi owner AuthorizeFileRead sync; chỉ khi allow mới Azure Blob Storage GET version cụ thể và stream qua proxy. Request storage là key/version/range đã kiểm; nhận byte/metadata. Không gửi token người dùng tới Azure Blob Storage; không phát URL public. Owner/Storage timeout hoặc revoke không chuyển sang public URL; trước header trả lỗi tạm thời, giữa stream ngắt và client xin resume qua kiểm quyền mới. Bounded read retry chỉ trước byte hoặc range an toàn; không đổi file version khi resume. Audit quyền và usage, không lưu bản CV vào service gọi. Stream đang chạy sau revoke còn OI-03 cần semantics/fence rõ; không tuyên bố thu hồi bytes đã nhận. Không outbox cho mỗi chunk, không transaction giữ trong suốt stream.

P-USAGE — Reservation và compensation. MED giữ usage/reservation trong DB với domain owner, operationId, resourceId/purpose và fileVersion; ReserveUsage sync trả reservationId/state, lặp cùng key cùng resource là no-op. Domain commit reference và outbox rồi MED consume finalize có inbox; operation owner phải ở trạng thái ABORTED bền vững, đã chặn commit muộn, trước khi MED release idempotent; không release chỉ từ timeout hoặc NOT\_FOUND. Timeout chưa rõ domain commit: giữ reservation và hỏi owner GetApplicationUsageStatus hoặc contract tương ứng được chốt; không TTL-delete file còn có thể được tham chiếu. Saga/compensation nhỏ này không rollback cả DB bằng giao dịch phân tán. MED-X02 chỉ đọc/ghi metadata, không cần Azure Blob Storage byte I/O. Quan sát reservation age, orphan/unknown và conflict; quyền workload chỉ thao tác usage do mình sở hữu.

P-DELETEFILE — Cleanup storage có đối soát. Worker MED đọc usage ledger, retention/legal hold và policyVersion; chỉ sau kiểm không còn usage hợp lệ mới transaction đánh dấu deleting với target objectVersion và operation key. Azure Blob Storage DELETE version sync ngoài transaction; nhận accepted/not found hoặc lỗi; sau xác nhận lưu deleted/tombstone/audit. Timeout giữ deleting và đối soát version trước retry; not found cùng version là kết quả idempotent, không xóa toàn key chứa version mới. Backoff bounded khi transient, forbidden/config lỗi dừng alert; không claim xóa hoàn tất chỉ vì xóa metadata. Cần chốt atomic fence ngăn reserve mới trong deleting, blob retention/version-delete policy và grace window trước bật cleanup dữ liệu thật. Thao tác xóa không distributed lock Redis; DB guard ở MED bảo vệ admission, storage ngoài transaction.

P-URL — URL adapter và controlled egress. Chỉ khi người dùng gửi URL để kiểm an toàn hoặc nhập nguồn tri thức: sau validate schema/ownership, adapter kiểm scheme/hostname/IP và mọi redirect, chặn loopback/private/link-local/metadata endpoints, hạn chế response size/content type và timeout. Không tự fetch URL cảnh báo trong certificate/featured khi SRS chỉ cho lưu. Gửi URL đã kiểm cho safety adapter (ORG) hoặc fetch nội dung nguồn được cho phép (AI); nhận verdict/reason hoặc byte/text. Provider/transport và auth nếu có còn TBD. Timeout verdict ở ORG09 giữ CTA cũ, không coi URL an toàn; AI09 giữ source pending/failed, không kích hoạt knowledge mới. Bounded retry cho GET an toàn, circuit breaker theo host/provider; không retry URL độc. Lưu URL chuẩn hóa, source version/verdict/policy/timestamp; redaction query secrets, không log page content.

P-SAGA — Lifecycle nhiều owner. Coordinator lưu sagaId, step, resourceVersion, policyVersion, attempt, deadline và ACK; chặn quyền mới trước phát lệnh qua outbox. Mỗi participant inbox+local transaction+outbox ACK; lặp cùng saga/step không thực hiện lại side effect. Participant unavailable giữ pending và retry/reconcile, không báo complete trước đủ ACK. Compensation chỉ với hành động đảo được và còn policy cho phép; erasure không có rollback giả. Keycloak revoke riêng theo P-IDP, file xóa do MED theo P-DELETEFILE. Timeout/step deadline, retention và request in-flight semantics còn OI-03/10. Quan sát age/failed step/ACK gap; chỉ coordinator và owner có quyền lifecycle, không log lý do nhạy cảm trên topic chung.

## **2.6 Bộ tài liệu ba tầng và mẫu SFS thống nhất**

**Cập nhật 18 09 2026\.** arc42 2.2 là nguồn quyết định xuyên hệ thống; SFS 2.1 là nguồn workflow, invariant và acceptance criteria; file mới **Cross\_Service\_Contract\_Specification\_Aresa.docx** là tầng 3, quy định cách các service giao tiếp. Không tạo đường dẫn repository hoặc liên kết Drive khi artifact tương ứng chưa tồn tại.

Contract Spec dùng nhóm CT-IAM, CT-PRO, CT-ORG, CT-REC, CT-NET, CT-FE, CT-MSG, CT-SRCH, CT-AI, CT-NOT, CT-MED và CT-GOV. REST được hiện thực bằng OpenAPI; gRPC bằng Protobuf; sự kiện bằng AsyncAPI kèm JSON Schema. Khi có repository, các file máy đọc được đã review là nguồn chuẩn wire format; văn bản hiện tại chưa phải bằng chứng đã sinh client, chạy contract test hoặc tích hợp thành công.

Mỗi service phải có: mục đích và phần ngoài phạm vi; actor và quyền theo dữ liệu; ownership và bản sao; invariant; workflow đầy đủ đầu vào, tiền điều kiện, lỗi và hậu điều kiện; state machine; phụ thuộc đồng bộ/bất đồng bộ; AC Given–When–Then; giả định và nợ riêng. Thiết kế kỹ thuật gắn vào workflow tương ứng: transaction, constraint/index, operation status, timeout, retry và dữ liệu audit. Không coi danh sách CRUD là đủ mô tả nghiệp vụ.

## **2.7 Quy tắc cạnh tranh bắt buộc khi tích hợp**

**NET — chấp nhận và thu hồi.** Cả hai lệnh khóa/cập nhật có điều kiện trên cùng invitation còn PENDING. Accept ghi một canonical pair theo thứ tự userId, trạng thái invitation, hai phía quan hệ và outbox trong một transaction NET. Unique pair chống kết nối trùng; nếu materialize counter thì cập nhật trong cùng transaction theo thứ tự khóa ổn định. Withdraw thắng thì accept trả STATE\_CONFLICT, không tạo nửa kết nối.

**ORG — xác minh và quản trị.** Hai reviewer dùng expectedVersion trên cùng VerificationRequest; transaction giữ khóa Page, kiểm trạng thái page rồi ghi request terminal, verified flag, reviewer, audit và outbox. Mọi đường xóa/hạ quyền Super Admin hoặc thay đổi membership phải khóa cùng Page trước đếm lại người quản trị đủ điều kiện; không dùng hai phép đếm độc lập trên snapshot. Workflow đóng tài khoản IAM phải gọi guard ORG và dùng fence đã đặc tả, không suy an toàn từ event cập nhật quyền chậm.

**MSG — AI và người thật.** State machine canonical là BOT → HANDOFF\_PENDING → HUMAN; trả về BOT là một lần tăng modeVersion mới. CLOSED không nhận tin mới. Lệnh AI mang expectedModeVersion; MSG kiểm mode BOT và version trong transaction ghi message. Chuyển handoff commit trước việc tóm tắt/thông báo; AI về muộn bị loại ngay cả khi hội thoại đã quay lại BOT. Claim người hỗ trợ dùng compare-and-set để chỉ một người thắng.

**IAM — token và phiên.** Keycloak là nơi phát hành token OIDC và quản lý refresh-token rotation; IAM giữ mapping, session/securityVersion và operation kiểm soát lifecycle. Không triển khai thêm một bộ phát hành/refresh token song song hoặc sao chép credential hash. Thu hồi ở IAM chặn truy cập theo policy trước khi đối soát Keycloak; không tuyên bố revoke IdP đã xong chỉ từ một RPC timeout.

**Quyền và projection.** Cache/index chỉ cung cấp candidate ID, không là bằng chứng quyền. Owner hydrate và lọc trước trả content, count, snippet hoặc link. Owner unavailable thì fail-closed. Kiểm quyền trước RPC không tạo atomicity xuyên service: request mới sau thu hồi phải bị từ chối; cửa sổ của request/stream đã được cấp quyền trước đó phải chốt theo OI-03/SFS-OI-04. Nếu yêu cầu tuyệt đối không commit sau revoke, cần protocol fence phối hợp với owner và kiểm thử cạnh tranh; một lần recheck gần commit chưa chứng minh yêu cầu này.

**AC-X01.** Given invitation PENDING; When accept và withdraw chạy đồng thời; Then chỉ một chuyển trạng thái thắng và không có kết nối một phía.

**AC-X02.** Given hai reviewer đọc cùng version; When duyệt/từ chối đồng thời; Then chỉ một quyết định, một audit nghiệp vụ, verified flag khớp quyết định; retry không gửi hai thông báo logic.

**AC-X03.** Given page có hai Super Admin; When hai thao tác đồng thời định hạ quyền hai người; Then tối thiểu một lệnh bị từ chối và vẫn còn người quản trị đủ điều kiện. Test cả đường IAM closure.

**AC-X04.** Given AI đang sinh ở modeVersion n; When handoff rồi quay lại BOT ở n+2; Then kết quả n không được ghi vào transcript hoặc WSS.

**AC-X05.** Given quyền vừa bị thu hồi nhưng index/cache còn cũ; When request mới đọc/xuất tệp; Then không lộ dữ liệu. Khi dependency quyền lỗi, trả lỗi an toàn chứ không trả bản cache.

Các AC-X là mã kiểm thử thiết kế mới, không phải mã UC/FR gốc. Owner và QA phải nối chúng với test thực thi; trạng thái hiện tại là chưa chạy.

# **3 Danh mục service và workflow**

Các chương tiếp theo giữ primary owner theo arc42. NET vẫn chịu trách nhiệm UC-NET12/13 trong khi AI hỗ trợ xếp hạng. REC giữ UC-JOB06 HiddenJob; AI không sở hữu một bản preference trùng. PRO giữ UC-AI05 khi lưu CV; MSG giữ UC-JA11 và UC-AI11/12. GOV giữ báo cáo bài/trang, ORG giữ xác minh doanh nghiệp. Media và Notification có workflow hỗ trợ dù không có primary UC riêng trong bảng cũ.

4 IAM Identity and Access Service 15 UC hiện hành; thêm UC-ADM-04/05 tại §4.1

5 PRO Member Profile Service 17 UC và 1 workflow bổ sung

6 ORG Company Service 8 UC và 0 workflow bổ sung

7 REC Recruitment Service 17 UC và 2 workflow bổ sung

8 NET Professional Network Service 15 UC và 1 workflow bổ sung

9 FE Content and Feed Service 15 UC và 0 workflow bổ sung

10 MSG Messaging Service 14 UC và 0 workflow bổ sung

11 SRCH Search Service 1 UC và 2 workflow bổ sung

12 AI AI and Recommendation Service 8 UC và 0 workflow bổ sung

13 NOT Notification Service 0 UC và 3 workflow bổ sung

14 MED Media Service 0 UC và 4 workflow bổ sung

15 GOV Moderation and Reporting Service 9 UC hiện hành và 3 workflow hỗ trợ; thêm 7 UC-ADM tại §15.1

# **4 IAM Identity and Access Service**

**Phạm vi và ownership** Sở hữu tài khoản, mapping tới Keycloak, phiên, xác minh email, chấp thuận chính sách và trạng thái đóng/tạm ngưng. Một userId có thể mang nhiều vai trò; lựa chọn Tuyển dụng khi onboarding không tự cấp quyền trên bất kỳ doanh nghiệp nào.

**Dữ liệu sở hữu** Account, ExternalIdentity (Keycloak subject), Session, IdentityOperation, VerificationChallenge, PolicyAcceptance, OnboardingStatus, AccountClosureWorkflow; unique email chuẩn hóa và cặp provider/subject. IP và thông tin phiên chỉ phục vụ bảo mật có kiểm soát. Credential/hash thuộc DB Keycloak, không nằm trong iam adapter DB.

**Quy tắc xuyên workflow** OTP email 5 phút; reset mật khẩu 15 phút và dùng một lần. Reset thu hồi mọi phiên; đổi mật khẩu thu hồi các phiên khác. Khóa tạm theo UC-A02/A10; TTL access/refresh, diễn giải ngưỡng và thời gian lưu log là OI-09. Đăng xuất cục bộ khi mất mạng không chứng minh server đã thu hồi phiên.

**Làm rõ thành phần** Theo arc42 1.1, credential thuộc Keycloak; IAM giữ mapping và lifecycle. Không sao chép mật khẩu/hash IdP sang DB service khác. Provisioning hai datastore có operation đối soát.

**Owner vận hành dự kiến** Nhóm Identity sở hữu hợp đồng auth, migration và trực vận hành; cá nhân phụ trách TBD.

**Danh mục dependency theo arc42 5.9** PostgreSQL iam; Keycloak qua OIDC/Admin API; RabbitMQ. OAuth identity provider qua cấu hình federation của Keycloak; Captcha adapter chỉ khi chốt lựa chọn (TBD). Email qua NOT; hồ sơ qua PRO. IAM không gọi ACS Email hoặc Azure Blob Storage. Keycloak có DB riêng, IAM không truy bảng credential. Căn cứ: §3.1, §5.6, §8.9; UC-A01–A13

**Nghiệm thu chung** Áp dụng AC-C01 đến AC-C08 phù hợp thao tác, arc42 NFR-E05/E07/E08/E11/E13/E14/E19/E20; các NFR hiệu năng và AI theo loại workload ở arc42 §10. Trạng thái kiểm thử hiện tại: chưa thực thi.

## **4.1 SFS IAM ADM 04 và 05 Khóa và mở khóa tài khoản**

**Truy vết.** SFS-IAM-ADM-04 → UC-ADM-04 / FR-ADM-004; SFS-IAM-ADM-05 → UC-ADM-05 / FR-ADM-005. IAM là primary owner trạng thái truy cập, GOV là giao diện điều phối quyết định/audit. Contract CT-IAM/CT-GOV; không để GOV gọi Keycloak hoặc ghi database IAM.

**Đầu vào và quyền.** accountId, decisionId, desiredState, expectedVersion, operationId và lý do khóa tối đa 500 ký tự theo SRS; principal/workload phải có quyền quản trị đúng action. Hủy trên UI không tạo operation. IAM kiểm quyền ở thời điểm thực thi và từ chối phiên/version cũ.

**Workflow.** GOV ghi quyết định có operationId và trạng thái enforcement PENDING, rồi yêu cầu IAM. IAM ghi operation và access fence cùng audit/outbox trong transaction local; gọi Keycloak ngoài transaction; lưu kết quả đã đối soát. Với khóa, fence chặn request mới ngay cả khi disable/revoke ở IdP đang pending. Với mở khóa, không gỡ fence trước khi điều kiện IdP và policy đều hợp lệ. Timeout phải truy operation/state trước retry; trạng thái GOV chỉ thành APPLIED khi IAM xác nhận hoàn tất. PENDING/FAILED là trạng thái thực thi, không thay enum tài khoản SRS.

**Bất biến.** Unlock không khôi phục refresh token/session cũ đã revoke. Hai admin cùng sửa phải tranh expectedVersion; retry cùng operation không tạo thêm audit nghiệp vụ hoặc delivery logic. Mở khóa không tự khôi phục nội dung do owner khác đã gỡ. Thời hạn khóa, thứ tự sanctions, quyền thao tác chính mình và xử lý quản trị cuối cùng vẫn cần policy OI-08/09, không suy thêm từ tên màn hình.

**AC-ADM04.** Given tài khoản đang hoạt động và admin hợp lệ; When khóa và Keycloak timeout; Then IAM chặn truy cập mới, GOV hiển thị đang xử lý, retry không báo thành công trước đối soát. Given lý do 501 ký tự; Then từ chối trước mutation.

**AC-ADM05.** Given tài khoản đã khóa; When mở khóa thành công; Then có thể đăng nhập mới theo policy nhưng phiên cũ không dùng lại được. Given hai lệnh lock/unlock dùng cùng expectedVersion; Then chỉ một mutation thắng, lệnh còn lại nhận conflict và phải đọc lại trạng thái.

### **SFS-IAM-A01 Đăng ký tài khoản**

**Nguồn** UC-A01 • FR-AUTH-001 • SRS bảng UC-A01, khối B158 • arc42 §5. 1.1; §6.1

**Mục tiêu theo SRS** Cho phép người truy cập tạo một tài khoản mới trên hệ thống.

**Actor chính theo SRS** Khách chưa đăng nhập

**Tiền điều kiện theo SRS** PRE-01: Hệ thống đang hoạt động và cho phép đăng ký mới.

**Sự kiện kích hoạt theo SRS** Khách truy cập chọn chức năng Đăng ký trên giao diện.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị form đăng ký.  
 2\. Khách nhập các thông tin yêu cầu (Email, Mật khẩu, Tên).  
 3\. \<\<include\>\> UC-A08 (Chấp nhận điều khoản và chính sách) tại bước này trước khi xác nhận.  
 4\. Khách xác nhận tạo tài khoản.  
 5\. Hệ thống kiểm tra thông tin hợp lệ và tạo tài khoản trạng thái chờ xác thực.  
 6\. Hệ thống tạo phiên đăng nhập hạn chế.  
 7\. Chuyển sang tiến trình đăng nhập lần đầu.

**Luồng thay thế theo SRS** A1 — Tại bước 2, nếu khách chọn đăng ký qua OAuth2 thì lấy thông tin từ Provider; bỏ qua bước 5 (tạo mật khẩu); tiếp tục tại bước 6\.

**Luồng ngoại lệ theo SRS** E1 — Tại bước 5, nếu email đã tồn tại thì báo lỗi trùng lặp; yêu cầu nhập lại; tiếp tục tại bước 2\.  
 E2 — Tại bước 3, nếu UC-A08 thất bại (không đồng ý) thì hủy đăng ký; kết thúc.

**Dữ liệu và ràng buộc theo SRS** Email phải đúng định dạng, mật khẩu phải thỏa mãn độ phức tạp.

**Quy tắc nghiệp vụ theo SRS** BR-AUTH-01: Không cho phép đăng ký trùng email.

**Hậu điều kiện thành công theo SRS** Tài khoản được tạo, chờ xác minh hoặc thiết lập ban đầu.

**Hậu điều kiện thất bại / hủy theo SRS** Không có tài khoản nào được tạo.

**Quan hệ use-case theo SRS** \<\<include\>\> UC-A08 (được gọi tại bước 3).  
 \<\<extend\>\> UC-A07 (điểm mở rộng: sau bước 7; điều kiện: không phải luồng oauth2).

**Interface đề xuất** POST /auth/register

**Đầu vào và đầu ra** Email, mật khẩu, tên, policyVersion hoặc OAuth proof; trả accountId và restricted session.

**Transaction và trạng thái** Unique email; IAM lưu provisioning operation trước gọi IdP, chỉ chuyển Active khi IdP và mapping đã xác nhận; không có transaction chung với Keycloak.

**Cộng tác và side effect** IAM → IdP; NOT nhận lệnh gửi xác minh sau lưu; tiếp tục A07 và A09.

**Dependency trong flow** PostgreSQL iam; OTel Collector (telemetry best effort); Keycloak (nhánh credential/lifecycle; đọc session không gọi); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau validate email/Terms, lưu provisioning operation rồi gọi Keycloak tạo subject; chỉ mở quyền khi mapping, email và onboarding đủ. Lệnh xác minh sang NOT sau lưu; Email Provider chỉ được NOT gọi theo NOT-X01, không là dependency trực tiếp của register.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-IDP, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-IAM-A01-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-IAM-A01-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-IAM-A01-AC03: Hai đăng ký cùng email chỉ có một tài khoản; không đồng ý Terms không cấp tài khoản hoạt động; IdP timeout phải đối soát trước tạo lại.

**Điểm cần xác nhận** OI-09

### **SFS-IAM-A02 Đăng nhập**

**Nguồn** UC-A02 • FR-AUTH-002 • SRS bảng UC-A02, khối B161 • arc42 §5. 1.1; §6.1

**Mục tiêu theo SRS** Xác thực danh tính người dùng và cấp phiên làm việc.

**Actor chính theo SRS** Khách chưa đăng nhập

**Tiền điều kiện theo SRS** PRE-01: Tài khoản người dùng đã tồn tại trên hệ thống và không bị khóa vĩnh viễn.

**Sự kiện kích hoạt theo SRS** Khách truy cập chọn chức năng Đăng nhập và cung cấp thông tin xác thực.

**Luồng chính theo SRS** 1\. Hệ thống yêu cầu thông tin đăng nhập.  
 2\. Khách cung cấp Email và Mật khẩu (hoặc xác thực OAuth2).  
 3\. Hệ thống đối chiếu thông tin xác thực với cơ sở dữ liệu.  
 4\. \<\<include\>\> UC-A08 (Chấp nhận điều khoản và chính sách \- gọi nếu có chính sách mới cập nhật).  
 5\. Hệ thống tạo và trả về session token / cookie hợp lệ.  
 6\. Chuyển hướng người dùng vào trang chủ với vai trò Thành viên.

**Luồng thay thế theo SRS** A1 — Tại bước 2, đăng nhập qua OAuth2: Hệ thống chuyển hướng sang Provider, nhận token và xác thực; tiếp tục tại bước 5\.

**Luồng ngoại lệ theo SRS** E1 — Tại bước 3, nếu sai thông tin xác thực thì hệ thống từ chối đăng nhập, đếm số lần sai; tiếp tục tại bước 1\.  
 E2 — Tại bước 4, nếu UC-A08 thất bại thì hủy đăng nhập; kết thúc.

**Dữ liệu và ràng buộc theo SRS** Token cấp phát có thời hạn quy định (TTL).

**Quy tắc nghiệp vụ theo SRS** BR-AUTH-02: Sai mật khẩu quá 5 lần sẽ khóa tạm thời.

**Hậu điều kiện thành công theo SRS** Người dùng đăng nhập thành công, phiên bản web/app nhận token hợp lệ.

**Hậu điều kiện thất bại / hủy theo SRS** Người dùng vẫn ở trạng thái Khách chưa đăng nhập.

**Quan hệ use-case theo SRS** \<\<include\>\> UC-A08 (được gọi tại bước 4).  
 \<\<extend\>\> UC-A09 (điểm mở rộng: sau bước 3; điều kiện: đăng nhập lần đầu / chưa thiết lập).  
 \<\<extend\>\> UC-A10 (điểm mở rộng: sau khi E1 xảy ra; điều kiện: đạt ngưỡng thất bại).

**Interface đề xuất** POST /auth/login và OAuth callback

**Đầu vào và đầu ra** Thông tin xác thực; trả phiên và các bước còn thiếu, không trả full access khi onboarding hoặc Terms chưa đủ.

**Transaction và trạng thái** IAM/IdP quản lý credential, Session và bộ đếm thất bại; chỉ cấp phiên nghiệp vụ sau mọi guard.

**Cộng tác và side effect** IdP xác thực; PRO cung cấp trạng thái thiết lập qua A09; NOT nhận cảnh báo nếu có rủi ro.

**Dependency trong flow** PostgreSQL iam; OTel Collector (telemetry best effort); Keycloak (nhánh credential/lifecycle; đọc session không gọi). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Tại bước kiểm credential/reauth, IAM gọi Keycloak nhận identity/proof rồi kiểm lifecycle/cooldown; chỉ lưu session/proof khi allow. OAuth chỉ ở nhánh được cấu hình, provider cụ thể TBD; broker chỉ khi tạo cảnh báo bảo mật theo A12, không bắt buộc mọi login.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-IDP — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-IAM-A02-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-IAM-A02-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-IAM-A02-AC03: Sai mật khẩu không có phiên; OAuth hợp lệ nhưng thiếu Terms vẫn phải hoàn tất; tài khoản bị khóa không vượt qua bằng provider khác.

**Điểm cần xác nhận** OI-09

### **SFS-IAM-A03 Đặt lại mật khẩu**

**Nguồn** UC-A03 • FR-AUTH-003 • SRS bảng UC-A03, khối B165 • arc42 §5. 1.1; §6.1

**Mục tiêu theo SRS** Cho phép Khách tạo mật khẩu mới khi quên mật khẩu cũ.

**Actor chính theo SRS** Khách chưa đăng nhập

**Actor hỗ trợ theo SRS** Hệ thống bên ngoài

**Tiền điều kiện theo SRS** PRE-01: Tài khoản cần đặt lại tồn tại và được đăng ký bằng phương thức Email/Mật khẩu.

**Sự kiện kích hoạt theo SRS** Khách chọn chức năng 'Quên mật khẩu'.

**Luồng chính theo SRS** 1\. Khách nhập email cần khôi phục.  
 2\. Hệ thống tạo mã khôi phục (OTP/Link) có thời hạn.  
 3\. Hệ thống bên ngoài (Email service) gửi thư chứa mã khôi phục.  
 4\. Khách truy cập liên kết khôi phục và nhập mật khẩu mới.  
 5\. Hệ thống cập nhật mật khẩu mới vào cơ sở dữ liệu.  
 6\. Hệ thống hủy tất cả các phiên đăng nhập cũ (để bảo mật).

**Luồng ngoại lệ theo SRS** E1 — Tại bước 2, nếu email không tồn tại hoặc đăng ký qua OAuth2 thì hệ thống vẫn báo 'Đã gửi email' (để tránh rò rỉ thông tin) nhưng thực chất không gửi mã; kết thúc.  
 E2 — Tại bước 4, nếu mã khôi phục hết hạn hoặc sai thì báo lỗi; kết thúc.

**Dữ liệu và ràng buộc theo SRS** Mã khôi phục chỉ dùng 1 lần, hết hạn sau 15 phút.

**Quy tắc nghiệp vụ theo SRS** BR-AUTH-03: Mật khẩu mới không được trùng với mật khẩu gần nhất.

**Hậu điều kiện thành công theo SRS** Mật khẩu mới được thiết lập, các phiên cũ bị hủy.

**Hậu điều kiện thất bại / hủy theo SRS** Mật khẩu cũ giữ nguyên.

**Interface đề xuất** POST /auth/password-reset và /auth/password-reset/confirm

**Đầu vào và đầu ra** Email; sau đó challengeId, mã và mật khẩu mới; trả xác nhận trung tính khi yêu cầu reset.

**Transaction và trạng thái** Consume challenge một lần cùng operation đổi credential; chặn toàn bộ phiên cũ; phối hợp IdP theo operation bền vững.

**Cộng tác và side effect** NOT gửi link; IAM xác minh kết quả IdP và thu hồi session, lỗi provider phải đối soát.

**Dependency trong flow** PostgreSQL iam; OTel Collector (telemetry best effort); Keycloak (nhánh credential/lifecycle; đọc session không gọi); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Tại bước xác nhận proof/challenge, IAM lưu operation trước thay credential hoặc email ở Keycloak; consume proof gắn operation một lần, đối soát khi timeout. Thu hồi session/security fence thuộc IAM; chỉ sau trạng thái xác định mới phát thay đổi bảo mật tới NOT. Request OTP/reset dùng NOT-X01; lỗi email không đảo credential đã đổi.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-IDP, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-IAM-A03-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-IAM-A03-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-IAM-A03-AC03: Mã quá 15 phút hoặc dùng lại bị từ chối; email không tồn tại trả cùng thông báo; sau reset mọi phiên cũ mất hiệu lực.

**Điểm cần xác nhận** OI-09

### **SFS-IAM-A04 Đổi mật khẩu**

**Nguồn** UC-A04 • FR-AUTH-004 • SRS bảng UC-A04, khối B168 • arc42 §5. 1.1; §6.1

**Mục tiêu theo SRS** Cho phép Thành viên chủ động thay đổi mật khẩu khi đang đăng nhập.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Tài khoản hiện tại đăng ký bằng phương thức Email/Mật khẩu.  
 PRE-02: Đã đăng nhập vào hệ thống (không phải là Khách).

**Sự kiện kích hoạt theo SRS** Thành viên chọn 'Đổi mật khẩu' trong phần Cài đặt tài khoản.

**Luồng chính theo SRS** 1\. Thành viên yêu cầu đổi mật khẩu.  
 2\. \<\<include\>\> UC-A11 (Xác thực lại danh tính) được gọi trước khi nhập mật khẩu mới.  
 3\. Hệ thống yêu cầu nhập mật khẩu mới và xác nhận mật khẩu mới.  
 4\. Thành viên nhập và xác nhận.  
 5\. Hệ thống lưu mật khẩu mới và cập nhật trạng thái bảo mật.  
 6\. (Mở rộng) Hệ thống gọi thông báo thay đổi.

**Luồng ngoại lệ theo SRS** E1 — Tại bước 2, nếu UC-A11 thất bại thì từ chối đổi mật khẩu; kết thúc.  
 E2 — Tại bước 4, nếu mật khẩu mới không hợp lệ hoặc trùng mật khẩu cũ thì báo lỗi; yêu cầu nhập lại; tiếp tục tại bước 3\.

**Dữ liệu và ràng buộc theo SRS** Tuân thủ quy tắc độ phức tạp mật khẩu.

**Quy tắc nghiệp vụ theo SRS** BR-AUTH-04: Yêu cầu đăng nhập lại trên các thiết bị khác sau khi đổi mật khẩu.

**Hậu điều kiện thành công theo SRS** Mật khẩu được thay đổi.

**Hậu điều kiện thất bại / hủy theo SRS** Mật khẩu giữ nguyên.

**Quan hệ use-case theo SRS** \<\<include\>\> UC-A11 (được gọi tại bước 2; thất bại sẽ dừng quy trình).  
 \<\<extend\>\> UC-A12 (điểm mở rộng: sau bước 5; điều kiện: thay đổi mật khẩu thành công).

**Interface đề xuất** POST /me/password-change

**Đầu vào và đầu ra** Reauth proof, mật khẩu mới và xác nhận; trả kết quả thay đổi.

**Transaction và trạng thái** Kiểm proof đúng principal/action; IdP đổi credential, IAM cập nhật security version và thu hồi các phiên khác.

**Cộng tác và side effect** A11 trước thay đổi; A12 tạo lệnh cảnh báo cho NOT sau kết quả đã biết.

**Dependency trong flow** PostgreSQL iam; OTel Collector (telemetry best effort); Keycloak (nhánh credential/lifecycle; đọc session không gọi); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Tại bước xác nhận proof/challenge, IAM lưu operation trước thay credential hoặc email ở Keycloak; consume proof gắn operation một lần, đối soát khi timeout. Thu hồi session/security fence thuộc IAM; chỉ sau trạng thái xác định mới phát thay đổi bảo mật tới NOT. Request OTP/reset dùng NOT-X01; lỗi email không đảo credential đã đổi.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-IDP, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-IAM-A04-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-IAM-A04-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-IAM-A04-AC03: Proof sai không đổi mật khẩu; mật khẩu cũ không được dùng làm mới; phiên khác bị thu hồi và retry không đổi lần hai.

**Điểm cần xác nhận** OI-09

### **SFS-IAM-A05 Thay đổi email tài khoản**

**Nguồn** UC-A05 • FR-AUTH-005 • SRS bảng UC-A05, khối B171 • arc42 §5. 1.1; §6.1

**Mục tiêu theo SRS** Cho phép Thành viên cập nhật địa chỉ email dùng để đăng nhập.

**Actor chính theo SRS** Thành viên

**Actor hỗ trợ theo SRS** Hệ thống bên ngoài

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập vào hệ thống.

**Sự kiện kích hoạt theo SRS** Thành viên chọn 'Thay đổi Email' trong cài đặt.

**Luồng chính theo SRS** 1\. Thành viên yêu cầu đổi email.  
 2\. \<\<include\>\> UC-A11 (Xác thực lại danh tính).  
 3\. Hệ thống yêu cầu nhập địa chỉ email mới.  
 4\. Thành viên cung cấp email mới.  
 5\. Hệ thống gửi mã xác minh đến email mới.  
 6\. Thành viên nhập mã xác minh.  
 7\. Hệ thống cập nhật email chính.  
 8\. (Mở rộng) Gửi thông báo thay đổi.

**Luồng thay thế theo SRS** A1 — Tại bước 4, nếu email mới đã được sử dụng, báo lỗi và yêu cầu email khác.

**Luồng ngoại lệ theo SRS** E1 — Tại bước 2, nếu UC-A11 thất bại, từ chối thay đổi.  
 E2 — Tại bước 6, nếu mã xác minh hết hạn/sai, yêu cầu lấy lại mã hoặc hủy tác vụ.

**Dữ liệu và ràng buộc theo SRS** Email định dạng chuẩn RFC 5322\.

**Quy tắc nghiệp vụ theo SRS** BR-AUTH-05: Gửi thông báo cảnh báo về email cũ khi có sự thay đổi.

**Hậu điều kiện thành công theo SRS** Email mới được cập nhật, dùng để đăng nhập cho các phiên sau.

**Hậu điều kiện thất bại / hủy theo SRS** Email cũ giữ nguyên.

**Quan hệ use-case theo SRS** \<\<include\>\> UC-A11 (tại bước 2).  
 \<\<extend\>\> UC-A12 (điểm mở rộng: sau bước 7; điều kiện: email đã đổi).

**Interface đề xuất** POST /me/email-change và /me/email-change/confirm

**Đầu vào và đầu ra** Email mới, reauth proof; challengeId và OTP khi xác nhận; trả email hiện hành.

**Transaction và trạng thái** PendingEmail tách email hiện hành; unique email và consume challenge; thay đổi IdP cần operation/reconciliation; giữ địa chỉ cũ cho cảnh báo.

**Cộng tác và side effect** NOT gửi OTP và cảnh báo; không sửa email liên hệ PRO ngầm.

**Dependency trong flow** PostgreSQL iam; OTel Collector (telemetry best effort); Keycloak (nhánh credential/lifecycle; đọc session không gọi); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Tại bước xác nhận proof/challenge, IAM lưu operation trước thay credential hoặc email ở Keycloak; consume proof gắn operation một lần, đối soát khi timeout. Thu hồi session/security fence thuộc IAM; chỉ sau trạng thái xác định mới phát thay đổi bảo mật tới NOT. Request OTP/reset dùng NOT-X01; lỗi email không đảo credential đã đổi.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-IDP, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-IAM-A05-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-IAM-A05-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-IAM-A05-AC03: OTP sai giữ email cũ; hai tài khoản tranh cùng email chỉ một thắng; payload cảnh báo có địa chỉ cũ dù email hiện hành đã thay.

**Điểm cần xác nhận** OI-09

### **SFS-IAM-A06 Quản lý phiên / Đăng xuất**

**Nguồn** UC-A06 • FR-AUTH-006 • SRS bảng UC-A06, khối B175 • arc42 §5. 1.1; §6.1

**Mục tiêu theo SRS** Cho phép Thành viên đăng xuất khỏi thiết bị hiện tại hoặc hủy các phiên đăng nhập khác.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập vào hệ thống.

**Sự kiện kích hoạt theo SRS** Thành viên chọn 'Đăng xuất' hoặc 'Đăng xuất khỏi tất cả thiết bị'.

**Luồng chính theo SRS** 1\. Thành viên yêu cầu xem danh sách phiên hoạt động hoặc yêu cầu Đăng xuất.  
 2\. Hệ thống hiển thị các phiên (nếu xem) hoặc thực hiện hủy session token hiện tại.  
 3\. Nếu chọn Đăng xuất, hệ thống chuyển hướng về trang chủ/đăng nhập.

**Luồng thay thế theo SRS** A1 — Tại bước 2, nếu chọn 'Hủy một phiên khác', hệ thống thu hồi token của phiên đó mà không ảnh hưởng phiên hiện tại.  
 A2 — Tại bước 2, nếu chọn 'Đăng xuất khỏi tất cả', hệ thống thu hồi toàn bộ token của người dùng.

**Luồng ngoại lệ theo SRS** E1 — Nếu gặp sự cố mạng lúc gửi yêu cầu, hệ thống xóa token tại client (Local Storage) để ép đăng xuất cục bộ.

**Dữ liệu và ràng buộc theo SRS** Danh sách phiên hiển thị địa chỉ IP, trình duyệt, thời gian đăng nhập.

**Quy tắc nghiệp vụ theo SRS** BR-AUTH-06: Bắt buộc gọi API thu hồi Refresh Token trên server.

**Hậu điều kiện thành công theo SRS** Các phiên được chỉ định bị hủy, không thể sử dụng để truy cập hệ thống.

**Hậu điều kiện thất bại / hủy theo SRS** Phiên giữ nguyên trạng thái.

**Interface đề xuất** GET /me/sessions và DELETE /me/sessions/{id}; POST /auth/logout

**Đầu vào và đầu ra** SessionId hoặc phạm vi all; trả danh sách phiên hoặc xác nhận thu hồi.

**Transaction và trạng thái** IAM kiểm ownership session và đánh dấu revoked trước trả thành công; retry thu hồi là no-op.

**Cộng tác và side effect** Gateway và service kiểm trạng thái IAM; không gọi ngược các service từ ValidateSession.

**Dependency trong flow** PostgreSQL iam; OTel Collector (telemetry best effort); Keycloak (nhánh credential/lifecycle; đọc session không gọi). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Đọc session dùng DB IAM; chỉ nhánh revoke/logout mới đánh dấu revoked local trước gọi revoke Keycloak. IdP lỗi giữ chặn IAM và operation pending để đối soát; không cần email hoặc broker khi chỉ xem danh sách.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-IDP — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-IAM-A06-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-IAM-A06-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-IAM-A06-AC03: Không thu hồi phiên người khác; logout all làm mọi token cũ bị từ chối; mất mạng chỉ logout local phải hiển thị chưa xác nhận server.

**Điểm cần xác nhận** OI-09

### **SFS-IAM-A07 Xác minh email**

**Nguồn** UC-A07 • FR-AUTH-007 • SRS bảng UC-A07, khối B182 • arc42 §5. 1.1; §6.1

**Mục tiêu theo SRS** Xác nhận chủ sở hữu thực sự của địa chỉ email.

**Actor chính theo SRS** Hệ thống bên ngoài

**Tiền điều kiện theo SRS** PRE-01: Địa chỉ email cần xác minh chưa được kích hoạt.

**Sự kiện kích hoạt theo SRS** Hệ thống gọi chức năng này (được extend từ Đăng ký) để gửi OTP.

**Luồng chính theo SRS** 1\. Hệ thống sinh mã OTP hoặc Link xác minh.  
 2\. Hệ thống bên ngoài (Dịch vụ Email) nhận yêu cầu và gửi email.  
 3\. Khách truy cập email và nhập mã OTP (bao gồm 6 số) vào hệ thống.  
 4\. Hệ thống kiểm tra mã và đổi trạng thái email thành 'Đã xác minh'.

**Luồng thay thế theo SRS** A1 — Khách yêu cầu gửi lại mã xác minh ở bước 3, hệ thống sinh mã mới và quay lại bước 2\.

**Luồng ngoại lệ theo SRS** E1 — Tại bước 4, nếu mã sai hoặc quá hạn, báo lỗi và yêu cầu gửi lại.

**Dữ liệu và ràng buộc theo SRS** Mã xác minh có hiệu lực trong 5 phút.

**Quy tắc nghiệp vụ theo SRS** BR-AUTH-07: Giới hạn số lần gửi lại mã (VD: 3 lần/10 phút).

**Hậu điều kiện thành công theo SRS** Email được đánh dấu là đã xác minh.

**Hậu điều kiện thất bại / hủy theo SRS** Email chưa xác minh, tài khoản bị hạn chế.

**Quan hệ use-case theo SRS** Extends UC-A01.

**Interface đề xuất** POST /auth/email-challenges và /auth/email-challenges/confirm

**Đầu vào và đầu ra** Email pending, challengeId, OTP; trả verified hoặc mã lỗi an toàn.

**Transaction và trạng thái** Challenge gắn mục đích và email/version; consume một lần, mã gửi lại vô hiệu mã cũ theo policy đề xuất.

**Cộng tác và side effect** NOT chỉ vận chuyển; IAM quyết định verified, không tin callback giao email là xác minh.

**Dependency trong flow** PostgreSQL iam; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Nhánh gửi: lưu challenge hash, email version, purpose và hạn 5 phút; OTP 6 chữ số theo SRS hiện tại. Sau commit chuyển yêu cầu gửi có scope tới NOT-X01. Nhánh xác nhận: kiểm và consume challenge tại IAM, không gọi Email Provider hoặc dùng delivery callback làm verified. Đồng bộ verified claim sang Keycloak nếu cần còn TBD; chưa giả định Admin API trong bước consume.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-IAM-A07-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-IAM-A07-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-IAM-A07-AC03: OTP 5 phút hết hạn bị từ chối; email gửi thành công chưa làm verified; mã của email khác không dùng được.

**Điểm cần xác nhận** OI-09

### **SFS-IAM-A08 Chấp nhận điều khoản và chính sách**

**Nguồn** UC-A08 • FR-AUTH-008 • SRS bảng UC-A08, khối B186 • arc42 §5. 1.1; §6.1

**Mục tiêu theo SRS** Đảm bảo người dùng đồng ý với các thỏa thuận pháp lý của hệ thống.

**Actor chính theo SRS** Khách chưa đăng nhập

**Tiền điều kiện theo SRS** Không có.

**Sự kiện kích hoạt theo SRS** Hệ thống gọi chức năng này trong quá trình Đăng ký hoặc Đăng nhập (khi có chính sách mới).

**Luồng chính theo SRS** 1\. Hệ thống hiển thị nội dung Điều khoản dịch vụ và Chính sách bảo mật.  
 2\. Yêu cầu người dùng đánh dấu vào ô 'Tôi đồng ý' hoặc nhấn nút xác nhận.  
 3\. Người dùng thực hiện xác nhận.  
 4\. Hệ thống ghi nhận trạng thái đồng ý (kèm phiên bản chính sách và timestamp).

**Luồng ngoại lệ theo SRS** E1 — Người dùng từ chối đồng ý, hệ thống trả về thông báo lỗi hoặc hủy tiến trình gọi nó.

**Dữ liệu và ràng buộc theo SRS** Phải lưu log chứa ID người dùng, IP, timestamp và phiên bản Terms.

**Quy tắc nghiệp vụ theo SRS** BR-AUTH-08: Mọi tài khoản hoạt động phải có cờ đồng ý với phiên bản mới nhất.

**Hậu điều kiện thành công theo SRS** Trạng thái pháp lý của người dùng được cập nhật là 'Đã đồng ý'.

**Hậu điều kiện thất bại / hủy theo SRS** Không ghi nhận đồng ý.

**Quan hệ use-case theo SRS** Included by UC-A01, UC-A02.

**Interface đề xuất** GET /policies/current và POST /me/policy-acceptances

**Đầu vào và đầu ra** PolicyVersion và sự đồng ý rõ ràng; trả bản ghi acceptance.

**Transaction và trạng thái** Unique principal/policyVersion; lưu timestamp và IP theo SRS; chỉ chấp nhận phiên bản đang yêu cầu.

**Cộng tác và side effect** Được gọi bởi register/login; chưa có principal dùng registration operation rồi gắn khi tạo tài khoản.

**Dependency trong flow** PostgreSQL iam; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Chỉ đọc policy/lưu acceptance trong PostgreSQL IAM; không có external provider tham gia trực tiếp. OAuth không thay thế acceptance. Không thêm saga/outbox khi chưa có side effect được định nghĩa.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-IAM-A08-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-IAM-A08-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-IAM-A08-AC03: Từ chối không có acceptance; version cũ không mở quyền cho Terms mới; OAuth không bỏ qua guard.

**Điểm cần xác nhận** OI-09

### **SFS-IAM-A09 Thiết lập tài khoản ban đầu**

**Nguồn** UC-A09 • FR-AUTH-009 • SRS bảng UC-A09, khối B190 • arc42 §5. 1.1; §6.1

**Mục tiêu theo SRS** Thu thập thông tin cá nhân cơ bản để kích hoạt chức năng Thành viên.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Tài khoản mới tạo, chưa hoàn thiện hồ sơ cơ bản.

**Sự kiện kích hoạt theo SRS** Được kích hoạt khi người dùng lần đầu Đăng nhập (hoặc Đăng ký thành công).

**Luồng chính theo SRS** 1\. Hệ thống hiển thị wizard các bước thiết lập: Vai trò (Ứng viên/Tuyển dụng), Tên hiển thị, Ảnh đại diện.  
 2\. Thành viên điền thông tin và nhấn Lưu.  
 3\. Hệ thống cập nhật hồ sơ và đánh dấu hoàn thành thiết lập.

**Luồng thay thế theo SRS** A1 — Thành viên chọn 'Bỏ qua' ở một số bước không bắt buộc, hệ thống vẫn đánh dấu hoàn thành thiết lập tối thiểu.

**Luồng ngoại lệ theo SRS** E1 — Kết nối gián đoạn khi đang lưu, hệ thống bảo lưu thông tin đã nhập và yêu cầu thử lại.

**Dữ liệu và ràng buộc theo SRS** Chỉ áp dụng các trường dữ liệu bắt buộc (Tên, Loại tài khoản).

**Quy tắc nghiệp vụ theo SRS** BR-AUTH-09: Không cho phép truy cập tính năng khác nếu chưa hoàn thành thiết lập bắt buộc.

**Hậu điều kiện thành công theo SRS** Hồ sơ cơ bản được cập nhật, cờ 'Chưa thiết lập' bị gỡ.

**Hậu điều kiện thất bại / hủy theo SRS** Tài khoản vẫn ở trạng thái chờ thiết lập ban đầu.

**Quan hệ use-case theo SRS** Extends UC-A02 (điều kiện: đạt trạng thái chưa thiết lập ban đầu).

**Interface đề xuất** POST /me/onboarding

**Đầu vào và đầu ra** Tên, loại tài khoản và ảnh tùy chọn; trả trạng thái completed sau xác nhận dữ liệu bắt buộc.

**Transaction và trạng thái** PRO lưu hồ sơ bằng operationId; IAM chỉ gỡ hạn chế sau ACK PRO và kiểm email/Terms; retry khôi phục tiến độ.

**Cộng tác và side effect** IAM → PRO; PRO → MED nếu ảnh; chọn tuyển dụng không tạo PageMembership trong ORG.

**Dependency trong flow** PostgreSQL iam; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** IAM gọi PRO bằng operationId rồi lưu onboarding ACK; ảnh tùy chọn đi qua PRO/MED. Keycloak/Email/Azure Blob Storage không cần gọi trực tiếp ở bước hoàn tất onboarding; timeout PRO giữ restricted và đối soát cùng operation.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-IAM-A09-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-IAM-A09-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-IAM-A09-AC03: PRO timeout không có full access; retry không tạo hai Profile; bỏ ảnh vẫn hoàn tất khi trường bắt buộc hợp lệ.

**Điểm cần xác nhận** OI-09

### **SFS-IAM-A10 Xác minh bổ sung / Tạm hạn chế đăng nhập**

**Nguồn** UC-A10 • FR-AUTH-010 • SRS bảng UC-A10, khối B194 • arc42 §5. 1.1; §6.1

**Mục tiêu theo SRS** Bảo vệ tài khoản khi phát hiện dấu hiệu rủi ro (đăng nhập sai nhiều lần).

**Actor chính theo SRS** Khách chưa đăng nhập

**Tiền điều kiện theo SRS** Không có.

**Sự kiện kích hoạt theo SRS** Khách đăng nhập thất bại vượt quá ngưỡng an toàn (ví dụ: 5 lần) trong 3 phút.

**Luồng chính theo SRS** 1\. Hệ thống phát hiện ngưỡng đăng nhập thất bại bị vượt.  
 2\. Hệ thống chuyển tài khoản sang trạng thái tạm hạn chế đăng nhập (Lockout).  
 3\. Hệ thống hiển thị thông báo yêu cầu xác minh Captcha hoặc chờ hết thời gian phạt (Cooldown).  
 4\. Người dùng thực hiện xác minh Captcha hoặc chờ.  
 5\. Hệ thống gỡ hạn chế.

**Luồng thay thế theo SRS** A1 — Nếu tài khoản nghi ngờ bị tấn công, hệ thống gửi email cảnh báo bảo mật cho chủ tài khoản.

**Luồng ngoại lệ theo SRS** E1 — Người dùng nhập sai Captcha liên tục, khóa tài khoản tạm thời 15 phút.

**Dữ liệu và ràng buộc theo SRS** Thời gian Cooldown mặc định là 15 phút.

**Quy tắc nghiệp vụ theo SRS** BR-AUTH-10: Các lượt đăng nhập sai phải được lưu log (IP, thời gian).

**Hậu điều kiện thành công theo SRS** Tài khoản được mở khóa trạng thái đăng nhập.

**Hậu điều kiện thất bại / hủy theo SRS** Tài khoản tiếp tục bị tạm hạn chế.

**Quan hệ use-case theo SRS** Extends UC-A02 (điều kiện: đạt ngưỡng đăng nhập thất bại).

**Interface đề xuất** Handler EvaluateLoginRisk trong IAM

**Đầu vào và đầu ra** Principal hoặc khóa thử đăng nhập, IP, timestamp; trả allow, challenge hoặc cooldownUntil.

**Transaction và trạng thái** Bộ đếm/cooldown chống cập nhật mất; policyVersion ghi cùng quyết định; không công khai account existence.

**Cộng tác và side effect** Captcha adapter nếu được chọn; NOT nhận cảnh báo; IdP và IAM phải dùng cùng policy lockout.

**Dependency trong flow** PostgreSQL iam; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Đọc/ghi risk counter và cooldown ở IAM; chưa có căn cứ dùng Redis làm authority. Captcha adapter chỉ là nhánh TBD khi chốt provider/proof/timeout; không vượt guard khi adapter lỗi. Cảnh báo nếu có đi A12, không gọi Email Provider tại risk handler.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-IAM-A10-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-IAM-A10-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-IAM-A10-AC03: Các lần sai đồng thời không làm hụt ngưỡng; trước cooldownUntil không cấp phiên; không hard-code ví dụ 5 lần thành policy đã duyệt.

**Điểm cần xác nhận** OI-09

### **SFS-IAM-A11 Xác thực lại danh tính**

**Nguồn** UC-A11 • FR-AUTH-011 • SRS bảng UC-A11, khối B198 • arc42 §5. 1.1; §6.1

**Mục tiêu theo SRS** Yêu cầu Thành viên chứng minh lại danh tính trước khi thực hiện các hành động nhạy cảm.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập vào hệ thống.

**Sự kiện kích hoạt theo SRS** Hệ thống gọi chức năng này (được include từ UC-A04, UC-A05, UC-A13).

**Luồng chính theo SRS** 1\. Hệ thống yêu cầu Thành viên nhập mật khẩu hiện tại hoặc mã OTP.  
 2\. Thành viên cung cấp thông tin xác thực.  
 3\. Hệ thống kiểm tra.  
 4\. Thông tin xác thực đúng, hệ thống trả về kết quả Thành công cho Use Case gốc.

**Luồng thay thế theo SRS** A1 — Hệ thống kiểm tra thấy phiên đăng nhập vừa thực hiện xác thực trong vòng 5 phút qua, tự động trả về Thành công mà không cần hỏi lại.

**Luồng ngoại lệ theo SRS** E1 — Tại bước 3, sai mật khẩu/OTP, hệ thống báo lỗi và cho phép thử lại (tối đa 3 lần).  
 E2 — Thử sai quá 3 lần, hệ thống trả về kết quả Thất bại và hủy phiên đăng nhập hiện tại.

**Dữ liệu và ràng buộc theo SRS** Ghi log truy cập nhạy cảm.

**Quy tắc nghiệp vụ theo SRS** BR-AUTH-11: Yêu cầu xác thực lại cho mọi hành động thay đổi định danh hoặc xóa dữ liệu cá nhân.

**Hậu điều kiện thành công theo SRS** Danh tính được xác thực, Use Case gốc tiếp tục xử lý.

**Hậu điều kiện thất bại / hủy theo SRS** Xác thực thất bại, tiến trình Use Case gốc bị hủy.

**Quan hệ use-case theo SRS** Included by UC-A04, UC-A05, UC-A13.

**Interface đề xuất** POST /me/reauth

**Đầu vào và đầu ra** Credential hoặc OTP; trả proof giới hạn principal, action và thời hạn.

**Transaction và trạng thái** Ghi thời điểm xác thực và số lần sai; proof không đổi principal; vượt ngưỡng SRS thu hồi phiên hiện tại.

**Cộng tác và side effect** IAM/IdP xác thực; caller A04/A05/A13 kiểm proof lại trước hành động.

**Dependency trong flow** PostgreSQL iam; OTel Collector (telemetry best effort); Keycloak (nhánh credential/lifecycle; đọc session không gọi). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Tại bước kiểm credential/reauth, IAM gọi Keycloak nhận identity/proof rồi kiểm lifecycle/cooldown; chỉ lưu session/proof khi allow. OAuth chỉ ở nhánh được cấu hình, provider cụ thể TBD; broker chỉ khi tạo cảnh báo bảo mật theo A12, không bắt buộc mọi login.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-IDP — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-IAM-A11-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-IAM-A11-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-IAM-A11-AC03: Chứng thực gần trong 5 phút dùng theo policy; proof người khác bị từ chối; quá số lần sai chấm dứt phiên.

**Điểm cần xác nhận** OI-09

### **SFS-IAM-A12 Thông báo thay đổi tài khoản quan trọng**

**Nguồn** UC-A12 • FR-AUTH-012 • SRS bảng UC-A12, khối B202 • arc42 §5. 1.1; §6.1

**Mục tiêu theo SRS** Gửi cảnh báo kịp thời cho chủ tài khoản khi có thay đổi bảo mật.

**Actor chính theo SRS** Hệ thống bên ngoài

**Tiền điều kiện theo SRS** PRE-01: Tài khoản có thay đổi liên quan đến mật khẩu hoặc email.

**Sự kiện kích hoạt theo SRS** Hệ thống gọi chức năng này sau khi đổi mật khẩu/email thành công.

**Luồng chính theo SRS** 1\. Hệ thống sinh thông điệp cảnh báo bảo mật.  
 2\. Chuyển yêu cầu gửi tin đến Hệ thống bên ngoài (Email/SMS gateway).  
 3\. Hệ thống bên ngoài gửi tin nhắn đến địa chỉ liên lạc cũ và mới (nếu đổi email).  
 4\. Người dùng nhận được thông báo.

**Luồng ngoại lệ theo SRS** E1 — Dịch vụ gửi tin nhắn thất bại, hệ thống ghi log retry tự động.

**Dữ liệu và ràng buộc theo SRS** Nội dung cảnh báo bao gồm thời gian, IP và trình duyệt thực hiện thay đổi.

**Quy tắc nghiệp vụ theo SRS** BR-AUTH-12: Bắt buộc gửi cảnh báo về email/số điện thoại cũ trước khi thay thế.

**Hậu điều kiện thành công theo SRS** Thông báo bảo mật được gửi đi.

**Hậu điều kiện thất bại / hủy theo SRS** Thông báo không được gửi.

**Quan hệ use-case theo SRS** Extends UC-A04 (điều kiện: đổi mật khẩu thành công), UC-A05 (điều kiện: email đã đổi).

**Interface đề xuất** Handler AccountSecurityChanged → NOT

**Đầu vào và đầu ra** EventId, loại thay đổi, địa chỉ cũ/mới và metadata bảo mật; trả delivery operation.

**Transaction và trạng thái** IAM lưu outbox với thay đổi bảo mật; NOT ghi delivery riêng; gửi email không cùng transaction credential.

**Cộng tác và side effect** IAM → NOT → email provider; trạng thái gửi phải phân biệt queued, provider accepted và failed.

**Dependency trong flow** PostgreSQL iam; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Cùng commit thay đổi bảo mật ghi event/lệnh NOT với dedup key và recipient version. Relay gửi RabbitMQ; NOT-X01/02 mới dùng Email Provider. Không gửi OTP/nội dung credential lên domain topic rộng; trạng thái provider accepted thuộc NOT.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-IAM-A12-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-IAM-A12-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-IAM-A12-AC03: NOT lỗi không hoàn tác mật khẩu; retry không tạo thêm notification nội bộ; kiểm payload cảnh báo gửi về địa chỉ cũ.

**Điểm cần xác nhận** OI-09

### **SFS-IAM-A13 Tạm ngưng / Đóng tài khoản**

**Nguồn** UC-A13 • FR-AUTH-013 • SRS bảng UC-A13, khối B206 • arc42 §5. 1.1; §6.8

**Mục tiêu theo SRS** Cho phép Thành viên tự vô hiệu hóa tài khoản của mình.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập vào hệ thống.  
 PRE-02: Tài khoản không bị nợ phí hoặc vi phạm đang chờ xử lý.

**Sự kiện kích hoạt theo SRS** Thành viên chọn 'Đóng tài khoản' trong phần cài đặt.

**Luồng chính theo SRS** 1\. Thành viên yêu cầu Đóng/Tạm ngưng tài khoản.  
 2\. Hệ thống hiển thị cảnh báo về việc mất dữ liệu và yêu cầu chọn lý do.  
 3\. Thành viên xác nhận và chọn lý do.  
 4\. \<\<include\>\> UC-A11 (Xác thực lại danh tính) được gọi trước khi thực thi.  
 5\. Hệ thống đổi trạng thái tài khoản thành 'Tạm ngưng/Đóng', ẩn toàn bộ hồ sơ công khai.  
 6\. Hệ thống đăng xuất khỏi tất cả phiên và kết thúc.

**Luồng thay thế theo SRS** A1 — Nếu chọn 'Tạm ngưng', tài khoản có thể được tự động khôi phục nếu người dùng đăng nhập lại trong vòng 30 ngày.

**Luồng ngoại lệ theo SRS** E1 — Tại bước 4, nếu xác thực UC-A11 thất bại, từ chối đóng tài khoản.  
 E2 — Tài khoản đang quản trị trang Doanh nghiệp duy nhất, báo lỗi yêu cầu chuyển quyền sở hữu trước khi đóng.

**Dữ liệu và ràng buộc theo SRS** Dữ liệu người dùng sẽ được lưu trữ ẩn trong 30 ngày trước khi xóa vĩnh viễn.

**Quy tắc nghiệp vụ theo SRS** BR-AUTH-13: Khôi phục tài khoản trong 30 ngày bằng cách đăng nhập lại.

**Hậu điều kiện thành công theo SRS** Tài khoản bị đóng/ẩn, hồ sơ không còn truy cập được trên hệ thống.

**Hậu điều kiện thất bại / hủy theo SRS** Tài khoản vẫn hoạt động bình thường.

**Quan hệ use-case theo SRS** \<\<include\>\> UC-A11 (được gọi tại bước 4).

**Interface đề xuất** POST /me/account-closure và GET /me/account-closure/{id}

**Đầu vào và đầu ra** Mode, lý do, reauth proof; trả operationId và trạng thái tiến trình.

**Transaction và trạng thái** Saga IAM: guard GOV và ORG, fence quản trị cuối, revoke session, yêu cầu owners ẩn; chỉ complete khi đủ ACK; restore có version mới.

**Cộng tác và side effect** ORG bảo vệ last-admin; PRO/NET/FE/MSG/REC/AI/MED/SRCH xử lý lifecycle theo purpose và retention.

**Dependency trong flow** PostgreSQL iam; OTel Collector (telemetry best effort); Keycloak (nhánh credential/lifecycle; đọc session không gọi); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau proof và guard last-admin/GOV, IAM lưu lifecycle saga và revoke fence, gọi Keycloak revoke/disable ở bước credential, điều phối owner qua broker. Không trực tiếp xóa Azure Blob Storage/index/vector; MED/SRCH/AI thực hiện và ACK. Lỗi một owner không được trả xóa hoàn tất.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-IDP, P-OUT, P-SAGA — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-IAM-A13-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-IAM-A13-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-IAM-A13-AC03: Last-admin bị chặn trước khi đóng; event trùng không xóa hai lần; một owner lỗi giữ tiến trình pending; restore không khôi phục dữ liệu đã xóa hợp lệ.

**Điểm cần xác nhận** OI-04 OI-05 OI-10

# **5 PRO Member Profile Service**

**Phạm vi và ownership** Quản lý thông tin nghề nghiệp và từng trường quyền riêng tư, ảnh, kinh nghiệm, học vấn, kỹ năng, chứng chỉ, featured, trạng thái tìm việc. Email liên hệ là dữ liệu hồ sơ, khác email đăng nhập do IAM quản lý. PRO sở hữu tối đa một tham chiếu CV chính.

**Dữ liệu sở hữu** Profile, Experience, Education, Skill, Endorsement, Certificate, FeaturedReference, FieldVisibility, JobSeekingPreference, PrimaryCVReference, ProfileChangePreference; unique primary CV theo userId. Endorsement xuất phát BR-PRO-09 nhưng quy tắc chống lạm dụng còn OI-13.

**Quy tắc xuyên workflow** Một CV chính PDF/DOCX ≤5MB, chỉ chủ hồ sơ xem cho đến khi chủ động nộp. Ảnh đại diện ≤8MB; ảnh bìa ≤8MB; tối đa 50 kỹ năng và 10 mục nổi bật. Truy vấn của người khác và preview dùng cùng policy; không dùng cache cũ để vượt quyền mới.

**Owner vận hành dự kiến** Nhóm Profile sở hữu nghiệp vụ hồ sơ và quyền hiển thị; không sở hữu byte file hay credential.

**Danh mục dependency theo arc42 5.9** PostgreSQL pro; RabbitMQ. Chưa có provider bổ sung được chốt. Object/file qua MED; OTP qua IAM; organization suggestions qua SRCH. Không gọi Azure Blob Storage, OpenSearch hoặc Email Provider trực tiếp. Căn cứ: §5.6–5.8; UC-PRO-01–15, UC-A09/AI05/ORG03

**Nghiệm thu chung** Áp dụng AC-C01 đến AC-C08 phù hợp thao tác, arc42 NFR-E05/E07/E08/E11/E13/E14/E19/E20; các NFR hiệu năng và AI theo loại workload ở arc42 §10. Trạng thái kiểm thử hiện tại: chưa thực thi.

### **SFS-PRO-AI05 Xem lại, chỉnh sửa và lưu phiên bản CV từ đề xuất**

**Nguồn** UC-AI05 • FR-AI-005 • SRS bảng UC-AI05, khối B223 • arc42 §5. 1.2; §6.7

**Mục tiêu theo SRS** Cho phép ứng viên kiểm soát bản CV cuối cùng trước khi lưu.

**Actor chính theo SRS** Ứng viên

**Tiền điều kiện theo SRS** PRE-01: Ứng viên đang ở màn hình xem bản nháp đề xuất CV (từ UC-AI02 hoặc UC-AI01).

**Sự kiện kích hoạt theo SRS** Ứng viên thao tác trên bản nháp (Chỉnh sửa / Lưu / Hủy).

**Luồng chính theo SRS** 1\. Hệ thống hiển thị bản nháp CV dạng văn bản có thể chỉnh sửa, highlight các điểm AI thay đổi.  
 2\. Ứng viên xem xét, chỉnh sửa thủ công các nội dung nếu cần.  
 3\. Ứng viên nhấn 'Lưu thành CV mới' hoặc 'Cập nhật CV hiện tại'.  
 4\. Hệ thống lưu trữ phiên bản CV.  
 5\. Hệ thống thông báo thành công.

**Luồng thay thế theo SRS** A1 — Ứng viên nhấn 'Bỏ qua đề xuất', hệ thống đóng màn hình và không lưu bất cứ thay đổi nào.

**Luồng ngoại lệ theo SRS** E1 — Mất kết nối khi đang lưu, hệ thống tự động lưu nháp cục bộ (local storage) và báo lỗi mạng.

**Dữ liệu và ràng buộc theo SRS** Hỗ trợ định dạng Rich Text.

**Quy tắc nghiệp vụ theo SRS** BR-AI-06: Luôn giữ phiên bản CV gốc trừ khi ứng viên chủ động chọn ghi đè.

**Hậu điều kiện thành công theo SRS** Một bản CV mới hoặc được cập nhật được lưu thành công, bản CV gốc không bị mất (nếu lưu mới).

**Hậu điều kiện thất bại / hủy theo SRS** Bản CV gốc giữ nguyên trạng thái cũ.

**Interface đề xuất** PATCH /ai/cv-drafts/{id}; POST /me/cv/from-draft

**Đầu vào và đầu ra** DraftId/version, nội dung đã sửa, action và expectedPrimaryVersion; trả primary reference hoặc draft export theo policy.

**Transaction và trạng thái** PRO là owner lưu CV chính; AI lưu draft; tạo file MED READY rồi swap primary bằng version; không tạo primary thứ hai.

**Cộng tác và side effect** PRO → AI lấy draft đã được chủ sở hữu duyệt; MED tạo usage; bước xuất/lưu mới còn OI-01.

**Dependency trong flow** PostgreSQL pro; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Chỉ nhánh có file mới gọi MED để xác nhận READY và reserve usage trước swap reference trong PRO. Byte upload/scan/download nằm MED-X01/03; PRO không gọi Azure Blob Storage/ClamAV. Commit reference/version và outbox rồi finalize usage/release cũ. Nhánh text/link không cần storage; lưu draft AI05 lấy bản đã được người dùng duyệt, không gọi LLM lần nữa.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-USAGE, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-PRO-AI05-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-PRO-AI05-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-PRO-AI05-AC03: Hủy giữ CV gốc; AI không tự gọi lưu bằng danh tính bot; primary bị thay trong lúc sửa draft phải báo conflict.

**Điểm cần xác nhận** OI-01 OI-10

### **SFS-PRO-ORG03 Xem liên kết thành viên với doanh nghiệp**

**Nguồn** UC-ORG03 • FR-ORG-009 • SRS bảng UC-ORG03, khối B254 • arc42 §5. 1.2; §5. 2.2

**Mục tiêu theo SRS** Hiển thị danh sách các nhân sự/thành viên đang khai báo làm việc tại doanh nghiệp này.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Trang doanh nghiệp tồn tại và ở trạng thái công khai.

**Sự kiện kích hoạt theo SRS** Người dùng bấm vào tab 'Nhân viên' hoặc nút 'Xem tất cả nhân viên' trên trang doanh nghiệp.

**Luồng chính theo SRS** 1\. Hệ thống truy vấn danh sách thành viên có hồ sơ làm việc liên kết đến doanh nghiệp này.  
 2\. Hệ thống áp dụng phân trang và lọc dữ liệu (nếu có).  
 3\. Hệ thống hiển thị danh sách các thành viên, kèm thông tin vị trí làm việc.  
 4\. Người dùng cuộn hoặc chuyển trang để xem thêm.

**Luồng ngoại lệ theo SRS** E1 — Không có thành viên nào liên kết, hiển thị 'Chưa có nhân viên nào khai báo làm việc tại đây'.

**Dữ liệu và ràng buộc theo SRS** Hiển thị theo phân trang, không quá 50 người/trang.

**Quy tắc nghiệp vụ theo SRS** BR-ORG-03: Chỉ hiển thị những thành viên có liên kết kinh nghiệm làm việc 'Hiện tại' với doanh nghiệp.

**Hậu điều kiện thành công theo SRS** Danh sách nhân viên được hiển thị hợp lệ.

**Hậu điều kiện thất bại / hủy theo SRS** Không hiển thị danh sách.

**Interface đề xuất** GET /companies/{id}/members do PRO phục vụ

**Đầu vào và đầu ra** CompanyId, cursor, pageSize≤50; trả hồ sơ có current experience và được phép hiển thị.

**Transaction và trạng thái** PRO truy vấn Experience current trong DB của mình, lọc quyền trước tổng số/DTO.

**Cộng tác và side effect** ORG kiểm trang active; NET hỗ trợ quyền từng hồ sơ; routing không thay ownership PRO.

**Dependency trong flow** PostgreSQL pro; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Đọc DB PRO rồi lọc DTO theo quyền; chỉ khi có ảnh/CV được phép mới trả reference hoặc đi MED-X03. External provider không tham gia trực tiếp; không gọi Azure Blob Storage hay email để hiển thị profile. Preview dùng policy mô phỏng, không cấp quyền mới.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-PRO-ORG03-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-PRO-ORG03-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-PRO-ORG03-AC03: Nhân viên cũ không có trong danh sách; hơn 50 bị giới hạn; profile ẩn không lộ qua count hay vị trí.

**Điểm cần xác nhận** OI-03

### **SFS-PRO-PRO-01 Xem hồ sơ nghề nghiệp**

**Nguồn** UC-PRO-01 • FR-PRO-001 • SRS bảng UC-PRO-01, khối B281 • arc42 §5. 1.2; §8.2/4

**Mục tiêu theo SRS** Cho phép xem thông tin nghề nghiệp công khai của một thành viên, bao gồm kinh nghiệm, học vấn, kỹ năng và các mục nổi bật.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Hồ sơ được truy cập tồn tại và ở trạng thái công khai (hoặc người xem có quyền truy cập).

**Sự kiện kích hoạt theo SRS** Người dùng nhấn vào tên hoặc ảnh đại diện của một thành viên.

**Luồng chính theo SRS** 1\. Hệ thống xác định quyền truy cập của người xem (mức hiển thị do chủ hồ sơ thiết lập).  
 2\. Hệ thống tải và hiển thị thông tin hồ sơ theo quyền: ảnh đại diện, tiêu đề, thông tin liên hệ, kinh nghiệm, học vấn, kỹ năng, chứng chỉ, nội dung nổi bật.  
 3\. Hệ thống ghi nhận lượt xem (nếu chủ hồ sơ bật tính năng thông báo xem).

**Luồng thay thế theo SRS** A1 — Người xem là khách chưa đăng nhập: chỉ hiển thị thông tin công khai cơ bản, ẩn chi tiết liên hệ và các phần hạn chế.

**Luồng ngoại lệ theo SRS** E1 — Hồ sơ bị ẩn hoặc tài khoản bị tạm ngưng: hiển thị trang thông báo "Hồ sơ không khả dụng".

**Dữ liệu và ràng buộc theo SRS** Quyền xem phụ thuộc vào thiết lập của UC-PRO-11.

**Quy tắc nghiệp vụ theo SRS** BR-PRO-01: Thông tin liên hệ chỉ hiển thị đối với kết nối cấp 1 hoặc khi chủ hồ sơ cấp phép công khai.  
 BR-PRO-02: Lượt xem hồ sơ không được ghi nhận nếu người xem bật chế độ riêng tư.

**Hậu điều kiện thành công theo SRS** Hồ sơ được hiển thị đúng theo cấu hình quyền của chủ hồ sơ.

**Hậu điều kiện thất bại / hủy theo SRS** Không hiển thị nội dung, thông báo lỗi phù hợp.

**Interface đề xuất** GET /profiles/{userId}

**Đầu vào và đầu ra** TargetId, principal hoặc guest; trả DTO đã lọc từng trường.

**Transaction và trạng thái** Đọc Profile và visibility hiện hành; chỉ ghi view activity khi policy cho phép; không sửa hồ sơ.

**Cộng tác và side effect** NET cung cấp quan hệ, IAM trạng thái; MED cấp ảnh theo policy. Mode xem riêng tư chưa có workflow hoàn chỉnh.

**Dependency trong flow** PostgreSQL pro; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Đọc DB PRO rồi lọc DTO theo quyền; chỉ khi có ảnh/CV được phép mới trả reference hoặc đi MED-X03. External provider không tham gia trực tiếp; không gọi Azure Blob Storage hay email để hiển thị profile. Preview dùng policy mô phỏng, không cấp quyền mới.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-PRO-PRO-01-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-PRO-PRO-01-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-PRO-PRO-01-AC03: Người lạ không thấy contact hạn chế; profile suspended không khả dụng; private viewer không tạo lượt xem.

**Điểm cần xác nhận** OI-03 OI-13

### **SFS-PRO-PRO-02 Cập nhật thông tin cá nhân và liên hệ**

**Nguồn** UC-PRO-02 • FR-PRO-002 • SRS bảng UC-PRO-02, khối B284 • arc42 §5. 1.2; §8.2/4

**Mục tiêu theo SRS** Chỉnh sửa họ tên, tiêu đề nghề nghiệp, địa điểm, thông tin liên hệ và các trường cơ bản.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập và đang xem hồ sơ của chính mình.

**Sự kiện kích hoạt theo SRS** Thành viên bấm vào biểu tượng chỉnh sửa (bút chì) tại phần thông tin cá nhân.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị form chỉnh sửa với dữ liệu hiện tại.  
 2\. Thành viên cập nhật các trường: Họ tên, Tiêu đề nghề nghiệp, Địa điểm hiện tại, Email, Số điện thoại, Website cá nhân.  
 3\. Thành viên lưu thay đổi.  
 4\. Hệ thống kiểm tra dữ liệu hợp lệ.  
 5\. Hệ thống cập nhật vào cơ sở dữ liệu và đồng bộ hiển thị ngay lập tức.

**Luồng ngoại lệ theo SRS** E1 — Trường bắt buộc (họ tên) bị để trống: hệ thống không cho lưu và hiển thị thông báo lỗi.

**Dữ liệu và ràng buộc theo SRS** Họ tên tối đa 100 ký tự. Tiêu đề nghề nghiệp tối đa 220 ký tự.

**Quy tắc nghiệp vụ theo SRS** BR-PRO-03: Thay đổi email liên hệ yêu cầu xác minh OTP trước khi lưu.

**Hậu điều kiện thành công theo SRS** Thông tin cá nhân được cập nhật và đồng bộ trên tất cả nơi hiển thị.

**Hậu điều kiện thất bại / hủy theo SRS** Thông tin giữ nguyên trạng thái cũ.

**Interface đề xuất** PATCH /me/profile

**Đầu vào và đầu ra** Tên, headline, location, contact, expectedVersion; email liên hệ cần challenge proof.

**Transaction và trạng thái** Cập nhật Profile có version; proof OTP ràng buộc email mới, dùng một lần; event không chứa contact riêng tư.

**Cộng tác và side effect** IAM cấp proof OTP liên hệ; PRO không đổi email login. FE nhận activity chỉ khi preference bật.

**Dependency trong flow** PostgreSQL pro; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau validate và RPC facts cần thiết, PRO commit Profile/child/preference và version, phát ProfileChanged theo hợp đồng đã nêu; public activity chỉ khi preference cho phép. Không gọi provider: OTP qua IAM, gợi ý qua SRCH, quyền tổ chức qua ORG. Index/AI cập nhật async không đổi response đã commit.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-PRO-PRO-02-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-PRO-PRO-02-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-PRO-PRO-02-AC03: Tên rỗng hoặc dài hơn 100 ký tự bị chặn; headline hơn 220 bị chặn; email chưa verified không lưu; stale version không ghi đè.

**Điểm cần xác nhận** OI-03

### **SFS-PRO-PRO-03 Quản lý ảnh đại diện**

**Nguồn** UC-PRO-03 • FR-PRO-003 • SRS bảng UC-PRO-03, khối B287 • arc42 §5. 1.2; §8.2/4

**Mục tiêu theo SRS** Tải lên, cắt và cập nhật ảnh đại diện hiển thị trên hồ sơ.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập.

**Sự kiện kích hoạt theo SRS** Thành viên bấm vào ảnh đại diện và chọn "Thay đổi ảnh".

**Luồng chính theo SRS** 1\. Hệ thống mở giao diện tải ảnh lên.  
 2\. Thành viên chọn tệp ảnh từ thiết bị.  
 3\. Hệ thống hiển thị công cụ cắt ảnh (crop).  
 4\. Thành viên điều chỉnh vùng cắt và xác nhận.  
 5\. Hệ thống lưu và cập nhật ảnh đại diện mới.

**Luồng thay thế theo SRS** A1 — Thành viên chọn "Xóa ảnh đại diện": hệ thống đặt lại ảnh về mặc định (placeholder).

**Luồng ngoại lệ theo SRS** E1 — Tệp ảnh vượt dung lượng hoặc sai định dạng: hệ thống báo lỗi và yêu cầu chọn lại.  
 E2 — Ảnh bị phát hiện vi phạm chính sách nội dung: hệ thống từ chối và thông báo.

**Dữ liệu và ràng buộc theo SRS** Tối đa 8MB, định dạng JPG/PNG/GIF (không động). Kích thước hiển thị được crop thành hình vuông.

**Quy tắc nghiệp vụ theo SRS** BR-PRO-04: Ảnh đại diện không được phép là hình ảnh nhạy cảm hoặc thương hiệu bên thứ ba.

**Hậu điều kiện thành công theo SRS** Ảnh đại diện mới được hiển thị trên hồ sơ và tất cả nơi dùng ảnh đại diện.

**Hậu điều kiện thất bại / hủy theo SRS** Ảnh đại diện giữ nguyên.

**Interface đề xuất** PUT hoặc DELETE /me/profile/avatar

**Đầu vào và đầu ra** FileId READY và crop; trả avatar reference/version hoặc placeholder.

**Transaction và trạng thái** Đổi reference sau MED xác nhận usage; release ảnh cũ sau commit; không làm mất ảnh cũ khi scan lỗi.

**Cộng tác và side effect** MED kiểm ảnh 8MB, JPG/PNG/GIF tĩnh và crop; GOV kiểm policy nội dung.

**Dependency trong flow** PostgreSQL pro; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Chỉ nhánh có file mới gọi MED để xác nhận READY và reserve usage trước swap reference trong PRO. Byte upload/scan/download nằm MED-X01/03; PRO không gọi Azure Blob Storage/ClamAV. Commit reference/version và outbox rồi finalize usage/release cũ. Nhánh text/link không cần storage; lưu draft AI05 lấy bản đã được người dùng duyệt, không gọi LLM lần nữa.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-USAGE, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-PRO-PRO-03-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-PRO-PRO-03-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-PRO-PRO-03-AC03: GIF động và file quá 8MB bị chặn; policy từ chối giữ ảnh cũ; xóa đưa về placeholder.

**Điểm cần xác nhận** OI-08

### **SFS-PRO-PRO-04 Quản lý ảnh bìa**

**Nguồn** UC-PRO-04 • FR-PRO-004 • SRS bảng UC-PRO-04, khối B290 • arc42 §5. 1.2; §8.2/4

**Mục tiêu theo SRS** Tải lên và cập nhật ảnh bìa (background banner) hiển thị phía trên hồ sơ.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập.

**Sự kiện kích hoạt theo SRS** Thành viên bấm biểu tượng chỉnh sửa trên vùng ảnh bìa.

**Luồng chính theo SRS** 1\. Hệ thống mở giao diện tải ảnh bìa lên.  
 2\. Thành viên chọn ảnh từ thiết bị hoặc thư viện ảnh gợi ý của hệ thống.  
 3\. Hệ thống hiển thị xem trước (preview) ảnh bìa.  
 4\. Thành viên xác nhận.  
 5\. Hệ thống lưu ảnh bìa mới và hiển thị.

**Luồng thay thế theo SRS** A1 — Thành viên chọn "Xóa ảnh bìa": hệ thống đặt lại về ảnh bìa mặc định.

**Luồng ngoại lệ theo SRS** E1 — Tệp ảnh vượt dung lượng: hệ thống báo lỗi.

**Dữ liệu và ràng buộc theo SRS** Tối đa 8MB, định dạng JPG/PNG. Tỷ lệ hiển thị tối ưu 4:1.

**Quy tắc nghiệp vụ theo SRS** BR-PRO-05: Hệ thống cung cấp bộ ảnh bìa mặc định theo ngành nghề để thành viên lựa chọn.

**Hậu điều kiện thành công theo SRS** Ảnh bìa mới được cập nhật.

**Hậu điều kiện thất bại / hủy theo SRS** Ảnh bìa giữ nguyên.

**Interface đề xuất** PUT hoặc DELETE /me/profile/cover

**Đầu vào và đầu ra** FileId READY hoặc defaultAssetId; trả cover reference/version.

**Transaction và trạng thái** Đổi một reference bằng expectedVersion; chỉ release usage cũ sau commit.

**Cộng tác và side effect** MED xử lý JPG/PNG 8MB; thư viện ảnh ngành nghề cần catalogue được duyệt.

**Dependency trong flow** PostgreSQL pro; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Chỉ nhánh có file mới gọi MED để xác nhận READY và reserve usage trước swap reference trong PRO. Byte upload/scan/download nằm MED-X01/03; PRO không gọi Azure Blob Storage/ClamAV. Commit reference/version và outbox rồi finalize usage/release cũ. Nhánh text/link không cần storage; lưu draft AI05 lấy bản đã được người dùng duyệt, không gọi LLM lần nữa.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-USAGE, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-PRO-PRO-04-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-PRO-PRO-04-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-PRO-PRO-04-AC03: Ảnh quá 8MB giữ cover cũ; xóa dùng default; lựa chọn thư viện không tạo upload mới.

**Điểm cần xác nhận** OI-08

### **SFS-PRO-PRO-05 Quản lý kinh nghiệm làm việc**

**Nguồn** UC-PRO-05 • FR-PRO-005 • SRS bảng UC-PRO-05, khối B293 • arc42 §5. 1.2; §8.2/4

**Mục tiêu theo SRS** Thêm, chỉnh sửa hoặc xóa các mục kinh nghiệm làm việc trong hồ sơ.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập và đang ở trang chỉnh sửa hồ sơ.

**Sự kiện kích hoạt theo SRS** Thành viên chọn "Thêm kinh nghiệm" hoặc nhấn chỉnh sửa một mục hiện có.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị form nhập kinh nghiệm: Chức danh, Tên công ty, Loại hình (toàn thời gian/bán thời gian), Thời gian làm việc, Địa điểm, Mô tả.  
 2\. Thành viên nhập thông tin tên công ty.  
 3\. Hệ thống gợi ý danh sách trang doanh nghiệp phù hợp.  
 4\. Thành viên chọn liên kết với trang doanh nghiệp hoặc nhập tự do.  
 5\. Thành viên điền đầy đủ thông tin và lưu.  
 6\. Hệ thống lưu và hiển thị mục kinh nghiệm mới trong danh sách.

**Luồng thay thế theo SRS** A1 — Thành viên chọn "Xóa kinh nghiệm": hệ thống xác nhận lại (confirmation dialog) trước khi xóa.  
 A2 — Thành viên không tìm thấy trang doanh nghiệp trong hệ thống: nhập tên tự do, không liên kết trang.

**Luồng ngoại lệ theo SRS** E1 — Ngày kết thúc nhỏ hơn ngày bắt đầu: hệ thống báo lỗi và không cho lưu.

**Dữ liệu và ràng buộc theo SRS** Mô tả tối đa 2.000 ký tự. Thời gian phải hợp lệ theo lịch.

**Quy tắc nghiệp vụ theo SRS** BR-PRO-06: Nếu liên kết với trang doanh nghiệp, tên công ty được hiển thị kèm logo trang đó.  
 BR-PRO-07: Khi đánh dấu "Hiện đang làm việc tại đây", trường ngày kết thúc bị ẩn.

**Hậu điều kiện thành công theo SRS** Mục kinh nghiệm được lưu và hiển thị trên hồ sơ.

**Hậu điều kiện thất bại / hủy theo SRS** Không có thay đổi nào được lưu.

**Quan hệ use-case theo SRS** \<\<extend\>\> UC-PRO-09 (điểm mở rộng: khi thành viên chọn liên kết với trang doanh nghiệp tại bước 4; điều kiện: chọn liên kết).

**Interface đề xuất** POST /me/experiences; PATCH hoặc DELETE /me/experiences/{id}

**Đầu vào và đầu ra** Chức danh, công ty text hoặc organizationId, thời gian, mô tả, current; trả Experience.

**Transaction và trạng thái** PRO sở hữu Experience; kiểm date range và ownership; current không có endDate; một mục chỉ gắn một organization.

**Cộng tác và side effect** SRCH gợi ý tổ chức; ORG xác nhận ID; event ProfileChanged và activity theo preference.

**Dependency trong flow** PostgreSQL pro; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau validate và RPC facts cần thiết, PRO commit Profile/child/preference và version, phát ProfileChanged theo hợp đồng đã nêu; public activity chỉ khi preference cho phép. Không gọi provider: OTP qua IAM, gợi ý qua SRCH, quyền tổ chức qua ORG. Index/AI cập nhật async không đổi response đã commit.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-PRO-PRO-05-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-PRO-PRO-05-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-PRO-PRO-05-AC03: EndDate trước StartDate bị chặn; description hơn 2000 ký tự bị chặn; tên nhập tay vẫn lưu khi không có tổ chức.

**Điểm cần xác nhận** OI-03

### **SFS-PRO-PRO-06 Quản lý học vấn**

**Nguồn** UC-PRO-06 • FR-PRO-006 • SRS bảng UC-PRO-06, khối B296 • arc42 §5. 1.2; §8.2/4

**Mục tiêu theo SRS** Thêm, chỉnh sửa hoặc xóa các mục học vấn (trường, bằng cấp, chuyên ngành, năm học).

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập và đang ở trang chỉnh sửa hồ sơ.

**Sự kiện kích hoạt theo SRS** Thành viên chọn "Thêm học vấn".

**Luồng chính theo SRS** 1\. Hệ thống hiển thị form nhập học vấn: Tên trường, Bằng cấp, Chuyên ngành, Thời gian, Mô tả/Hoạt động.  
 2\. Thành viên nhập tên trường.  
 3\. Hệ thống gợi ý danh sách trang tổ chức giáo dục phù hợp.  
 4\. Thành viên chọn liên kết với trang tổ chức hoặc nhập tự do.  
 5\. Thành viên điền đầy đủ thông tin và lưu.

**Luồng thay thế theo SRS** A1 — Thành viên xóa mục học vấn: hệ thống xác nhận trước khi xóa.

**Luồng ngoại lệ theo SRS** E1 — Năm kết thúc nhỏ hơn năm bắt đầu: hệ thống từ chối lưu.

**Dữ liệu và ràng buộc theo SRS** Tối đa 3.000 ký tự phần mô tả.

**Quy tắc nghiệp vụ theo SRS** BR-PRO-08: Nếu liên kết với trang tổ chức giáo dục, logo của trường được hiển thị.

**Hậu điều kiện thành công theo SRS** Mục học vấn được hiển thị trong hồ sơ.

**Hậu điều kiện thất bại / hủy theo SRS** Không có thay đổi nào được lưu.

**Quan hệ use-case theo SRS** \<\<extend\>\> UC-PRO-09 (điểm mở rộng: khi thành viên chọn liên kết với trang tổ chức tại bước 4; điều kiện: chọn liên kết).

**Interface đề xuất** POST /me/education; PATCH hoặc DELETE /me/education/{id}

**Đầu vào và đầu ra** Trường text hoặc organizationId, bằng cấp, chuyên ngành, thời gian, mô tả; trả Education.

**Transaction và trạng thái** PRO giữ mục học vấn; validate year range và description; foreign ID không thành SQL foreign key xuyên service.

**Cộng tác và side effect** SRCH gợi ý, ORG xác nhận tổ chức nếu liên kết.

**Dependency trong flow** PostgreSQL pro; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau validate và RPC facts cần thiết, PRO commit Profile/child/preference và version, phát ProfileChanged theo hợp đồng đã nêu; public activity chỉ khi preference cho phép. Không gọi provider: OTP qua IAM, gợi ý qua SRCH, quyền tổ chức qua ORG. Index/AI cập nhật async không đổi response đã commit.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-PRO-PRO-06-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-PRO-PRO-06-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-PRO-PRO-06-AC03: Năm kết thúc trước bắt đầu bị chặn; hơn 3000 ký tự không lưu; trường tự nhập không có logo giả.

**Điểm cần xác nhận** OI-03

### **SFS-PRO-PRO-07 Quản lý kỹ năng**

**Nguồn** UC-PRO-07 • FR-PRO-007 • SRS bảng UC-PRO-07, khối B299 • arc42 §5. 1.2; §8.2/4

**Mục tiêu theo SRS** Thêm, sắp xếp hoặc xóa các kỹ năng chuyên môn trong hồ sơ.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập.

**Sự kiện kích hoạt theo SRS** Thành viên chọn "Thêm kỹ năng".

**Luồng chính theo SRS** 1\. Hệ thống hiển thị ô tìm kiếm và danh sách gợi ý kỹ năng.  
 2\. Thành viên nhập tên kỹ năng hoặc chọn từ danh sách gợi ý.  
 3\. Hệ thống thêm kỹ năng vào hồ sơ.  
 4\. Thành viên có thể kéo-thả để sắp xếp thứ tự ưu tiên.

**Luồng thay thế theo SRS** A1 — Thành viên xóa kỹ năng: chọn biểu tượng xóa cạnh kỹ năng đó.

**Luồng ngoại lệ theo SRS** E1 — Kỹ năng đã tồn tại trong hồ sơ: hệ thống không cho thêm trùng lặp.

**Dữ liệu và ràng buộc theo SRS** Tối đa 50 kỹ năng trên một hồ sơ.

**Quy tắc nghiệp vụ theo SRS** BR-PRO-09: Kỹ năng có thể được xác nhận (endorse) bởi các kết nối, và số lượt xác nhận được hiển thị.

**Hậu điều kiện thành công theo SRS** Kỹ năng được thêm và hiển thị trong hồ sơ.

**Hậu điều kiện thất bại / hủy theo SRS** Kỹ năng không được thêm.

**Interface đề xuất** POST /me/skills; PUT /me/skills/order; DELETE /me/skills/{id}

**Đầu vào và đầu ra** Tên/skillId, thứ tự; trả danh sách kỹ năng hiện hành.

**Transaction và trạng thái** Khóa phạm vi Profile khi đếm giới hạn; unique kỹ năng chuẩn hóa trong hồ sơ; reorder không thêm/xóa ngoài danh sách.

**Cộng tác và side effect** Catalogue kỹ năng qua interface được duyệt; endorsement tách workflow đề xuất PRO-X01.

**Dependency trong flow** PostgreSQL pro; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Validate và ghi child entity tại PRO theo transaction nêu trên; chưa có external provider cho catalogue. Certificate URL lỗi chỉ warning, không thêm safety provider hoặc outbound fetch. Đồng bộ ProfileChanged nếu triển khai theo contract chung cần chốt payload child/version tại SFS-OI-07.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-PRO-PRO-07-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-PRO-PRO-07-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-PRO-PRO-07-AC03: Hai request ở mức 49 kỹ năng không vượt 50; tên trùng không tạo skill thứ hai; reorder chứa ID người khác bị chặn.

**Điểm cần xác nhận** OI-13

### **SFS-PRO-PRO-08 Quản lý giấy phép và chứng chỉ**

**Nguồn** UC-PRO-08 • FR-PRO-008 • SRS bảng UC-PRO-08, khối B302 • arc42 §5. 1.2; §8.2/4

**Mục tiêu theo SRS** Ghi nhận các chứng chỉ chuyên môn, giấy phép nghề nghiệp cùng thông tin xác minh.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập.

**Sự kiện kích hoạt theo SRS** Thành viên chọn "Thêm chứng chỉ".

**Luồng chính theo SRS** 1\. Hệ thống hiển thị form nhập: Tên chứng chỉ, Tổ chức cấp, Ngày cấp, Ngày hết hạn (nếu có), Mã chứng chỉ, URL xác minh.  
 2\. Thành viên điền thông tin và lưu.  
 3\. Hệ thống lưu và hiển thị chứng chỉ trong hồ sơ.

**Luồng thay thế theo SRS** A1 — Thành viên chọn "Không hết hạn": trường ngày hết hạn bị ẩn.  
 A2 — Thành viên xóa chứng chỉ: hệ thống xác nhận trước khi xóa.

**Luồng ngoại lệ theo SRS** E1 — URL xác minh không hợp lệ: hệ thống cảnh báo nhưng vẫn cho phép lưu (không bắt buộc).

**Dữ liệu và ràng buộc theo SRS** Tên chứng chỉ tối đa 200 ký tự.

**Quy tắc nghiệp vụ theo SRS** BR-PRO-10: Chứng chỉ hết hạn vẫn được hiển thị nhưng có nhãn "Đã hết hạn".

**Hậu điều kiện thành công theo SRS** Chứng chỉ được hiển thị trong phần Chứng chỉ của hồ sơ.

**Hậu điều kiện thất bại / hủy theo SRS** Không có thay đổi.

**Interface đề xuất** POST /me/certificates; PATCH hoặc DELETE /me/certificates/{id}

**Đầu vào và đầu ra** Tên, nơi cấp, ngày, mã, URL, noExpiry; trả Certificate và cảnh báo nếu URL sai.

**Transaction và trạng thái** Lưu certificate thuộc principal; nhãn hết hạn tính từ ngày; URL lỗi là warning theo SRS, không biến thành lỗi bắt buộc.

**Cộng tác và side effect** Không cần service khác cho lưu text; chỉ tham chiếu catalogue nếu có.

**Dependency trong flow** PostgreSQL pro; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Validate và ghi child entity tại PRO theo transaction nêu trên; chưa có external provider cho catalogue. Certificate URL lỗi chỉ warning, không thêm safety provider hoặc outbound fetch. Đồng bộ ProfileChanged nếu triển khai theo contract chung cần chốt payload child/version tại SFS-OI-07.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-PRO-PRO-08-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-PRO-PRO-08-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-PRO-PRO-08-AC03: Tên hơn 200 ký tự bị chặn; URL sai vẫn cho lưu kèm warning; chứng chỉ hết hạn vẫn hiển thị nhãn.

**Điểm cần xác nhận** Không bổ sung policy mới

### **SFS-PRO-PRO-09 Liên kết tổ chức với kinh nghiệm / học vấn**

**Nguồn** UC-PRO-09 • FR-PRO-009 • SRS bảng UC-PRO-09, khối B305 • arc42 §5. 1.2; §8.2/4

**Mục tiêu theo SRS** Cho phép gắn logo và hồ sơ của trang tổ chức/doanh nghiệp vào mục kinh nghiệm hoặc học vấn.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đang trong luồng thêm/sửa kinh nghiệm (UC-PRO-05) hoặc học vấn (UC-PRO-06).

**Sự kiện kích hoạt theo SRS** Được gọi tự động khi thành viên bắt đầu nhập tên công ty/trường trong UC-PRO-05 hoặc UC-PRO-06.

**Luồng chính theo SRS** 1\. Khi thành viên gõ tên công ty/trường, hệ thống tìm kiếm các trang tổ chức khớp trong hệ thống.  
 2\. Hệ thống hiển thị danh sách trang gợi ý (kèm logo).  
 3\. Thành viên chọn một trang.  
 4\. Hệ thống tự động điền tên từ trang và lưu liên kết ID.  
 5\. Logo của tổ chức được hiển thị bên cạnh mục kinh nghiệm/học vấn trên hồ sơ.

**Luồng thay thế theo SRS** A1 — Thành viên không chọn trang nào và nhập tên tự do: hệ thống lưu tên văn bản thô, không có liên kết và logo.

**Luồng ngoại lệ theo SRS** E1 — Không tìm thấy tổ chức phù hợp trong hệ thống: danh sách gợi ý trống, hệ thống cho phép tiếp tục nhập tay.

**Dữ liệu và ràng buộc theo SRS** Mỗi mục chỉ liên kết được với 1 trang tổ chức.

**Quy tắc nghiệp vụ theo SRS** BR-PRO-11: Nếu trang tổ chức bị vô hiệu hóa sau khi liên kết, logo bị ẩn nhưng tên vẫn hiển thị.

**Hậu điều kiện thành công theo SRS** Mục kinh nghiệm/học vấn được liên kết với trang tổ chức và hiển thị logo.

**Hậu điều kiện thất bại / hủy theo SRS** Mục kinh nghiệm/học vấn lưu với tên văn bản thô, không liên kết.

**Quan hệ use-case theo SRS** Extended by UC-PRO-05, UC-PRO-06.

**Interface đề xuất** GET /search/companies; thao tác chọn trong Experience hoặc Education

**Đầu vào và đầu ra** Từ khóa, organizationId; trả gợi ý; PRO lưu liên kết khi lưu mục cha.

**Transaction và trạng thái** Không có transaction ghi riêng cho chọn gợi ý; một reference/mục; giữ tên khi tổ chức bị vô hiệu hóa.

**Cộng tác và side effect** SRCH trả candidate, ORG xác nhận trạng thái; PRO quyết định hiển thị logo khi đọc.

**Dependency trong flow** PostgreSQL pro; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Khi gõ từ khóa frontend gọi SRCH-X02 lấy candidate; PRO chỉ kiểm organizationId với ORG lúc lưu parent. OpenSearch là dependency trực tiếp SRCH, không PRO. Search lỗi vẫn cho text theo SRS; không tự cấp membership.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-PRO-PRO-09-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-PRO-PRO-09-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-PRO-PRO-09-AC03: Không tìm thấy vẫn nhập text; trang vô hiệu hóa ẩn logo nhưng giữ tên; lựa chọn không tự cấp membership doanh nghiệp.

**Điểm cần xác nhận** OI-12

### **SFS-PRO-PRO-10 Quản lý nội dung nổi bật**

**Nguồn** UC-PRO-10 • FR-PRO-010 • SRS bảng UC-PRO-10, khối B308 • arc42 §5. 1.2; §8.2/4

**Mục tiêu theo SRS** Thêm và sắp xếp các mục nổi bật (Featured) như bài viết, bài đăng, liên kết, CV.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập.

**Sự kiện kích hoạt theo SRS** Thành viên chọn "Thêm nội dung nổi bật".

**Luồng chính theo SRS** 1\. Hệ thống hiển thị các loại nội dung có thể thêm: Bài viết đã đăng, Liên kết ngoài, Tài liệu tải lên.  
 2\. Thành viên chọn loại và nhập nội dung tương ứng.  
 3\. Hệ thống lưu và hiển thị trong phần "Nổi bật" đầu hồ sơ.  
 4\. Thành viên có thể kéo-thả để sắp xếp thứ tự.

**Luồng thay thế theo SRS** A1 — Thành viên xóa mục nổi bật: mục được gỡ khỏi phần Featured.

**Luồng ngoại lệ theo SRS** E1 — Liên kết ngoài không truy cập được: hệ thống cảnh báo nhưng vẫn cho phép lưu.

**Dữ liệu và ràng buộc theo SRS** Tối đa 10 mục nổi bật.

**Quy tắc nghiệp vụ theo SRS** BR-PRO-12: Tài liệu tải lên (media) phải là PDF, ảnh hoặc video ngắn; không vượt quá 100MB.

**Hậu điều kiện thành công theo SRS** Nội dung nổi bật hiển thị ở đầu hồ sơ.

**Hậu điều kiện thất bại / hủy theo SRS** Không thêm mục nào.

**Interface đề xuất** POST /me/featured; PUT /me/featured/order; DELETE /me/featured/{id}

**Đầu vào và đầu ra** Type, postId/URL/fileId; trả FeaturedReference.

**Transaction và trạng thái** Khóa giới hạn 10; lưu reference chứ không sao chép nội dung bài riêng tư; bỏ mục release usage sau commit.

**Cộng tác và side effect** FE kiểm bài gốc mỗi lần đọc; MED kiểm PDF/ảnh/video ngắn ≤100MB.

**Dependency trong flow** PostgreSQL pro; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Chỉ nhánh có file mới gọi MED để xác nhận READY và reserve usage trước swap reference trong PRO. Byte upload/scan/download nằm MED-X01/03; PRO không gọi Azure Blob Storage/ClamAV. Commit reference/version và outbox rồi finalize usage/release cũ. Nhánh text/link không cần storage; lưu draft AI05 lấy bản đã được người dùng duyệt, không gọi LLM lần nữa.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-USAGE, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-PRO-PRO-10-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-PRO-PRO-10-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-PRO-PRO-10-AC03: Mục thứ 11 bị chặn; link chết là warning vẫn lưu; bài gốc mất quyền không còn hiện nội dung trong Featured.

**Điểm cần xác nhận** OI-01 OI-10

### **SFS-PRO-PRO-11 Thiết lập quyền hiển thị thông tin cá nhân**

**Nguồn** UC-PRO-11 • FR-PRO-011 • SRS bảng UC-PRO-11, khối B311 • arc42 §5. 1.2; §8.2/4

**Mục tiêu theo SRS** Kiểm soát mức độ thông tin được hiển thị cho các nhóm người xem khác nhau.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập.

**Sự kiện kích hoạt theo SRS** Thành viên vào cài đặt quyền riêng tư của hồ sơ.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị bảng cài đặt quyền từng mục thông tin.  
 2\. Thành viên chọn mức hiển thị cho từng trường: Công khai / Kết nối cấp 1 / Ẩn.  
 3\. Thành viên lưu cài đặt.  
 4\. Hệ thống áp dụng ngay lập tức.

**Dữ liệu và ràng buộc theo SRS** Mỗi trường thông tin có 3 cấp độ: Tất cả mọi người / Kết nối / Chỉ mình tôi.

**Quy tắc nghiệp vụ theo SRS** BR-PRO-13: Ảnh đại diện và tên không thể bị ẩn hoàn toàn đối với người dùng đã đăng nhập.

**Hậu điều kiện thành công theo SRS** Cài đặt quyền hiển thị được lưu và áp dụng.

**Hậu điều kiện thất bại / hủy theo SRS** Cài đặt không thay đổi.

**Interface đề xuất** PUT /me/profile/visibility

**Đầu vào và đầu ra** Map field→PUBLIC/CONNECTIONS/SELF, expectedVersion; trả visibilityVersion.

**Transaction và trạng thái** PRO cập nhật nguyên tử toàn map; tên/avatar tuân guard SRS; event làm mới projection nhưng quyết định đọc dùng owner.

**Cộng tác và side effect** NET cấp quan hệ; FE lấy facts quyền hồ sơ; không dùng policy job-seeking thay cho field privacy.

**Dependency trong flow** PostgreSQL pro; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau validate và RPC facts cần thiết, PRO commit Profile/child/preference và version, phát ProfileChanged theo hợp đồng đã nêu; public activity chỉ khi preference cho phép. Không gọi provider: OTP qua IAM, gợi ý qua SRCH, quyền tổ chức qua ORG. Index/AI cập nhật async không đổi response đã commit.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-PRO-PRO-11-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-PRO-PRO-11-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-PRO-PRO-11-AC03: Ẩn contact áp dụng request mới ngay; không cho ẩn hoàn toàn tên/avatar với thành viên hợp lệ; stale projection không lộ contact.

**Điểm cần xác nhận** OI-03

### **SFS-PRO-PRO-12 Xem trước hồ sơ theo quyền hiển thị**

**Nguồn** UC-PRO-12 • FR-PRO-012 • SRS bảng UC-PRO-12, khối B314 • arc42 §5. 1.2; §8.2/4

**Mục tiêu theo SRS** Cho phép chủ hồ sơ xem hồ sơ của mình như người khác (Người lạ / Kết nối) nhìn thấy.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập và đang ở trang hồ sơ của chính mình.

**Sự kiện kích hoạt theo SRS** Thành viên chọn "Xem hồ sơ như: Người lạ / Kết nối".

**Luồng chính theo SRS** 1\. Hệ thống tải lại hồ sơ với bộ lọc quyền của nhóm người xem được chọn.  
 2\. Hệ thống hiển thị preview với nhãn rõ "Đây là chế độ xem trước — người khác thấy hồ sơ của bạn như thế này".  
 3\. Thành viên xem xét và có thể điều hướng sang UC-PRO-11 để điều chỉnh quyền.

**Dữ liệu và ràng buộc theo SRS** Chế độ xem trước chỉ áp dụng cho người dùng đã đăng nhập.

**Quy tắc nghiệp vụ theo SRS** BR-PRO-14: Ở chế độ xem trước, nút chỉnh sửa bị vô hiệu hóa để tránh nhầm lẫn.

**Hậu điều kiện thành công theo SRS** Hiển thị đúng chế độ xem trước theo nhóm được chọn.

**Hậu điều kiện thất bại / hủy theo SRS** Không có thay đổi thực tế nào.

**Interface đề xuất** GET /me/profile/preview?audience=

**Đầu vào và đầu ra** Audience stranger hoặc connection; trả filtered DTO và preview=true.

**Transaction và trạng thái** Không ghi profile; cùng policy engine như PRO01, chỉ thay viewer context mô phỏng có kiểm soát.

**Cộng tác và side effect** Không cấp quyền impersonate principal thật; không trả edit capability.

**Dependency trong flow** PostgreSQL pro; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Đọc DB PRO rồi lọc DTO theo quyền; chỉ khi có ảnh/CV được phép mới trả reference hoặc đi MED-X03. External provider không tham gia trực tiếp; không gọi Azure Blob Storage hay email để hiển thị profile. Preview dùng policy mô phỏng, không cấp quyền mới.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-PRO-PRO-12-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-PRO-PRO-12-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-PRO-PRO-12-AC03: Preview không có nút sửa; trường ẩn giống truy cập thật; sửa query userId không xem preview hồ sơ khác.

**Điểm cần xác nhận** OI-03

### **SFS-PRO-PRO-13 Bật / tắt thông báo thay đổi hồ sơ**

**Nguồn** UC-PRO-13 • FR-PRO-013 • SRS bảng UC-PRO-13, khối B317 • arc42 §5. 1.2; §8.2/4

**Mục tiêu theo SRS** Kiểm soát việc hệ thống có thông báo cho mạng lưới kết nối khi hồ sơ được cập nhật hay không.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập.

**Sự kiện kích hoạt theo SRS** Thành viên vào cài đặt thông báo hoặc bật/tắt toggle ngay trong form chỉnh sửa hồ sơ.

**Luồng chính theo SRS** 1\. Thành viên chuyển trạng thái toggle "Thông báo thay đổi hồ sơ".  
 2\. Hệ thống lưu cấu hình.  
 3\. Khi bật: mọi cập nhật hồ sơ sẽ tạo thông báo (Activity) trên bảng tin của kết nối.  
 4\. Khi tắt: các thay đổi không tạo thông báo trên bảng tin.

**Dữ liệu và ràng buộc theo SRS** Trạng thái toggle được lưu vào cơ sở dữ liệu người dùng.

**Quy tắc nghiệp vụ theo SRS** BR-PRO-15: Mặc định thông báo thay đổi hồ sơ ở trạng thái BẬT khi tạo tài khoản mới.

**Hậu điều kiện thành công theo SRS** Cấu hình thông báo được lưu.

**Hậu điều kiện thất bại / hủy theo SRS** Cấu hình không thay đổi.

**Interface đề xuất** PUT /me/profile/change-preference

**Đầu vào và đầu ra** Enabled boolean; trả giá trị đã lưu.

**Transaction và trạng thái** Preference mặc định bật; mỗi update profile capture preference cùng version để xác định có tạo activity.

**Cộng tác và side effect** FE/NOT chỉ nhận activity đủ điều kiện; ProfileChanged kỹ thuật vẫn có thể phát để đồng bộ.

**Dependency trong flow** PostgreSQL pro; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau validate và RPC facts cần thiết, PRO commit Profile/child/preference và version, phát ProfileChanged theo hợp đồng đã nêu; public activity chỉ khi preference cho phép. Không gọi provider: OTP qua IAM, gợi ý qua SRCH, quyền tổ chức qua ORG. Index/AI cập nhật async không đổi response đã commit.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-PRO-PRO-13-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-PRO-PRO-13-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-PRO-PRO-13-AC03: Tắt rồi sửa hồ sơ không có activity công khai; vẫn đồng bộ index cần thiết; retry PUT không đảo trạng thái.

**Điểm cần xác nhận** OI-03

### **SFS-PRO-PRO-14 Quản lý CV duy nhất (tải lên, thay thế, xóa)**

**Nguồn** UC-PRO-14 • FR-PRO-014 • SRS bảng UC-PRO-14, khối B320 • arc42 §5. 1.2; §8.2/4

**Mục tiêu theo SRS** Cho phép thành viên lưu một tệp CV chính thức để dùng khi ứng tuyển.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập.

**Sự kiện kích hoạt theo SRS** Thành viên truy cập phần "Hồ sơ \> CV của tôi" và chọn hành động.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị CV đang lưu (nếu có) và các tùy chọn: Tải lên mới / Thay thế / Xóa.  
 2\. Thành viên chọn "Tải lên" và chọn tệp từ thiết bị.  
 3\. Hệ thống kiểm tra định dạng và dung lượng.  
 4\. Hệ thống lưu tệp CV.  
 5\. Hệ thống hiển thị xác nhận thành công.

**Luồng thay thế theo SRS** A1 — Thành viên chọn "Thay thế": hệ thống xác nhận lại vì CV cũ sẽ bị ghi đè và không khôi phục được.  
 A2 — Thành viên chọn "Xóa": hệ thống xác nhận trước khi xóa.

**Luồng ngoại lệ theo SRS** E1 — Tệp sai định dạng hoặc vượt dung lượng: hệ thống từ chối và thông báo.

**Dữ liệu và ràng buộc theo SRS** Chỉ lưu tối đa 1 CV chính. Định dạng PDF/DOCX, dung lượng tối đa 5MB.

**Quy tắc nghiệp vụ theo SRS** BR-PRO-16: CV tải lên chỉ có chủ hồ sơ thấy; tuyển dụng viên chỉ nhận được khi ứng viên chủ động gửi kèm đơn.

**Hậu điều kiện thành công theo SRS** CV mới được lưu và sẵn sàng sử dụng để ứng tuyển.

**Hậu điều kiện thất bại / hủy theo SRS** CV giữ nguyên trạng thái cũ.

**Interface đề xuất** PUT hoặc DELETE /me/cv

**Đầu vào và đầu ra** FileId READY, expectedVersion; trả primaryCV reference hoặc null.

**Transaction và trạng thái** Unique primary/user; reserve usage trước, swap reference trong PRO, release cũ sau commit; chưa commit giữ CV cũ.

**Cộng tác và side effect** MED giữ bytes và usage riêng; REC dùng ApplicationCV khác; không xóa object còn đơn tham chiếu.

**Dependency trong flow** PostgreSQL pro; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Chỉ nhánh có file mới gọi MED để xác nhận READY và reserve usage trước swap reference trong PRO. Byte upload/scan/download nằm MED-X01/03; PRO không gọi Azure Blob Storage/ClamAV. Commit reference/version và outbox rồi finalize usage/release cũ. Nhánh text/link không cần storage; lưu draft AI05 lấy bản đã được người dùng duyệt, không gọi LLM lần nữa.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-USAGE, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-PRO-PRO-14-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-PRO-PRO-14-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-PRO-PRO-14-AC03: PDF/DOCX 5MB hợp lệ; hai thay thế đồng thời chỉ một version thắng; đổi primary không đổi CV đơn cũ; tải trực tiếp khi chưa được phép bị chặn.

**Điểm cần xác nhận** OI-01 OI-10

### **SFS-PRO-PRO-15 Thiết lập trạng thái sẵn sàng tìm việc**

**Nguồn** UC-PRO-15 • FR-PRO-015 • SRS bảng UC-PRO-15, khối B323 • arc42 §5. 1.2; §8.2/4

**Mục tiêu theo SRS** Cho phép thành viên phát tín hiệu cho nhà tuyển dụng biết họ đang tìm việc, cùng với các tiêu chí công việc mong muốn.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập.

**Sự kiện kích hoạt theo SRS** Thành viên bấm "Cập nhật trạng thái tìm việc" trên hồ sơ.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị form thiết lập: Loại vị trí mong muốn, Mức lương kỳ vọng, Địa điểm làm việc, Hình thức làm việc (onsite/remote), Ngày bắt đầu có thể.  
 2\. Thành viên điền thông tin và chọn chế độ hiển thị: Chỉ nhà tuyển dụng / Tất cả mọi người / Ẩn.  
 3\. Thành viên lưu.

**Luồng thay thế theo SRS** A1 — Thành viên tắt trạng thái tìm việc: hệ thống gỡ nhãn "Đang tìm việc" khỏi hồ sơ.

**Dữ liệu và ràng buộc theo SRS** Thông tin lương kỳ vọng chỉ hiển thị nội bộ cho nhà tuyển dụng, không công khai.

**Quy tắc nghiệp vụ theo SRS** BR-PRO-17: Khi chọn "Chỉ nhà tuyển dụng", kết nối thông thường không thấy nhãn "Đang tìm việc" nhưng các công ty đang dùng tính năng tuyển dụng có thể thấy.

**Hậu điều kiện thành công theo SRS** Trạng thái sẵn sàng tìm việc được lưu và hiển thị theo cấu hình.

**Hậu điều kiện thất bại / hủy theo SRS** Trạng thái không thay đổi.

**Interface đề xuất** PUT /me/job-seeking

**Đầu vào và đầu ra** Enabled, vị trí, lương, địa điểm, hình thức, ngày bắt đầu, audience; trả preference đã lọc.

**Transaction và trạng thái** Lưu JobSeekingPreference riêng FieldVisibility; salary không đưa vào public projection.

**Cộng tác và side effect** ORG cung cấp facts quyền tuyển dụng; AI đọc dữ liệu theo purpose gợi ý.

**Dependency trong flow** PostgreSQL pro; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau validate và RPC facts cần thiết, PRO commit Profile/child/preference và version, phát ProfileChanged theo hợp đồng đã nêu; public activity chỉ khi preference cho phép. Không gọi provider: OTP qua IAM, gợi ý qua SRCH, quyền tổ chức qua ORG. Index/AI cập nhật async không đổi response đã commit.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-PRO-PRO-15-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-PRO-PRO-15-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-PRO-PRO-15-AC03: Audience recruiter không hiển thị nhãn cho kết nối thường; lương không xuất hiện public; tắt bỏ nhãn nhưng không xóa kinh nghiệm.

**Điểm cần xác nhận** OI-03

### **PRO-X01 Xác nhận kỹ năng của kết nối**

**Nguồn và trạng thái** Đề xuất để review; BR-PRO-09; arc42 OI-13

**Actor và quyền** Thành viên kết nối với chủ kỹ năng

**Đầu vào và trigger** TargetProfileId, skillId và desired endorsement state.

**Luồng chính đề xuất** 1\. PRO kiểm skill đang tồn tại và người thực hiện có quyền theo policy. 2\. NET xác nhận kết nối hiện hành và block state. 3\. Lưu endorsement unique actor/target/skill và cập nhật counter trong PRO. 4\. Khi đọc áp visibility; điều kiện rút endorsement hoặc mất kết nối cần PO chốt.

**Quy tắc và tiền điều kiện** SRS chỉ nêu có endorsement bởi kết nối và count; không tự thêm xác minh chuyên môn, anti-abuse threshold hoặc cơ chế chứng nhận.

**Dữ liệu và transaction** Endorsement thuộc PRO, counter derived từ unique records; xóa skill tác động endorsement theo retention.

**Interface và đầu ra** PUT hoặc DELETE /profiles/{id}/skills/{skillId}/endorsement là đề xuất cần duyệt.

**Cộng tác** NET cấp facts; không ghi count vào NET.

**Ngoại lệ và phục hồi** Facts không rõ → từ chối; kỹ năng bị xóa trong lúc submit → conflict/not found.

**Hậu điều kiện** Có contract để review capability được nhắc nhưng chưa đủ đặc tả.

**Acceptance criteria PRO-X01-AC01** Một người không tăng count hai lần; không kết nối không endorse; tự endorse và hậu quả unfriend cần quyết định rõ trước release.

**Điểm cần xác nhận** OI-13

**Dependency trong flow** PostgreSQL pro; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** PRO kiểm NET facts rồi ghi endorsement unique và counter trong PostgreSQL PRO. Không có direct provider hoặc event bắt buộc được định nghĩa cho flow hỗ trợ này; nếu sau này cần đồng bộ projection thì phải chốt event contract trước khi thêm outbox. NET timeout giữ dữ liệu cũ và từ chối thao tác.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

# **6 ORG Company Service**

**Phạm vi và ownership** Quản lý trang, slug, CTA, quyền theo từng trang, lời mời quản trị/theo dõi, hạn mức lời mời và vòng đời xác minh/vô hiệu hóa. Yêu cầu xác minh và trạng thái xác minh cùng thuộc ORG để phê duyệt nguyên tử. Trang không được tự xác minh chỉ vì gửi hồ sơ.

**Dữ liệu sở hữu** CompanyPage, PageMembership, AdminInvitation, FollowInvitation, InvitationQuota, VerificationRequest, VerificationDecision, DeactivationRequest, PageAudit; unique slug, tối đa một yêu cầu xác minh đang chờ mỗi trang và ít nhất một Super Admin.

**Quy tắc xuyên workflow** Không xóa/hạ quyền quản trị cuối cùng; một transaction khóa tập membership của trang khi đổi quyền. Duyệt xác minh dùng expectedVersion và ghi quyết định, trạng thái trang, audit, outbox trong cùng transaction. Ghi chú nội bộ không gửi người yêu cầu; lý do từ chối được gửi.

**Owner vận hành dự kiến** Nhóm Organization; GOV chỉ hiển thị danh sách quản trị và chuyển lệnh, không có bản ghi xác minh chính thứ hai.

**Danh mục dependency theo arc42 5.9** PostgreSQL org; RabbitMQ. URL safety adapter/provider TBD cho UC-ORG09. File qua MED; email qua NOT; không dùng Redis làm quota ledger. Căn cứ: §5.6–5.8; UC-ORG01/05–11

**Nghiệm thu chung** Áp dụng AC-C01 đến AC-C08 phù hợp thao tác, arc42 NFR-E05/E07/E08/E11/E13/E14/E19/E20; các NFR hiệu năng và AI theo loại workload ở arc42 §10. Trạng thái kiểm thử hiện tại: chưa thực thi.

### **SFS-ORG-ORG01 Tạo trang doanh nghiệp**

**Nguồn** UC-ORG01 • FR-ORG-001, FR-ORG-003 • SRS bảng UC-ORG01, khối B248 • arc42 §5. 1.3; §5. 2.2

**Mục tiêu theo SRS** Cho phép thành viên tạo trang đại diện cho một tổ chức hoặc doanh nghiệp trên hệ thống.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Tài khoản thành viên đang hoạt động.  
 PRE-02: Chưa bị khóa quyền tạo trang doanh nghiệp.

**Sự kiện kích hoạt theo SRS** Thành viên chọn 'Tạo trang doanh nghiệp mới'.

**Luồng chính theo SRS** 1\. Thành viên nhập tên doanh nghiệp, ngành nghề, và quy mô.  
 2\. Thành viên thiết lập đường dẫn trang (URL).  
 3\. Hệ thống kiểm tra đường dẫn duy nhất.  
 4\. Thành viên tải lên logo và xác nhận đồng ý điều khoản.  
 5\. Hệ thống khởi tạo trang và gán quyền Quản trị trang doanh nghiệp cho người tạo.  
 6\. Hệ thống hiển thị trang doanh nghiệp vừa tạo.

**Luồng thay thế theo SRS** A1 — Nếu đường dẫn bị trùng lặp ở bước 3, hệ thống gọi luồng ngoại lệ E1.

**Luồng ngoại lệ theo SRS** E1 — Hệ thống thông báo 'Đường dẫn đã tồn tại' và yêu cầu thành viên nhập đường dẫn khác.

**Dữ liệu và ràng buộc theo SRS** Đường dẫn trang chỉ chứa ký tự chữ, số và dấu gạch ngang (-), không có khoảng trắng.

**Quy tắc nghiệp vụ theo SRS** BR-ORG-01: Người tạo trang mặc định là Super Admin của trang đó.

**Hậu điều kiện thành công theo SRS** Trang doanh nghiệp được tạo thành công.

**Hậu điều kiện thất bại / hủy theo SRS** Trang chưa được tạo, dữ liệu không lưu.

**Interface đề xuất** POST /companies

**Đầu vào và đầu ra** Tên, ngành, quy mô, slug, logo reference, acceptance; trả companyId và membership.

**Transaction và trạng thái** ORG tạo CompanyPage \+ SuperAdmin đầu tiên trong một transaction; unique slug tại DB.

**Cộng tác và side effect** MED giữ logo; không tự chuyển trang sang verified; phát CompanyChanged sau commit.

**Dependency trong flow** PostgreSQL org; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau quyền/page guard, ORG commit page hoặc verification state+audit+outbox. Nhánh logo/evidence gọi MED metadata/usage; khi reviewer mở evidence, MED-X03 gọi storage sau AuthorizeFileRead. ORG không gọi Azure Blob Storage/Email Provider; NOT vận chuyển thông báo sau commit, không nhận internal note.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-ORG-ORG01-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-ORG-ORG01-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-ORG-ORG01-AC03: Slug trùng chỉ một request thắng; rollback không để trang không có SuperAdmin; tạo trang không đồng nghĩa đã xác minh.

**Điểm cần xác nhận** OI-08

### **SFS-ORG-ORG05 Cập nhật thông tin trang doanh nghiệp**

**Nguồn** UC-ORG05 • FR-ORG-002 • SRS bảng UC-ORG05, khối B260 • arc42 §5. 1.3; §5. 2.2

**Mục tiêu theo SRS** Sửa đổi các thông tin giới thiệu chung như logo, ảnh bìa, mô tả, năm thành lập, trụ sở.

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Tiền điều kiện theo SRS** PRE-01: Có quyền Quản trị (Admin) đối với trang này.

**Sự kiện kích hoạt theo SRS** Quản trị viên chọn 'Chỉnh sửa trang'.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị form nhập thông tin với các dữ liệu cũ đã điền.  
 2\. Quản trị viên thay đổi các trường dữ liệu (mô tả, logo, địa chỉ, website).  
 3\. Quản trị viên bấm 'Lưu thay đổi'.  
 4\. Hệ thống kiểm tra tính hợp lệ của dữ liệu.  
 5\. Hệ thống cập nhật vào cơ sở dữ liệu và tải lại giao diện trang.

**Luồng ngoại lệ theo SRS** E1 — Lỗi định dạng logo/ảnh bìa hoặc vượt quá dung lượng, hệ thống báo lỗi không tải lên được.

**Dữ liệu và ràng buộc theo SRS** Logo tối đa 2MB, định dạng png/jpg.

**Quy tắc nghiệp vụ theo SRS** BR-ORG-05: Mọi chỉnh sửa có hiệu lực ngay lập tức trên trang công khai.

**Hậu điều kiện thành công theo SRS** Trang được cập nhật thông tin mới.

**Hậu điều kiện thất bại / hủy theo SRS** Trang giữ nguyên thông tin cũ.

**Interface đề xuất** PATCH /companies/{id}

**Đầu vào và đầu ra** Thông tin trang, logo READY, expectedVersion; trả trang mới.

**Transaction và trạng thái** ORG kiểm quyền đúng page; swap metadata và audit; release logo cũ sau commit.

**Cộng tác và side effect** MED kiểm logo PNG/JPG 2MB; SRCH cập nhật projection qua event.

**Dependency trong flow** PostgreSQL org; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau quyền/page guard, ORG commit page hoặc verification state+audit+outbox. Nhánh logo/evidence gọi MED metadata/usage; khi reviewer mở evidence, MED-X03 gọi storage sau AuthorizeFileRead. ORG không gọi Azure Blob Storage/Email Provider; NOT vận chuyển thông báo sau commit, không nhận internal note.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-ORG-ORG05-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-ORG-ORG05-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-ORG-ORG05-AC03: Admin trang khác bị chặn; logo quá 2MB giữ cũ; đọc trang chính phản ánh version mới dù index chậm.

**Điểm cần xác nhận** OI-03

### **SFS-ORG-ORG-06 Gửi yêu cầu xác minh doanh nghiệp**

**Nguồn** UC-ORG-06 • Chưa gán FR • SRS bảng UC-ORG-06, khối B263 • arc42 §5. 1.3; §6.3

**Mục tiêu theo SRS** Cho phép quản trị trang cung cấp thông tin và minh chứng về doanh nghiệp để gửi yêu cầu xác minh đến bộ phận quản trị hệ thống.

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Actor hỗ trợ theo SRS** Không có trong luồng gửi yêu cầu. Quản trị viên hệ thống tiếp nhận và xét duyệt ở quy trình xử lý riêng.

**Tiền điều kiện theo SRS** PRE-01: Người thực hiện đã đăng nhập và có quyền gửi yêu cầu xác minh cho trang.  
 PRE-02: Trang đang hoạt động, chưa được xác minh và không có yêu cầu xác minh đang chờ xử lý.

**Sự kiện kích hoạt theo SRS** Quản trị trang chọn Gửi yêu cầu xác minh doanh nghiệp trong phần quản lý trang.

**Luồng chính theo SRS** 1\. Hệ thống kiểm tra quyền của người thực hiện và trạng thái xác minh của trang.  
 2\. Hệ thống hiển thị biểu mẫu, thông tin doanh nghiệp hiện có và các minh chứng cần cung cấp.  
 3\. Quản trị trang kiểm tra, bổ sung tên doanh nghiệp, mã đăng ký/mã số thuế, địa chỉ, thông tin người đại diện và liên hệ; tải lên tài liệu chứng minh theo yêu cầu của hệ thống.  
 4\. Quản trị trang xem lại hồ sơ và xác nhận gửi yêu cầu.  
 5\. Hệ thống kiểm tra trường bắt buộc, định dạng dữ liệu, tệp minh chứng, quyền gửi và tình trạng yêu cầu tại thời điểm tiếp nhận.  
 6\. Hệ thống lưu hồ sơ yêu cầu với mã duy nhất, trang liên quan, người gửi, thời điểm gửi và trạng thái Chờ xét duyệt; đưa vào danh sách xử lý của quản trị viên hệ thống.  
 7\. Hệ thống thông báo gửi thành công và hiển thị trạng thái Chờ xét duyệt cho quản trị trang.

**Luồng thay thế theo SRS** A1 — Tại bước 1, trang đã có yêu cầu đang chờ: hiển thị yêu cầu hiện có, không tạo yêu cầu thứ hai.  
 A2 — Yêu cầu trước đã bị từ chối: hiển thị lý do và cho phép cung cấp hồ sơ đã chỉnh sửa để gửi lại nếu trang còn đủ điều kiện.  
 A3 — Tại bước 4, người dùng hủy: kết thúc mà không gửi yêu cầu.

**Luồng ngoại lệ theo SRS** E1 — Không có quyền hoặc trang đã ngừng hoạt động: từ chối gửi. E2 — Tại bước 5, thiếu thông tin, sai định dạng hoặc tệp không hợp lệ: hiển thị lỗi cụ thể, cho phép sửa và xác nhận lại. E3 — Không lưu được hồ sơ: không báo gửi thành công; giữ dữ liệu đang nhập khi có thể. Nếu chưa xác định được kết quả do mất kết nối, kiểm tra yêu cầu đã tiếp nhận trước khi cho gửi lại.

**Dữ liệu và ràng buộc theo SRS** Hồ sơ gồm mã yêu cầu, mã trang, thông tin doanh nghiệp, người gửi, thông tin liên hệ, tệp minh chứng, thời điểm và trạng thái. Trường bắt buộc, định dạng và dung lượng tệp theo cấu hình hệ thống. Hồ sơ và minh chứng chỉ được truy cập bởi người được cấp quyền, không công khai trên trang.

**Quy tắc nghiệp vụ theo SRS** BR-ORG-06: Mỗi trang có tối đa một yêu cầu xác minh đang chờ xử lý. Gửi yêu cầu không đồng nghĩa được xác minh; chỉ kết quả xét duyệt hợp lệ mới thay đổi trạng thái xác minh. Việc gửi lại phải lưu được liên hệ với yêu cầu trước để theo dõi lịch sử.

**Hậu điều kiện thành công theo SRS** Yêu cầu được lưu đầy đủ ở trạng thái Chờ xét duyệt và sẵn sàng cho quản trị viên hệ thống xử lý. Trang chưa được đánh dấu Đã xác minh.

**Hậu điều kiện thất bại / hủy theo SRS** Không tạo yêu cầu mới khi hủy hoặc khi dữ liệu không hợp lệ. Trạng thái xác minh của trang không thay đổi; không tạo bản sao nếu yêu cầu đã được tiếp nhận.

**Quan hệ use-case theo SRS** Không có quan hệ include hoặc extend trực tiếp. Đăng nhập và quyền quản trị là tiền điều kiện; xét duyệt yêu cầu là quy trình tiếp theo, không nằm trong luồng gửi.

**Interface đề xuất** POST /companies/{id}/verification-requests

**Đầu vào và đầu ra** Thông tin đăng ký, đại diện, liên hệ, evidenceUsageIds, previousRequestId; trả requestId/PENDING.

**Transaction và trạng thái** Unique pending/page; lưu request và references/evidence cùng outbox; gửi lại tạo lịch sử liên kết.

**Cộng tác và side effect** MED reserve evidence private; NOT báo nhận; ORG sở hữu cả request lẫn verified flag.

**Dependency trong flow** PostgreSQL org; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau quyền/page guard, ORG commit page hoặc verification state+audit+outbox. Nhánh logo/evidence gọi MED metadata/usage; khi reviewer mở evidence, MED-X03 gọi storage sau AuthorizeFileRead. ORG không gọi Azure Blob Storage/Email Provider; NOT vận chuyển thông báo sau commit, không nhận internal note.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-ORG-ORG-06-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-ORG-ORG-06-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-ORG-ORG-06-AC03: Hai lần gửi chỉ một pending; file chưa READY bị chặn; sau gửi trang vẫn chưa verified; timeout tra requestId trước retry.

**Điểm cần xác nhận** OI-02 OI-10

### **SFS-ORG-ORG07 Quản lý quyền quản trị trang**

**Nguồn** UC-ORG07 • FR-ORG-004, FR-ORG-005 • SRS bảng UC-ORG07, khối B266 • arc42 §5. 1.3; §5. 2.2

**Mục tiêu theo SRS** Phân quyền cho các thành viên khác cùng quản lý trang doanh nghiệp (Super Admin, Editor, Analyst).

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Actor hỗ trợ theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Người thực hiện phải có quyền Super Admin của trang.

**Sự kiện kích hoạt theo SRS** Super Admin vào mục 'Cài đặt quản trị viên'.

**Luồng chính theo SRS** 1\. Admin chọn 'Thêm quản trị viên mới'.  
 2\. Admin tìm kiếm thành viên (nhập email hoặc tên).  
 3\. Admin chọn vai trò (Ví dụ: Trình chỉnh sửa, Người phân tích).  
 4\. Hệ thống gửi thông báo mời làm quản trị cho thành viên đó.  
 5\. (Thành viên chấp nhận) Hệ thống thêm thành viên vào danh sách quản trị viên của trang.

**Luồng thay thế theo SRS** A1 — Admin chọn Xóa quyền hoặc Đổi vai trò của một quản trị viên hiện tại (trừ quyền Super Admin cuối cùng).

**Luồng ngoại lệ theo SRS** E1 — Thành viên được mời từ chối, hệ thống hủy lời mời.

**Dữ liệu và ràng buộc theo SRS** Phải có ít nhất 1 Super Admin. Không thể xóa Super Admin cuối cùng.

**Quy tắc nghiệp vụ theo SRS** BR-ORG-07: Người được mời phải là kết nối cấp 1 hoặc là nhân viên của công ty.

**Hậu điều kiện thành công theo SRS** Danh sách quản trị viên được cập nhật.

**Hậu điều kiện thất bại / hủy theo SRS** Danh sách quản trị viên không thay đổi.

**Interface đề xuất** POST /companies/{id}/admin-invitations; POST /admin-invitations/{id}/decision; PATCH /companies/{id}/memberships/{memberId}

**Đầu vào và đầu ra** Target, role, decision, expectedVersion; trả invitation hoặc membership.

**Transaction và trạng thái** Khóa membership theo page khi thay role; invitation accepted một lần; không xóa/hạ SuperAdmin cuối.

**Cộng tác và side effect** NET kiểm kết nối cấp 1 hoặc PRO kiểm nhân viên hiện tại; NOT gửi lời mời; ORG là nguồn quyền.

**Dependency trong flow** PostgreSQL org; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Trong transaction ORG giữ invitation/membership hoặc quota ledger; chỉ phát lời mời sau commit. NET/PRO là RPC facts, NOT là consumer. Với follow acceptance dùng inbox để refund quota một lần; quota không dùng Redis lock, DB chống concurrent overdraw.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-ORG-ORG07-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-ORG-ORG07-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-ORG-ORG07-AC03: Người chưa chấp nhận không có role; hai admin cùng tự hạ quyền không làm mất last-admin; từ chối không cấp quyền.

**Điểm cần xác nhận** OI-03 OI-07

### **SFS-ORG-ORG08 Mời thành viên theo dõi trang**

**Nguồn** UC-ORG08 • FR-ORG-010 • SRS bảng UC-ORG08, khối B269 • arc42 §5. 1.3; §5. 2.2

**Mục tiêu theo SRS** Tăng số lượng người theo dõi bằng cách mời các kết nối của quản trị viên.

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Actor hỗ trợ theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Admin đang ở trang doanh nghiệp.

**Sự kiện kích hoạt theo SRS** Admin bấm 'Mời kết nối theo dõi trang'.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị danh sách các kết nối mạng lưới của Admin.  
 2\. Admin tick chọn các thành viên và bấm 'Gửi lời mời'.  
 3\. Hệ thống tạo thông báo lời mời gửi đến các thành viên được chọn.  
 4\. Hệ thống trừ số lượt mời (Credit) còn lại trong tháng của trang.

**Luồng ngoại lệ theo SRS** E1 — Đã hết Credit mời trong tháng, hệ thống vô hiệu hóa nút gửi và báo lỗi.

**Dữ liệu và ràng buộc theo SRS** Giới hạn (ví dụ 100\) Credit mời mỗi tháng, Credit sẽ được hoàn lại nếu người dùng chấp nhận lời mời.

**Quy tắc nghiệp vụ theo SRS** BR-ORG-08: Không cho phép mời những người đã từ chối lời mời trang này trước đó.

**Hậu điều kiện thành công theo SRS** Lời mời được gửi đi.

**Hậu điều kiện thất bại / hủy theo SRS** Không có

**Interface đề xuất** POST /companies/{id}/follow-invitations

**Đầu vào và đầu ra** Danh sách connectionIds; trả kết quả từng người và quota còn lại.

**Transaction và trạng thái** ORG giữ invitation+quota ledger; trừ quota nguyên tử; refund theo invitation accepted một lần, quy tắc reset tháng cần duyệt.

**Cộng tác và side effect** NET cung cấp connections và follow commit; NOT phát lời mời. Tách credit mời khỏi payment.

**Dependency trong flow** PostgreSQL org; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Trong transaction ORG giữ invitation/membership hoặc quota ledger; chỉ phát lời mời sau commit. NET/PRO là RPC facts, NOT là consumer. Với follow acceptance dùng inbox để refund quota một lần; quota không dùng Redis lock, DB chống concurrent overdraw.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-ORG-ORG08-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-ORG-ORG08-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-ORG-ORG08-AC03: Event accepted trùng chỉ hoàn một credit; không mời người đã từ chối; request đồng thời không vượt quota cấu hình.

**Điểm cần xác nhận** OI-08

### **SFS-ORG-ORG09 Quản lý nút hành động và thông tin liên hệ**

**Nguồn** UC-ORG09 • FR-ORG-011 • SRS bảng UC-ORG09, khối B272 • arc42 §5. 1.3; §5. 2.2

**Mục tiêu theo SRS** Tùy chỉnh Call-To-Action (CTA) trên đầu trang và thông tin liên lạc public.

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Tiền điều kiện theo SRS** PRE-01: Có quyền Quản trị.

**Sự kiện kích hoạt theo SRS** Admin bấm 'Chỉnh sửa nút hành động'.

**Luồng chính theo SRS** 1\. Admin chọn loại nút (vd: Truy cập trang web, Đăng ký, Tìm hiểu thêm).  
 2\. Admin nhập URL đích (nếu có).  
 3\. Admin lưu thay đổi.  
 4\. Hệ thống cập nhật và hiển thị nút bấm tùy chỉnh trên giao diện public của trang.

**Luồng ngoại lệ theo SRS** E1 — URL đích không hợp lệ hoặc chứa mã độc (Google Safe Browsing), hệ thống từ chối lưu.

**Dữ liệu và ràng buộc theo SRS** Chỉ được cấu hình duy nhất 1 nút CTA chính.

**Quy tắc nghiệp vụ theo SRS** BR-ORG-09: Nút hành động sẽ hiển thị trực tiếp cạnh nút 'Theo dõi' đối với khách truy cập.

**Hậu điều kiện thành công theo SRS** Nút hành động được cập nhật.

**Hậu điều kiện thất bại / hủy theo SRS** Nút hành động giữ nguyên.

**Interface đề xuất** PUT /companies/{id}/cta

**Đầu vào và đầu ra** CTA type, targetURL, public contact, expectedVersion; trả CTA duy nhất.

**Transaction và trạng thái** ORG lưu một CTA/page sau URL validation; lỗi kiểm an toàn không lưu link chưa xác minh.

**Cộng tác và side effect** Adapter kiểm URL theo SRS; nhà cung cấp và policy fallback cần chốt, không fetch URL nội bộ tùy ý.

**Dependency trong flow** PostgreSQL org; OTel Collector (telemetry best effort); URL adapter/nguồn URL được phép (hợp đồng TBD). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Tại bước xác minh an toàn targetURL trước lưu CTA, gọi URL adapter sau validate local. Chưa chốt provider nên contract request URL/verdict và budget là TBD; adapter lỗi giữ CTA cũ, không tự coi hợp lệ.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-URL — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-ORG-ORG09-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-ORG-ORG09-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-ORG-ORG09-AC03: URL sai hoặc độc bị chặn; cập nhật lần hai thay CTA cũ; admin khác page không đổi được.

**Điểm cần xác nhận** OI-08

### **SFS-ORG-ORG10 Yêu cầu vô hiệu hóa trang**

**Nguồn** UC-ORG10 • FR-ORG-012 • SRS bảng UC-ORG10, khối B277 • arc42 §5. 1.3; §6.8

**Mục tiêu theo SRS** Đóng băng và gỡ trang doanh nghiệp khỏi kết quả tìm kiếm khi không còn hoạt động.

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Actor hỗ trợ theo SRS** Quản trị viên (Hệ thống)

**Tiền điều kiện theo SRS** PRE-01: Tài khoản thực hiện là Super Admin.

**Sự kiện kích hoạt theo SRS** Admin chọn 'Vô hiệu hóa trang doanh nghiệp'.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị cảnh báo về hậu quả vô hiệu hóa (ẩn trang, xóa liên kết nhân viên).  
 2\. Admin đánh dấu 'Tôi xác nhận' và nhập lý do.  
 3\. Hệ thống tạo yêu cầu vô hiệu hóa và chuyển cho Quản trị viên hệ thống phê duyệt.  
 4\. Khi phê duyệt, hệ thống chuyển trạng thái trang thành 'Vô hiệu hóa'.

**Luồng thay thế theo SRS** A1 — Nếu trang chưa từng chạy quảng cáo và không nợ cước phí, hệ thống có thể tự động vô hiệu hóa ngay mà không cần duyệt.

**Luồng ngoại lệ theo SRS** E1 — Trang đang chạy chiến dịch tuyển dụng/quảng cáo, hệ thống chặn việc vô hiệu hóa và yêu cầu đóng chiến dịch trước.

**Dữ liệu và ràng buộc theo SRS** Dữ liệu trang vẫn lưu trữ trong DB theo chính sách lưu giữ tối thiểu 30 ngày.

**Quy tắc nghiệp vụ theo SRS** BR-ORG-10: Các bài đăng thuộc trang sẽ bị ẩn. Thành viên đang có liên kết công việc với trang sẽ mất logo hiển thị trên hồ sơ.

**Hậu điều kiện thành công theo SRS** Trang bị vô hiệu hóa, ẩn khỏi người dùng công cộng.

**Hậu điều kiện thất bại / hủy theo SRS** Trang tiếp tục hoạt động.

**Interface đề xuất** POST /companies/{id}/deactivation

**Đầu vào và đầu ra** Lý do, xác nhận và expectedVersion; trả operationId/PENDING hoặc kết quả được phép theo policy.

**Transaction và trạng thái** ORG lưu request; khi duyệt fence page, kiểm job còn chạy, ẩn trang rồi theo dõi ACK owners; không tuyên bố xóa toàn hệ thống.

**Cộng tác và side effect** REC kiểm tuyển dụng; FE ẩn bài page; PRO giữ tên ẩn logo; SRCH loại page. Ads/billing ngoài scope.

**Dependency trong flow** PostgreSQL org; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau guard REC và quyền ORG, lưu deactivation operation/fence; publish lệnh tới FE/SRCH/owners và theo dõi ACK. Chỉ consumer owner thay dữ liệu của mình; không gọi Keycloak để khóa tất cả admin của page hay xóa Azure Blob Storage trực tiếp.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT, P-SAGA — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-ORG-ORG10-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-ORG-ORG10-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-ORG-ORG10-AC03: Trang còn tuyển không tự đóng; FE chậm vẫn phải không lộ bài qua kiểm page; không mất request khi consumer lỗi.

**Điểm cần xác nhận** OI-04 OI-05 OI-10

### **SFS-ORG-ORG-11 Xử lý yêu cầu xác minh trang doanh nghiệp**

**Nguồn** UC-ORG-11 • Chưa gán FR • SRS bảng UC-ORG-11, khối B526 • arc42 §5. 1.3; §6.3

**Mục tiêu theo SRS** Cho phép quản trị viên xem xét hồ sơ xác minh, phê duyệt hoặc từ chối yêu cầu và cập nhật trạng thái xác minh của trang doanh nghiệp.

**Actor chính theo SRS** Quản trị viên

**Actor hỗ trợ theo SRS** Không có trong luồng xét duyệt. Quản trị trang doanh nghiệp là người gửi yêu cầu và nhận kết quả xử lý.

**Tiền điều kiện theo SRS** PRE-01: Quản trị viên đã đăng nhập và được cấp quyền xử lý yêu cầu xác minh doanh nghiệp.  
 PRE-02: Có yêu cầu Chờ xét duyệt được tạo từ UC-ORG-06; hồ sơ và trang liên quan còn tồn tại.

**Sự kiện kích hoạt theo SRS** Quản trị viên mở một yêu cầu trong danh sách yêu cầu xác minh trang doanh nghiệp.

**Luồng chính theo SRS** 1\. Hệ thống kiểm tra quyền xử lý và hiển thị hồ sơ: thông tin doanh nghiệp, trang liên quan, người gửi, minh chứng, thời điểm và lịch sử yêu cầu.  
 2\. Quản trị viên xem thông tin, mở các minh chứng được cấp quyền và đối chiếu với thông tin trang theo tiêu chí xác minh của hệ thống.  
 3\. Khi hồ sơ đáp ứng tiêu chí, quản trị viên chọn Phê duyệt và nhập ghi chú xử lý nếu cần.  
 4\. Hệ thống hiển thị quyết định dự kiến; quản trị viên xác nhận phê duyệt.  
 5\. Hệ thống kiểm tra lại quyền, trạng thái Chờ xét duyệt và tình trạng hoạt động của trang; lưu quyết định, người xử lý và thời điểm, đồng thời chuyển yêu cầu sang Đã phê duyệt và trang sang Đã xác minh.  
 6\. Hệ thống ghi lịch sử xử lý, hiển thị kết quả và gửi thông báo cho quản trị trang đã gửi yêu cầu.

**Luồng thay thế theo SRS** A1 — Tại bước 3, hồ sơ không đáp ứng tiêu chí: quản trị viên chọn Từ chối và nhập lý do bắt buộc. Sau khi xác nhận, hệ thống kiểm tra lại quyền và trạng thái, lưu yêu cầu Đã từ chối, giữ trang ở trạng thái Chưa xác minh, ghi lịch sử và thông báo lý do cho người gửi.  
 A2 — Chưa đủ căn cứ để ra quyết định: quản trị viên đóng hồ sơ; yêu cầu giữ trạng thái Chờ xét duyệt.  
 A3 — Hủy tại màn hình xác nhận: không lưu quyết định.

**Luồng ngoại lệ theo SRS** E1 — Không có quyền xử lý: không cho xem minh chứng hoặc lưu quyết định. E2 — Yêu cầu đã được xử lý bởi người khác: thông báo trạng thái mới, không ghi đè quyết định. E3 — Trang đã ngừng hoạt động hoặc không còn đủ điều kiện: chặn phê duyệt và yêu cầu kiểm tra lại. E4 — Thiếu lý do từ chối hoặc không tải được minh chứng: yêu cầu bổ sung lý do hoặc tải lại; không phê duyệt khi chưa kiểm tra đủ hồ sơ. E5 — Lưu thất bại: không cập nhật một phần quyết định và trạng thái trang. Nếu chỉ gửi thông báo thất bại sau khi lưu, giữ kết quả đã lưu và ghi nhận để gửi lại thông báo.

**Dữ liệu và ràng buộc theo SRS** Dữ liệu gồm mã yêu cầu, mã trang, hồ sơ minh chứng, quyết định, lý do từ chối, ghi chú nội bộ, người xử lý và thời điểm. Lý do từ chối được gửi cho người yêu cầu; ghi chú nội bộ chỉ dành cho người có quyền. Hồ sơ minh chứng không công khai trên trang.

**Quy tắc nghiệp vụ theo SRS** BR-ORG-11: Chỉ xử lý yêu cầu đang Chờ xét duyệt. Phê duyệt phải cập nhật đồng thời yêu cầu và trạng thái xác minh của trang; từ chối bắt buộc có lý do. Mọi quyết định phải được ghi lịch sử, không cho sửa đè qua thao tác xét duyệt thông thường. Xác minh không tự cấp thêm quyền quản trị trang cho người gửi.

**Hậu điều kiện thành công theo SRS** Yêu cầu có quyết định cuối cùng, người xử lý, thời điểm và lịch sử. Phê duyệt thì trang được xác minh; từ chối thì trang chưa được xác minh và người gửi có thể biết lý do.

**Hậu điều kiện thất bại / hủy theo SRS** Khi hủy hoặc kiểm tra/lưu thất bại, không ghi nhận quyết định mới và không thay đổi trạng thái xác minh. Nếu có quyết định được người khác lưu trước đó, giữ nguyên quyết định đó.

**Quan hệ use-case theo SRS** Tiếp nhận yêu cầu do UC-ORG-06 tạo. Không có quan hệ include hoặc extend trực tiếp; gửi yêu cầu và xét duyệt là hai quy trình độc lập.

**Interface đề xuất** POST /admin/company-verifications/{requestId}/decision

**Đầu vào và đầu ra** APPROVE/REJECT, rejectReason, internalNote, expectedVersion; trả decision và trạng thái page.

**Transaction và trạng thái** Transaction ORG ghi decision, request status, verified flag, audit và outbox cùng lúc; terminal decision không bị ghi đè.

**Cộng tác và side effect** MED cấp evidence theo quyền reviewer; NOT nhận lý do công khai, không nhận internalNote.

**Dependency trong flow** PostgreSQL org; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau quyền/page guard, ORG commit page hoặc verification state+audit+outbox. Nhánh logo/evidence gọi MED metadata/usage; khi reviewer mở evidence, MED-X03 gọi storage sau AuthorizeFileRead. ORG không gọi Azure Blob Storage/Email Provider; NOT vận chuyển thông báo sau commit, không nhận internal note.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-ORG-ORG-11-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-ORG-ORG-11-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-ORG-ORG-11-AC03: Hai reviewer chỉ một thắng; reject thiếu lý do bị chặn; NOT lỗi vẫn giữ decision; verified không cấp role mới.

**Điểm cần xác nhận** OI-02 OI-10

# **7 REC Recruitment Service**

**Phạm vi và ownership** Sở hữu tin tuyển dụng, câu hỏi, tiêu chí sàng lọc, hồ sơ ứng tuyển, trạng thái xử lý, ghi chú, người phụ trách và việc làm đã lưu/ẩn. Jobs và Applications ở cùng service để khóa tin và chống nộp trùng mà không cần giao dịch phân tán.

**Dữ liệu sở hữu** Job, JobRevision, ScreeningQuestionSet, ScreeningCriteriaVersion, Application, ApplicationCVReference, AnswerSnapshot, StageHistory, InternalNote, Assignee, SavedJob, HiddenJob, ContactHistory; unique(jobId,candidateId), unique(userId,jobId) cho lưu/ẩn.

**Quy tắc xuyên workflow** Nộp một lần cho mỗi tin; một CV/đơn ≤5MB; CV tải cho đơn không thay CV chính. Kiểm tra trạng thái và deadline bằng giờ server trong transaction local (ranh giới deadline xem SFS-OI-01), không tin kết quả Search. Tối đa 10 câu hỏi; giữ phiên bản câu hỏi/câu trả lời đã nộp. Ghi chú nội bộ không được trả qua API ứng viên hoặc notification.

**Owner vận hành dự kiến** Nhóm Recruitment sở hữu job/application và stage; tiêu chí thuộc REC, kết quả suy luận thuộc AI.

**Danh mục dependency theo arc42 5.9** PostgreSQL rec; RabbitMQ. Không có nhà cung cấp nghiệp vụ trực tiếp khác được xác định. CV qua MED; AI qua AI; email qua NOT. Kiểm trạng thái tin và đơn là logic REC. Căn cứ: §5.6–5.8; UC-JOB02–07, JA01–10, AI06/08

**Nghiệm thu chung** Áp dụng AC-C01 đến AC-C08 phù hợp thao tác, arc42 NFR-E05/E07/E08/E11/E13/E14/E19/E20; các NFR hiệu năng và AI theo loại workload ở arc42 §10. Trạng thái kiểm thử hiện tại: chưa thực thi.

## **7.1 Thiết kế REC cho tiếp nhận hồ sơ và đối soát**

**Phạm vi.** Bổ sung triển khai cho UC-JA03/04/05/06, UC-JA02, UC-PRO-14 và MED-X02; không tạo use case mới. REC quyết định đơn đã nộp; PRO chỉ quản lý CV chính, MED giữ byte/version/usage. AI lỗi hoặc email lỗi không đảo một đơn đã commit. Contract liên quan: CT-REC, CT-MED, CT-PRO, CT-ORG và CT-IAM.

### **Operation và state machine**

ApplicationIntakeOperation có operationId, principalId, jobId, idempotencyKey, payloadHash, state, resourceId, reservationId, failureCode và version. Unique(principalId, action, jobId, idempotencyKey) chống gửi lại; payloadHash bao gồm job, CV version, questionSetVersion và answers đã chuẩn hóa. PREPARING chỉ chuyển sang COMMITTED hoặc ABORTED; trạng thái terminal không chuyển ngược. UNKNOWN là kết quả quan sát khi mất kết nối, không là stage tuyển dụng.

Job giữ trạng thái nghiệp vụ trong UC-JA02. Mọi lệnh đóng tin và tiếp nhận đơn dùng cùng khóa Job. Application giữ stage theo danh mục SRS, còn đồ thị chuyển stage đầy đủ thuộc SFS-OI-01; không tự thêm cạnh hoặc cho nộp lại sau rút. Unique(jobId,candidateId) giữ nguyên cho đến khi PO phê duyệt thay đổi.

### **Luồng commit và khóa dữ liệu**

1\. REC xác minh actor và facts cần thiết ngoài transaction khóa Job. Ghi bền vững operation PREPARING trước khi gọi MED ReserveFileUsage bằng cùng operationId. MED chỉ reserve một blob version READY, đúng purpose và người sở hữu; nếu trả UNKNOWN, truy lại cùng operation thay vì tạo key mới.

2\. REC mở transaction cuối, khóa operation trước rồi khóa Job theo thứ tự thống nhất. Kiểm operation vẫn PREPARING, job nhận đơn, phiên bản câu hỏi và constraint. Kiểm deadline tại admission check dưới khóa bằng giờ DB hiện tại sau khi lấy khóa; không dùng giờ client hoặc transaction-start timestamp có thể đã cũ sau khi chờ. Đây là baseline kỹ thuật để review tại SFS-OI-01, không tuyên bố PO đã chọn semantics commit-before-deadline.

3\. Cùng một commit ghi Application, AnswerSnapshot, ApplicationCVReference trỏ version bất biến, stage ban đầu theo SRS, operation COMMITTED và outbox ApplicationSubmitted. Chỉ sau commit mới trả 201 cùng applicationId. Không gọi gRPC, broker, storage hoặc AI khi đang giữ các khóa này. Ghi submittedAt/admittedAt theo mốc đã quy định; không gọi thời điểm đó là thời điểm commit vật lý.

4\. Relay phát sự kiện để MED finalize usage, NOT tạo delivery và AI xử lý khi đủ điều kiện. MED finalization thất bại được retry/đối soát; reservation vẫn bảo vệ CV. PRO thay/xóa primary reference không làm đổi CV đã nộp. Việc thực sự xóa byte phụ thuộc tất cả usage và retention, không chỉ trạng thái primary.

### **Timeout và bù an toàn**

Client nhận 202 chỉ khi operation đã lưu bền vững và có thể truy trạng thái. Mất response hoặc timeout commit phải đọc operation bằng cùng key; COMMITTED trả lại cùng đơn, PREPARING tiếp tục đối soát, ABORTED trả lỗi terminal. Nếu không truy được owner, báo chưa xác định; không nói đã rollback.

Nhánh hủy/reject phải khóa cùng operation và chuyển PREPARING → ABORTED. Nếu commit đã thắng thì không được hủy giả; nếu abort thắng thì transaction tạo đơn sau đó phải bị từ chối. MED chỉ release reservation khi owner chứng minh trạng thái terminal ABORTED đã fence commit muộn. NOT\_FOUND hoặc lease hết hạn không đủ bằng chứng. Release đến trước Reserve phải để tombstone cùng operation tại MED để một Reserve muộn không hồi sinh reservation.

MED finalize chỉ từ operation COMMITTED có resourceId, fileVersion và reservation khớp. Release một usage đã COMMITTED là thao tác lifecycle riêng có policy; không tái sử dụng abort để xóa CV đang phục vụ đơn. Worker đối soát ghi số lần, lỗi, nextAttempt và cảnh báo tuổi pending; sau vượt retry budget chuyển xử lý vận hành, không tự sửa thành thành công.

### **Constraint và chỉ mục cần có**

REC: unique(jobId,candidateId); unique(principalId,action,jobId,idempotencyKey); FK nội bộ Application→Job và snapshot→Application; version cho dữ liệu sửa đồng thời; index(jobId,stage,id) cho danh sách; index(state,nextAttemptAt) cho operation; outbox chưa gửi và inbox(consumer,eventId) unique. MED: unique(ownerService,operationId,purpose), guard không reserve file DELETING/DELETED; cập nhật ledger và cleanup dùng cùng khóa file/version. Không có foreign key xuyên database của service.

### **Acceptance criteria REC**

**AC-REC-R01.** Given cùng candidate/job; When gửi 20 request với key trùng hoặc khác; Then chỉ một Application, cùng key/payload trả cùng kết quả, key trùng/payload khác trả conflict.

**AC-REC-R02.** Given Job đang mở; When đóng tin và submit tranh cùng khóa; Then close commit trước làm submit bị từ chối; submit thắng khóa và đạt admission check thì đơn hợp lệ. Kiểm biên deadline sau thời gian chờ khóa theo SFS-OI-01.

**AC-REC-R03.** Given REC đã commit nhưng client mất response/broker dừng; When retry cùng key; Then vẫn một đơn, outbox pending được phát lại và MED không mất CV.

**AC-REC-R04.** Given PREPARING và callback chậm; When abort/cleanup chạy đồng thời commit; Then chỉ một terminal state thắng. Không có Application tham chiếu version đã bị giải phóng vì kết quả NOT\_FOUND tạm thời.

**AC-REC-R05.** Given primary CV version v1; When người dùng thay sang v2/xóa primary trong lúc submit; Then đơn dùng version đã chọn và được reserve hợp lệ, hoặc bị từ chối trước commit; không âm thầm đổi sang v2.

**AC-REC-R06.** Given quyền bị thu hồi hoặc câu hỏi đổi version; When submit; Then guard tương ứng chặn đúng theo contract; response không tiết lộ dữ liệu ngoài quyền. Given AI/email lỗi sau commit; Then đơn vẫn tồn tại và tác vụ phụ có trạng thái retry rõ ràng.

**Trade-off.** Khóa Job làm rõ thứ tự đóng tin–nộp đơn nhưng có thể thành điểm tranh chấp ở tin rất nóng. Chọn transaction ngắn, index phù hợp và retry deadlock hữu hạn; chỉ đổi sang cơ chế admission khác khi có benchmark và ADR. Operation ledger/fence tăng lưu trữ và vận hành, đổi lại tránh mất CV và xử lý an toàn khi không biết kết quả commit.

### **SFS-REC-AI06 Thiết lập tiêu chí sàng lọc**

**Nguồn** UC-AI06 • FR-AI-006 • SRS bảng UC-AI06, khối B226 • arc42 §5. 1.4; §6.7

**Mục tiêu theo SRS** Cung cấp tiêu chí cho AI để phục vụ việc sàng lọc hồ sơ tự động.

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Tiền điều kiện theo SRS** PRE-01: Tài khoản có quyền quản trị tuyển dụng trên trang doanh nghiệp.  
 PRE-02: Đang ở giao diện quản lý tin tuyển dụng.

**Sự kiện kích hoạt theo SRS** Quản trị viên chọn 'Thiết lập tiêu chí sàng lọc'.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị các tiêu chí chiết xuất từ JD (kinh nghiệm, kỹ năng, học vấn).  
 2\. Quản trị viên phân loại tiêu chí thành 'Bắt buộc' và 'Ưu tiên'.  
 3\. Quản trị viên điều chỉnh trọng số (nếu có) và lưu.  
 4\. Hệ thống ghi nhận cấu hình sàng lọc cho vị trí này.

**Luồng ngoại lệ theo SRS** E1 — Thiếu tiêu chí bắt buộc, hệ thống cảnh báo và yêu cầu chọn ít nhất 1 tiêu chí bắt buộc.

**Dữ liệu và ràng buộc theo SRS** Tiêu chí phải có nguồn gốc từ JD hoặc chọn từ thư viện chuẩn của hệ thống.

**Quy tắc nghiệp vụ theo SRS** BR-AI-07: Các tiêu chí bắt buộc (Must-have) nếu ứng viên không đạt sẽ bị đánh dấu 'Không phù hợp' ngay lập tức.

**Hậu điều kiện thành công theo SRS** Tiêu chí sàng lọc được lưu thành công.

**Hậu điều kiện thất bại / hủy theo SRS** Tiêu chí giữ nguyên trạng thái cũ.

**Interface đề xuất** PUT /jobs/{id}/screening-criteria

**Đầu vào và đầu ra** Tiêu chí, nguồn JD/catalogue, mustHave, weight nếu có, expectedVersion; trả criteriaVersion.

**Transaction và trạng thái** REC sở hữu criteria; lưu version mới, không ghi đè bộ đã dùng chấm kết quả cũ.

**Cộng tác và side effect** ORG kiểm quyền; AI có thể đề xuất tiêu chí nhưng người quản trị xác nhận tại REC.

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau facts/quyền từ owner, REC ghi thay đổi Job/Application/criteria/preference và outbox theo Cộng tác; broker dùng sau commit, không nằm trong transaction khóa Job. Email/AI là side effect tại NOT/AI, REC không gọi provider. Internal note không vào payload notification.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-REC-AI06-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-REC-AI06-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-REC-AI06-AC03: Không có must-have bị chặn; tiêu chí không nguồn bị từ chối; AI không tự ghi criteria; sửa version không đổi lịch sử chấm.

**Điểm cần xác nhận** OI-13

### **SFS-REC-AI08 Xem xét kết quả AI và duyệt danh sách ứng viên**

**Nguồn** UC-AI08 • FR-AI-008 • SRS bảng UC-AI08, khối B232 • arc42 §5. 1.4; §6.7

**Mục tiêu theo SRS** Quyết định cuối cùng thuộc về con người; xác nhận hoặc từ chối đề xuất của AI.

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Tiền điều kiện theo SRS** PRE-01: Có kết quả sàng lọc từ UC-AI07.

**Sự kiện kích hoạt theo SRS** Quản trị viên mở xem một hồ sơ ứng viên đã được AI phân tích.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị CV gốc kèm bảng phân tích của AI.  
 2\. Quản trị viên xem xét đối chiếu.  
 3\. Quản trị viên quyết định: 'Chuyển vòng phỏng vấn', 'Loại', hoặc 'Lưu hồ sơ'.  
 4\. Hệ thống cập nhật trạng thái ứng viên.  
 5\. Quản trị viên có thể ghi chú lý do không đồng ý với AI để huấn luyện lại (Feedback).

**Dữ liệu và ràng buộc theo SRS** Feedback của quản trị viên được lưu để cải thiện mô hình AI.

**Quy tắc nghiệp vụ theo SRS** BR-AI-09: Kết quả của AI KHÔNG tự động thay đổi trạng thái của ứng viên sang 'Từ chối' hoặc 'Được tuyển' nếu chưa có con người duyệt.

**Hậu điều kiện thành công theo SRS** Trạng thái ứng viên được cập nhật.

**Hậu điều kiện thất bại / hủy theo SRS** Không có

**Interface đề xuất** GET /applications/{id}/ai-review; PATCH stage tại REC

**Đầu vào và đầu ra** ResultId/version, quyết định con người, feedback tùy chọn; trả stage/history.

**Transaction và trạng thái** REC xác thực result thuộc application và còn đúng input/criteriaVersion; lưu quyết định độc lập điểm AI.

**Cộng tác và side effect** AI cấp kết quả/căn cứ; ORG quyền reviewer; feedback gửi AI theo policy mục đích được duyệt.

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Dữ liệu authoritative ở PostgreSQL REC; gọi ORG hoặc AI chỉ như phần Cộng tác khi cần facts/result. Không có external provider trực tiếp ngoài DB/telemetry; đọc kết quả AI08 không đồng nghĩa gọi lại LLM. SavedJob command không bắt buộc phát notification hoặc dùng broker.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-REC-AI08-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-REC-AI08-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-REC-AI08-AC03: Result lỗi thời phải cảnh báo/chạy lại trước dùng; không tự rejected vì score thấp; feedback không lộ notes cho ứng viên.

**Điểm cần xác nhận** OI-06 OI-13

### **SFS-REC-JOB02 Xem chi tiết việc làm**

**Nguồn** UC-JOB02 • FR-JOB-002, FR-JOB-010 • SRS bảng UC-JOB02, khối B330 • arc42 §5. 1.4; §6.2/7

**Mục tiêu theo SRS** Hiển thị toàn bộ thông tin chi tiết của một tin tuyển dụng để ứng viên đánh giá.

**Actor chính theo SRS** Ứng viên

**Tiền điều kiện theo SRS** PRE-01: Tin tuyển dụng tồn tại và đang ở trạng thái hiệu lực.

**Sự kiện kích hoạt theo SRS** Ứng viên bấm vào một tin tuyển dụng từ danh sách kết quả (UC-JOB01), danh sách đã lưu (UC-JOB03) hoặc danh sách đề xuất (UC-JOB05).

**Luồng chính theo SRS** 1\. Hệ thống tải và hiển thị toàn bộ thông tin tin tuyển dụng: Chức danh, Tên doanh nghiệp, Mô tả công việc, Yêu cầu ứng viên, Địa điểm, Hình thức làm việc, Mức lương (nếu có), Thời gian đăng, Hạn nộp hồ sơ.  
 2\. Hệ thống hiển thị nút 'Ứng tuyển', nút 'Lưu việc làm', và nhãn trạng thái tuyển dụng (đang tuyển / đóng / hết hạn).  
 3\. Hệ thống hiển thị thông tin doanh nghiệp liên quan và cấp bậc, kinh nghiệm liên quan.

**Luồng thay thế theo SRS** A1 — Tin đã đóng hoặc hết hạn: nút 'Ứng tuyển' bị vô hiệu hóa; hiển thị nhãn trạng thái rõ ràng.  
 A2 — Ứng viên chọn lưu/bỏ lưu: kích hoạt UC-JOB04.

**Luồng ngoại lệ theo SRS** E1 — Tin bị xóa sau khi ứng viên đã mở liên kết: hệ thống hiển thị thông báo 'Tin tuyển dụng này không còn tồn tại'.

**Dữ liệu và ràng buộc theo SRS** Hạn nộp hồ sơ và thời gian đăng phải được hiển thị ở định dạng thân thiện (vd: 'Còn 3 ngày').

**Quy tắc nghiệp vụ theo SRS** BR-JOB-03: Tin đã đóng hoặc hết hạn vẫn hiển thị để tham khảo nhưng không cho phép ứng tuyển.

**Hậu điều kiện thành công theo SRS** Toàn bộ thông tin tin tuyển dụng được hiển thị đúng và đủ.

**Hậu điều kiện thất bại / hủy theo SRS** Không hiển thị nội dung, thông báo lỗi phù hợp.

**Quan hệ use-case theo SRS** \<\<extend\>\> UC-JOB04 (điểm mở rộng: khi ứng viên bấm nút 'Lưu' hoặc 'Bỏ lưu' tại bước 2; điều kiện: chọn lưu/bỏ lưu).

**Interface đề xuất** GET /jobs/{id}

**Đầu vào và đầu ra** JobId; trả chi tiết, effectiveStatus và canApply.

**Transaction và trạng thái** REC tính trạng thái theo server time; xem không đổi trạng thái application.

**Cộng tác và side effect** ORG cấp tên/trạng thái doanh nghiệp; dữ liệu public được lọc trước trả.

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Dữ liệu authoritative ở PostgreSQL REC; gọi ORG hoặc AI chỉ như phần Cộng tác khi cần facts/result. Không có external provider trực tiếp ngoài DB/telemetry; đọc kết quả AI08 không đồng nghĩa gọi lại LLM. SavedJob command không bắt buộc phát notification hoặc dùng broker.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-REC-JOB02-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-REC-JOB02-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-REC-JOB02-AC03: Tin đóng/hết hạn còn xem tham khảo nhưng canApply=false; tin xóa không lộ nội dung; cờ đóng ưu tiên deadline.

**Điểm cần xác nhận** OI-06

### **SFS-REC-JOB03 Xem việc làm đã lưu**

**Nguồn** UC-JOB03 • FR-JOB-004 • SRS bảng UC-JOB03, khối B333 • arc42 §5. 1.4; §6.2/7

**Mục tiêu theo SRS** Hiển thị danh sách các việc làm mà ứng viên đã đánh dấu lưu lại để theo dõi.

**Actor chính theo SRS** Ứng viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập.

**Sự kiện kích hoạt theo SRS** Ứng viên truy cập mục 'Việc làm đã lưu'.

**Luồng chính theo SRS** 1\. Hệ thống truy vấn danh sách các tin tuyển dụng ứng viên đã lưu.  
 2\. Hệ thống hiển thị danh sách, phản ánh trạng thái hiện tại của từng tin (Đang tuyển / Đã đóng / Đã hết hạn).  
 3\. Ứng viên có thể bấm vào một tin để xem chi tiết (UC-JOB02).  
 4\. Ứng viên có thể bỏ lưu trực tiếp từ danh sách (kích hoạt UC-JOB04).

**Luồng ngoại lệ theo SRS** E1 — Chưa có việc làm nào được lưu: hệ thống hiển thị trạng thái trống và gợi ý tìm kiếm.

**Dữ liệu và ràng buộc theo SRS** Danh sách phản ánh trạng thái hiện tại của tin, không lưu snapshot cũ.

**Quy tắc nghiệp vụ theo SRS** BR-JOB-04: Tin đã đóng hoặc hết hạn trong danh sách lưu được đánh dấu rõ ràng để ứng viên biết cơ hội không còn.

**Hậu điều kiện thành công theo SRS** Danh sách việc làm đã lưu được hiển thị với trạng thái cập nhật.

**Hậu điều kiện thất bại / hủy theo SRS** Không hiển thị danh sách.

**Interface đề xuất** GET /me/saved-jobs

**Đầu vào và đầu ra** Cursor; trả danh sách reference với trạng thái Job hiện hành.

**Transaction và trạng thái** REC đọc SavedJob và Job cùng owner; không dùng snapshot khi bookmark.

**Cộng tác và side effect** ORG facts cho doanh nghiệp nếu cần; không cần SRCH để đọc danh sách đã lưu.

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Dữ liệu authoritative ở PostgreSQL REC; gọi ORG hoặc AI chỉ như phần Cộng tác khi cần facts/result. Không có external provider trực tiếp ngoài DB/telemetry; đọc kết quả AI08 không đồng nghĩa gọi lại LLM. SavedJob command không bắt buộc phát notification hoặc dùng broker.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-REC-JOB03-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-REC-JOB03-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-REC-JOB03-AC03: Tin đóng vẫn có nhãn; không có saved trả rỗng; tài khoản khác không đọc danh sách.

**Điểm cần xác nhận** Không bổ sung policy mới

### **SFS-REC-JOB04 Lưu / Bỏ lưu việc làm**

**Nguồn** UC-JOB04 • FR-JOB-004 • SRS bảng UC-JOB04, khối B336 • arc42 §5. 1.4; §6.2/7

**Mục tiêu theo SRS** Cho phép ứng viên đánh dấu hoặc bỏ đánh dấu việc làm để theo dõi sau.

**Actor chính theo SRS** Ứng viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập.  
 PRE-02: Đang xem tin tuyển dụng (từ UC-JOB02) hoặc đang ở danh sách (UC-JOB01, UC-JOB03, UC-JOB05).

**Sự kiện kích hoạt theo SRS** Ứng viên bấm nút biểu tượng lưu (bookmark) trên một tin tuyển dụng.

**Luồng chính theo SRS** 1\. Hệ thống tiếp nhận yêu cầu lưu/bỏ lưu.  
 2\. Nếu chưa lưu: hệ thống thêm tin vào danh sách lưu của ứng viên và chuyển biểu tượng sang trạng thái 'Đã lưu'.  
 3\. Nếu đã lưu: hệ thống xóa tin khỏi danh sách lưu và chuyển biểu tượng về trạng thái 'Chưa lưu'.  
 4\. Hệ thống hiển thị thông báo xác nhận ngắn (toast).

**Luồng ngoại lệ theo SRS** E1 — Lỗi kết nối: hệ thống hiển thị thông báo lỗi và không thay đổi trạng thái lưu.

**Dữ liệu và ràng buộc theo SRS** Một tin tuyển dụng không được xuất hiện trùng lặp trong danh sách đã lưu.

**Quy tắc nghiệp vụ theo SRS** BR-JOB-05: Thao tác lưu/bỏ lưu có hiệu lực ngay lập tức, không cần tải lại trang.

**Hậu điều kiện thành công theo SRS** Trạng thái lưu được cập nhật và đồng bộ trên tất cả giao diện hiển thị tin.

**Hậu điều kiện thất bại / hủy theo SRS** Trạng thái lưu không thay đổi.

**Quan hệ use-case theo SRS** Extended by UC-JOB02, UC-JOB01, UC-JOB05.

**Interface đề xuất** PUT hoặc DELETE /me/saved-jobs/{jobId}

**Đầu vào và đầu ra** JobId và trạng thái đích qua method; trả saved boolean.

**Transaction và trạng thái** Unique principal/job; PUT hoặc DELETE idempotent thay cho endpoint toggle dễ đảo khi retry.

**Cộng tác và side effect** Không bắt buộc event tới NOT; REC cập nhật UI từ response.

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Dữ liệu authoritative ở PostgreSQL REC; gọi ORG hoặc AI chỉ như phần Cộng tác khi cần facts/result. Không có external provider trực tiếp ngoài DB/telemetry; đọc kết quả AI08 không đồng nghĩa gọi lại LLM. SavedJob command không bắt buộc phát notification hoặc dùng broker.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-REC-JOB04-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-REC-JOB04-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-REC-JOB04-AC03: PUT hai lần chỉ một bookmark; DELETE hai lần vẫn unsaved; mất response retry không bật ngược.

**Điểm cần xác nhận** Không bổ sung policy mới

### **SFS-REC-JOB06 Ẩn việc làm không phù hợp**

**Nguồn** UC-JOB06 • FR-JOB-007 • SRS bảng UC-JOB06, khối B342 • arc42 §5. 1.4; §6.2/7

**Mục tiêu theo SRS** Cho phép ứng viên loại bỏ một tin tuyển dụng khỏi danh sách đề xuất khi nó không phù hợp.

**Actor chính theo SRS** Ứng viên

**Tiền điều kiện theo SRS** PRE-01: Đang ở danh sách việc làm đề xuất (UC-JOB05).

**Sự kiện kích hoạt theo SRS** Ứng viên chọn 'Không phù hợp' hoặc biểu tượng ẩn trên một tin đề xuất.

**Luồng chính theo SRS** 1\. Hệ thống ghi nhận yêu cầu ẩn tin này khỏi đề xuất của ứng viên.

 2\. Hệ thống gọi UC-JOB07 để kiểm tra và cập nhật trạng thái tuyển dụng của tin.

 3\. Hệ thống xóa tin khỏi danh sách đề xuất hiện tại (không cần tải lại trang).

 4\. Hệ thống lưu phản hồi này để cải thiện các đề xuất sau.

**Luồng ngoại lệ theo SRS** E1 — Lỗi lưu phản hồi: tin vẫn được ẩn trong phiên hiện tại nhưng có thể xuất hiện lại sau khi tải lại trang.

**Dữ liệu và ràng buộc theo SRS** Danh sách tin đã ẩn được lưu theo tài khoản ứng viên.

**Quy tắc nghiệp vụ theo SRS** BR-JOB-08: Phản hồi 'Không phù hợp' được sử dụng để tinh chỉnh thuật toán đề xuất cho ứng viên đó.

 BR-JOB-09: Ứng viên không thể hoàn tác thao tác ẩn tin từ giao diện người dùng thông thường.

**Hậu điều kiện thành công theo SRS** Tin bị ẩn khỏi danh sách đề xuất của ứng viên.

**Hậu điều kiện thất bại / hủy theo SRS** Tin tiếp tục xuất hiện trong danh sách đề xuất.

**Quan hệ use-case theo SRS** Extended by UC-JOB05.

 \<\<include\>\> UC-JOB07 (tại bước 2: gọi UC-JOB07 để xác minh và hiển thị đúng trạng thái của tin).

**Interface đề xuất** PUT /me/hidden-jobs/{jobId}

**Đầu vào và đầu ra** JobId, feedback; trả hidden và trạng thái tuyển dụng.

**Transaction và trạng thái** REC sở hữu HiddenJob unique principal/job; persist rồi phát feedback; client ẩn tạm không phải đã lưu server.

**Cộng tác và side effect** AI nhận HiddenJobChanged để lọc/rank; UC-JOB07 do REC tính, ứng viên không đổi Job status.

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau facts/quyền từ owner, REC ghi thay đổi Job/Application/criteria/preference và outbox theo Cộng tác; broker dùng sau commit, không nằm trong transaction khóa Job. Email/AI là side effect tại NOT/AI, REC không gọi provider. Internal note không vào payload notification.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-REC-JOB06-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-REC-JOB06-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-REC-JOB06-AC03: Job ẩn thành công không trở lại gợi ý; AI index cũ vẫn bị lọc; lỗi lưu chỉ ẩn phiên và báo chưa đồng bộ.

**Điểm cần xác nhận** Không bổ sung policy mới

### **SFS-REC-JOB07 Xác định và hiển thị trạng thái tuyển dụng**

**Nguồn** UC-JOB07 • FR-JOB-010 • SRS bảng UC-JOB07, khối B345 • arc42 §5. 1.4; §6.2/7

**Mục tiêu theo SRS** Đảm bảo trạng thái của tin tuyển dụng (Đang tuyển / Đã đóng / Đã hết hạn) luôn được xác định đúng và hiển thị nhất quán trên toàn hệ thống.

**Actor chính theo SRS** Hệ thống bên ngoài

**Tiền điều kiện theo SRS** PRE-01: Có một tin tuyển dụng cần xác định trạng thái.

**Sự kiện kích hoạt theo SRS** Được gọi tự động từ UC-JOB06 (bước 2), hoặc khi hệ thống render bất kỳ giao diện nào chứa tin tuyển dụng.

**Luồng chính theo SRS** 1\. Hệ thống tra cứu trạng thái của tin: ngày hết hạn, cờ 'Đóng tuyển' từ nhà tuyển dụng.

 2\. Hệ thống xác định trạng thái: Đang tuyển / Đã hết hạn (quá ngày) / Đã đóng (nhà tuyển dụng đóng thủ công).

 3\. Hệ thống gắn nhãn trạng thái vào tin và trả về cho use case gọi.

 4\. Nếu trạng thái là Đóng hoặc Hết hạn, hệ thống vô hiệu hóa nút 'Ứng tuyển' và ngăn tiếp nhận hồ sơ mới.

**Luồng ngoại lệ theo SRS** E1 — Dữ liệu trạng thái không nhất quán (ngày hết hạn chưa qua nhưng cờ đóng được bật): hệ thống ưu tiên cờ đóng và hiển thị 'Đã đóng tuyển'.

**Dữ liệu và ràng buộc theo SRS** Trạng thái phải được kiểm tra theo thời gian thực, không dùng cache cũ quá 5 phút.

**Quy tắc nghiệp vụ theo SRS** BR-JOB-10: Tin ở trạng thái Đóng hoặc Hết hạn không được tiếp nhận thêm hồ sơ ứng tuyển mới.

 BR-JOB-11: Trạng thái được ưu tiên theo thứ tự: Đã đóng \> Đã hết hạn \> Đang tuyển.

**Hậu điều kiện thành công theo SRS** Trạng thái tin được xác định và nhãn hiển thị đúng.

**Hậu điều kiện thất bại / hủy theo SRS** Tin được hiển thị với trạng thái mặc định là 'Không xác định'.

**Quan hệ use-case theo SRS** Included by UC-JOB06.

**Interface đề xuất** RPC BatchEligibleJobs hoặc hàm GetEffectiveJobStatus

**Đầu vào và đầu ra** JobIds; trả trạng thái, deadline, version và canApply.

**Transaction và trạng thái** Read-only REC; thứ tự Closed \> Expired \> Open, paused không được nộp theo JA02; submit vẫn recheck local.

**Cộng tác và side effect** SRCH và AI gọi batch; không tạo service bên ngoài cho actor kỹ thuật của SRS.

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Dữ liệu authoritative ở PostgreSQL REC; gọi ORG hoặc AI chỉ như phần Cộng tác khi cần facts/result. Không có external provider trực tiếp ngoài DB/telemetry; đọc kết quả AI08 không đồng nghĩa gọi lại LLM. SavedJob command không bắt buộc phát notification hoặc dùng broker.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-REC-JOB07-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-REC-JOB07-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-REC-JOB07-AC03: Tin paused không eligible; close=true thắng deadline tương lai; trạng thái unknown không cho nộp.

**Điểm cần xác nhận** OI-11

### **SFS-REC-JA03 Nộp hồ sơ ứng tuyển**

**Nguồn** UC-JA03 • FR-JA-012 • SRS bảng UC-JA03, khối B350 • arc42 §5. 1.4; §6.2/7

**Mục tiêu theo SRS** Cho phép ứng viên hoàn tất và nộp hồ sơ ứng tuyển vào một tin tuyển dụng đang mở.

**Actor chính theo SRS** Ứng viên

**Tiền điều kiện theo SRS** PRE-01: Ứng viên đã đăng nhập.  
 PRE-02: Tin tuyển dụng đang ở trạng thái 'Đang tuyển' (chưa đóng, chưa hết hạn).  
 PRE-03: Ứng viên chưa nộp hồ sơ cho tin này trước đó.

**Sự kiện kích hoạt theo SRS** Ứng viên bấm nút 'Ứng tuyển ngay' trên trang chi tiết việc làm (UC-JOB02).

**Luồng chính theo SRS** 1\. Hệ thống mở form ứng tuyển.  
 2\. \<\<include\>\> UC-JA04 (Cung cấp CV ứng tuyển).  
 3\. Nếu tin có câu hỏi sàng lọc, \<\<extend\>\> UC-JA06 (Trả lời câu hỏi sàng lọc).  
 4\. \<\<include\>\> UC-JA05 (Kiểm tra dữ liệu ứng tuyển).  
 5\. Nếu kiểm tra thành công, ứng viên xem lại hồ sơ và bấm 'Nộp hồ sơ'.  
 6\. Hệ thống tạo mã hồ sơ ứng tuyển duy nhất, ghi nhận thời điểm nộp và thông báo cho ứng viên.  
 7\. Hệ thống gửi xác nhận đến ứng viên.

**Luồng thay thế theo SRS** A1 — Ứng viên hủy trước khi nộp: hệ thống hủy phiên ứng tuyển, không lưu bất kỳ dữ liệu nào.

**Luồng ngoại lệ theo SRS** E1 — Tin tuyển dụng đã đóng trong khi ứng viên đang điền form: hệ thống thông báo và từ chối tiếp nhận hồ sơ.  
 E2 — Kiểm tra dữ liệu (UC-JA05) phát hiện lỗi: ứng viên phải sửa trước khi được phép nộp.

**Dữ liệu và ràng buộc theo SRS** Mỗi ứng viên chỉ được nộp 1 hồ sơ cho mỗi tin tuyển dụng. Mã hồ sơ là định danh duy nhất trong hệ thống.

**Quy tắc nghiệp vụ theo SRS** BR-JA-01: Không cho phép nộp trùng hồ sơ cho cùng một tin tuyển dụng.  
 BR-JA-02: Mã hồ sơ duy nhất không đồng nghĩa với việc cho phép nộp nhiều lần.

**Hậu điều kiện thành công theo SRS** Hồ sơ ứng tuyển được lưu với mã duy nhất; ứng viên và nhà tuyển dụng đều nhận thông báo.

**Hậu điều kiện thất bại / hủy theo SRS** Không có hồ sơ nào được tạo.

**Quan hệ use-case theo SRS** \<\<include\>\> UC-JA04 (tại bước 2).  
 \<\<include\>\> UC-JA05 (tại bước 4).  
 \<\<extend\>\> UC-JA06 (điểm mở rộng tại bước 3; điều kiện: tin có câu hỏi sàng lọc).

**Interface đề xuất** POST /jobs/{id}/applications

**Đầu vào và đầu ra** CV fileVersion/usage, questionSetVersion, answers, idempotencyKey; trả applicationId/submittedAt/stage.

**Transaction và trạng thái** REC reserve MED trước transaction; khóa Job, kiểm deadline và questionVersion, unique candidate/job, lưu Application+AnswerSnapshot+outbox; commit xong mới xác nhận.

**Cộng tác và side effect** PRO cấp primary nếu chọn; MED ReserveUsage; ApplicationSubmitted tới NOT/AI/MED. MED đối soát GetApplicationUsageStatus khi không rõ commit.

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau facts/quyền từ owner, REC ghi thay đổi Job/Application/criteria/preference và outbox theo Cộng tác; broker dùng sau commit, không nằm trong transaction khóa Job. Email/AI là side effect tại NOT/AI, REC không gọi provider. Internal note không vào payload notification. Ngay trước transaction tạo Application, reserve CV tại MED; sau commit finalize theo ApplicationSubmitted. Nếu mất response, tra application operation trước release; không gọi Azure Blob Storage trực tiếp và không rollback đơn vì AI/email lỗi.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT, P-USAGE — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-REC-JA03-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-REC-JA03-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-REC-JA03-AC03: Hai key khác nhau vẫn chỉ một đơn; close thắng thì từ chối; broker lỗi không mất đơn; retry cùng key trả cùng ID; CV mới không thay primary.

**Điểm cần xác nhận** OI-01 OI-06 OI-10

### **SFS-REC-JA04 Cung cấp CV ứng tuyển**

**Nguồn** UC-JA04 • FR-JA-007 • SRS bảng UC-JA04, khối B353 • arc42 §5. 1.4; §6.2/7

**Mục tiêu theo SRS** Cho phép ứng viên xác định CV được đính kèm vào hồ sơ ứng tuyển.

**Actor chính theo SRS** Ứng viên

**Tiền điều kiện theo SRS** PRE-01: Đang trong luồng nộp hồ sơ (UC-JA03).

**Sự kiện kích hoạt theo SRS** Được gọi tự động từ UC-JA03 tại bước 2\.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị tùy chọn: Dùng CV đang lưu trong hồ sơ (UC-PRO-14) hoặc Tải lên tệp CV mới.  
 2\. Ứng viên chọn một trong hai tùy chọn.  
 3\. Nếu tải lên mới: ứng viên chọn tệp từ thiết bị, hệ thống kiểm tra định dạng và dung lượng.  
 4\. Hệ thống gắn CV đã chọn vào hồ sơ ứng tuyển đang xử lý.

**Luồng ngoại lệ theo SRS** E1 — Tệp CV tải lên sai định dạng hoặc vượt dung lượng: hệ thống từ chối và yêu cầu chọn lại.

**Dữ liệu và ràng buộc theo SRS** Mỗi hồ sơ ứng tuyển chỉ đính kèm được 1 CV. Định dạng PDF/DOCX, tối đa 5MB.

**Quy tắc nghiệp vụ theo SRS** BR-JA-03: CV tải lên tạm thời không thay thế CV lưu trong hồ sơ nghề nghiệp chính (UC-PRO-14).

**Hậu điều kiện thành công theo SRS** CV được gắn vào phiên ứng tuyển, sẵn sàng cho bước tiếp theo.

**Hậu điều kiện thất bại / hủy theo SRS** Phiên ứng tuyển chờ ứng viên cung cấp CV hợp lệ.

**Quan hệ use-case theo SRS** Included by UC-JA03.

**Interface đề xuất** Bước chọn CV trong form; POST /media/uploads nếu tải mới

**Đầu vào và đầu ra** Nguồn primary hoặc upload và fileVersion; trả lựa chọn CV hợp lệ cho submit.

**Transaction và trạng thái** REC chưa tạo Application khi mới chọn; MED giữ upload tạm; không viết PrimaryCVReference.

**Cộng tác và side effect** PRO trả primary hợp lệ; MED kiểm PDF/DOCX 5MB và READY; JA03 giữ usage khi submit.

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Tại chọn/kiểm/mở CV, REC lấy reference/state/quyền qua PRO/MED. MED-X01 hoặc X03 thực hiện storage/scan; form và validation không gọi LLM hoặc Email Provider. JA08 cần owner authorization hiện hành trước stream, callback REC không gọi lại MED.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-REC-JA04-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-REC-JA04-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-REC-JA04-AC03: Một đơn chỉ một CV; upload ứng tuyển không thay primary; hủy form không tạo đơn, file tạm đi cleanup có policy.

**Điểm cần xác nhận** OI-01 OI-10

### **SFS-REC-JA05 Kiểm tra dữ liệu ứng tuyển**

**Nguồn** UC-JA05 • FR-JA-009 • SRS bảng UC-JA05, khối B356 • arc42 §5. 1.4; §6.2/7

**Mục tiêu theo SRS** Xác minh tính hợp lệ và đầy đủ của toàn bộ dữ liệu hồ sơ trước khi cho phép nộp.

**Actor chính theo SRS** Hệ thống bên ngoài

**Tiền điều kiện theo SRS** PRE-01: Đang trong luồng nộp hồ sơ (UC-JA03), sau khi ứng viên đã hoàn tất cung cấp CV và trả lời câu hỏi.

**Sự kiện kích hoạt theo SRS** Được gọi tự động từ UC-JA03 tại bước 4\.

**Luồng chính theo SRS** 1\. Hệ thống kiểm tra CV đã được cung cấp.  
 2\. Hệ thống kiểm tra tất cả câu hỏi sàng lọc bắt buộc đã được trả lời hợp lệ.  
 3\. Hệ thống kiểm tra định dạng dữ liệu của các trường bổ sung (nếu có).  
 4\. Nếu tất cả hợp lệ: trả kết quả 'Thành công' cho UC-JA03.

**Luồng ngoại lệ theo SRS** E1 — Phát hiện lỗi: hệ thống trả về danh sách lỗi cụ thể, chặn nộp và hiển thị thông báo yêu cầu sửa.

**Dữ liệu và ràng buộc theo SRS** Câu hỏi sàng lọc đánh dấu bắt buộc phải có câu trả lời hợp lệ trước khi nộp.

**Quy tắc nghiệp vụ theo SRS** BR-JA-04: Câu hỏi tùy chọn (không bắt buộc) có thể bỏ qua.  
 BR-JA-05: Câu hỏi bắt buộc với dạng số phải là số hợp lệ (không âm).

**Hậu điều kiện thành công theo SRS** Dữ liệu được xác nhận hợp lệ; UC-JA03 tiếp tục sang bước nộp.

**Hậu điều kiện thất bại / hủy theo SRS** UC-JA03 bị chặn; ứng viên phải sửa lỗi.

**Quan hệ use-case theo SRS** Included by UC-JA03.

**Interface đề xuất** Hàm ValidateApplication và tùy chọn POST /jobs/{id}/applications/validate

**Đầu vào và đầu ra** FileVersion, answers, questionSetVersion; trả valid và fieldErrors.

**Transaction và trạng thái** Không commit Application; validation preview không giữ chỗ tuyển và không thay guard khi submit.

**Cộng tác và side effect** MED facts file và quyền; ORG facts page nếu cần; hàm thực thi REC, không external actor riêng.

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Tại chọn/kiểm/mở CV, REC lấy reference/state/quyền qua PRO/MED. MED-X01 hoặc X03 thực hiện storage/scan; form và validation không gọi LLM hoặc Email Provider. JA08 cần owner authorization hiện hành trước stream, callback REC không gọi lại MED.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-REC-JA05-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-REC-JA05-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-REC-JA05-AC03: Số bắt buộc âm bị chặn; optional trống được phép; preview valid rồi Job đóng vẫn từ chối submit.

**Điểm cần xác nhận** OI-11

### **SFS-REC-JA06 Trả lời câu hỏi sàng lọc**

**Nguồn** UC-JA06 • FR-JA-008 • SRS bảng UC-JA06, khối B359 • arc42 §5. 1.4; §6.2/7

**Mục tiêu theo SRS** Cho phép ứng viên trả lời bộ câu hỏi sàng lọc mà nhà tuyển dụng thiết lập cho tin tuyển dụng.

**Actor chính theo SRS** Ứng viên

**Tiền điều kiện theo SRS** PRE-01: Đang trong luồng nộp hồ sơ (UC-JA03) và tin tuyển dụng có cấu hình câu hỏi sàng lọc.

**Sự kiện kích hoạt theo SRS** Được kích hoạt tự động từ UC-JA03 tại bước 3 khi tin tuyển dụng có câu hỏi sàng lọc.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị danh sách câu hỏi sàng lọc của tin (được cấu hình tại UC-JA01).  
 2\. Hệ thống phân biệt rõ ràng câu hỏi bắt buộc (có dấu \*) và câu hỏi tùy chọn.  
 3\. Ứng viên trả lời các câu hỏi theo đúng loại dữ liệu yêu cầu (Có/Không, số, văn bản tự do).  
 4\. Ứng viên hoàn tất và hệ thống ghi nhận câu trả lời vào hồ sơ ứng tuyển.

**Luồng thay thế theo SRS** A1 — Câu hỏi tùy chọn: ứng viên có thể bỏ qua mà không ảnh hưởng đến việc nộp hồ sơ.

**Luồng ngoại lệ theo SRS** E1 — Câu hỏi bắt buộc bị để trống hoặc sai định dạng: UC-JA05 sẽ phát hiện và báo lỗi ở bước kiểm tra.

**Dữ liệu và ràng buộc theo SRS** Câu trả lời được lưu gắn với hồ sơ ứng tuyển, hiển thị cho nhà tuyển dụng khi xem hồ sơ.

**Quy tắc nghiệp vụ theo SRS** BR-JA-06: Câu hỏi bắt buộc phải được trả lời hợp lệ trước khi UC-JA05 cho phép tiếp tục.

**Hậu điều kiện thành công theo SRS** Câu trả lời được lưu trong hồ sơ ứng tuyển.

**Hậu điều kiện thất bại / hủy theo SRS** Câu trả lời không được lưu; phiên ứng tuyển chờ tiếp.

**Quan hệ use-case theo SRS** Extended by UC-JA03 (điều kiện: tin có câu hỏi sàng lọc).

**Interface đề xuất** Bước form UC-JA03 và payload submit

**Đầu vào và đầu ra** QuestionId, typedAnswer, questionSetVersion; trả lỗi từng câu hoặc dữ liệu đã xác nhận.

**Transaction và trạng thái** Câu trả lời nháp chưa là hồ sơ nộp; chỉ lưu snapshot bền vững cùng Application trong JA03.

**Cộng tác và side effect** Đọc question set tại REC; không cần AI chấm điểm để xác nhận kiểu dữ liệu.

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Dữ liệu authoritative ở PostgreSQL REC; gọi ORG hoặc AI chỉ như phần Cộng tác khi cần facts/result. Không có external provider trực tiếp ngoài DB/telemetry; đọc kết quả AI08 không đồng nghĩa gọi lại LLM. SavedJob command không bắt buộc phát notification hoặc dùng broker.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-REC-JA06-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-REC-JA06-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-REC-JA06-AC03: Required bỏ trống chặn nộp; boolean không nhận text tùy ý; version câu hỏi đổi cần tải lại và xem lại.

**Điểm cần xác nhận** OI-06

### **SFS-REC-JA01 Cấu hình câu hỏi sàng lọc**

**Nguồn** UC-JA01 • FR-JA-003 • SRS bảng UC-JA01, khối B362 • arc42 §5. 1.4; §6.2/7

**Mục tiêu theo SRS** Cho phép quản trị trang doanh nghiệp thiết lập bộ câu hỏi sàng lọc cho từng tin tuyển dụng.

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Tiền điều kiện theo SRS** PRE-01: Có quyền quản trị trang và đang chỉnh sửa một tin tuyển dụng đã lưu nháp hoặc đang chạy.

**Sự kiện kích hoạt theo SRS** Quản trị viên chọn mục 'Câu hỏi sàng lọc' trong form đăng tin.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị danh sách câu hỏi hiện có (nếu có) và nút 'Thêm câu hỏi'.  
 2\. Quản trị viên thêm câu hỏi: nhập nội dung câu hỏi, chọn loại câu trả lời (Có/Không, số, văn bản tự do), đánh dấu bắt buộc hay không.  
 3\. Quản trị viên có thể thêm nhiều câu hỏi, chỉnh sửa hoặc xóa câu hỏi đã có.  
 4\. Quản trị viên lưu cấu hình.

**Luồng thay thế theo SRS** A1 — Quản trị viên chọn câu hỏi từ thư viện mẫu: hệ thống gợi ý các câu hỏi phổ biến theo ngành nghề.

**Luồng ngoại lệ theo SRS** E1 — Nội dung câu hỏi để trống: hệ thống không cho lưu và hiển thị thông báo lỗi.

**Dữ liệu và ràng buộc theo SRS** Tối đa 10 câu hỏi mỗi tin tuyển dụng.

**Quy tắc nghiệp vụ theo SRS** BR-JA-07: Câu hỏi đánh dấu 'Bắt buộc' sẽ chặn ứng viên nộp hồ sơ nếu chưa trả lời hợp lệ.

**Hậu điều kiện thành công theo SRS** Bộ câu hỏi sàng lọc được lưu và sẽ hiển thị với ứng viên khi nộp hồ sơ (UC-JA06).

**Hậu điều kiện thất bại / hủy theo SRS** Cấu hình câu hỏi giữ nguyên trạng thái cũ.

**Interface đề xuất** PUT /jobs/{id}/questions

**Đầu vào và đầu ra** QuestionId/type/text/required và expectedVersion; trả questionSetVersion.

**Transaction và trạng thái** REC lưu tối đa 10 câu cùng version; không sửa AnswerSnapshot đã nộp.

**Cộng tác và side effect** ORG AuthorizePageActions; thư viện câu hỏi là capability còn danh mục TBD.

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau facts/quyền từ owner, REC ghi thay đổi Job/Application/criteria/preference và outbox theo Cộng tác; broker dùng sau commit, không nằm trong transaction khóa Job. Email/AI là side effect tại NOT/AI, REC không gọi provider. Internal note không vào payload notification.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-REC-JA01-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-REC-JA01-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-REC-JA01-AC03: Câu thứ 11 hoặc text trống bị chặn; sửa câu hỏi không đổi câu trả lời đơn cũ; form dùng version cũ phải kiểm lại.

**Điểm cần xác nhận** OI-06 OI-08

### **SFS-REC-JA02 Quản lý trạng thái tin tuyển dụng**

**Nguồn** UC-JA02 • FR-JA-004 • SRS bảng UC-JA02, khối B365 • arc42 §5. 1.4; §6.2/7

**Mục tiêu theo SRS** Cho phép quản trị trang doanh nghiệp gửi duyệt, xuất bản, sửa, tạm dừng, đóng và đăng lại tin tuyển dụng.

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Tiền điều kiện theo SRS** PRE-01: Có quyền quản trị tuyển dụng trên trang doanh nghiệp.

**Sự kiện kích hoạt theo SRS** Quản trị viên truy cập danh sách tin tuyển dụng và chọn thao tác trên một tin.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị danh sách tin tuyển dụng với trạng thái hiện tại của từng tin.  
 2\. Quản trị viên chọn thao tác phù hợp với trạng thái tin: Gửi duyệt / Xuất bản / Sửa / Tạm dừng / Đóng / Đăng lại.  
 3\. Hệ thống kiểm tra xem thao tác có được phép với trạng thái hiện tại không.  
 4\. Nếu hợp lệ, hệ thống cập nhật trạng thái và ghi nhận lịch sử thay đổi.

**Luồng thay thế theo SRS** A1 — Đăng lại tin đã đóng: hệ thống tạo bản sao của tin cũ ở trạng thái nháp để quản trị viên xem lại trước khi xuất bản.

**Luồng ngoại lệ theo SRS** E1 — Tin đã hết hạn hoặc đang bị tạm dừng: các thao tác không tương thích bị vô hiệu hóa trong UI.

**Dữ liệu và ràng buộc theo SRS** Lịch sử thay đổi trạng thái được lưu để kiểm tra sau.

**Quy tắc nghiệp vụ theo SRS** BR-JA-08: Tin ở trạng thái Tạm dừng, Đóng hoặc Hết hạn không tiếp nhận hồ sơ mới.  
 BR-JA-09: Các chuyển trạng thái hợp lệ: Nháp → Gửi duyệt → Đang tuyển → Tạm dừng/Đóng.

**Hậu điều kiện thành công theo SRS** Trạng thái tin được cập nhật và phản ánh ngay trên giao diện ứng viên.

**Hậu điều kiện thất bại / hủy theo SRS** Trạng thái tin không thay đổi.

**Interface đề xuất** POST /jobs/{id}/transitions; PATCH /jobs/{id}

**Đầu vào và đầu ra** Action, expectedVersion; trả Job status hoặc newDraftId khi repost.

**Transaction và trạng thái** Khóa Job dùng chung với submit; lưu history \+ outbox; repost tạo ID mới và không chuyển đơn cũ.

**Cộng tác và side effect** ORG kiểm quyền tuyển dụng; SRCH/AI nhận JobChanged; quyền duyệt/publish còn cần policy.

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau facts/quyền từ owner, REC ghi thay đổi Job/Application/criteria/preference và outbox theo Cộng tác; broker dùng sau commit, không nằm trong transaction khóa Job. Email/AI là side effect tại NOT/AI, REC không gọi provider. Internal note không vào payload notification.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-REC-JA02-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-REC-JA02-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-REC-JA02-AC03: Close cạnh submit có một thứ tự hợp lệ; paused không nhận đơn; repost chỉ tạo draft mới; sai transition không lưu.

**Điểm cần xác nhận** OI-06

### **SFS-REC-JA07 Xem và lọc danh sách hồ sơ ứng tuyển**

**Nguồn** UC-JA07 • FR-JA-016 • SRS bảng UC-JA07, khối B368 • arc42 §5. 1.4; §6.2/7

**Mục tiêu theo SRS** Cho phép quản trị trang doanh nghiệp xem tổng quan và lọc danh sách hồ sơ ứng tuyển theo từng tin tuyển dụng.

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Tiền điều kiện theo SRS** PRE-01: Có quyền quản trị tuyển dụng. Đang xem quản lý một tin tuyển dụng cụ thể.

**Sự kiện kích hoạt theo SRS** Quản trị viên chọn 'Xem hồ sơ ứng tuyển' của một tin.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị danh sách hồ sơ ứng tuyển thuộc tin đó.  
 2\. Quản trị viên áp dụng bộ lọc: Thời điểm nộp, Kỹ năng, Câu trả lời sàng lọc, Giai đoạn xử lý.  
 3\. Hệ thống cập nhật danh sách theo bộ lọc.  
 4\. Quản trị viên chọn một hồ sơ để xem chi tiết (UC-JA08).

**Luồng ngoại lệ theo SRS** E1 — Chưa có hồ sơ nào nộp: hệ thống hiển thị trạng thái trống.

**Dữ liệu và ràng buộc theo SRS** Chỉ hiển thị hồ sơ thuộc phạm vi trang doanh nghiệp được cấp quyền.

**Quy tắc nghiệp vụ theo SRS** BR-JA-10: Quản trị viên chỉ xem được hồ sơ của trang mình quản lý, không xem chéo trang khác.

**Hậu điều kiện thành công theo SRS** Danh sách hồ sơ được hiển thị và lọc theo tiêu chí.

**Hậu điều kiện thất bại / hủy theo SRS** Không hiển thị danh sách.

**Interface đề xuất** GET /jobs/{id}/applications

**Đầu vào và đầu ra** Filter thời điểm, kỹ năng, câu trả lời, stage, cursor; trả DTO danh sách thuộc page.

**Transaction và trạng thái** REC luôn suy companyId từ Job; filter phải áp trước count/pagination; không đọc application ngoài scope.

**Cộng tác và side effect** ORG kiểm quyền hiện tại; projection kỹ năng dùng nguồn hợp lệ, chưa có mapping thì không bịa dữ liệu.

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Dữ liệu authoritative ở PostgreSQL REC; gọi ORG hoặc AI chỉ như phần Cộng tác khi cần facts/result. Không có external provider trực tiếp ngoài DB/telemetry; đọc kết quả AI08 không đồng nghĩa gọi lại LLM. SavedJob command không bắt buộc phát notification hoặc dùng broker.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-REC-JA07-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-REC-JA07-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-REC-JA07-AC03: Admin A không xem/count đơn B; empty trả danh sách rỗng; đổi jobId URL không vượt quyền.

**Điểm cần xác nhận** OI-03

### **SFS-REC-JA08 Xem chi tiết hồ sơ ứng tuyển**

**Nguồn** UC-JA08 • FR-JA-017 • SRS bảng UC-JA08, khối B370 • arc42 §5. 1.4; §6.2/7

**Mục tiêu theo SRS** Cho phép quản trị trang doanh nghiệp xem toàn bộ thông tin một hồ sơ ứng tuyển cụ thể.

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Tiền điều kiện theo SRS** PRE-01: Có quyền quản trị và đang ở danh sách hồ sơ (UC-JA07).

**Sự kiện kích hoạt theo SRS** Quản trị viên bấm vào tên ứng viên hoặc nút 'Xem hồ sơ'.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị: CV đã nộp, câu trả lời sàng lọc, thông tin cá nhân cơ bản, thời điểm nộp, giai đoạn xử lý hiện tại. 2\. Quản trị viên có thể cập nhật giai đoạn xử lý (UC-JA09), phân công người phụ trách (UC-JA10) hoặc liên hệ ứng viên (UC-JA11).

**Luồng ngoại lệ theo SRS** E1 — Hồ sơ bị xóa hoặc ứng viên rút đơn: hệ thống hiển thị thông báo 'Hồ sơ không còn khả dụng'.

**Dữ liệu và ràng buộc theo SRS** Ghi nhận lượt xem hồ sơ (ai xem, khi nào) để phục vụ kiểm tra sau.

**Quy tắc nghiệp vụ theo SRS** BR-JA-11: Quản trị viên không thể chỉnh sửa nội dung CV hay câu trả lời của ứng viên.

**Hậu điều kiện thành công theo SRS** Toàn bộ thông tin hồ sơ được hiển thị.

**Hậu điều kiện thất bại / hủy theo SRS** Không hiển thị hồ sơ.

**Interface đề xuất** GET /applications/{id}

**Đầu vào và đầu ra** ApplicationId; trả CV đã nộp, answers, stage, metadata theo quyền reviewer.

**Transaction và trạng thái** REC ghi audit ai xem/khi nào; DTO ứng viên và recruiter tách; không cấp quyền sửa CV/answers.

**Cộng tác và side effect** ORG kiểm company membership; MED AuthorizeFileRead callback REC cho CV usage.

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Tại chọn/kiểm/mở CV, REC lấy reference/state/quyền qua PRO/MED. MED-X01 hoặc X03 thực hiện storage/scan; form và validation không gọi LLM hoặc Email Provider. JA08 cần owner authorization hiện hành trước stream, callback REC không gọi lại MED.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-REC-JA08-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-REC-JA08-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-REC-JA08-AC03: Admin không sửa answers; đoán fileId vẫn không tải được; đơn không khả dụng không trả bản sao từ cache.

**Điểm cần xác nhận** OI-06 OI-10

### **SFS-REC-JA09 Cập nhật giai đoạn xử lý và ghi chú nội bộ**

**Nguồn** UC-JA09 • FR-JA-017 • SRS bảng UC-JA09, khối B372 • arc42 §5. 1.4; §6.2/7

**Mục tiêu theo SRS** Cho phép quản trị trang doanh nghiệp chuyển hồ sơ qua các giai đoạn tuyển dụng và ghi chú nội bộ.

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Tiền điều kiện theo SRS** PRE-01: Đang ở màn hình chi tiết hồ sơ (UC-JA08).

**Sự kiện kích hoạt theo SRS** Quản trị viên chọn giai đoạn mới hoặc nhấn 'Thêm ghi chú'.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị dropdown giai đoạn xử lý: Mới / Đang xem xét / Phỏng vấn / Chờ quyết định / Đề nghị / Từ chối / Đã tuyển. 2\. Quản trị viên chọn giai đoạn mới. 3\. Hệ thống cập nhật giai đoạn và ghi nhận thời gian thay đổi. 4\. Quản trị viên có thể thêm ghi chú nội bộ (không hiển thị với ứng viên). 5\. Hệ thống lưu ghi chú kèm tên người tạo và thời gian.

**Dữ liệu và ràng buộc theo SRS** Ghi chú có độ dài tối đa 2.000 ký tự. Lịch sử chuyển giai đoạn được lưu đầy đủ.

**Quy tắc nghiệp vụ theo SRS** BR-JA-12: Ghi chú nội bộ chỉ hiển thị cho các quản trị viên của cùng trang, không bao giờ hiển thị với ứng viên.

**Hậu điều kiện thành công theo SRS** Giai đoạn xử lý và ghi chú được lưu vào lịch sử hồ sơ.

**Hậu điều kiện thất bại / hủy theo SRS** Giai đoạn và ghi chú không thay đổi.

**Interface đề xuất** PATCH /applications/{id}/stage; POST /applications/{id}/notes

**Đầu vào và đầu ra** Stage, expectedVersion hoặc note≤2000 ký tự; trả stage/history hoặc noteId.

**Transaction và trạng thái** REC kiểm action người thật, ghi stage history/note trong transaction theo thao tác; stage graph chưa được tự suy từ thứ tự dropdown.

**Cộng tác và side effect** ORG kiểm role; ApplicationStageChanged chỉ field cần thiết; NOT không nhận internal note.

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau facts/quyền từ owner, REC ghi thay đổi Job/Application/criteria/preference và outbox theo Cộng tác; broker dùng sau commit, không nằm trong transaction khóa Job. Email/AI là side effect tại NOT/AI, REC không gọi provider. Internal note không vào payload notification.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-REC-JA09-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-REC-JA09-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-REC-JA09-AC03: AI caller không đổi stage; note không lộ với candidate; stale version báo conflict; note 2001 ký tự bị chặn.

**Điểm cần xác nhận** OI-06

### **SFS-REC-JA10 Phân công người phụ trách**

**Nguồn** UC-JA10 • FR-JA-017 • SRS bảng UC-JA10, khối B374 • arc42 §5. 1.4; §6.2/7

**Mục tiêu theo SRS** Gán một quản trị viên khác trong cùng trang doanh nghiệp chịu trách nhiệm theo dõi một hồ sơ ứng tuyển.

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Tiền điều kiện theo SRS** PRE-01: Đang ở màn hình chi tiết hồ sơ (UC-JA08). PRE-02: Có ít nhất 2 quản trị viên trên trang.

**Sự kiện kích hoạt theo SRS** Quản trị viên bấm 'Phân công người phụ trách'.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị danh sách quản trị viên của trang. 2\. Quản trị viên chọn người được phân công. 3\. Hệ thống lưu phân công và gửi thông báo cho người được chọn. 4\. Tên người phụ trách được hiển thị trên hồ sơ.

**Luồng thay thế theo SRS** A1 — Hủy phân công (gỡ người phụ trách): hồ sơ trở về trạng thái 'Chưa phân công'.

**Luồng ngoại lệ theo SRS** E1 — Người được phân công không còn quyền quản trị trang: hệ thống báo lỗi và yêu cầu chọn lại.

**Dữ liệu và ràng buộc theo SRS** Mỗi hồ sơ chỉ có 1 người phụ trách tại một thời điểm.

**Quy tắc nghiệp vụ theo SRS** BR-JA-13: Phân công không ảnh hưởng đến quyền xem hồ sơ của các quản trị viên khác.

**Hậu điều kiện thành công theo SRS** Người phụ trách được ghi nhận và nhận thông báo.

**Hậu điều kiện thất bại / hủy theo SRS** Hồ sơ không có người phụ trách.

**Interface đề xuất** PATCH /applications/{id}/assignee

**Đầu vào và đầu ra** AssigneeId hoặc null, expectedVersion; trả phân công hiện hành.

**Transaction và trạng thái** REC một assignee/đơn; thao tác lỗi giữ phân công cũ (Assumption SFS-OI-01), không tự gỡ người cũ; ghi history và outbox cùng commit.

**Cộng tác và side effect** ORG kiểm người mới còn quản trị cùng page; NOT gửi sau commit.

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau facts/quyền từ owner, REC ghi thay đổi Job/Application/criteria/preference và outbox theo Cộng tác; broker dùng sau commit, không nằm trong transaction khóa Job. Email/AI là side effect tại NOT/AI, REC không gọi provider. Internal note không vào payload notification.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-REC-JA10-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-REC-JA10-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-REC-JA10-AC03: Người ngoài page bị chặn; thông báo lỗi không mất phân công; gỡ hợp lệ trả unassigned; admin khác vẫn xem được.

**Điểm cần xác nhận** OI-03

### **REC-X01 Tạo bản nháp tin tuyển dụng**

**Nguồn và trạng thái** Đề xuất để review; Mục tiêu SRS §1.3; UC-JA01/02 tiền điều kiện; arc42 AS-03

**Actor và quyền** Quản trị trang có quyền tuyển dụng

**Đầu vào và trigger** CompanyId, title, JD, địa điểm, loại hợp đồng, hạn nộp và các trường được duyệt; operationId.

**Luồng chính đề xuất** 1\. ORG xác nhận quyền tuyển dụng và trang còn hoạt động. 2\. REC validate field contract theo schema được duyệt; tạo Job nháp thuộc company. 3\. Gắn câu hỏi/criteria bằng UC-JA01/AI06; người dùng xem lại trước transition UC-JA02.

**Quy tắc và tiền điều kiện** Tạo nháp không xuất bản hoặc nhận application. Bộ trường bắt buộc, max length, lương/currency và actor duyệt chưa đầy đủ trong SRS.

**Dữ liệu và transaction** Job và JobRevision; unique operation/principal; DRAFT, companyId do server kiểm.

**Interface và đầu ra** POST /jobs (AS-03); output jobId, state=DRAFT, version.

**Cộng tác** ORG quyền; publish event chỉ khi transition được phép, không khi mới tạo nháp.

**Ngoại lệ và phục hồi** ORG không xác minh được → không tạo; request trùng query operation; không lưu job thiếu company.

**Hậu điều kiện** Nháp có owner và ID để tiếp tục cấu hình; chưa public.

**Acceptance criteria REC-X01-AC01** Retry không tạo hai nháp; admin A không tạo dưới company B; draft không xuất hiện Search.

**Điểm cần xác nhận** OI-06; SFS-OI-01

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Thực hiện invariant local tại owner rồi phát thay đổi theo phần Cộng tác khi contract có side effect; không thêm direct provider. Block NET không xóa transcript MSG; withdraw REC không tự xóa file Azure Blob Storage còn usage; endorsement PRO không cần model.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

### **REC-X02 Theo dõi và rút hồ sơ ứng tuyển**

**Nguồn và trạng thái** Đề xuất để review; UC-JA08 E1 nhắc đơn rút; use case diagram được arc42 ghi nhận; OI-06

**Actor và quyền** Ứng viên sở hữu application

**Đầu vào và trigger** ApplicationId, reason nếu policy yêu cầu, expectedVersion; danh sách theo principal.

**Luồng chính đề xuất** 1\. REC kiểm quyền sở hữu và đọc đơn, trả trạng thái dành cho ứng viên, không notes nội bộ. 2\. Nếu workflow rút đã được PO duyệt, kiểm stage/window cho phép và xác nhận thao tác. 3\. Ghi withdrawal state/history/outbox trong transaction; MED usage xử lý theo retention được duyệt. 4\. Recruiter và candidate nhận DTO hiện hành; AI task cũ không làm sống lại đơn.

**Quy tắc và tiền điều kiện** Đây là workflow có bằng chứng chưa đủ: chưa bật command rút trước khi chốt stage/window và hậu quả. Không cho nộp lại chỉ vì đơn đã rút; unique candidate/job vẫn giữ theo JA03.

**Dữ liệu và transaction** Application withdrawal flag/history riêng stage tuyển dụng; quyền hiển thị CV sau rút cần policy.

**Interface và đầu ra** GET /me/applications; POST /applications/{id}/withdraw là hợp đồng đề xuất, chặn release command tới khi OI-06 đóng.

**Cộng tác** MED usage, AI cancellation/stale result, NOT kết quả nếu policy duyệt.

**Ngoại lệ và phục hồi** Version đổi thì conflict; lỗi giữ trạng thái cũ; timeout query operation trước retry.

**Hậu điều kiện** Có phương án review cho chức năng thiếu, không tự tuyên bố đã có requirement hoàn chỉnh.

**Acceptance criteria REC-X02-AC01** Candidate A không đọc/rút đơn B; note không lộ; withdraw không tự tạo quyền nộp lại; chưa chốt policy thì feature disabled.

**Điểm cần xác nhận** OI-06 OI-10

**Dependency trong flow** PostgreSQL rec; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Thực hiện invariant local tại owner rồi phát thay đổi theo phần Cộng tác khi contract có side effect; không thêm direct provider. Block NET không xóa transcript MSG; withdraw REC không tự xóa file Azure Blob Storage còn usage; endorsement PRO không cần model.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

# **8 NET Professional Network Service**

**Phạm vi và ownership** Quản lý lời mời, kết nối hai chiều, theo dõi một chiều, chặn và các quy tắc quan hệ. Tách khỏi FE để thao tác kết nối nguyên tử và API kiểm tra quan hệ không phải mở rộng theo tải bảng tin. Chặn cần cho nhiều UC nhưng giao diện tạo/bỏ chặn còn OI-07.

**Dữ liệu sở hữu** ConnectionInvitation, Connection (canonical pair), FollowEdge, BlockEdge, NetworkPrivacy, HiddenConnectionSuggestion, RelationshipCounter; kết nối biểu diễn bằng một bản ghi cặp chuẩn hóa, không hai bản độc lập.

**Quy tắc xuyên workflow** Khóa cặp người dùng khi accept/withdraw cạnh tranh; tạo kết nối, đóng lời mời và counter trong cùng transaction. Bỏ theo dõi không hủy kết nối và ngược lại. Loại người đã kết nối, bị chặn, đã ẩn khỏi gợi ý; không cache quyết định cho phép gửi lời mời lâu dài.

**Owner vận hành dự kiến** Nhóm Network; chỉ NET ghi FollowEdge dù thao tác xuất phát từ trang công ty hay menu bài viết.

**Danh mục dependency theo arc42 5.9** PostgreSQL net; RabbitMQ. Không có nhà cung cấp trực tiếp khác được xác định. Recommendation qua AI; notification qua NOT. Không thêm graph DB hay Redis chỉ vì dữ liệu là mạng quan hệ. Căn cứ: §5.6; UC-NET-01–13, ORG02, FE14

**Nghiệm thu chung** Áp dụng AC-C01 đến AC-C08 phù hợp thao tác, arc42 NFR-E05/E07/E08/E11/E13/E14/E19/E20; các NFR hiệu năng và AI theo loại workload ở arc42 §10. Trạng thái kiểm thử hiện tại: chưa thực thi.

### **SFS-NET-ORG02 Theo dõi / Bỏ theo dõi trang**

**Nguồn** UC-ORG02 • FR-ORG-007 • SRS bảng UC-ORG02, khối B250 • arc42 §5. 1.5; §5. 2.2

**Mục tiêu theo SRS** Cho phép thành viên nhận các thông báo, bài viết từ trang doanh nghiệp.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập.  
 PRE-02: Đang truy cập trang doanh nghiệp cụ thể.

**Sự kiện kích hoạt theo SRS** Thành viên bấm nút 'Theo dõi' hoặc 'Bỏ theo dõi'.

**Luồng chính theo SRS** 1\. Hệ thống tiếp nhận yêu cầu theo dõi/bỏ theo dõi.  
 2\. Hệ thống cập nhật trạng thái liên kết giữa thành viên và trang.  
 3\. Cập nhật lại số lượng người theo dõi hiển thị trên trang.  
 4\. Nút bấm chuyển sang trạng thái tương ứng.

**Luồng ngoại lệ theo SRS** E1 — Hệ thống lỗi kết nối, hiển thị thông báo yêu cầu thử lại.

**Dữ liệu và ràng buộc theo SRS** Số lượng người theo dõi phải được hiển thị chính xác.

**Quy tắc nghiệp vụ theo SRS** BR-ORG-02: Thành viên đang theo dõi sẽ thấy bài đăng của trang trên bảng tin (Newsfeed).

**Hậu điều kiện thành công theo SRS** Trạng thái theo dõi được cập nhật trong cơ sở dữ liệu.

**Hậu điều kiện thất bại / hủy theo SRS** Trạng thái theo dõi giữ nguyên.

**Interface đề xuất** PUT hoặc DELETE /follows/company/{id}

**Đầu vào và đầu ra** CompanyId; trả following/count từ NET.

**Transaction và trạng thái** Cùng command UC-NET09; ORG không lưu một bản FollowEdge thứ hai.

**Cộng tác và side effect** ORG xác minh trang; FE dùng quan hệ cho feed; client dùng response NET để phản ánh ngay.

**Dependency trong flow** PostgreSQL net; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** NET commit invitation/relationship/follow/hidden preference và version dưới unique/version guard trước event. Reject/withdraw/remove không gửi notification nếu SRS không yêu cầu; event projection chỉ chứa facts tối thiểu. Không Redis/graph DB/model provider trực tiếp; AI recommendation là service nội bộ.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-NET-ORG02-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-NET-ORG02-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-NET-ORG02-AC03: Bấm ở trang công ty và hồ sơ cùng ra một edge; event trùng không tăng count; bỏ theo dõi không xóa page.

**Điểm cần xác nhận** Không bổ sung policy mới

### **SFS-NET-NET-01 Gửi lời mời kết nối**

**Nguồn** UC-NET-01 • FR-NET-001, FR-NET-012 • SRS bảng UC-NET-01, khối B403 • arc42 §5. 1.5; §5. 2.3

**Mục tiêu theo SRS** Đề nghị thiết lập quan hệ kết nối hai chiều với một thành viên khác.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Thành viên đích tồn tại, không bị chặn và chưa kết nối.

**Sự kiện kích hoạt theo SRS** Thành viên bấm Kết nối trên hồ sơ hoặc gợi ý.

**Luồng chính theo SRS** 1\. Hệ thống gọi UC-NET-07 để kiểm tra điều kiện gửi lời mời.  
 2\. Hệ thống hiển thị tùy chọn gửi lời mời kèm lời nhắn (tùy chọn).  
 3\. Thành viên xác nhận gửi.  
 4\. Hệ thống tạo lời mời chờ xử lý và gửi thông báo đến người nhận.

**Luồng thay thế theo SRS** A1: Đã có lời mời chờ từ phía kia — hệ thống chuyển sang UC-NET-02.

**Luồng ngoại lệ theo SRS** E1: Không đủ điều kiện theo UC-NET-07 — chặn và giải thích lý do.

**Dữ liệu và ràng buộc theo SRS** Định danh người gửi và nhận, lời nhắn, thời điểm gửi.

**Quy tắc nghiệp vụ theo SRS** BR-NET-01: Không gửi nhiều lời mời đến cùng người nhận trong khi lời mời trước chưa xử lý.

**Hậu điều kiện thành công theo SRS** Lời mời được tạo; người nhận được thông báo.

**Hậu điều kiện thất bại / hủy theo SRS** Không có lời mời nào được tạo; trạng thái giữ nguyên.

**Quan hệ use-case theo SRS** UC-NET-01 «include» UC-NET-07 tại bước 1\.

**Interface đề xuất** POST /connections/invitations

**Đầu vào và đầu ra** TargetId, lời nhắn tùy chọn, idempotencyKey; trả invitationId/PENDING hoặc existing incoming invitation.

**Transaction và trạng thái** Khóa canonical pair; kiểm block/quota/trùng trong local transaction; outbox sau guard.

**Cộng tác và side effect** IAM kiểm tài khoản; NOT chỉ nhận lời mời mới; PRO hiển thị thông tin hợp lệ.

**Dependency trong flow** PostgreSQL net; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** NET commit invitation/relationship/follow/hidden preference và version dưới unique/version guard trước event. Reject/withdraw/remove không gửi notification nếu SRS không yêu cầu; event projection chỉ chứa facts tối thiểu. Không Redis/graph DB/model provider trực tiếp; AI recommendation là service nội bộ.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-NET-NET-01-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-NET-NET-01-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-NET-NET-01-AC03: Hai lời mời cùng cặp chỉ một pending; incoming trả hành động accept chứ không tự đồng ý; bị chặn không có invitation.

**Điểm cần xác nhận** OI-07

### **SFS-NET-NET-02 Chấp nhận lời mời kết nối**

**Nguồn** UC-NET-02 • FR-NET-002, FR-NET-005 • SRS bảng UC-NET-02, khối B405 • arc42 §5. 1.5; §5. 2.3

**Mục tiêu theo SRS** Thiết lập quan hệ kết nối hai chiều sau khi người nhận đồng ý.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Có lời mời kết nối đang chờ xử lý gửi đến thành viên.

**Sự kiện kích hoạt theo SRS** Thành viên chọn Chấp nhận từ thông báo hoặc danh sách lời mời.

**Luồng chính theo SRS** 1\. Hệ thống xác nhận lời mời còn hiệu lực.  
 2\. Thành viên xác nhận chấp nhận.  
 3\. Hệ thống gọi UC-NET-08 để tạo quan hệ kết nối và cập nhật hai bên.  
 4\. Hệ thống đóng lời mời và gửi thông báo xác nhận cho người mời.

**Luồng ngoại lệ theo SRS** E1: Lời mời đã bị thu hồi — thông báo, không tạo kết nối.

**Dữ liệu và ràng buộc theo SRS** Định danh lời mời, thời điểm chấp nhận.

**Quy tắc nghiệp vụ theo SRS** BR-NET-02: Chỉ người nhận lời mời mới được chấp nhận.

**Hậu điều kiện thành công theo SRS** Quan hệ kết nối hai chiều được thiết lập; cả hai được thông báo.

**Hậu điều kiện thất bại / hủy theo SRS** Lời mời vẫn ở trạng thái chờ; không có kết nối nào được tạo.

**Quan hệ use-case theo SRS** UC-NET-02 «include» UC-NET-08 tại bước 3\.

**Interface đề xuất** POST /connections/invitations/{id}/accept

**Đầu vào và đầu ra** InvitationId, expectedVersion; trả connectionId.

**Transaction và trạng thái** NET gộp UC-NET08, đóng invitation, canonical connection, counters và outbox cùng transaction; chỉ người nhận thao tác.

**Cộng tác và side effect** NOT nhận ConnectionAccepted một lần logic; FE/AI nhận facts version.

**Dependency trong flow** PostgreSQL net; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** NET commit invitation/relationship/follow/hidden preference và version dưới unique/version guard trước event. Reject/withdraw/remove không gửi notification nếu SRS không yêu cầu; event projection chỉ chứa facts tối thiểu. Không Redis/graph DB/model provider trực tiếp; AI recommendation là service nội bộ.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-NET-NET-02-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-NET-NET-02-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-NET-NET-02-AC03: Accept và withdraw đồng thời không có half-connection; người gửi tự accept bị chặn; ACK mất retry trả connection cũ.

**Điểm cần xác nhận** OI-07

### **SFS-NET-NET-03 Từ chối lời mời kết nối**

**Nguồn** UC-NET-03 • FR-NET-002 • SRS bảng UC-NET-03, khối B407 • arc42 §5. 1.5; §5. 2.3

**Mục tiêu theo SRS** Từ chối một lời mời kết nối mà không tiết lộ quyết định cho người gửi.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Có lời mời kết nối đang chờ xử lý gửi đến thành viên.

**Sự kiện kích hoạt theo SRS** Thành viên chọn Từ chối từ thông báo hoặc danh sách lời mời.

**Luồng chính theo SRS** 1\. Hệ thống xác nhận lời mời còn hiệu lực.  
 2\. Thành viên xác nhận từ chối.  
 3\. Hệ thống đóng lời mời và ẩn khỏi danh sách của cả hai.  
 4\. Người gửi không nhận thông báo về quyết định từ chối.

**Luồng ngoại lệ theo SRS** E1: Lời mời đã bị thu hồi trước khi từ chối — thông báo trạng thái hiện tại.

**Dữ liệu và ràng buộc theo SRS** Định danh lời mời, quyết định từ chối.

**Quy tắc nghiệp vụ theo SRS** BR-NET-03: Từ chối không thông báo cho người gửi và không ngăn người gửi gửi lại sau một thời gian.

**Hậu điều kiện thành công theo SRS** Lời mời bị đóng; không có kết nối nào được tạo.

**Hậu điều kiện thất bại / hủy theo SRS** Lời mời vẫn ở trạng thái chờ nếu lỗi xảy ra.

**Interface đề xuất** POST /connections/invitations/{id}/reject

**Đầu vào và đầu ra** InvitationId, expectedVersion; trả quyết định cho người nhận.

**Transaction và trạng thái** Khóa invitation/pair, chỉ pending→rejected; giữ lịch sử nội bộ theo retention; hide hai bên theo SRS.

**Cộng tác và side effect** Không phát thông báo từ chối tới NOT; projection cập nhật không tiết lộ lý do.

**Dependency trong flow** PostgreSQL net; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** NET commit invitation/relationship/follow/hidden preference và version dưới unique/version guard trước event. Reject/withdraw/remove không gửi notification nếu SRS không yêu cầu; event projection chỉ chứa facts tối thiểu. Không Redis/graph DB/model provider trực tiếp; AI recommendation là service nội bộ.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-NET-NET-03-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-NET-NET-03-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-NET-NET-03-AC03: Người gửi không có notification từ chối; withdrawn giữ trạng thái thực; tái mời chỉ sau policy cooldown được duyệt.

**Điểm cần xác nhận** OI-07

### **SFS-NET-NET-04 Thu hồi lời mời đang chờ**

**Nguồn** UC-NET-04 • FR-NET-003 • SRS bảng UC-NET-04, khối B409 • arc42 §5. 1.5; §5. 2.3

**Mục tiêu theo SRS** Hủy lời mời kết nối chưa được xử lý do người gửi tự thu hồi.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Thành viên có lời mời đang chờ mà họ đã gửi.

**Sự kiện kích hoạt theo SRS** Thành viên chọn Thu hồi từ danh sách lời mời đã gửi.

**Luồng chính theo SRS** 1\. Hệ thống xác nhận lời mời còn đang chờ xử lý.  
 2\. Thành viên xác nhận thu hồi.  
 3\. Hệ thống hủy lời mời và cập nhật danh sách của cả hai.  
 4\. Người nhận không còn thấy lời mời trong hộp thư.

**Luồng thay thế theo SRS** A1: Lời mời đã được chấp nhận trong lúc thu hồi — thông báo kết nối đã được tạo.

**Luồng ngoại lệ theo SRS** E1: Lỗi thu hồi — lời mời giữ nguyên trạng thái chờ.

**Dữ liệu và ràng buộc theo SRS** Định danh lời mời, thời điểm thu hồi.

**Quy tắc nghiệp vụ theo SRS** BR-NET-04: Thu hồi không gửi thông báo đến người nhận.

**Hậu điều kiện thành công theo SRS** Lời mời bị hủy; không có kết nối nào được tạo.

**Hậu điều kiện thất bại / hủy theo SRS** Lời mời vẫn tồn tại ở trạng thái chờ.

**Interface đề xuất** POST /connections/invitations/{id}/withdraw

**Đầu vào và đầu ra** InvitationId, expectedVersion; trả withdrawn hoặc trạng thái accepted hiện có.

**Transaction và trạng thái** Chỉ người gửi chuyển pending→withdrawn; khóa chung với accept.

**Cộng tác và side effect** Không gửi thông báo thu hồi; FE/NET UI đọc state mới.

**Dependency trong flow** PostgreSQL net; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** NET commit invitation/relationship/follow/hidden preference và version dưới unique/version guard trước event. Reject/withdraw/remove không gửi notification nếu SRS không yêu cầu; event projection chỉ chứa facts tối thiểu. Không Redis/graph DB/model provider trực tiếp; AI recommendation là service nội bộ.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-NET-NET-04-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-NET-NET-04-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-NET-NET-04-AC03: Accept thắng không xóa connection; withdraw thắng accept không tạo được; retry không làm đổi terminal state.

**Điểm cần xác nhận** OI-07

### **SFS-NET-NET-05 Xem / Lọc lời mời đã gửi, đã nhận**

**Nguồn** UC-NET-05 • FR-NET-004 • SRS bảng UC-NET-05, khối B411 • arc42 §5. 1.5; §5. 2.3

**Mục tiêu theo SRS** Hiển thị và lọc danh sách lời mời kết nối theo trạng thái và hướng.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Không có điều kiện bổ sung.

**Sự kiện kích hoạt theo SRS** Thành viên truy cập mục Lời mời kết nối.

**Luồng chính theo SRS** 1\. Hệ thống tải và phân loại lời mời: đã gửi đang chờ, đã nhận đang chờ, đã xử lý.  
 2\. Thành viên áp dụng bộ lọc theo trạng thái hoặc thời gian.  
 3\. Hệ thống cập nhật danh sách theo bộ lọc.  
 4\. Thành viên có thể thao tác trực tiếp (chấp nhận, từ chối, thu hồi) từ danh sách.

**Luồng thay thế theo SRS** A1: Chưa có lời mời nào — hiển thị trạng thái rỗng.

**Luồng ngoại lệ theo SRS** E1: Tải thất bại — giữ cache gần nhất hoặc thông báo thử lại.

**Dữ liệu và ràng buộc theo SRS** Phân loại và trạng thái lời mời.

**Quy tắc nghiệp vụ theo SRS** BR-NET-05: Danh sách phản ánh trạng thái thực tế, không cache lâu dài.

**Hậu điều kiện thành công theo SRS** Danh sách lời mời hiển thị đúng và có thể thao tác.

**Hậu điều kiện thất bại / hủy theo SRS** Không hiển thị danh sách; không có thao tác nào được thực hiện.

**Interface đề xuất** GET /me/connection-invitations

**Đầu vào và đầu ra** Direction, status, time range, cursor; trả danh sách theo principal.

**Transaction và trạng thái** Read-only, lọc hidden/rejected theo visibility SRS; không lộ quyết định bị giấu trong API list/history.

**Cộng tác và side effect** PRO cấp display DTO; cache chỉ khi quyền còn được kiểm chứng.

**Dependency trong flow** PostgreSQL net; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** NET đọc relation/guard DB và gọi PRO/IAM/AI theo Cộng tác. AI timeout ở suggestion trả rỗng hoặc fallback đã duyệt; không tự gọi model provider từ NET. Không thêm cache/distributed lock chưa có trong kiến trúc.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-NET-NET-05-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-NET-NET-05-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-NET-NET-05-AC03: Người ngoài không xem lời mời; list phản ánh thu hồi; rejected không hiện lý do ở phía người gửi.

**Điểm cần xác nhận** OI-07

### **SFS-NET-NET-06 Hủy kết nối**

**Nguồn** UC-NET-06 • FR-NET-006 • SRS bảng UC-NET-06, khối B413 • arc42 §5. 1.5; §5. 2.3

**Mục tiêu theo SRS** Loại bỏ quan hệ kết nối hiện có giữa hai thành viên.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Quan hệ kết nối hiện có giữa thành viên và người kia.

**Sự kiện kích hoạt theo SRS** Thành viên chọn Hủy kết nối từ hồ sơ hoặc danh sách kết nối.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị xác nhận hủy kết nối.  
 2\. Thành viên xác nhận.  
 3\. Hệ thống xóa quan hệ kết nối khỏi cả hai phía.  
 4\. Hệ thống cập nhật số kết nối và trạng thái quan hệ.

**Luồng thay thế theo SRS** A1: Hủy trước khi xác nhận — không có thay đổi nào.

**Luồng ngoại lệ theo SRS** E1: Lỗi xóa — quan hệ giữ nguyên.

**Dữ liệu và ràng buộc theo SRS** Định danh quan hệ kết nối, thời điểm hủy.

**Quy tắc nghiệp vụ theo SRS** BR-NET-06: Hủy kết nối không gửi thông báo cho người kia và không tự động hủy theo dõi.

**Hậu điều kiện thành công theo SRS** Quan hệ kết nối được xóa; số kết nối cập nhật.

**Hậu điều kiện thất bại / hủy theo SRS** Quan hệ kết nối không thay đổi.

**Interface đề xuất** DELETE /connections/{id}

**Đầu vào và đầu ra** ConnectionId; trả disconnected.

**Transaction và trạng thái** NET xóa canonical connection/counters nguyên tử; FollowEdge độc lập giữ nguyên; event kỹ thuật không thành notification.

**Cộng tác và side effect** FE/PRO/MSG dùng facts mới; không xóa transcript MSG.

**Dependency trong flow** PostgreSQL net; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** NET commit invitation/relationship/follow/hidden preference và version dưới unique/version guard trước event. Reject/withdraw/remove không gửi notification nếu SRS không yêu cầu; event projection chỉ chứa facts tối thiểu. Không Redis/graph DB/model provider trực tiếp; AI recommendation là service nội bộ.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-NET-NET-06-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-NET-NET-06-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-NET-NET-06-AC03: Hai phía không còn connection; follow vẫn còn; người kia không nhận thông báo hủy; retry DELETE no-op.

**Điểm cần xác nhận** OI-07

### **SFS-NET-NET-07 Kiểm tra điều kiện gửi lời mời**

**Nguồn** UC-NET-07 • FR-NET-012 • SRS bảng UC-NET-07, khối B415 • arc42 §5. 1.5; §5. 2.3

**Mục tiêu theo SRS** Xác định xem việc gửi lời mời kết nối có hợp lệ theo các quy tắc nghiệp vụ không.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: UC-NET-01 cung cấp người gửi và người nhận.

**Sự kiện kích hoạt theo SRS** Được gọi bởi UC-NET-01.

**Luồng chính theo SRS** 1\. Hệ thống kiểm tra quan hệ chặn giữa hai tài khoản.  
 2\. Hệ thống kiểm tra lời mời trùng đang chờ.  
 3\. Hệ thống kiểm tra quan hệ kết nối đã tồn tại.  
 4\. Hệ thống kiểm tra giới hạn lời mời theo cấu hình hệ thống.  
 5\. Trả kết quả: Cho phép / Từ chối kèm lý do.

**Luồng thay thế theo SRS** Không có — đây là use-case kỹ thuật không có luồng thay thế người dùng.

**Luồng ngoại lệ theo SRS** E1: Không lấy được dữ liệu kiểm tra — trả kết quả từ chối an toàn.

**Dữ liệu và ràng buộc theo SRS** Quan hệ giữa hai tài khoản và giới hạn lời mời.

**Quy tắc nghiệp vụ theo SRS** BR-NET-07: Các điều kiện kiểm tra được đánh giá theo thứ tự ưu tiên: chặn \> trùng \> kết nối \> giới hạn.

**Hậu điều kiện thành công theo SRS** Kết quả kiểm tra được trả về cho UC-NET-01.

**Hậu điều kiện thất bại / hủy theo SRS** UC-NET-01 xử lý theo kết quả nhận được.

**Quan hệ use-case theo SRS** Included by UC-NET-01.

**Interface đề xuất** Hàm CheckInvitationEligibility trong NET

**Đầu vào và đầu ra** SenderId từ principal và targetId; trả allowed/reason an toàn.

**Transaction và trạng thái** Kiểm block \> pending \> existing \> quota; lặp lại guard trong transaction tạo invitation.

**Cộng tác và side effect** IAM account status; policy cấu hình quota chưa có số cố định trong SRS.

**Dependency trong flow** PostgreSQL net; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** NET đọc relation/guard DB và gọi PRO/IAM/AI theo Cộng tác. AI timeout ở suggestion trả rỗng hoặc fallback đã duyệt; không tự gọi model provider từ NET. Không thêm cache/distributed lock chưa có trong kiến trúc.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-NET-NET-07-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-NET-NET-07-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-NET-NET-07-AC03: Block được ưu tiên trước quota; thiếu facts thì deny; kết quả kiểm trước không cho bypass khi trạng thái đổi.

**Điểm cần xác nhận** OI-07

### **SFS-NET-NET-08 Tạo kết nối và cập nhật hai bên**

**Nguồn** UC-NET-08 • FR-NET-005 • SRS bảng UC-NET-08, khối B417 • arc42 §5. 1.5; §5. 2.3

**Mục tiêu theo SRS** Thực hiện việc thiết lập quan hệ kết nối và đồng bộ trạng thái cho cả hai thành viên.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: UC-NET-02 xác nhận chấp nhận lời mời hợp lệ.

**Sự kiện kích hoạt theo SRS** Được gọi bởi UC-NET-02.

**Luồng chính theo SRS** 1\. Hệ thống tạo bản ghi quan hệ kết nối hai chiều.  
 2\. Hệ thống cập nhật số kết nối của cả hai thành viên.  
 3\. Hệ thống cập nhật trạng thái hiển thị quan hệ trên hồ sơ của cả hai.  
 4\. Hệ thống gửi thông báo cho người gửi lời mời ban đầu.

**Luồng thay thế theo SRS** Không có — đây là use-case kỹ thuật.

**Luồng ngoại lệ theo SRS** E1: Lỗi ghi dữ liệu — rollback toàn bộ; không có kết nối nào được tạo.

**Dữ liệu và ràng buộc theo SRS** Bản ghi kết nối, bộ đếm kết nối, thời điểm thiết lập.

**Quy tắc nghiệp vụ theo SRS** BR-NET-08: Tạo kết nối phải là thao tác nguyên tử; không để trạng thái không nhất quán giữa hai phía.

**Hậu điều kiện thành công theo SRS** Quan hệ kết nối tồn tại đầy đủ trên cả hai phía.

**Hậu điều kiện thất bại / hủy theo SRS** Không có quan hệ nào được tạo; dữ liệu nhất quán.

**Quan hệ use-case theo SRS** Included by UC-NET-02.

**Interface đề xuất** Hàm CreateConnection trong transaction accept

**Đầu vào và đầu ra** Invitation đã khóa và quyết định hợp lệ; trả canonical connection.

**Transaction và trạng thái** Không mở endpoint public CreateConnection; connection+counters+invitation+outbox một transaction của NET.

**Cộng tác và side effect** NOT chỉ xử lý event từ commit chung UC-NET02, không phát thêm lần hai.

**Dependency trong flow** PostgreSQL net; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** CreateConnection là bước trong transaction accept UC-NET-02; unique canonical pair và event dùng commit chung. Không tạo lần publish RabbitMQ thứ hai hay saga riêng; provider không tham gia trực tiếp.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-NET-NET-08-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-NET-NET-08-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-NET-NET-08-AC03: Lỗi ghi counter rollback cả connection; event trùng không tăng hai lần; không tạo connection thiếu invitation hợp lệ.

**Điểm cần xác nhận** OI-07

### **SFS-NET-NET-09 Theo dõi / Bỏ theo dõi thành viên hoặc trang doanh nghiệp**

**Nguồn** UC-NET-09 • FR-NET-007, FR-NET-008 • SRS bảng UC-NET-09, khối B419 • arc42 §5. 1.5; §5. 2.3

**Mục tiêu theo SRS** Thiết lập hoặc hủy quan hệ theo dõi một chiều.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Thực thể được theo dõi tồn tại và không bị chặn.

**Sự kiện kích hoạt theo SRS** Thành viên bấm Theo dõi hoặc Bỏ theo dõi trên hồ sơ hoặc trang.

**Luồng chính theo SRS** 1\. Hệ thống tiếp nhận yêu cầu theo dõi/bỏ theo dõi.  
 2\. Hệ thống cập nhật trạng thái theo dõi của thành viên.  
 3\. Hệ thống cập nhật số người theo dõi.  
 4\. Hệ thống cập nhật bảng tin phù hợp với thay đổi theo dõi.

**Luồng thay thế theo SRS** A1: Bỏ theo dõi khi vẫn kết nối — kết nối vẫn giữ nguyên.

**Luồng ngoại lệ theo SRS** E1: Lỗi cập nhật — trạng thái giữ nguyên.

**Dữ liệu và ràng buộc theo SRS** Quan hệ theo dõi và số người theo dõi.

**Quy tắc nghiệp vụ theo SRS** BR-NET-09: Theo dõi là quan hệ một chiều, độc lập với kết nối. Bỏ theo dõi khi kết nối được phép theo FR-NET-008.

**Hậu điều kiện thành công theo SRS** Quan hệ theo dõi được cập nhật; bảng tin phản ánh thay đổi.

**Hậu điều kiện thất bại / hủy theo SRS** Trạng thái theo dõi không thay đổi.

**Interface đề xuất** PUT hoặc DELETE /follows/{type}/{targetId}

**Đầu vào và đầu ra** Type member/company và trạng thái đích; trả following và counter hiện hành.

**Transaction và trạng thái** Unique follower/type/target; cập nhật edge/counter nguyên tử; không chỉnh Connection.

**Cộng tác và side effect** IAM/ORG xác minh target; FE nhận FollowChanged; ORG chỉ nhận counter projection nếu cần.

**Dependency trong flow** PostgreSQL net; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** NET commit invitation/relationship/follow/hidden preference và version dưới unique/version guard trước event. Reject/withdraw/remove không gửi notification nếu SRS không yêu cầu; event projection chỉ chứa facts tối thiểu. Không Redis/graph DB/model provider trực tiếp; AI recommendation là service nội bộ.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-NET-NET-09-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-NET-NET-09-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-NET-NET-09-AC03: Unfollow không unfriend; retry PUT không tăng counter; trang inactive không follow mới.

**Điểm cần xác nhận** OI-07

### **SFS-NET-NET-10 Xem kết nối chung, mức độ quan hệ và số kết nối**

**Nguồn** UC-NET-10 • FR-NET-009 • SRS bảng UC-NET-10, khối B421 • arc42 §5. 1.5; §5. 2.3

**Mục tiêu theo SRS** Cung cấp thông tin về quan hệ mạng lưới giữa người xem và thành viên được xem.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Đang xem hồ sơ của một thành viên khác.

**Sự kiện kích hoạt theo SRS** Người dùng xem phần mạng lưới/kết nối trên hồ sơ.

**Luồng chính theo SRS** 1\. Hệ thống xác định mức độ quan hệ (kết nối cấp 1, 2, 3+).  
 2\. Hệ thống hiển thị mức độ quan hệ theo chính sách quyền riêng tư.  
 3\. Hệ thống hiển thị số kết nối theo chính sách quyền riêng tư của chủ hồ sơ.  
 4\. Hệ thống tìm và hiển thị kết nối chung (nếu được phép).

**Luồng thay thế theo SRS** A1: Chủ hồ sơ ẩn kết nối — chỉ hiển thị mức độ quan hệ, không hiện số hay danh sách.

**Luồng ngoại lệ theo SRS** E1: Không tính được mức độ quan hệ — hiển thị "Thành viên" mà không có thông tin thêm.

**Dữ liệu và ràng buộc theo SRS** Quan hệ, số kết nối và kết nối chung theo cấu hình quyền riêng tư.

**Quy tắc nghiệp vụ theo SRS** BR-NET-10: Không hiển thị thông tin vượt qua cài đặt quyền riêng tư của chủ hồ sơ.

**Hậu điều kiện thành công theo SRS** Thông tin mạng lưới được hiển thị theo cấu hình quyền.

**Hậu điều kiện thất bại / hủy theo SRS** Không hiển thị thông tin mạng lưới.

**Interface đề xuất** GET /network/{userId}/relationship

**Đầu vào và đầu ra** TargetId; trả degree và count/mutual DTO nếu được phép.

**Transaction và trạng thái** NET tính canonical edges và NetworkPrivacy; không trả hidden counts trong metadata.

**Cộng tác và side effect** PRO trả tên/ảnh được lọc cho mutual; scope policy cần chốt cùng PRO.

**Dependency trong flow** PostgreSQL net; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** NET đọc relation/guard DB và gọi PRO/IAM/AI theo Cộng tác. AI timeout ở suggestion trả rỗng hoặc fallback đã duyệt; không tự gọi model provider từ NET. Không thêm cache/distributed lock chưa có trong kiến trúc.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-NET-NET-10-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-NET-NET-10-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-NET-NET-10-AC03: Ẩn connections chỉ hiện degree; dependency lỗi chỉ hiện Thành viên; không lộ danh sách mutual ẩn.

**Điểm cần xác nhận** OI-03 OI-07

### **SFS-NET-NET-11 Xem / Tìm kiếm kết nối của mình**

**Nguồn** UC-NET-11 • FR-NET-010 • SRS bảng UC-NET-11, khối B423 • arc42 §5. 1.5; §5. 2.3

**Mục tiêu theo SRS** Duyệt và tìm kiếm trong danh sách kết nối cá nhân.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Không có điều kiện bổ sung.

**Sự kiện kích hoạt theo SRS** Thành viên truy cập mục Kết nối của mình.

**Luồng chính theo SRS** 1\. Hệ thống tải danh sách kết nối hiện có.  
 2\. Thành viên lọc theo bộ lọc (ngành nghề, địa điểm, công ty).  
 3\. Thành viên nhập từ khóa tìm kiếm trong danh sách kết nối.  
 4\. Hệ thống trả kết quả phù hợp trong danh sách kết nối của thành viên.

**Luồng thay thế theo SRS** A1: Chưa có kết nối — hiển thị trạng thái rỗng và gợi ý.

**Luồng ngoại lệ theo SRS** E1: Tải thất bại — giữ cache gần nhất hoặc thông báo thử lại.

**Dữ liệu và ràng buộc theo SRS** Danh sách kết nối, bộ lọc và từ khóa tìm kiếm.

**Quy tắc nghiệp vụ theo SRS** BR-NET-11: Tìm kiếm chỉ trong danh sách kết nối của chính thành viên.

**Hậu điều kiện thành công theo SRS** Danh sách kết nối được hiển thị và có thể lọc/tìm kiếm.

**Hậu điều kiện thất bại / hủy theo SRS** Không hiển thị danh sách kết nối.

**Interface đề xuất** GET /me/connections

**Đầu vào và đầu ra** q, ngành, địa điểm, công ty, cursor; trả connections đã lọc.

**Transaction và trạng thái** NET giới hạn candidate vào edges của principal trước filter/pagination.

**Cộng tác và side effect** PRO BatchVisibleProfiles cho bộ lọc thông tin; không dùng Search toàn cục rồi trả người ngoài mạng.

**Dependency trong flow** PostgreSQL net; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** NET đọc relation/guard DB và gọi PRO/IAM/AI theo Cộng tác. AI timeout ở suggestion trả rỗng hoặc fallback đã duyệt; không tự gọi model provider từ NET. Không thêm cache/distributed lock chưa có trong kiến trúc.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-NET-NET-11-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-NET-NET-11-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-NET-NET-11-AC03: Từ khóa khớp người không kết nối không trả; cache mất quyền không dùng; không có connection trả rỗng.

**Điểm cần xác nhận** OI-12

### **SFS-NET-NET-12 Xem gợi ý người có thể biết**

**Nguồn** UC-NET-12 • FR-NET-011 • SRS bảng UC-NET-12, khối B425 • arc42 §5. 1.5; §5. 2.3

**Mục tiêu theo SRS** Hiển thị danh sách người được gợi ý để kết nối dựa trên mạng lưới và hồ sơ.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Không có điều kiện bổ sung.

**Sự kiện kích hoạt theo SRS** Thành viên xem mục Gợi ý kết nối hoặc hệ thống hiển thị tự động.

**Luồng chính theo SRS** 1\. Hệ thống phân tích mạng lưới kết nối và thông tin hồ sơ.  
 2\. Hệ thống loại trừ những người đã kết nối, bị chặn hoặc đã ẩn gợi ý.  
 3\. Hệ thống xếp hạng gợi ý theo mức độ liên quan.  
 4\. Hệ thống hiển thị danh sách gợi ý kèm lý do gợi ý.

**Luồng thay thế theo SRS** A1: Không đủ dữ liệu để gợi ý — hiển thị tập gợi ý chung hoặc thông báo trống.

**Luồng ngoại lệ theo SRS** E1: Tạo gợi ý thất bại — hiển thị danh sách trống, không báo lỗi người dùng.

**Dữ liệu và ràng buộc theo SRS** Dữ liệu mạng lưới, thông tin hồ sơ và danh sách đã ẩn gợi ý.

**Quy tắc nghiệp vụ theo SRS** BR-NET-12: Gợi ý không hiển thị người bị chặn hoặc người đã ẩn gợi ý.

**Hậu điều kiện thành công theo SRS** Danh sách gợi ý được hiển thị với lý do phù hợp.

**Hậu điều kiện thất bại / hủy theo SRS** Không hiển thị gợi ý.

**Interface đề xuất** GET /network/suggestions

**Đầu vào và đầu ra** Principal, cursor; trả suggestion kèm lý do được phép hiển thị.

**Transaction và trạng thái** NET giữ quyền lọc cuối: connected/blocked/hidden; không ghi connection chỉ vì được gợi ý.

**Cộng tác và side effect** AI xếp hạng, PRO facts cho phép; AI lỗi trả rỗng hoặc fallback đã duyệt.

**Dependency trong flow** PostgreSQL net; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** NET đọc relation/guard DB và gọi PRO/IAM/AI theo Cộng tác. AI timeout ở suggestion trả rỗng hoặc fallback đã duyệt; không tự gọi model provider từ NET. Không thêm cache/distributed lock chưa có trong kiến trúc.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-NET-NET-12-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-NET-NET-12-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-NET-NET-12-AC03: Người vừa block không xuất hiện dù AI trả cũ; người đã ẩn bị loại; lý do không tiết lộ dữ liệu hồ sơ riêng tư.

**Điểm cần xác nhận** OI-07 OI-13

### **SFS-NET-NET-13 Ẩn gợi ý / Gửi phản hồi**

**Nguồn** UC-NET-13 • FR-NET-011 • SRS bảng UC-NET-13, khối B427 • arc42 §5. 1.5; §5. 2.3

**Mục tiêu theo SRS** Cho phép thành viên ẩn một gợi ý cụ thể để cải thiện danh sách gợi ý.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Đang xem danh sách gợi ý kết nối (UC-NET-12).

**Sự kiện kích hoạt theo SRS** Thành viên chọn Ẩn trên một gợi ý cụ thể.

**Luồng chính theo SRS** 1\. Hệ thống tiếp nhận yêu cầu ẩn gợi ý.  
 2\. Hệ thống ghi nhận phản hồi để cải thiện gợi ý sau.  
 3\. Hệ thống ẩn gợi ý đó khỏi danh sách hiện tại.  
 4\. Hệ thống cập nhật danh sách gợi ý.

**Luồng ngoại lệ theo SRS** E1: Lỗi lưu — gợi ý có thể xuất hiện lại trong phiên sau.

**Dữ liệu và ràng buộc theo SRS** Định danh gợi ý và phản hồi ẩn.

**Quy tắc nghiệp vụ theo SRS** BR-NET-13: Ẩn gợi ý không ngăn người đó gửi lời mời kết nối đến thành viên.

**Hậu điều kiện thành công theo SRS** Gợi ý bị ẩn khỏi danh sách; phản hồi được ghi nhận.

**Hậu điều kiện thất bại / hủy theo SRS** Gợi ý tiếp tục xuất hiện.

**Interface đề xuất** PUT /me/hidden-suggestions/{userId}

**Đầu vào và đầu ra** TargetId, feedback; trả hidden=true.

**Transaction và trạng thái** NET HiddenConnectionSuggestion unique principal/target; ghi feedback outbox; không tạo BlockEdge.

**Cộng tác và side effect** AI nhận feedback tối thiểu; NET lọc trước trả suggestion lần sau.

**Dependency trong flow** PostgreSQL net; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** NET commit invitation/relationship/follow/hidden preference và version dưới unique/version guard trước event. Reject/withdraw/remove không gửi notification nếu SRS không yêu cầu; event projection chỉ chứa facts tối thiểu. Không Redis/graph DB/model provider trực tiếp; AI recommendation là service nội bộ.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-NET-NET-13-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-NET-NET-13-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-NET-NET-13-AC03: Ẩn không ngăn người kia gửi invitation; retry không tạo hai feedback logic; lưu lỗi UI đánh dấu chưa đồng bộ.

**Điểm cần xác nhận** OI-07

### **SFS-NET-FE-14 Bỏ theo dõi tác giả từ bài viết**

**Nguồn** UC-FE-14 • FR-FE-006 • SRS bảng UC-FE-14, khối B457 • arc42 §5. 1.5; §6.5

**Mục tiêu theo SRS** Bỏ theo dõi tác giả của bài viết trực tiếp từ bảng tin mà không cần vào hồ sơ.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Thành viên đang theo dõi tác giả của bài viết.

**Sự kiện kích hoạt theo SRS** Thành viên chọn Bỏ theo dõi từ menu bài viết.

**Luồng chính theo SRS** 1\. Hệ thống xác nhận thành viên đang theo dõi tác giả.  
 2\. Hệ thống hủy quan hệ theo dõi tương tự UC-NET-09.  
 3\. Hệ thống cập nhật bảng tin để không hiển thị bài của tác giả đó.  
 4\. Hệ thống giữ nguyên quan hệ kết nối (nếu có).

**Luồng thay thế theo SRS** A1: Không theo dõi — thao tác không áp dụng; thông báo trạng thái hiện tại.

**Luồng ngoại lệ theo SRS** E1: Lỗi hủy theo dõi — quan hệ giữ nguyên.

**Dữ liệu và ràng buộc theo SRS** Quan hệ theo dõi giữa thành viên và tác giả.

**Quy tắc nghiệp vụ theo SRS** BR-FE-14: Bỏ theo dõi từ bài viết không hủy kết nối.

**Hậu điều kiện thành công theo SRS** Quan hệ theo dõi bị hủy; bảng tin cập nhật.

**Hậu điều kiện thất bại / hủy theo SRS** Quan hệ theo dõi không thay đổi.

**Interface đề xuất** DELETE /follows/{type}/{authorId}

**Đầu vào và đầu ra** AuthorId đã xác định từ bài; trả following=false.

**Transaction và trạng thái** NET sở hữu thao tác; không đổi connection; FE lưu lựa chọn nguồn feed theo event/response.

**Cộng tác và side effect** FE xác minh tác giả bài; NET facts là authoritative, không xóa follow trong DB FE.

**Dependency trong flow** PostgreSQL net; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** NET commit invitation/relationship/follow/hidden preference và version dưới unique/version guard trước event. Reject/withdraw/remove không gửi notification nếu SRS không yêu cầu; event projection chỉ chứa facts tối thiểu. Không Redis/graph DB/model provider trực tiếp; AI recommendation là service nội bộ.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-NET-FE-14-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-NET-FE-14-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-NET-FE-14-AC03: Unfollow vẫn giữ connection; bài tác giả không quay lại chỉ vì còn kết nối theo semantics UC này; lỗi giữ follow cũ.

**Điểm cần xác nhận** OI-03

### **NET-X01 Chặn và bỏ chặn quan hệ**

**Nguồn và trạng thái** Đề xuất để review; UC-NET07, UC-MSG08, UC-FE07; arc42 OI-07

**Actor và quyền** Thành viên theo chính sách block được duyệt

**Đầu vào và trigger** Target type/id, desired blocked state và operationId.

**Luồng chính đề xuất** 1\. NET xác minh principal/target và policy cho member hoặc company block. 2\. Lưu BlockEdge có version và outbox; các check đọc trạng thái owner hiện hành. 3\. FE/MSG/AI invalidation; đọc lịch sử MSG vẫn theo policy riêng. 4\. Bỏ chặn chỉ thay block, không tự khôi phục connection/invitation bị xử lý trước đó nếu chưa có policy.

**Quy tắc và tiền điều kiện** Chặn cần cho các guard đã có nhưng thao tác tạo/bỏ chặn chưa đủ SRS. Không suy mặc định xóa lịch sử, hủy connection hay thông báo cho người bị chặn.

**Dữ liệu và transaction** BlockEdge và audit; unique blocker/targetType/targetId; lifecycle tác động edge khác còn TBD.

**Interface và đầu ra** PUT /me/blocks/{type}/{id}; DELETE cùng route là đề xuất chưa bật; RPC BatchRelationshipFacts dùng read path.

**Cộng tác** MSG/FE/PRO/AI đọc facts; company scope block cần ORG mapping.

**Ngoại lệ và phục hồi** NET không đọc được facts thì deny gửi mới; query lịch sử áp chính sách riêng.

**Hậu điều kiện** Guard có nguồn dữ liệu xác định; UI block chỉ phát hành sau chốt semantics.

**Acceptance criteria NET-X01-AC01** Bị block không gửi invitation/message mới; unblock không tự nối lại; request qua service khác không bypass.

**Điểm cần xác nhận** OI-07

**Dependency trong flow** PostgreSQL net; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Thực hiện invariant local tại owner rồi phát thay đổi theo phần Cộng tác khi contract có side effect; không thêm direct provider. Block NET không xóa transcript MSG; withdraw REC không tự xóa file Azure Blob Storage còn usage; endorsement PRO không cần model.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

# **9 FE Content and Feed Service**

**Phạm vi và ownership** Quản lý bài nháp/bài đăng, quyền bài, bình luận, cảm xúc, lưu/ẩn, đăng lại và bảng tin. Publishing, Engagement, Feed là module cùng service ban đầu vì chia sẻ vòng đời xóa và kiểm tra quyền; worker dựng feed có thể scale riêng trong cùng ownership.

**Dữ liệu sở hữu** Post, PostAudience, Comment, Reaction, SavedPost, HiddenPost, RepostReference, FeedCandidateProjection; unique(postId,userId) cho cảm xúc và lưu. SavedPost giữ tham chiếu tombstone khi bài mất quyền/xóa.

**Quy tắc xuyên workflow** Một reaction hiện hành; chỉ tác giả sửa/xóa bài và bình luận (ngoại trừ lệnh kiểm duyệt có quyền). Mọi render/lưu/đăng lại kiểm tra bài gốc. Share URL không chứa token riêng tư. Nhóm mạng xã hội ngoài phạm vi nên ẩn audience Tùy chỉnh theo nhánh E1 UC-FE-02.

**Giới hạn** Search nội dung toàn cục vẫn OI-12; không coi PostPublished là quyền index mọi bài. Feed chỉ giữ candidate và kiểm quyền tại owner trước hiển thị.

**Owner vận hành dự kiến** Nhóm Content; giữ ranh giới module nội bộ để tách feed khi phép đo tải chứng minh nhu cầu.

**Danh mục dependency theo arc42 5.9** PostgreSQL fe; RabbitMQ; Redis candidate cache. AI ranking qua service AI là tùy chọn, không phải gọi model provider trực tiếp. Media qua MED; kiểm nội dung qua GOV. Redis không quyết định quyền đọc. Căn cứ: §5.6, §8.9–8.11; UC-FE-01–17

**Nghiệm thu chung** Áp dụng AC-C01 đến AC-C08 phù hợp thao tác, arc42 NFR-E05/E07/E08/E11/E13/E14/E19/E20; các NFR hiệu năng và AI theo loại workload ở arc42 §10. Trạng thái kiểm thử hiện tại: chưa thực thi.

### **SFS-FE-FE-01 Tạo bài đăng**

**Nguồn** UC-FE-01 • FR-FE-012, FR-FE-014, FR-FE-015 • SRS bảng UC-FE-01, khối B431 • arc42 §5. 1.6; §6.5

**Mục tiêu theo SRS** Cho phép thành viên tạo bài viết mới với văn bản, phương tiện hoặc liên kết và chọn phạm vi hiển thị.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Không có điều kiện bổ sung.

**Sự kiện kích hoạt theo SRS** Thành viên chọn tạo bài đăng mới.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị trình soạn thảo bài đăng.  
 2\. Thành viên nhập nội dung văn bản và đính kèm hình ảnh, video hoặc liên kết tùy chọn.  
 3\. Hệ thống gọi UC-FE-02 để thành viên chọn phạm vi hiển thị.  
 4\. Thành viên xác nhận đăng.  
 5\. Hệ thống gọi UC-FE-04 để kiểm tra nội dung, tệp và quyền hiển thị.  
 6\. Nếu hợp lệ, hệ thống lưu bài và phân phối theo phạm vi đã chọn.

**Luồng thay thế theo SRS** A1: Lưu nháp — bài được lưu không công khai, không phân phối.

**Luồng ngoại lệ theo SRS** E1: UC-FE-04 trả kết quả lỗi — thông báo cụ thể, không đăng bài.

**Dữ liệu và ràng buộc theo SRS** Nội dung, tệp đính kèm, phạm vi hiển thị và thời điểm đăng.

**Quy tắc nghiệp vụ theo SRS** BR-FE-01: Bài đăng trùng không được tạo trong cùng một phiên làm việc.

**Hậu điều kiện thành công theo SRS** Bài đăng được lưu và phân phối đúng phạm vi.

**Hậu điều kiện thất bại / hủy theo SRS** Bài không được tạo; dữ liệu soạn thảo được giữ lại.

**Quan hệ use-case theo SRS** UC-FE-01 «include» UC-FE-02 tại bước 3\.  
 UC-FE-01 «include» UC-FE-04 tại bước 5\.

**Interface đề xuất** POST /posts

**Đầu vào và đầu ra** Body, audience, fileUsageIds, clientOperationId, draft flag; trả postId/version/state.

**Transaction và trạng thái** FE giữ draft/private hoặc Published; policy check và MED trước commit; post+usage refs+outbox cùng transaction local.

**Cộng tác và side effect** MED file READY, GOV nội dung, PRO audience constraints, NET facts; ORG cho tác giả page theo AS-05.

**Dependency trong flow** PostgreSQL fe; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** FE kiểm content/quyền rồi commit Post/engagement/repost và version+outbox. GOV xử lý content policy; không suy ra FE gọi trực tiếp AI moderation provider. File tùy chọn qua MED; xóa bài chặn read tại owner trước projection/usage cleanup. Nếu có file, MED phải READY/reserve trước commit; sau commit finalize reference, lỗi commit giải phóng reservation có đối soát. Repost chỉ link bài gốc không copy byte hoặc gọi storage mới.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT, P-USAGE — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-FE-FE-01-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-FE-FE-01-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-FE-FE-01-AC03: Retry không tạo bài trùng; draft không fan-out; GOV lỗi không publish; file scan fail không mất draft.

**Điểm cần xác nhận** OI-03 OI-08

### **SFS-FE-FE-02 Chọn phạm vi hiển thị bài đăng**

**Nguồn** UC-FE-02 • FR-FE-014 • SRS bảng UC-FE-02, khối B433 • arc42 §5. 1.6; §6.5

**Mục tiêu theo SRS** Cho phép thành viên kiểm soát ai có thể xem bài đăng trước khi công khai.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Đang trong luồng tạo bài (UC-FE-01) hoặc sửa bài (UC-FE-03).

**Sự kiện kích hoạt theo SRS** Được gọi bởi UC-FE-01 hoặc UC-FE-03.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị các tùy chọn phạm vi: Công khai / Kết nối / Chỉ mình tôi / Tùy chỉnh.  
 2\. Thành viên chọn phạm vi.  
 3\. Nếu Tùy chỉnh: thành viên chọn nhóm cụ thể.  
 4\. Hệ thống ghi nhận phạm vi vào bản ghi bài đăng đang xử lý.

**Luồng thay thế theo SRS** A1: Không thay đổi — giữ phạm vi mặc định.

**Luồng ngoại lệ theo SRS** E1: Không hỗ trợ tùy chọn Tùy chỉnh — ẩn tùy chọn đó.

**Dữ liệu và ràng buộc theo SRS** Phạm vi hiển thị và danh sách nhóm (nếu Tùy chỉnh).

**Quy tắc nghiệp vụ theo SRS** BR-FE-02: Phạm vi không mở rộng quyền xem vượt cài đặt quyền riêng tư của hồ sơ.

**Hậu điều kiện thành công theo SRS** Phạm vi hiển thị được lưu theo bài đăng.

**Hậu điều kiện thất bại / hủy theo SRS** Phạm vi mặc định được áp dụng.

**Quan hệ use-case theo SRS** Included by UC-FE-01, UC-FE-03.

**Interface đề xuất** Field audience trong create/update post

**Đầu vào và đầu ra** PUBLIC/CONNECTIONS/SELF; trả audience đã xác nhận trong payload cha.

**Transaction và trạng thái** Không có endpoint bắt buộc riêng; cùng Post version; default audience phải có cấu hình được duyệt.

**Cộng tác và side effect** PRO giới hạn privacy; NET facts. Custom groups ẩn theo nhánh E1 vì groups ngoài scope.

**Dependency trong flow** PostgreSQL fe; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Đây là guard/validation gọi trong command/read cha; không tự publish event, cache verdict hay tạo distributed transaction. MED/GOV/NET/PRO/ORG facts chỉ khi loại dữ liệu yêu cầu; external storage/model thuộc adapter callee, không FE.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-FE-FE-02-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-FE-FE-02-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-FE-FE-02-AC03: Payload CUSTOM không được bypass dù UI ẩn; audience không vượt policy profile; sửa scope không tự sửa post gốc repost.

**Điểm cần xác nhận** OI-03

### **SFS-FE-FE-03 Sửa bài đăng của mình**

**Nguồn** UC-FE-03 • FR-FE-013, FR-FE-015 • SRS bảng UC-FE-03, khối B435 • arc42 §5. 1.6; §6.5

**Mục tiêu theo SRS** Cho phép tác giả cập nhật nội dung bài viết đã đăng.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Thành viên là tác giả của bài đăng.

**Sự kiện kích hoạt theo SRS** Thành viên chọn Sửa trên bài viết của mình.

**Luồng chính theo SRS** 1\. Hệ thống tải nội dung hiện tại vào trình soạn thảo.  
 2\. Thành viên chỉnh sửa nội dung và đính kèm.  
 3\. Thành viên có thể thay đổi phạm vi hiển thị qua UC-FE-02.  
 4\. Thành viên lưu thay đổi.  
 5\. Hệ thống gọi UC-FE-04 để kiểm tra nội dung cập nhật.  
 6\. Nếu hợp lệ, hệ thống lưu và gắn nhãn chỉnh sửa.

**Luồng thay thế theo SRS** A1: Hủy chỉnh sửa — bài giữ nguyên nội dung gốc.

**Luồng ngoại lệ theo SRS** E1: UC-FE-04 trả kết quả lỗi — thông báo, không lưu.

**Dữ liệu và ràng buộc theo SRS** Nội dung cập nhật, phạm vi và thời điểm sửa.

**Quy tắc nghiệp vụ theo SRS** BR-FE-03: Gắn nhãn chỉnh sửa để người xem biết bài đã được sửa sau khi đăng.

**Hậu điều kiện thành công theo SRS** Bài được cập nhật và gắn nhãn chỉnh sửa.

**Hậu điều kiện thất bại / hủy theo SRS** Bài giữ nguyên nội dung trước khi sửa.

**Quan hệ use-case theo SRS** UC-FE-03 «include» UC-FE-02 tại bước 3\.  
 UC-FE-03 «include» UC-FE-04 tại bước 5\.

**Interface đề xuất** PATCH /posts/{id}

**Đầu vào và đầu ra** Body, audience, attachments, expectedVersion; trả edited version.

**Transaction và trạng thái** FE kiểm tác giả, policy mỗi lần, swap version nguyên tử; thất bại giữ bản cũ.

**Cộng tác và side effect** GOV kiểm nội dung mới; MED usage mới; invalidation projection sau commit.

**Dependency trong flow** PostgreSQL fe; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** FE kiểm content/quyền rồi commit Post/engagement/repost và version+outbox. GOV xử lý content policy; không suy ra FE gọi trực tiếp AI moderation provider. File tùy chọn qua MED; xóa bài chặn read tại owner trước projection/usage cleanup. Nếu có file, MED phải READY/reserve trước commit; sau commit finalize reference, lỗi commit giải phóng reservation có đối soát. Repost chỉ link bài gốc không copy byte hoặc gọi storage mới.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT, P-USAGE — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-FE-FE-03-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-FE-FE-03-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-FE-FE-03-AC03: Người không tác giả bị chặn; GOV lỗi giữ cũ; edit thắng có nhãn và không làm mất reaction hiện hành.

**Điểm cần xác nhận** OI-03 OI-08

### **SFS-FE-FE-04 Kiểm tra nội dung, tệp và quyền hiển thị**

**Nguồn** UC-FE-04 • FR-FE-015 • SRS bảng UC-FE-04, khối B437 • arc42 §5. 1.6; §6.5

**Mục tiêu theo SRS** Xác minh bài đăng tuân thủ chính sách nội dung, định dạng tệp và quyền hiển thị trước khi lưu.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Được gọi bởi UC-FE-01 hoặc UC-FE-03.

**Sự kiện kích hoạt theo SRS** Được gọi tự động bởi UC-FE-01 hoặc UC-FE-03.

**Luồng chính theo SRS** 1\. Hệ thống kiểm tra nội dung văn bản theo bộ lọc chính sách.  
 2\. Hệ thống kiểm tra tệp đính kèm: định dạng, dung lượng, nội dung.  
 3\. Hệ thống kiểm tra phạm vi hiển thị hợp lệ với tài khoản.  
 4\. Trả kết quả: Hợp lệ / Danh sách lỗi.

**Luồng thay thế theo SRS** Không có — đây là use-case kỹ thuật.

**Luồng ngoại lệ theo SRS** E1: Không thực hiện được kiểm tra — trả kết quả từ chối an toàn.

**Dữ liệu và ràng buộc theo SRS** Quy tắc nội dung, định dạng và dung lượng tệp cho phép.

**Quy tắc nghiệp vụ theo SRS** BR-FE-04: Kiểm tra nội dung không lưu cache; thực hiện lại mỗi lần đăng hoặc sửa.

**Hậu điều kiện thành công theo SRS** Kết quả kiểm tra được trả về cho use-case gọi.

**Hậu điều kiện thất bại / hủy theo SRS** Use-case gọi xử lý theo kết quả nhận được.

**Quan hệ use-case theo SRS** Included by UC-FE-01, UC-FE-03.

**Interface đề xuất** Hàm ValidatePost trong FE

**Đầu vào và đầu ra** Body, file refs, audience, principal; trả valid/fieldErrors, policyVersion.

**Transaction và trạng thái** Không tạo Post; kết quả gắn nội dung/hash phiên bản đang lưu, không tái dùng cho payload khác.

**Cộng tác và side effect** GOV check nội dung, MED READY/limit, PRO privacy; không cache verdict thay cho kiểm lại.

**Dependency trong flow** PostgreSQL fe; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Đây là guard/validation gọi trong command/read cha; không tự publish event, cache verdict hay tạo distributed transaction. MED/GOV/NET/PRO/ORG facts chỉ khi loại dữ liệu yêu cầu; external storage/model thuộc adapter callee, không FE.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-FE-FE-04-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-FE-FE-04-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-FE-FE-04-AC03: Payload thay sau kiểm phải kiểm lại; policy service timeout deny; ảnh chưa READY không publish.

**Điểm cần xác nhận** OI-03 OI-08

### **SFS-FE-FE-05 Xóa bài đăng của mình**

**Nguồn** UC-FE-05 • FR-FE-013, FR-FE-010 • SRS bảng UC-FE-05, khối B439 • arc42 §5. 1.6; §6.5

**Mục tiêu theo SRS** Cho phép tác giả xóa bài viết đã đăng và gỡ khỏi bảng tin của người xem.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Thành viên là tác giả của bài đăng.

**Sự kiện kích hoạt theo SRS** Thành viên chọn Xóa trên bài viết của mình.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị xác nhận xóa.  
 2\. Thành viên xác nhận.  
 3\. Hệ thống xóa bài và gỡ khỏi bảng tin và tìm kiếm.  
 4\. Tương tác (cảm xúc, bình luận) liên quan cũng bị xóa.

**Luồng thay thế theo SRS** A1: Hủy — bài giữ nguyên.

**Luồng ngoại lệ theo SRS** E1: Lỗi xóa — bài vẫn tồn tại; thông báo thử lại.

**Dữ liệu và ràng buộc theo SRS** Định danh bài, thời điểm xóa.

**Quy tắc nghiệp vụ theo SRS** BR-FE-05: Xóa bài không thu hồi thông báo đã gửi đến người nhận trước đó.

**Hậu điều kiện thành công theo SRS** Bài bị xóa và gỡ khỏi bảng tin.

**Hậu điều kiện thất bại / hủy theo SRS** Bài vẫn hiển thị.

**Interface đề xuất** DELETE /posts/{id}

**Đầu vào và đầu ra** ExpectedVersion và principal; trả removed.

**Transaction và trạng thái** FE đánh dấu tombstone, chặn đọc/tương tác ngay tại owner; cleanup nội dung/comment/reaction theo retention sau đó.

**Cộng tác và side effect** MED release usage; feed projection nhận PostRemoved; GOV giữ report evidence theo policy; NOT không thu hồi thông báo đã gửi.

**Dependency trong flow** PostgreSQL fe; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** FE kiểm content/quyền rồi commit Post/engagement/repost và version+outbox. GOV xử lý content policy; không suy ra FE gọi trực tiếp AI moderation provider. File tùy chọn qua MED; xóa bài chặn read tại owner trước projection/usage cleanup.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-FE-FE-05-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-FE-FE-05-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-FE-FE-05-AC03: Sau delete GET không trả body; event edit cũ không hồi sinh; saved reference giữ trạng thái unavailable; replay delete idempotent.

**Điểm cần xác nhận** OI-10

### **SFS-FE-FE-06 Xem bảng tin**

**Nguồn** UC-FE-06 • FR-FE-001, FR-FE-002, FR-FE-004, FR-FE-010 • SRS bảng UC-FE-06, khối B441 • arc42 §5. 1.6; §6.5

**Mục tiêu theo SRS** Hiển thị luồng bài đăng cá nhân hóa từ kết nối, theo dõi và đề xuất.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Không có điều kiện bổ sung.

**Sự kiện kích hoạt theo SRS** Thành viên truy cập trang chủ hoặc bảng tin.

**Luồng chính theo SRS** 1\. Hệ thống tổng hợp nội dung từ kết nối, theo dõi và đề xuất.  
 2\. Hệ thống sắp xếp theo mức độ liên quan, quan hệ kết nối, sự quan tâm, độ mới và tương tác.  
 3\. Hệ thống gọi UC-FE-07 để lọc nội dung không có quyền xem.  
 4\. Hệ thống hiển thị tác giả, thời gian đăng, phạm vi hiển thị và số tương tác.

**Luồng thay thế theo SRS** A1: Bảng tin trống — hiển thị gợi ý kết nối và tìm kiếm nội dung.

**Luồng ngoại lệ theo SRS** E1: Tải thất bại — hiển thị cache hoặc thông báo thử lại.

**Dữ liệu và ràng buộc theo SRS** Danh sách kết nối, theo dõi và đề xuất; cấu hình sắp xếp.

**Quy tắc nghiệp vụ theo SRS** BR-FE-06: Bài bị xóa, từ tài khoản bị chặn hoặc ngoài quyền xem không xuất hiện trong bảng tin.

**Hậu điều kiện thành công theo SRS** Bảng tin hiển thị đúng nội dung theo quyền và xếp hạng.

**Hậu điều kiện thất bại / hủy theo SRS** Không hiển thị nội dung.

**Quan hệ use-case theo SRS** UC-FE-06 «include» UC-FE-07 tại bước 3\.

**Interface đề xuất** GET /feed

**Đầu vào và đầu ra** Cursor và principal; trả ranked visible posts và nextCursor.

**Transaction và trạng thái** FE giữ candidate IDs, hydrate và lọc trước serialize; không dùng cache body chưa kiểm quyền.

**Cộng tác và side effect** NET follow/block, PRO privacy, IAM author status; ORG cho bài page; AI ranking tùy chọn.

**Dependency trong flow** PostgreSQL fe; OTel Collector (telemetry best effort); Redis (candidate cache). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Trong bước assemble/paginate feed, Redis chỉ cung cấp candidate IDs và cursor; hydrate qua FE/owner và kiểm visibility hiện hành trước trả. Optional AI ranking gọi AI, không gọi LLM từ FE. Refresh không bỏ quyền hoặc trả cache payload cũ.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-CACHE — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-FE-FE-06-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-FE-FE-06-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-FE-FE-06-AC03: Blocked/private/deleted bị loại cả count/snippet; dependency lỗi trả giảm nội dung an toàn hoặc lỗi; rỗng hiển thị empty state.

**Điểm cần xác nhận** OI-03

### **SFS-FE-FE-07 Kiểm tra quyền truy cập nội dung**

**Nguồn** UC-FE-07 • FR-FE-010, FR-FE-011 • SRS bảng UC-FE-07, khối B443 • arc42 §5. 1.6; §6.5

**Mục tiêu theo SRS** Xác định người xem có quyền xem một bài đăng cụ thể không và hiển thị đúng trạng thái.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Được gọi bởi UC-FE-06, UC-FE-08 hoặc UC-FE-09.

**Sự kiện kích hoạt theo SRS** Được gọi tự động khi cần hiển thị bài đăng.

**Luồng chính theo SRS** 1\. Hệ thống kiểm tra phạm vi hiển thị của bài so với người xem.  
 2\. Hệ thống kiểm tra quan hệ chặn giữa người xem và tác giả.  
 3\. Hệ thống kiểm tra tài khoản tác giả có còn hoạt động không.  
 4\. Trả kết quả: Có quyền / Không có quyền kèm lý do an toàn (không lộ nội dung bị hạn chế).

**Luồng thay thế theo SRS** Không có — đây là use-case kỹ thuật.

**Luồng ngoại lệ theo SRS** E1: Không kiểm tra được — trả kết quả từ chối an toàn.

**Dữ liệu và ràng buộc theo SRS** Quyền của người xem, phạm vi bài và trạng thái tài khoản tác giả.

**Quy tắc nghiệp vụ theo SRS** BR-FE-07: Không tiết lộ nội dung hoặc metadata bị hạn chế trong thông báo từ chối.

**Hậu điều kiện thành công theo SRS** Kết quả kiểm tra quyền được trả về.

**Hậu điều kiện thất bại / hủy theo SRS** Nội dung không được hiển thị.

**Quan hệ use-case theo SRS** Included by UC-FE-06, UC-FE-08, UC-FE-09.

**Interface đề xuất** Hàm AuthorizePost và RPC BatchVisiblePosts

**Đầu vào và đầu ra** PostIds, viewer context đã xác thực; trả allowed DTO hoặc unavailable.

**Transaction và trạng thái** FE kiểm Post, sourcePost cho repost, audience và trạng thái hiện hành; không cấp grant dài hạn từ một lần check.

**Cộng tác và side effect** NET block/connection, IAM status, PRO field facts; ORG page status.

**Dependency trong flow** PostgreSQL fe; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Đây là guard/validation gọi trong command/read cha; không tự publish event, cache verdict hay tạo distributed transaction. MED/GOV/NET/PRO/ORG facts chỉ khi loại dữ liệu yêu cầu; external storage/model thuộc adapter callee, không FE.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-FE-FE-07-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-FE-FE-07-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-FE-FE-07-AC03: Deny không lộ metadata; repost public không mở bài gốc private; quyền thu hồi chặn request mới.

**Điểm cần xác nhận** OI-03

### **SFS-FE-FE-08 Tải thêm / Làm mới bảng tin**

**Nguồn** UC-FE-08 • FR-FE-003 • SRS bảng UC-FE-08, khối B445 • arc42 §5. 1.6; §6.5

**Mục tiêu theo SRS** Cho phép cập nhật bảng tin hoặc tải thêm nội dung cũ hơn trong một phiên xem.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Đang xem bảng tin (UC-FE-06).

**Sự kiện kích hoạt theo SRS** Thành viên kéo làm mới hoặc cuộn xuống cuối bảng tin.

**Luồng chính theo SRS** 1\. Nếu làm mới: hệ thống tải nội dung mới nhất và chèn vào đầu, không tạo bài trùng trong cùng phiên.  
 Nếu tải thêm: hệ thống tải nhóm bài cũ hơn và ghép vào cuối.  
 2\. Hệ thống gọi UC-FE-07 để kiểm tra quyền từng bài mới tải.  
 3\. Hệ thống cập nhật bảng tin.

**Luồng thay thế theo SRS** A1: Không có nội dung mới — thông báo bảng tin đã cập nhật mới nhất.

**Luồng ngoại lệ theo SRS** E1: Tải thất bại — giữ nội dung hiện có; cho phép thử lại.

**Dữ liệu và ràng buộc theo SRS** Mốc phân trang và thời điểm tải.

**Quy tắc nghiệp vụ theo SRS** BR-FE-08: Làm mới không loại bỏ nội dung đang xem cho đến khi người dùng cuộn lên trên cùng.

**Hậu điều kiện thành công theo SRS** Bảng tin được cập nhật với nội dung mới hoặc cũ hơn.

**Hậu điều kiện thất bại / hủy theo SRS** Bảng tin giữ nguyên nội dung đang xem.

**Quan hệ use-case theo SRS** UC-FE-08 «include» UC-FE-07 tại bước 2\.

**Interface đề xuất** GET /feed?cursor= hoặc ?refreshAfter=

**Đầu vào và đầu ra** Cursor gắn viewer/filter/session; trả page và mốc mới.

**Transaction và trạng thái** Không sửa Post; cursor có tie-break ID, dedup client; refresh giữ vị trí bài đang xem.

**Cộng tác và side effect** Cùng pipeline quyền FE07; không bỏ kiểm vì đã xem ở page trước.

**Dependency trong flow** PostgreSQL fe; OTel Collector (telemetry best effort); Redis (candidate cache). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Trong bước assemble/paginate feed, Redis chỉ cung cấp candidate IDs và cursor; hydrate qua FE/owner và kiểm visibility hiện hành trước trả. Optional AI ranking gọi AI, không gọi LLM từ FE. Refresh không bỏ quyền hoặc trả cache payload cũ.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-CACHE — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-FE-FE-08-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-FE-FE-08-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-FE-FE-08-AC03: Hai page không lặp bài; đổi quyền giữa pages không lộ; lỗi tải giữ phần đã có nhưng không nhận thêm nội dung chưa kiểm.

**Điểm cần xác nhận** OI-03

### **SFS-FE-FE-09 Xem danh sách nội dung đã lưu**

**Nguồn** UC-FE-09 • FR-FE-007, FR-FE-011 • SRS bảng UC-FE-09, khối B447 • arc42 §5. 1.6; §6.5

**Mục tiêu theo SRS** Hiển thị các bài viết mà thành viên đã lưu.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Không có điều kiện bổ sung.

**Sự kiện kích hoạt theo SRS** Thành viên truy cập mục Đã lưu.

**Luồng chính theo SRS** 1\. Hệ thống tải danh sách bài đã lưu.  
 2\. Hệ thống gọi UC-FE-07 để kiểm tra quyền xem từng bài.  
 3\. Nếu bài không còn truy cập: hiển thị thông báo trạng thái phù hợp.  
 4\. Hệ thống hiển thị danh sách với trạng thái cập nhật.

**Luồng thay thế theo SRS** A1: Chưa lưu bài nào — hiển thị trạng thái rỗng và gợi ý.

**Luồng ngoại lệ theo SRS** E1: Tải thất bại — thông báo thử lại.

**Dữ liệu và ràng buộc theo SRS** Danh sách bài đã lưu và trạng thái truy cập hiện tại.

**Quy tắc nghiệp vụ theo SRS** BR-FE-09: Nội dung không còn truy cập được vẫn hiển thị trong danh sách kèm thông báo hạn chế, không tự xóa.

**Hậu điều kiện thành công theo SRS** Danh sách bài đã lưu được hiển thị với trạng thái cập nhật.

**Hậu điều kiện thất bại / hủy theo SRS** Không hiển thị danh sách.

**Quan hệ use-case theo SRS** UC-FE-09 «include» UC-FE-07 tại bước 2\.

**Interface đề xuất** GET /me/saved-posts

**Đầu vào và đầu ra** Cursor; trả visible DTO hoặc unavailable placeholder cho từng saved ref.

**Transaction và trạng thái** FE giữ SavedPost khi bài xóa/mất quyền; placeholder không lưu body/snippet riêng tư.

**Cộng tác và side effect** FE07 kiểm quyền; NET/PRO facts khi cần.

**Dependency trong flow** PostgreSQL fe; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Saved/hidden/canonical link dùng PostgreSQL FE và FE07 authorization; không bắt buộc Redis hay broker/provider. Hidden filter áp từ owner trước trả feed, kể cả candidate cache cũ. Chia sẻ link bên ngoài do client, không coi mạng xã hội nhận link là server dependency.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-FE-FE-09-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-FE-FE-09-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-FE-FE-09-AC03: Bài xóa vẫn có placeholder đã lưu; không tự xóa bookmark; placeholder không lộ tác giả/nội dung bị hạn chế.

**Điểm cần xác nhận** OI-03 OI-10

### **SFS-FE-FE-10 Lưu / Bỏ lưu bài viết**

**Nguồn** UC-FE-10 • FR-FE-007 • SRS bảng UC-FE-10, khối B449 • arc42 §5. 1.6; §6.5

**Mục tiêu theo SRS** Đánh dấu hoặc bỏ đánh dấu bài viết để xem lại sau.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Bài viết đang hiển thị và thành viên có quyền xem.

**Sự kiện kích hoạt theo SRS** Thành viên bấm biểu tượng lưu trên bài viết.

**Luồng chính theo SRS** 1\. Hệ thống tiếp nhận yêu cầu lưu/bỏ lưu.  
 2\. Nếu chưa lưu: thêm vào danh sách đã lưu và cập nhật biểu tượng.  
 Nếu đã lưu: xóa khỏi danh sách và cập nhật biểu tượng.  
 3\. Hệ thống hiển thị xác nhận ngắn.

**Luồng ngoại lệ theo SRS** E1: Lỗi lưu — trạng thái giữ nguyên.

**Dữ liệu và ràng buộc theo SRS** Định danh bài và thành viên.

**Quy tắc nghiệp vụ theo SRS** BR-FE-10: Lưu bài không tạo thông báo cho tác giả.

**Hậu điều kiện thành công theo SRS** Trạng thái lưu được cập nhật ngay lập tức.

**Hậu điều kiện thất bại / hủy theo SRS** Trạng thái không thay đổi.

**Interface đề xuất** PUT hoặc DELETE /me/saved-posts/{postId}

**Đầu vào và đầu ra** Trạng thái đích; trả saved boolean.

**Transaction và trạng thái** Unique principal/post; PUT kiểm quyền hiện tại; DELETE chỉ cần ownership bookmark để gỡ cả ref unavailable.

**Cộng tác và side effect** Không gửi notification cho tác giả; không cần AI.

**Dependency trong flow** PostgreSQL fe; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Saved/hidden/canonical link dùng PostgreSQL FE và FE07 authorization; không bắt buộc Redis hay broker/provider. Hidden filter áp từ owner trước trả feed, kể cả candidate cache cũ. Chia sẻ link bên ngoài do client, không coi mạng xã hội nhận link là server dependency.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-FE-FE-10-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-FE-FE-10-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-FE-FE-10-AC03: Retry PUT không toggle; tác giả không biết ai lưu; có thể bỏ lưu ref đã mất quyền.

**Điểm cần xác nhận** Không bổ sung policy mới

### **SFS-FE-FE-11 Ẩn bài viết / Không quan tâm**

**Nguồn** UC-FE-11 • FR-FE-005 • SRS bảng UC-FE-11, khối B451 • arc42 §5. 1.6; §6.5

**Mục tiêu theo SRS** Loại bỏ một bài viết khỏi bảng tin và ghi nhận phản hồi để cải thiện đề xuất.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Bài viết đang xuất hiện trên bảng tin.

**Sự kiện kích hoạt theo SRS** Thành viên chọn Ẩn hoặc Không quan tâm trên bài viết.

**Luồng chính theo SRS** 1\. Hệ thống tiếp nhận phản hồi ẩn.  
 2\. Hệ thống ghi nhận phản hồi để điều chỉnh đề xuất.  
 3\. Hệ thống ẩn bài khỏi bảng tin hiện tại.  
 4\. Hệ thống cập nhật bảng tin.

**Luồng thay thế theo SRS** A1: Bỏ theo dõi tác giả từ bài — kích hoạt UC-FE-14.

**Luồng ngoại lệ theo SRS** E1: Lỗi lưu phản hồi — bài vẫn được ẩn trong phiên hiện tại.

**Dữ liệu và ràng buộc theo SRS** Phản hồi ẩn và định danh bài.

**Quy tắc nghiệp vụ theo SRS** BR-FE-11: Ẩn bài là cá nhân, không ảnh hưởng đến người xem khác.

**Hậu điều kiện thành công theo SRS** Bài bị ẩn; phản hồi được ghi nhận.

**Hậu điều kiện thất bại / hủy theo SRS** Bài tiếp tục xuất hiện.

**Interface đề xuất** PUT /me/hidden-posts/{postId}

**Đầu vào và đầu ra** PostId và reason tùy chọn; trả hidden.

**Transaction và trạng thái** FE HiddenPost theo principal; persistence fail phân biệt hidden local với saved server.

**Cộng tác và side effect** Ranking dùng feedback; NET xử lý unfollow riêng khi chọn FE14.

**Dependency trong flow** PostgreSQL fe; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Saved/hidden/canonical link dùng PostgreSQL FE và FE07 authorization; không bắt buộc Redis hay broker/provider. Hidden filter áp từ owner trước trả feed, kể cả candidate cache cũ. Chia sẻ link bên ngoài do client, không coi mạng xã hội nhận link là server dependency.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-FE-FE-11-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-FE-FE-11-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-FE-FE-11-AC03: Ẩn A không ảnh hưởng B; không block tác giả; lỗi lưu có thể trở lại phiên sau và UI không báo đã đồng bộ.

**Điểm cần xác nhận** OI-03

### **SFS-FE-FE-12 Thêm / Gỡ cảm xúc**

**Nguồn** UC-FE-12 • FR-FE-008 • SRS bảng UC-FE-12, khối B453 • arc42 §5. 1.6; §6.5

**Mục tiêu theo SRS** Cho phép thành viên thêm hoặc gỡ một cảm xúc trên bài viết.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Bài viết đang hiển thị và thành viên có quyền xem.

**Sự kiện kích hoạt theo SRS** Thành viên chọn một cảm xúc trên bài viết.

**Luồng chính theo SRS** 1\. Hệ thống tiếp nhận yêu cầu.  
 2\. Nếu chưa có cảm xúc hoặc khác loại: lưu cảm xúc mới, cập nhật số đếm và hiển thị.  
 Nếu cùng cảm xúc đang áp dụng: gỡ cảm xúc và cập nhật số đếm.

**Luồng thay thế theo SRS** A1: Đổi sang cảm xúc khác — thay thế cảm xúc cũ bằng mới.

**Luồng ngoại lệ theo SRS** E1: Lỗi lưu — trạng thái cảm xúc giữ nguyên.

**Dữ liệu và ràng buộc theo SRS** Loại cảm xúc, định danh bài và thành viên.

**Quy tắc nghiệp vụ theo SRS** BR-FE-12: Mỗi thành viên chỉ có tối đa một cảm xúc hiện hành trên một bài viết.

**Hậu điều kiện thành công theo SRS** Cảm xúc được cập nhật và phản ánh ngay.

**Hậu điều kiện thất bại / hủy theo SRS** Cảm xúc không thay đổi.

**Interface đề xuất** PUT hoặc DELETE /posts/{id}/reaction

**Đầu vào và đầu ra** ReactionType hoặc remove, expectedVersion nếu cần; trả reaction và counters.

**Transaction và trạng thái** Unique post/principal; đổi loại thay record/counters cùng transaction; API desired-state, UI click cùng loại chuyển DELETE.

**Cộng tác và side effect** FE07 guard; EngagementChanged sau commit.

**Dependency trong flow** PostgreSQL fe; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** FE kiểm content/quyền rồi commit Post/engagement/repost và version+outbox. GOV xử lý content policy; không suy ra FE gọi trực tiếp AI moderation provider. File tùy chọn qua MED; xóa bài chặn read tại owner trước projection/usage cleanup.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-FE-FE-12-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-FE-FE-12-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-FE-FE-12-AC03: Hai reaction đồng thời tối đa một hiện hành; retry không gỡ ngược; post deleted không nhận reaction mới.

**Điểm cần xác nhận** OI-03

### **SFS-FE-FE-13 Bình luận / Trả lời và sửa / xóa bình luận của mình**

**Nguồn** UC-FE-13 • FR-FE-009 • SRS bảng UC-FE-13, khối B455 • arc42 §5. 1.6; §6.5

**Mục tiêu theo SRS** Cho phép thành viên tham gia thảo luận trên bài viết thông qua bình luận.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Bài viết đang hiển thị và thành viên có quyền tương tác.

**Sự kiện kích hoạt theo SRS** Thành viên chọn Bình luận hoặc Trả lời trên bài hoặc bình luận.

**Luồng chính theo SRS** 1\. Thành viên nhập nội dung bình luận.  
 2\. Hệ thống kiểm tra nội dung theo chính sách.  
 3\. Hệ thống lưu bình luận và hiển thị trong luồng.  
 4\. Khi sửa/xóa: hệ thống xác nhận thành viên là tác giả, cập nhật hoặc xóa bình luận.

**Luồng thay thế theo SRS** A1: Hủy nhập — không có bình luận nào được tạo.

**Luồng ngoại lệ theo SRS** E1: Nội dung vi phạm chính sách — từ chối và thông báo lý do.

**Dữ liệu và ràng buộc theo SRS** Nội dung bình luận, định danh bài và bình luận cha.

**Quy tắc nghiệp vụ theo SRS** BR-FE-13: Thành viên chỉ sửa hoặc xóa bình luận của chính mình.

**Hậu điều kiện thành công theo SRS** Bình luận được tạo, sửa hoặc xóa.

**Hậu điều kiện thất bại / hủy theo SRS** Bình luận không thay đổi.

**Interface đề xuất** POST /posts/{id}/comments; PATCH hoặc DELETE /comments/{id}

**Đầu vào và đầu ra** Body, parentId tùy chọn, operationId/version; trả commentId/version.

**Transaction và trạng thái** FE kiểm parent cùng post, tác giả khi sửa/xóa; policy check; transaction giữ comment và outbox.

**Cộng tác và side effect** GOV kiểm nội dung; FE07 quyền post; cách giữ replies khi xóa parent cần policy.

**Dependency trong flow** PostgreSQL fe; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** FE kiểm content/quyền rồi commit Post/engagement/repost và version+outbox. GOV xử lý content policy; không suy ra FE gọi trực tiếp AI moderation provider. File tùy chọn qua MED; xóa bài chặn read tại owner trước projection/usage cleanup.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-FE-FE-13-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-FE-FE-13-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-FE-FE-13-AC03: Parent khác post bị chặn; sửa bình luận người khác bị chặn; nội dung vi phạm không lưu; retry create không trùng.

**Điểm cần xác nhận** OI-08 OI-10

### **SFS-FE-FE-15 Đăng lại bài viết**

**Nguồn** UC-FE-15 • FR-FE-016 • SRS bảng UC-FE-15, khối B459 • arc42 §5. 1.6; §6.5

**Mục tiêu theo SRS** Chia sẻ lại bài viết của người khác có tham chiếu nguồn gốc lên bảng tin của mình.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Bài gốc tồn tại và thành viên có quyền xem bài gốc.

**Sự kiện kích hoạt theo SRS** Thành viên chọn Đăng lại trên bài viết.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị trình soạn thảo kèm nội dung bài gốc nhúng.  
 2\. Thành viên thêm nội dung bình luận tùy chọn.  
 3\. Thành viên chọn phạm vi hiển thị cho bài đăng lại qua UC-FE-02.  
 4\. Hệ thống gọi UC-FE-04 để kiểm tra.  
 5\. Nếu hợp lệ, hệ thống tạo bài đăng lại với tham chiếu bài gốc.

**Luồng thay thế theo SRS** A1: Hủy — không tạo bài đăng lại.

**Luồng ngoại lệ theo SRS** E1: Bài gốc bị xóa hoặc mất quyền — từ chối và thông báo.  
 E2: UC-FE-04 lỗi — không đăng.

**Dữ liệu và ràng buộc theo SRS** Tham chiếu bài gốc, phạm vi hiển thị bài đăng lại.

**Quy tắc nghiệp vụ theo SRS** BR-FE-15: Đăng lại không thay đổi phạm vi hoặc quyền xem bài gốc.

**Hậu điều kiện thành công theo SRS** Bài đăng lại được tạo với tham chiếu bài gốc.

**Hậu điều kiện thất bại / hủy theo SRS** Không có bài đăng lại nào được tạo.

**Quan hệ use-case theo SRS** UC-FE-15 «include» UC-FE-02 tại bước 3\.  
 UC-FE-15 «include» UC-FE-04 tại bước 4\.

**Interface đề xuất** POST /posts/{id}/reposts

**Đầu vào và đầu ra** Body tùy chọn, audience, operationId; trả repostId/reference.

**Transaction và trạng thái** FE lưu sourcePostId, không copy quyền/nội dung nguồn; kiểm nguồn trước create và mỗi lần read.

**Cộng tác và side effect** FE02/04/07 cùng application layer; MED/GOV nếu có nội dung mới.

**Dependency trong flow** PostgreSQL fe; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** FE kiểm content/quyền rồi commit Post/engagement/repost và version+outbox. GOV xử lý content policy; không suy ra FE gọi trực tiếp AI moderation provider. File tùy chọn qua MED; xóa bài chặn read tại owner trước projection/usage cleanup. Nếu có file, MED phải READY/reserve trước commit; sau commit finalize reference, lỗi commit giải phóng reservation có đối soát. Repost chỉ link bài gốc không copy byte hoặc gọi storage mới.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT, P-USAGE — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-FE-FE-15-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-FE-FE-15-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-FE-FE-15-AC03: Nguồn mất quyền thì không embed body; repost không mở audience gốc; retry không tạo hai repost.

**Điểm cần xác nhận** OI-03

### **SFS-FE-FE-16 Chia sẻ liên kết bài viết**

**Nguồn** UC-FE-16 • FR-FE-017 • SRS bảng UC-FE-16, khối B461 • arc42 §5. 1.6; §6.5

**Mục tiêu theo SRS** Tạo và cung cấp liên kết bài viết để chia sẻ qua kênh bên ngoài hệ thống.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Bài viết đang hiển thị và thành viên có quyền xem.

**Sự kiện kích hoạt theo SRS** Thành viên chọn Chia sẻ liên kết trên bài viết.

**Luồng chính theo SRS** 1\. Hệ thống tạo URL liên kết đến bài viết.  
 2\. Hệ thống hiển thị bảng tùy chọn chia sẻ: Sao chép liên kết hoặc Mở giao diện chia sẻ của thiết bị.  
 3\. Thành viên chọn cách chia sẻ.  
 4\. Hệ thống phản hồi kết quả sao chép hoặc mở giao diện chia sẻ.  
 5\. Khi người nhận mở liên kết, hệ thống kiểm tra quyền của người nhận trước khi hiển thị.

**Luồng thay thế theo SRS** A1: Thiết bị không hỗ trợ bảng chia sẻ — cung cấp liên kết để sao chép.  
 A2: Người nhận chưa đăng nhập — áp dụng quy tắc truy cập và yêu cầu đăng nhập nếu cần.

**Luồng ngoại lệ theo SRS** E1: Sao chép bị từ chối — hiển thị liên kết để người dùng tự sao chép.  
 E2: Bài bị xóa hoặc người nhận không có quyền — hiển thị không khả dụng, không lộ nội dung bị hạn chế.

**Dữ liệu và ràng buộc theo SRS** URL bài viết không chứa token cấp quyền truy cập riêng tư.

**Quy tắc nghiệp vụ theo SRS** BR-FE-16: Chia sẻ liên kết không tạo bài đăng lại và không bảo đảm hệ thống biết liên kết đã được gửi đến dịch vụ bên ngoài.

**Hậu điều kiện thành công theo SRS** Liên kết được cung cấp; việc truy cập bài vẫn tuân theo quyền của từng người.

**Hậu điều kiện thất bại / hủy theo SRS** Không thay đổi quyền hoặc nội dung bài; hủy giao diện chia sẻ không được coi là đã gửi liên kết.

**Interface đề xuất** GET /posts/{id} cung cấp canonical URL; chia sẻ tại client

**Đầu vào và đầu ra** PostId; trả URL không có token private; không có lệnh gửi tới bên thứ ba.

**Transaction và trạng thái** Không tạo Repost hoặc ghi đã gửi thành công khi chỉ mở share sheet.

**Cộng tác và side effect** Người nhận mở link qua FE07 theo principal của họ.

**Dependency trong flow** PostgreSQL fe; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Saved/hidden/canonical link dùng PostgreSQL FE và FE07 authorization; không bắt buộc Redis hay broker/provider. Hidden filter áp từ owner trước trả feed, kể cả candidate cache cũ. Chia sẻ link bên ngoài do client, không coi mạng xã hội nhận link là server dependency.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-FE-FE-16-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-FE-FE-16-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-FE-FE-16-AC03: Copy thất bại vẫn hiển thị URL; hủy share không báo đã gửi; link không vượt quyền và không tạo post mới.

**Điểm cần xác nhận** OI-03

# **10 MSG Messaging Service**

**Phạm vi và ownership** Lưu hội thoại, tin, trạng thái gửi/nhận/đọc, yêu cầu nhắn tin, mute và archive cá nhân. Sở hữu trạng thái BOT/HANDOFF\_PENDING/HUMAN/CLOSED của hội thoại hỗ trợ doanh nghiệp để bot và con người không trả lời đồng thời (AS-06).

**Dữ liệu sở hữu** Conversation, Participant, Message, MessageVersion, MessageRequest, ReadCursor, MailboxPreference, ConversationMode, HandoffAssignment, DeliveryCursor; unique participant pair cho hội thoại trực tiếp, unique(conversationId,senderId,clientMessageId).

**Quy tắc xuyên workflow** Archive và unread thuộc từng participant. Unread không xóa receipt đã gửi; mute không chặn nhận. Recall xóa nội dung hiển thị, giữ tombstone. Không cho bot gửi nếu modeVersion thay đổi kể từ khi tạo tác vụ. Thời hạn sửa/thu hồi, file limit và matrix quyền liên lạc TBD.

**Owner vận hành dự kiến** Nhóm Messaging; AI sở hữu tri thức và kết quả suy luận, MSG sở hữu thứ tự cuộc hội thoại.

**Danh mục dependency theo arc42 5.9** PostgreSQL msg; RabbitMQ; Redis connection registry và tín hiệu realtime tạm. Redis Pub/Sub wake-up là lựa chọn triển khai tại §8.11, không là hàng đợi bền vững. Attachment qua MED; bot qua AI; email qua NOT. Tìm transcript tại MSG, không OpenSearch công khai. Căn cứ: §5.6, §8.11; UC-MSG-01–11, JA11, AI11/12

**Nghiệm thu chung** Áp dụng AC-C01 đến AC-C08 phù hợp thao tác, arc42 NFR-E05/E07/E08/E11/E13/E14/E19/E20; các NFR hiệu năng và AI theo loại workload ở arc42 §10. Trạng thái kiểm thử hiện tại: chưa thực thi.

### **SFS-MSG-AI11 Chuyển yêu cầu hỗ trợ đến người quản trị**

**Nguồn** UC-AI11 • FR-AI-011 • SRS bảng UC-AI11, khối B241 • arc42 §5. 1.7; §6.4

**Mục tiêu theo SRS** Chuyển cuộc trò chuyện từ AI sang người thật khi cần thiết.

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Actor hỗ trợ theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Đang trong phiên trò chuyện của UC-AI10.

**Sự kiện kích hoạt theo SRS** Được kích hoạt tự động (bot không biết trả lời/khớp luật chuyển tiếp) hoặc do Thành viên bấm yêu cầu.

**Luồng chính theo SRS** 1\. Hệ thống tạm ngưng phản hồi tự động của chatbot trong cuộc hội thoại này.  
 2\. Tóm tắt nội dung cuộc chat hiện tại.  
 3\. Gửi thông báo đến Quản trị viên (kèm nội dung tóm tắt).  
 4\. Thông báo cho Thành viên: 'Yêu cầu của bạn đang được chuyển đến chuyên viên...'.

**Luồng ngoại lệ theo SRS** E1 — Không có quản trị viên nào online, thông báo 'Hiện không có chuyên viên trực, chúng tôi sẽ phản hồi sau'.

**Dữ liệu và ràng buộc theo SRS** Bản tóm tắt chỉ bao gồm nội dung phiên hiện tại.

**Quy tắc nghiệp vụ theo SRS** BR-AI-12: Khi đã chuyển tiếp, AI không được phép xen ngang trả lời tự động.

**Hậu điều kiện thành công theo SRS** Cuộc hội thoại được đưa vào hàng đợi chờ xử lý của con người.

**Hậu điều kiện thất bại / hủy theo SRS** Không có

**Quan hệ use-case theo SRS** Extends UC-AI10.

**Interface đề xuất** POST /conversations/{id}/handoff hoặc handler yêu cầu AI

**Đầu vào và đầu ra** ConversationId, reason, expectedModeVersion; trả HANDOFF\_PENDING và handoffId.

**Transaction và trạng thái** MSG đổi mode và tăng version trước yêu cầu tóm tắt; outbox HandoffRequested; bản tóm tắt chỉ session hiện tại.

**Cộng tác và side effect** AI tóm tắt là tùy chọn sau chuyển mode; ORG xác định nhóm hỗ trợ; NOT thông báo.

**Dependency trong flow** PostgreSQL msg; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit); Redis (worker realtime, sau persist). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau MSG local commit message/request/receipt/mode, relay chuyển tác vụ phân phối; Redis chỉ ở delivery/routing worker. Reply client dựa persist, không phụ thuộc người nhận online. NOT và AI nhận phần event đủ scope; lúc handoff modeVersion đổi trước tác vụ AI nên late answer bị loại.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT, P-SOCKET — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-MSG-AI11-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-MSG-AI11-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-MSG-AI11-AC03: AI đang chạy không gửi được sau mode đổi; không admin online vẫn giữ hàng chờ; summary lỗi không bật bot lại.

**Điểm cần xác nhận** OI-07

### **SFS-MSG-AI12 Tiếp nhận và trực tiếp hỗ trợ hội thoại**

**Nguồn** UC-AI12 • FR-AI-012 • SRS bảng UC-AI12, khối B244 • arc42 §5. 1.7; §6.4

**Mục tiêu theo SRS** Con người (Quản trị viên) trực tiếp xử lý vấn đề của Thành viên.

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Tiền điều kiện theo SRS** PRE-01: Có cuộc hội thoại đang trong trạng thái chờ hỗ trợ (từ UC-AI11).

**Sự kiện kích hoạt theo SRS** Quản trị viên nhấn 'Tiếp nhận' cuộc trò chuyện.

**Luồng chính theo SRS** 1\. Quản trị viên đọc lịch sử và tóm tắt cuộc chat.  
 2\. Quản trị viên gõ tin nhắn phản hồi và gửi.  
 3\. Thành viên nhận được phản hồi từ Quản trị viên (nhãn AI biến mất).  
 4\. Hai bên trao đổi bình thường.  
 5\. Quản trị viên kết thúc hỗ trợ, có thể đóng chat hoặc trả lại quyền cho chatbot.

**Dữ liệu và ràng buộc theo SRS** Ghi nhận thời gian phản hồi (Response Time) của quản trị viên.

**Quy tắc nghiệp vụ theo SRS** BR-AI-13: Quản trị viên có quyền ghi đè toàn bộ hành vi của chatbot trong phiên hội thoại đó.

**Hậu điều kiện thành công theo SRS** Vấn đề của người dùng được giải quyết bởi con người.

**Hậu điều kiện thất bại / hủy theo SRS** Không có

**Interface đề xuất** POST /conversations/{id}/claim và /return-to-bot

**Đầu vào và đầu ra** ExpectedModeVersion, actor; trả HUMAN hoặc BOT với version mới.

**Transaction và trạng thái** MSG claim bằng compare-and-set; ghi assignee, thời gian nhận/trả; tin người thật dùng MSG02.

**Cộng tác và side effect** ORG kiểm quyền đúng company; AI chỉ nhận tác vụ mới của mode BOT version mới.

**Dependency trong flow** PostgreSQL msg; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit); Redis (worker realtime, sau persist). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau MSG local commit message/request/receipt/mode, relay chuyển tác vụ phân phối; Redis chỉ ở delivery/routing worker. Reply client dựa persist, không phụ thuộc người nhận online. NOT và AI nhận phần event đủ scope; lúc handoff modeVersion đổi trước tác vụ AI nên late answer bị loại.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT, P-SOCKET — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-MSG-AI12-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-MSG-AI12-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-MSG-AI12-AC03: Hai admin claim chỉ một thắng; trả bot không cho kết quả của phiên BOT cũ xen vào; admin ngoài page không đọc lịch sử.

**Điểm cần xác nhận** OI-07

### **SFS-MSG-JA11 Liên hệ ứng viên**

**Nguồn** UC-JA11 • FR-JA-017 • SRS bảng UC-JA11, khối B376 • arc42 §5. 1.7; §6.6

**Mục tiêu theo SRS** Cho phép quản trị trang doanh nghiệp gửi tin nhắn trực tiếp đến ứng viên thông qua hệ thống nhắn tin.

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Actor hỗ trợ theo SRS** Ứng viên

**Tiền điều kiện theo SRS** PRE-01: Đang ở màn hình chi tiết hồ sơ (UC-JA08).

**Sự kiện kích hoạt theo SRS** Quản trị viên bấm 'Liên hệ ứng viên'.

**Luồng chính theo SRS** 1\. Hệ thống mở giao diện soạn tin nhắn (sử dụng chức năng tin nhắn hiện có của hệ thống). 2\. Trường 'Người nhận' được điền sẵn là ứng viên của hồ sơ đang xem. 3\. Quản trị viên soạn nội dung và gửi tin nhắn. 4\. Hệ thống ghi lại việc đã liên hệ trong lịch sử hồ sơ.

**Luồng ngoại lệ theo SRS** E1 — Ứng viên đã chặn tin nhắn từ trang doanh nghiệp này: hệ thống thông báo không thể gửi.

**Dữ liệu và ràng buộc theo SRS** Ứng viên sử dụng chức năng tin nhắn hiện có (In-App Messaging) để phản hồi.

**Quy tắc nghiệp vụ theo SRS** BR-JA-14: Tin nhắn liên hệ được đánh dấu là 'Liên hệ tuyển dụng' để ứng viên dễ nhận biết.

**Hậu điều kiện thành công theo SRS** Tin nhắn được gửi và lịch sử liên hệ được ghi lại trong hồ sơ.

**Hậu điều kiện thất bại / hủy theo SRS** Tin nhắn không được gửi.

**Interface đề xuất** POST /conversations với recruitingContext; POST messages

**Đầu vào và đầu ra** ApplicationId, text, clientMessageId; trả messageId và contact context.

**Transaction và trạng thái** MSG persist message+outbox; REC ContactHistory consumer idempotent sau RecruitingMessageSent; không ghi đã liên hệ trước commit MSG.

**Cộng tác và side effect** REC kiểm application/company/candidate, ORG quyền page, NET block; NOT theo policy.

**Dependency trong flow** PostgreSQL msg; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit); Redis (worker realtime, sau persist). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau MSG local commit message/request/receipt/mode, relay chuyển tác vụ phân phối; Redis chỉ ở delivery/routing worker. Reply client dựa persist, không phụ thuộc người nhận online. NOT và AI nhận phần event đủ scope; lúc handoff modeVersion đổi trước tác vụ AI nên late answer bị loại. Chỉ nhánh attachment mới/thay/recall dùng MED usage; scan/byte ở MED-X01, đọc ở MED-X03. REC ContactHistory của JA11 nhận event sau MSG commit; lỗi REC không tạo lại message.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT, P-SOCKET, P-USAGE — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-MSG-JA11-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-MSG-JA11-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-MSG-JA11-AC03: Ứng viên block page thì không gửi; MSG commit nhưng REC down vẫn phục hồi history; không đổi recipient từ context đã ký.

**Điểm cần xác nhận** OI-07

### **SFS-MSG-MSG-01 Bắt đầu hội thoại**

**Nguồn** UC-MSG-01 • FR-MSG-001, FR-MSG-012 • SRS bảng UC-MSG-01, khối B379 • arc42 §5. 1.7; §6.6

**Mục tiêu theo SRS** Khởi tạo cuộc trò chuyện trực tiếp với thành viên khác theo quy tắc nhắn tin.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Thành viên đích tồn tại và không bị xóa tài khoản.

**Sự kiện kích hoạt theo SRS** Thành viên chọn nhắn tin với một thành viên khác.

**Luồng chính theo SRS** 1\. Hệ thống gọi UC-MSG-08 để xác định quyền nhắn tin.  
 2\. Nếu được phép nhắn trực tiếp: hệ thống mở hoặc khôi phục hội thoại hiện có.  
 3\. Hệ thống hiển thị hội thoại sẵn sàng nhập tin.  
 4\. Thành viên soạn và gửi tin đầu tiên qua UC-MSG-02.

**Luồng thay thế theo SRS** A1 tại bước 1: Cần yêu cầu nhắn tin — «extend» UC-MSG-07.  
 A2: Hội thoại đã tồn tại — mở lại hội thoại cũ.

**Luồng ngoại lệ theo SRS** E1: Không được phép nhắn và không thể gửi yêu cầu: thông báo lý do, không tạo hội thoại.  
 E2: Lỗi tải hội thoại: giữ trạng thái trước đó.

**Dữ liệu và ràng buộc theo SRS** Định danh hai thành viên, trạng thái hội thoại hiện có.

**Quy tắc nghiệp vụ theo SRS** BR-MSG-01: Không tạo hội thoại trùng giữa hai thành viên; hệ thống tái sử dụng hội thoại đã có.

**Hậu điều kiện thành công theo SRS** Hội thoại được mở, sẵn sàng nhập tin.

**Hậu điều kiện thất bại / hủy theo SRS** Hội thoại không được tạo; không có tin nào được gửi.

**Quan hệ use-case theo SRS** UC-MSG-01 «include» UC-MSG-08 tại bước 1\.  
 UC-MSG-01 «extend» UC-MSG-07 tại EP-MSG-01 khi cần yêu cầu.

**Interface đề xuất** POST /conversations

**Đầu vào và đầu ra** TargetId, contactContext nếu có; trả conversationId hoặc requestRequired/denied.

**Transaction và trạng thái** Unique canonical participants cho direct conversation; tạo/mở lại không gửi tin ngầm.

**Cộng tác và side effect** NET và IAM facts; ORG/REC khi contact tuyển dụng; UC-MSG08 quyết định cuối tại MSG.

**Dependency trong flow** PostgreSQL msg; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** MSG thực hiện local DB/permission theo flow; không có lời gọi Redis bắt buộc ở đọc/search/preferences hay chỉ tạo conversation. Search transcript tại DB MSG; không gửi nội dung tới SRCH/LLM. Khi chỉ thay mute, NOT đọc preference trước các delivery sau; event invalidation nếu thêm còn contract TBD.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-MSG-MSG-01-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-MSG-MSG-01-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-MSG-MSG-01-AC03: Hai request cùng cặp trả cùng conversation; bị chặn không tạo chat trực tiếp; có chat cũ vẫn kiểm quyền gửi lại.

**Điểm cần xác nhận** OI-07

### **SFS-MSG-MSG-02 Gửi tin nhắn**

**Nguồn** UC-MSG-02 • FR-MSG-002, FR-MSG-003, FR-MSG-012 • SRS bảng UC-MSG-02, khối B381 • arc42 §5. 1.7; §6.6

**Mục tiêu theo SRS** Truyền nội dung văn bản, liên kết hoặc tệp đính kèm trong một hội thoại.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Hội thoại đang mở; thành viên có quyền gửi tin trong hội thoại đó.

**Sự kiện kích hoạt theo SRS** Thành viên soạn nội dung và nhấn gửi.

**Luồng chính theo SRS** 1\. Hệ thống gọi UC-MSG-08 để kiểm tra quyền gửi trong hội thoại.  
 2\. Thành viên nhập văn bản và đính kèm tệp hoặc liên kết nếu có.  
 3\. Hệ thống kiểm tra định dạng và dung lượng tệp.  
 4\. Hệ thống gửi tin và cập nhật trạng thái gửi.  
 5\. UC-MSG-11 cập nhật trạng thái hiển thị cho người gửi.

**Luồng thay thế theo SRS** A1: Tệp quá lớn — thông báo giới hạn, không gửi tệp nhưng vẫn cho phép gửi văn bản.  
 A2: Soạn nhưng không gửi — nội dung bị hủy khi đóng hội thoại.

**Luồng ngoại lệ theo SRS** E1: Hội thoại bị khóa/đóng — từ chối và thông báo.  
 E2: Lỗi mạng — hiển thị trạng thái gửi thất bại, cho phép gửi lại.

**Dữ liệu và ràng buộc theo SRS** Nội dung tin, tệp đính kèm, định dạng và dung lượng được hỗ trợ.

**Quy tắc nghiệp vụ theo SRS** BR-MSG-02: Mỗi tin có định danh duy nhất. Tệp đính kèm phải đúng định dạng và giới hạn dung lượng được cấu hình.

**Hậu điều kiện thành công theo SRS** Tin được gửi và xuất hiện trong hội thoại với trạng thái đã gửi.

**Hậu điều kiện thất bại / hủy theo SRS** Tin không được ghi nhận; trạng thái gửi thất bại hiển thị.

**Quan hệ use-case theo SRS** UC-MSG-02 «include» UC-MSG-08 tại bước 1\.  
 UC-MSG-02 «include» UC-MSG-11 tại bước 5\.

**Interface đề xuất** POST /conversations/{id}/messages

**Đầu vào và đầu ra** ClientMessageId, text/link, fileUsageIds; trả messageId, sequence và acceptedAt.

**Transaction và trạng thái** MSG persist Message+sequence+outbox trước ACK; unique conversation/sender/clientMessageId; không ACK chỉ vì WebSocket gửi được.

**Cộng tác và side effect** NET/IAM kiểm quyền hiện tại; MED reserve attachments; NOT nhận tín hiệu theo mute; delivery qua realtime.

**Dependency trong flow** PostgreSQL msg; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit); Redis (worker realtime, sau persist). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau MSG local commit message/request/receipt/mode, relay chuyển tác vụ phân phối; Redis chỉ ở delivery/routing worker. Reply client dựa persist, không phụ thuộc người nhận online. NOT và AI nhận phần event đủ scope; lúc handoff modeVersion đổi trước tác vụ AI nên late answer bị loại. Chỉ nhánh attachment mới/thay/recall dùng MED usage; scan/byte ở MED-X01, đọc ở MED-X03. REC ContactHistory của JA11 nhận event sau MSG commit; lỗi REC không tạo lại message.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT, P-SOCKET, P-USAGE — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-MSG-MSG-02-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-MSG-MSG-02-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-MSG-MSG-02-AC03: ACK mất gửi lại không trùng; file lỗi có thể gửi text sau xác nhận bỏ file; quyền bị chặn không gửi mới; reconnect lấy lại tin committed.

**Điểm cần xác nhận** OI-07 OI-10

### **SFS-MSG-MSG-03 Xem hội thoại và lịch sử tin nhắn**

**Nguồn** UC-MSG-03 • FR-MSG-005, FR-MSG-003 • SRS bảng UC-MSG-03, khối B383 • arc42 §5. 1.7; §6.6

**Mục tiêu theo SRS** Đọc các tin hiện tại và tải tin cũ trong hội thoại được cấp quyền.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Thành viên có quyền truy cập hội thoại được chọn.

**Sự kiện kích hoạt theo SRS** Thành viên mở hội thoại trong hộp thư.

**Luồng chính theo SRS** 1\. Hệ thống xác nhận thành viên là người có quyền xem hội thoại.  
 2\. Hệ thống tải một phần lịch sử gần nhất và hiển thị theo thứ tự thời gian.  
 3\. Hệ thống gọi UC-MSG-11 để hiển thị trạng thái tin và dấu chỉnh sửa hoặc thu hồi.  
 4\. Khi thành viên cuộn lên, hệ thống tải phần lịch sử trước đó và ghép đúng thứ tự.  
 5\. Hệ thống cập nhật vị trí đã đọc theo hành vi xem.

**Luồng thay thế theo SRS** A1 tại bước 2: Hội thoại chưa có tin — hiển thị trạng thái trống.  
 A2 tại bước 4: Đã hết lịch sử — dừng tải và thông báo.

**Luồng ngoại lệ theo SRS** E1: Không có quyền xem — không trả nội dung hay tệp.  
 E2: Tải lịch sử thất bại — giữ phần đã tải và cho phép thử lại.

**Dữ liệu và ràng buộc theo SRS** Định danh hội thoại, mốc phân trang, thời điểm tin và vị trí đã đọc.

**Quy tắc nghiệp vụ theo SRS** BR-MSG-03: Ngăn gửi tin mới không xóa quyền xem lịch sử cũ; áp dụng chính sách truy cập riêng.

**Hậu điều kiện thành công theo SRS** Lịch sử được hiển thị đúng thứ tự, không lặp tin.

**Hậu điều kiện thất bại / hủy theo SRS** Không tiết lộ nội dung ngoài quyền; tin đã lưu không thay đổi.

**Quan hệ use-case theo SRS** UC-MSG-03 «include» UC-MSG-11 tại bước 3\.

**Interface đề xuất** GET /conversations/{id}/messages

**Đầu vào và đầu ra** Cursor và principal; trả page messages, nextCursor và trạng thái được phép.

**Transaction và trạng thái** MSG đọc theo sequence ổn định; receipt chỉ cập nhật theo hành vi đọc đã xác nhận.

**Cộng tác và side effect** MED download kiểm quyền participant hiện tại; quyền đọc lịch sử tách quyền gửi mới.

**Dependency trong flow** PostgreSQL msg; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Đọc transcript theo DB sequence và participant quyền hiện hành, không cần Redis để trả lịch sử. Attachment mở qua MED-X03; MSG callback chỉ đọc quyền. Không gọi OpenSearch/AI provider hoặc tạo email khi xem lịch sử.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-MSG-MSG-03-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-MSG-MSG-03-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-MSG-MSG-03-AC03: Không participant không nhận text/file; chặn gửi không tự xóa lịch sử; tải thêm không trùng hoặc đảo thứ tự.

**Điểm cần xác nhận** OI-07 OI-10

### **SFS-MSG-MSG-04 Tìm kiếm hội thoại / tin nhắn**

**Nguồn** UC-MSG-04 • FR-MSG-006 • SRS bảng UC-MSG-04, khối B385 • arc42 §5. 1.7; §6.6

**Mục tiêu theo SRS** Tìm nhanh hội thoại hoặc nội dung tin nhắn thuộc phạm vi của thành viên.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Thành viên đang sử dụng hộp thư hoặc màn hình hội thoại.

**Sự kiện kích hoạt theo SRS** Thành viên nhập từ khóa tìm kiếm.

**Luồng chính theo SRS** 1\. Thành viên chọn tìm trong hộp thư hoặc hội thoại hiện tại và nhập từ khóa.  
 2\. Hệ thống giới hạn tìm kiếm trong các hội thoại và tin được phép truy cập.  
 3\. Hệ thống trả kết quả gồm hội thoại và đoạn nội dung phù hợp.  
 4\. Thành viên chọn kết quả; hệ thống kiểm tra lại quyền và mở đúng vị trí tin.

**Luồng thay thế theo SRS** A1: Không có kết quả — hiển thị trạng thái rỗng gợi ý đổi từ khóa.  
 A2: Xóa từ khóa để trở lại danh sách ban đầu.

**Luồng ngoại lệ theo SRS** E1: Tin đã thu hồi hoặc mất quyền xem — không mở nội dung cũ.  
 E2: Tìm kiếm lỗi — thông báo và giữ từ khóa.

**Dữ liệu và ràng buộc theo SRS** Từ khóa và phạm vi tìm kiếm; không trả đoạn trích của hội thoại ngoài quyền.

**Quy tắc nghiệp vụ theo SRS** BR-MSG-04: Kết quả tìm kiếm áp dụng cùng quyền truy cập với màn hình hội thoại.

**Hậu điều kiện thành công theo SRS** Kết quả phù hợp được hiển thị hoặc thành viên được đưa tới hội thoại đã chọn.

**Hậu điều kiện thất bại / hủy theo SRS** Không thay đổi tin nhắn hoặc trạng thái hội thoại.

**Interface đề xuất** GET /messages/search

**Đầu vào và đầu ra** q, conversationId tùy chọn, cursor; trả matched snippets trong scope.

**Transaction và trạng thái** Search SQL/index riêng MSG với participant filter trước snippet/count; recall tombstone chặn text cũ.

**Cộng tác và side effect** Không gửi transcript sang SRCH công khai; mở result kiểm quyền lại.

**Dependency trong flow** PostgreSQL msg; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** MSG thực hiện local DB/permission theo flow; không có lời gọi Redis bắt buộc ở đọc/search/preferences hay chỉ tạo conversation. Search transcript tại DB MSG; không gửi nội dung tới SRCH/LLM. Khi chỉ thay mute, NOT đọc preference trước các delivery sau; event invalidation nếu thêm còn contract TBD.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-MSG-MSG-04-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-MSG-MSG-04-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-MSG-MSG-04-AC03: Từ khóa khớp chat khác không lộ snippet; tin recalled không trả bản cũ; q rỗng trở về list.

**Điểm cần xác nhận** OI-07

### **SFS-MSG-MSG-05 Đánh dấu đã đọc / chưa đọc và bật / tắt thông báo**

**Nguồn** UC-MSG-05 • FR-MSG-007 • SRS bảng UC-MSG-05, khối B387 • arc42 §5. 1.7; §6.6

**Mục tiêu theo SRS** Quản lý dấu nhắc đọc và thông báo của một hội thoại.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Hội thoại thuộc hộp thư của thành viên.

**Sự kiện kích hoạt theo SRS** Thành viên mở menu hội thoại và chọn thao tác quản lý.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị trạng thái đọc và tùy chọn thông báo hiện tại.  
 2\. Thành viên chọn đánh dấu đã đọc, chưa đọc, tắt hoặc bật thông báo.  
 3\. Hệ thống lưu lựa chọn cho tài khoản đang thao tác.  
 4\. Hệ thống cập nhật dấu chưa đọc, bộ đếm và biểu tượng tắt thông báo.

**Luồng thay thế theo SRS** A1: Chọn trạng thái đang áp dụng — giữ nguyên.  
 A2: Bật lại thông báo — áp dụng cho sự kiện mới.

**Luồng ngoại lệ theo SRS** E1: Hội thoại không còn truy cập — từ chối cập nhật.  
 E2: Lưu thất bại — khôi phục trạng thái hiển thị gần nhất đã lưu.

**Dữ liệu và ràng buộc theo SRS** Trạng thái đọc và tắt thông báo lưu theo cặp tài khoản – hội thoại.

**Quy tắc nghiệp vụ theo SRS** BR-MSG-05: Đánh dấu chưa đọc là dấu nhắc cá nhân, không thu hồi xác nhận đã đọc đã gửi. Tắt thông báo không ngăn nhận tin.

**Hậu điều kiện thành công theo SRS** Tùy chọn đọc và thông báo được cập nhật.

**Hậu điều kiện thất bại / hủy theo SRS** Tùy chọn đã lưu trước đó được giữ nguyên.

**Interface đề xuất** PATCH /me/conversations/{id}/preferences

**Đầu vào và đầu ra** UnreadReminder, muted hoặc readCursor; trả preference hiện hành.

**Transaction và trạng thái** Preference thuộc principal/conversation; readCursor tiến đơn điệu, unread reminder riêng không giảm receipt đã phát.

**Cộng tác và side effect** NOT kiểm mute trước gửi sự kiện mới; mute không chặn MSG persist/delivery.

**Dependency trong flow** PostgreSQL msg; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** MSG thực hiện local DB/permission theo flow; không có lời gọi Redis bắt buộc ở đọc/search/preferences hay chỉ tạo conversation. Search transcript tại DB MSG; không gửi nội dung tới SRCH/LLM. Khi chỉ thay mute, NOT đọc preference trước các delivery sau; event invalidation nếu thêm còn contract TBD.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-MSG-MSG-05-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-MSG-MSG-05-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-MSG-MSG-05-AC03: Đánh dấu unread không rút read receipt; mute vẫn nhận tin; thay preference A không đổi B.

**Điểm cần xác nhận** OI-07

### **SFS-MSG-MSG-06 Lưu trữ / Khôi phục hội thoại**

**Nguồn** UC-MSG-06 • FR-MSG-008 • SRS bảng UC-MSG-06, khối B389 • arc42 §5. 1.7; §6.6

**Mục tiêu theo SRS** Chuyển hội thoại vào hoặc ra khỏi mục lưu trữ để sắp xếp hộp thư.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Thành viên có quyền xem hội thoại.

**Sự kiện kích hoạt theo SRS** Thành viên chọn Lưu trữ hoặc Khôi phục trên hội thoại.

**Luồng chính theo SRS** 1\. Hệ thống đọc trạng thái lưu trữ của hội thoại đối với thành viên.  
 2\. Thành viên chọn lưu trữ hoặc khôi phục từ mục lưu trữ.  
 3\. Hệ thống cập nhật trạng thái lưu trữ riêng của thành viên.  
 4\. Hệ thống chuyển hội thoại sang danh sách tương ứng và giữ toàn bộ lịch sử.

**Luồng thay thế theo SRS** A1: Hủy thao tác — giữ nguyên vị trí.  
 A2: Hội thoại đã ở trạng thái đích — phản ánh trạng thái hiện có.

**Luồng ngoại lệ theo SRS** E1: Không đủ quyền — từ chối.  
 E2: Không lưu được — hội thoại ở vị trí trước đó.

**Dữ liệu và ràng buộc theo SRS** Cờ lưu trữ thuộc hộp thư cá nhân, không phải toàn bộ cuộc trò chuyện.

**Quy tắc nghiệp vụ theo SRS** BR-MSG-06: Lưu trữ không tương đương xóa, chặn hoặc thu hồi tin nhắn.

**Hậu điều kiện thành công theo SRS** Hội thoại xuất hiện đúng trong danh sách chính hoặc lưu trữ.

**Hậu điều kiện thất bại / hủy theo SRS** Không xóa hay sửa nội dung tin; trạng thái của người khác không thay đổi.

**Interface đề xuất** PUT /me/conversations/{id}/archive

**Đầu vào và đầu ra** Archived boolean; trả vị trí hộp thư.

**Transaction và trạng thái** Chỉ đổi cờ participant; không xóa transcript hoặc đổi trạng thái conversation chung.

**Cộng tác và side effect** Không yêu cầu NET thay block/follow; hành vi tin mới tự unarchive chưa có policy.

**Dependency trong flow** PostgreSQL msg; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** MSG thực hiện local DB/permission theo flow; không có lời gọi Redis bắt buộc ở đọc/search/preferences hay chỉ tạo conversation. Search transcript tại DB MSG; không gửi nội dung tới SRCH/LLM. Khi chỉ thay mute, NOT đọc preference trước các delivery sau; event invalidation nếu thêm còn contract TBD.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-MSG-MSG-06-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-MSG-MSG-06-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-MSG-MSG-06-AC03: Archive của A không làm B archive; khôi phục giữ lịch sử; PUT lặp không đảo cờ.

**Điểm cần xác nhận** OI-07

### **SFS-MSG-MSG-07 Gửi yêu cầu nhắn tin**

**Nguồn** UC-MSG-07 • FR-MSG-011 • SRS bảng UC-MSG-07, khối B391 • arc42 §5. 1.7; §6.6

**Mục tiêu theo SRS** Đề nghị mở liên lạc khi chưa được phép nhắn tin trực tiếp.

**Actor chính theo SRS** Thành viên

**Actor hỗ trợ theo SRS** Thành viên nhận yêu cầu

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: UC-MSG-08 trả kết quả cần yêu cầu; hai tài khoản được phép gửi yêu cầu.

**Sự kiện kích hoạt theo SRS** Điểm mở rộng EP-MSG-01 của UC-MSG-01 được kích hoạt.

**Luồng chính theo SRS** 1\. Hệ thống thông báo cần người nhận chấp nhận yêu cầu.  
 2\. Thành viên nhập nội dung giới thiệu nếu có và chọn gửi yêu cầu.  
 3\. Hệ thống kiểm tra lại điều kiện và trạng thái yêu cầu giữa hai tài khoản.  
 4\. Hệ thống tạo yêu cầu chờ xử lý trong hộp của người nhận.  
 5\. Hệ thống hiển thị trạng thái chờ cho người gửi.

**Luồng thay thế theo SRS** A1: Đã có yêu cầu đang chờ — hiển thị yêu cầu hiện có.  
 A2: Hủy — trở về hồ sơ/hộp thư mà không gửi yêu cầu.

**Luồng ngoại lệ theo SRS** E1: Quan hệ chặn hoặc không đủ điều kiện — từ chối yêu cầu.  
 E2: Gửi thất bại — không thông báo thành công.

**Dữ liệu và ràng buộc theo SRS** Người gửi, người nhận, thời điểm, trạng thái yêu cầu và nội dung giới thiệu.

**Quy tắc nghiệp vụ theo SRS** BR-MSG-07: Bị chặn không được dùng yêu cầu để vượt qua hạn chế.

**Hậu điều kiện thành công theo SRS** Yêu cầu được ghi nhận để người nhận xử lý bằng UC-MSG-09.

**Hậu điều kiện thất bại / hủy theo SRS** Không mở quyền nhắn trực tiếp khi yêu cầu chưa được chấp nhận.

**Quan hệ use-case theo SRS** UC-MSG-07 «extend» UC-MSG-01 tại EP-MSG-01.

**Interface đề xuất** POST /message-requests

**Đầu vào và đầu ra** TargetId, intro tùy chọn; trả requestId/PENDING.

**Transaction và trạng thái** Unique pending/cặp theo policy; lấy facts MSG08 trước, kiểm guard local khi ghi request; chưa cấp send permission.

**Cộng tác và side effect** NET block guard; NOT báo nhận request theo policy.

**Dependency trong flow** PostgreSQL msg; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit); Redis (worker realtime, sau persist). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau MSG local commit message/request/receipt/mode, relay chuyển tác vụ phân phối; Redis chỉ ở delivery/routing worker. Reply client dựa persist, không phụ thuộc người nhận online. NOT và AI nhận phần event đủ scope; lúc handoff modeVersion đổi trước tác vụ AI nên late answer bị loại.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT, P-SOCKET — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-MSG-MSG-07-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-MSG-MSG-07-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-MSG-MSG-07-AC03: Pending cũ trả lại ID; bị chặn không lách bằng request; gửi request chưa được gửi tin trực tiếp.

**Điểm cần xác nhận** OI-07

### **SFS-MSG-MSG-08 Kiểm tra điều kiện nhắn tin**

**Nguồn** UC-MSG-08 • FR-MSG-012 • SRS bảng UC-MSG-08, khối B393 • arc42 §5. 1.7; §6.6

**Mục tiêu theo SRS** Xác định được nhắn trực tiếp, cần yêu cầu hay bị từ chối.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: UC-MSG-01 hoặc UC-MSG-02 cung cấp người gửi và người nhận.

**Sự kiện kích hoạt theo SRS** Được gọi bởi UC-MSG-01 hoặc UC-MSG-02.

**Luồng chính theo SRS** 1\. Hệ thống kiểm tra quan hệ chặn giữa hai tài khoản.  
 2\. Hệ thống xác định phạm vi liên lạc (kết nối, theo dõi, không có quan hệ).  
 3\. Hệ thống kiểm tra cài đặt nhận tin của người nhận.  
 4\. Hệ thống trả kết quả: Cho phép trực tiếp / Cần yêu cầu / Từ chối.

**Luồng thay thế theo SRS** Không có — đây là use-case kỹ thuật không có luồng thay thế người dùng.

**Luồng ngoại lệ theo SRS** E1: Thông tin tài khoản không đầy đủ — trả kết quả mặc định an toàn nhất (từ chối).

**Dữ liệu và ràng buộc theo SRS** Mối quan hệ giữa hai tài khoản, cài đặt quyền riêng tư của người nhận.

**Quy tắc nghiệp vụ theo SRS** BR-MSG-08: Kiểm tra điều kiện phải thực hiện lại mỗi khi bắt đầu hội thoại hoặc gửi tin, không được cache lâu dài.

**Hậu điều kiện thành công theo SRS** Kết quả kiểm tra điều kiện được trả về cho use-case gọi.

**Hậu điều kiện thất bại / hủy theo SRS** Use-case gọi xử lý theo kết quả nhận được.

**Quan hệ use-case theo SRS** Included by UC-MSG-01, UC-MSG-02.

**Interface đề xuất** Hàm EvaluateMessagingPermission trong MSG

**Đầu vào và đầu ra** Sender, recipient, context, conversation; trả DIRECT/REQUEST/DENY và reason an toàn.

**Transaction và trạng thái** Read-only policy; không tạo conversation; send vẫn kiểm lại, cache allow dài hạn bị cấm.

**Cộng tác và side effect** NET relationship, IAM state; ORG/REC cho recruiting context; recipient settings thuộc MSG theo đề xuất.

**Dependency trong flow** PostgreSQL msg; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** MSG thực hiện local DB/permission theo flow; không có lời gọi Redis bắt buộc ở đọc/search/preferences hay chỉ tạo conversation. Search transcript tại DB MSG; không gửi nội dung tới SRCH/LLM. Khi chỉ thay mute, NOT đọc preference trước các delivery sau; event invalidation nếu thêm còn contract TBD.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-MSG-MSG-08-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-MSG-MSG-08-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-MSG-MSG-08-AC03: Thiếu facts trả DENY; block thắng permission thông thường; có conversation không mặc nhiên DIRECT.

**Điểm cần xác nhận** OI-07

### **SFS-MSG-MSG-09 Chấp nhận / Từ chối yêu cầu nhắn tin**

**Nguồn** UC-MSG-09 • FR-MSG-011 • SRS bảng UC-MSG-09, khối B395 • arc42 §5. 1.7; §6.6

**Mục tiêu theo SRS** Xử lý yêu cầu nhắn tin nhận được từ người ngoài phạm vi liên lạc thông thường.

**Actor chính theo SRS** Thành viên

**Actor hỗ trợ theo SRS** Thành viên gửi yêu cầu

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Có yêu cầu nhắn tin chờ xử lý (do UC-MSG-07 tạo).

**Sự kiện kích hoạt theo SRS** Thành viên mở mục yêu cầu nhắn tin và chọn thao tác.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị danh sách yêu cầu đang chờ.  
 2\. Thành viên xem nội dung giới thiệu của người gửi.  
 3\. Thành viên chọn Chấp nhận hoặc Từ chối.  
 4\. Nếu chấp nhận: hệ thống mở hội thoại và cấp quyền nhắn tin bình thường.  
 Nếu từ chối: yêu cầu bị đóng, người gửi không được thông báo nội dung từ chối.

**Luồng thay thế theo SRS** A1: Không có yêu cầu nào đang chờ — hiển thị trạng thái rỗng.

**Luồng ngoại lệ theo SRS** E1: Lỗi cập nhật — giữ nguyên trạng thái yêu cầu.

**Dữ liệu và ràng buộc theo SRS** Trạng thái yêu cầu và quyết định của người nhận.

**Quy tắc nghiệp vụ theo SRS** BR-MSG-09: Từ chối không tiết lộ nội dung lý do cho người gửi.

**Hậu điều kiện thành công theo SRS** Yêu cầu được xử lý; hội thoại mở (nếu chấp nhận) hoặc yêu cầu bị đóng.

**Hậu điều kiện thất bại / hủy theo SRS** Yêu cầu vẫn ở trạng thái chờ nếu xảy ra lỗi.

**Interface đề xuất** POST /message-requests/{id}/decision

**Đầu vào và đầu ra** ACCEPT/REJECT, expectedVersion; trả request state và conversationId nếu accept.

**Transaction và trạng thái** MSG khóa request, accept tạo/reuse conversation nguyên tử; người nhận duy nhất có quyền quyết định.

**Cộng tác và side effect** NET kiểm block lại; reject không gửi nội dung lý do cho người gửi.

**Dependency trong flow** PostgreSQL msg; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit); Redis (worker realtime, sau persist). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau MSG local commit message/request/receipt/mode, relay chuyển tác vụ phân phối; Redis chỉ ở delivery/routing worker. Reply client dựa persist, không phụ thuộc người nhận online. NOT và AI nhận phần event đủ scope; lúc handoff modeVersion đổi trước tác vụ AI nên late answer bị loại.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT, P-SOCKET — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-MSG-MSG-09-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-MSG-MSG-09-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-MSG-MSG-09-AC03: Accept và reject đồng thời một thắng; rejected không mở send permission; người gửi tự accept bị từ chối.

**Điểm cần xác nhận** OI-07

### **SFS-MSG-MSG-10 Sửa / Thu hồi tin nhắn của mình**

**Nguồn** UC-MSG-10 • FR-MSG-010 • SRS bảng UC-MSG-10, khối B397 • arc42 §5. 1.7; §6.6

**Mục tiêu theo SRS** Hiệu chỉnh hoặc thu hồi tin nhắn đã gửi theo điều kiện cấu hình.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Tin nhắn thuộc hội thoại mà thành viên có quyền.

**Sự kiện kích hoạt theo SRS** Thành viên chọn tin nhắn của mình và chọn Sửa hoặc Thu hồi.

**Luồng chính theo SRS** 1\. Hệ thống xác nhận thành viên là tác giả của tin.  
 2\. Nếu Sửa: thành viên chỉnh sửa nội dung và xác nhận; hệ thống lưu phiên bản mới và gắn nhãn chỉnh sửa.  
 Nếu Thu hồi: hệ thống thay nội dung bằng thông báo đã thu hồi.  
 3\. UC-MSG-11 cập nhật trạng thái hiển thị cho tất cả thành viên trong hội thoại.

**Luồng thay thế theo SRS** A1: Hủy thao tác sửa — tin giữ nguyên nội dung gốc.

**Luồng ngoại lệ theo SRS** E1: Quá thời hạn cho phép sửa/thu hồi theo cấu hình — thao tác bị chặn.  
 E2: Lỗi lưu — tin giữ nguyên.

**Dữ liệu và ràng buộc theo SRS** Thời hạn cho phép sửa/thu hồi và định danh tin.

**Quy tắc nghiệp vụ theo SRS** BR-MSG-10: Thu hồi xóa nội dung nhưng giữ thông báo để người nhận biết tin đã bị thu hồi.

**Hậu điều kiện thành công theo SRS** Tin được cập nhật hoặc thay bằng thông báo thu hồi.

**Hậu điều kiện thất bại / hủy theo SRS** Tin giữ nguyên trạng thái trước thao tác.

**Quan hệ use-case theo SRS** UC-MSG-10 «include» UC-MSG-11 tại bước 3\.

**Interface đề xuất** PATCH /messages/{id}; POST /messages/{id}/recall

**Đầu vào và đầu ra** Nội dung mới hoặc recall, expectedVersion; trả message version/tombstone.

**Transaction và trạng thái** MSG kiểm sender và time window cấu hình; recall giữ ID/sequence nhưng chặn text/attachment cũ theo policy; event phiên bản.

**Cộng tác và side effect** MED usage/policy đọc lại; NOT không thể thu hồi email đã gửi; clients áp version mới.

**Dependency trong flow** PostgreSQL msg; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit); Redis (worker realtime, sau persist). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau MSG local commit message/request/receipt/mode, relay chuyển tác vụ phân phối; Redis chỉ ở delivery/routing worker. Reply client dựa persist, không phụ thuộc người nhận online. NOT và AI nhận phần event đủ scope; lúc handoff modeVersion đổi trước tác vụ AI nên late answer bị loại. Chỉ nhánh attachment mới/thay/recall dùng MED usage; scan/byte ở MED-X01, đọc ở MED-X03. REC ContactHistory của JA11 nhận event sau MSG commit; lỗi REC không tạo lại message.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT, P-SOCKET, P-USAGE — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-MSG-MSG-10-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-MSG-MSG-10-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-MSG-MSG-10-AC03: Người khác không sửa; quá window bị chặn; recall không làm mất thứ tự; search/reconnect không hồi sinh nội dung.

**Điểm cần xác nhận** OI-07 OI-10

### **SFS-MSG-MSG-11 Hiển thị trạng thái tin nhắn**

**Nguồn** UC-MSG-11 • FR-MSG-003, FR-MSG-010 • SRS bảng UC-MSG-11, khối B399 • arc42 §5. 1.7; §6.6

**Mục tiêu theo SRS** Cung cấp thông tin trạng thái gửi, nhận và đọc cũng như dấu chỉnh sửa/thu hồi của từng tin.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Tin nhắn đang được hiển thị trong giao diện hội thoại.

**Sự kiện kích hoạt theo SRS** Được gọi tự động khi UC-MSG-02, UC-MSG-03 hoặc UC-MSG-10 hoàn tất.

**Luồng chính theo SRS** 1\. Hệ thống đọc trạng thái gửi, nhận, đọc của tin theo cấu hình xác nhận đọc.  
 2\. Hệ thống hiển thị dấu hiệu tương ứng (đã gửi, đã nhận, đã đọc).  
 3\. Hệ thống kiểm tra cờ chỉnh sửa và thu hồi và cập nhật hiển thị phù hợp.

**Luồng thay thế theo SRS** A1: Xác nhận đọc bị tắt — chỉ hiển thị đã gửi/nhận, không hiển thị đã đọc.

**Luồng ngoại lệ theo SRS** E1: Không lấy được trạng thái — giữ trạng thái hiển thị gần nhất.

**Dữ liệu và ràng buộc theo SRS** Trạng thái gửi/nhận/đọc, cờ chỉnh sửa và thu hồi của từng tin.

**Quy tắc nghiệp vụ theo SRS** BR-MSG-11: Không hiển thị chi tiết đã đọc lúc nào cho người gửi khi người nhận tắt xác nhận đọc.

**Hậu điều kiện thành công theo SRS** Trạng thái tin và dấu chỉnh sửa/thu hồi được hiển thị.

**Hậu điều kiện thất bại / hủy theo SRS** Trạng thái hiển thị trước đó được giữ nguyên.

**Quan hệ use-case theo SRS** Included by UC-MSG-02, UC-MSG-03, UC-MSG-10.

**Interface đề xuất** Projection message DTO và POST /conversations/{id}/receipts

**Đầu vào và đầu ra** Delivered/read cursor từ participant; trả trạng thái hiển thị theo receipt policy.

**Transaction và trạng thái** Receipt chỉ cho message đã tồn tại trong conversation; cursor không vượt sequence đã phát và không lùi.

**Cộng tác và side effect** Realtime phân phối tới người được phép; không coi ACK broker là delivered tới thiết bị.

**Dependency trong flow** PostgreSQL msg; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit); Redis (worker realtime, sau persist). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau MSG local commit message/request/receipt/mode, relay chuyển tác vụ phân phối; Redis chỉ ở delivery/routing worker. Reply client dựa persist, không phụ thuộc người nhận online. NOT và AI nhận phần event đủ scope; lúc handoff modeVersion đổi trước tác vụ AI nên late answer bị loại.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT, P-SOCKET — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-MSG-MSG-11-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-MSG-MSG-11-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-MSG-MSG-11-AC03: Tắt read receipt không hiện readAt cho sender; ACK persist chỉ là sent; event receipt trùng không đổi thứ tự.

**Điểm cần xác nhận** OI-07

# **11 SRCH Search Service**

**Phạm vi và ownership** Tìm kiếm việc làm và gợi ý tên tổ chức; hỗ trợ hồ sơ được phép khám phá khi phạm vi được xác nhận. Search giữ projection phục vụ truy vấn, không phải nguồn sự thật của tin, profile hoặc quyền. Tìm kiếm ứng tuyển và tin nhắn riêng tư nằm tại service sở hữu.

**Dữ liệu sở hữu** JobIndex, CompanyIndex, ApprovedProfileProjection (OI-12), SearchHistory của người dùng, IndexCheckpoint, ReindexJob. Không chứa CV, ghi chú tuyển dụng hay nội dung tin nhắn.

**Quy tắc xuyên workflow** Tìm mới không trả tin đóng/hết hạn; index chỉ chọn candidate, eligible-batch là bước bắt buộc. Kết quả có thể ít hơn pageSize sau lọc; không lộ số lượng/đoạn trích của đối tượng mất quyền. pageSize việc làm ≤20 theo SRS.

**Owner vận hành dự kiến** Nhóm Search sở hữu schema index và rebuild, không sửa job/profile gốc.

**Danh mục dependency theo arc42 5.9** PostgreSQL srch; RabbitMQ; OpenSearch. Không có model provider trực tiếp; ranking AI nếu dùng đi qua AI. Owner APIs lọc quyền và hydrate; chỉ mục không phải authority. Căn cứ: §5.6, §8.9–8.10; UC-JOB01; SRCH-X01/02

**Nghiệm thu chung** Áp dụng AC-C01 đến AC-C08 phù hợp thao tác, arc42 NFR-E05/E07/E08/E11/E13/E14/E19/E20; các NFR hiệu năng và AI theo loại workload ở arc42 §10. Trạng thái kiểm thử hiện tại: chưa thực thi.

### **SFS-SRCH-JOB01 Tìm kiếm và lọc việc làm**

**Nguồn** UC-JOB01 • FR-JOB-003 • SRS bảng UC-JOB01, khối B327 • arc42 §5. 1.8; §6.5

**Mục tiêu theo SRS** Cho phép ứng viên tìm kiếm các việc làm đang tuyển dụng theo từ khóa và nhiều tiêu chí lọc kết hợp.

**Actor chính theo SRS** Ứng viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập.

**Sự kiện kích hoạt theo SRS** Ứng viên nhập từ khóa vào ô tìm kiếm hoặc truy cập trang danh sách việc làm.

**Luồng chính theo SRS** 1\. Ứng viên nhập từ khóa (chức danh, kỹ năng, tên doanh nghiệp hoặc lĩnh vực).  
 2\. Hệ thống trả về danh sách các tin tuyển dụng đang còn hiệu lực khớp với từ khóa.  
 3\. Ứng viên áp dụng bộ lọc (địa điểm, hình thức làm việc, loại hợp đồng, cấp bậc, mức lương, kinh nghiệm, thời gian đăng).  
 4\. Hệ thống cập nhật kết quả theo bộ lọc theo thời gian thực.  
 5\. Ứng viên có thể xóa từng bộ lọc hoặc đặt lại tất cả bộ lọc.  
 6\. Ứng viên chọn một tin để xem chi tiết (UC-JOB02).

**Luồng thay thế theo SRS** A1 — Ứng viên kết hợp nhiều bộ lọc cùng lúc: kết quả là giao của tất cả điều kiện lọc được chọn.

**Luồng ngoại lệ theo SRS** E1 — Không có kết quả phù hợp: hệ thống hiển thị thông báo gợi ý mở rộng bộ lọc hoặc thay đổi từ khóa.

**Dữ liệu và ràng buộc theo SRS** Chỉ hiển thị tin còn hiệu lực (chưa hết hạn, chưa đóng tuyển). Kết quả phân trang, tối đa 20 tin/trang.

**Quy tắc nghiệp vụ theo SRS** BR-JOB-01: Tin đã đóng hoặc hết hạn không được xuất hiện trong kết quả tìm kiếm mới.  
 BR-JOB-02: Từ khóa tìm kiếm được gợi ý tự động dựa trên lịch sử tìm kiếm của ứng viên.

**Hậu điều kiện thành công theo SRS** Danh sách việc làm phù hợp được hiển thị và cập nhật theo bộ lọc.

**Hậu điều kiện thất bại / hủy theo SRS** Không hiển thị kết quả; gợi ý điều chỉnh tìm kiếm.

**Interface đề xuất** GET /search/jobs

**Đầu vào và đầu ra** q, filters, cursor, pageSize≤20; trả eligible jobs và cursor.

**Transaction và trạng thái** SRCH sở hữu index và history; query không ghi Job; lịch sử chỉ theo principal, policy lưu còn TBD.

**Cộng tác và side effect** SRCH → REC BatchEligibleJobs và ORG trạng thái trang; engine lỗi fallback API REC có giới hạn.

**Dependency trong flow** PostgreSQL srch; OTel Collector (telemetry best effort); OpenSearch. Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Tại truy vấn discovery SRCH dùng OpenSearch nhận candidate, sau đó gọi REC/ORG/PRO cần thiết để hydrate/filter quyền. Search công ty lỗi cho nhập text khi dùng trong hồ sơ; job fallback theo UC-JOB01. Không lưu query vào public analytics tự động.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-SEARCH — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-SRCH-JOB01-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-SRCH-JOB01-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-SRCH-JOB01-AC03: Tin vừa đóng không có trong tìm mới dù index cũ; filters lấy giao; không trả hơn 20; quyền kiểm tra lỗi không trả candidate chưa lọc.

**Điểm cần xác nhận** OI-12

### **SRCH-X01 Cập nhật và dựng lại chỉ mục**

**Nguồn và trạng thái** Đề xuất để review; UC-JOB01; UC-PRO09; arc42 §8.9/10

**Actor và quyền** Index consumer hoặc operator có quyền

**Đầu vào và trigger** Owner eventId, aggregateId/version, public fields hoặc snapshot watermark.

**Luồng chính đề xuất** 1\. Consumer xác minh schema, lấy nguồn dữ liệu đã được owner cho phép. 2\. Upsert OpenSearch với version guard; bỏ version cũ và giữ tombstone khi xóa. 3\. Chỉ ghi inbox/checkpoint sau index thành công; replay cùng version không đổi kết quả. 4\. Rebuild tạo index mới, snapshot+watermark, nhận changes, kiểm dữ liệu/quyền rồi đổi alias.

**Quy tắc và tiền điều kiện** Không index CV, notes hoặc chat; general profile/post search còn OI-12. Không giả định SQL inbox và OpenSearch atomic.

**Dữ liệu và transaction** IndexDocument, IndexCheckpoint, ReindexJob; derived store có thể rebuild, không sửa DB nguồn.

**Interface và đầu ra** Consumer JobChanged/CompanyChanged; internal POST /search/reindex; owner snapshot/change APIs là hợp đồng cần triển khai.

**Cộng tác** REC/ORG owner; public query vẫn recheck eligibility theo JOB01.

**Ngoại lệ và phục hồi** Index write thất bại chưa ACK; sau write trước inbox crash replay an toàn; watermark thiếu thì chưa đổi alias.

**Hậu điều kiện** Index hội tụ đúng version, nguồn xóa không sống lại; query không cấp quyền từ index.

**Acceptance criteria SRCH-X01-AC01** Event v3 rồi v2 không ghi lùi; delete rồi update cũ vẫn deleted; crash giữa upsert/inbox không nhân bản document.

**Điểm cần xác nhận** OI-10 OI-12

**Dependency trong flow** PostgreSQL srch; OTel Collector (telemetry best effort); OpenSearch. Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Chỉ worker index/rebuild gọi OpenSearch ghi; consume event owner và lưu checkpoint PostgreSQL SRCH. Mỗi lỗi bulk xử lý theo item; query handler không được ghi nghiệp vụ gốc.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-INDEX — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

### **SRCH-X02 Gợi ý tổ chức khi nhập hồ sơ**

**Nguồn và trạng thái** Đề xuất để review; UC-PRO09 và UC-ORG07; arc42 §5. 1.8

**Actor và quyền** Thành viên nhập kinh nghiệm hoặc học vấn

**Đầu vào và trigger** q, type tổ chức nếu được hỗ trợ, pageSize; trả id, tên, logo được phép.

**Luồng chính đề xuất** 1\. Nhận từ khóa, chuẩn hóa và truy candidate tổ chức. 2\. ORG xác nhận tổ chức còn hoạt động, lọc candidate trước trả. 3\. Client chọn ID hoặc nhập text tự do; PRO mới lưu quan hệ khi submit Experience/Education.

**Quy tắc và tiền điều kiện** Gợi ý không tạo membership hoặc chứng nhận làm việc. Catalogue tổ chức giáo dục chi tiết còn TBD.

**Dữ liệu và transaction** Read-only CompanyIndex; không ghi Experience hoặc CompanyPage.

**Interface và đầu ra** GET /search/companies?q=; output organizationId/name/logoRef.

**Cộng tác** ORG authoritative facts; PRO sử dụng kết quả; ảnh theo MED policy.

**Ngoại lệ và phục hồi** Không có kết quả hoặc search lỗi cho nhập tên text theo UC-PRO09; không đoán ID.

**Hậu điều kiện** Chọn tổ chức có ID hợp lệ, hoặc người dùng tiếp tục tên text.

**Acceptance criteria SRCH-X02-AC01** Tổ chức inactive không được gợi ý; nhập tay không tự nối ID trùng tên; chọn gợi ý không cấp vai trò admin.

**Điểm cần xác nhận** OI-12

**Dependency trong flow** PostgreSQL srch; OTel Collector (telemetry best effort); OpenSearch. Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Tại truy vấn discovery SRCH dùng OpenSearch nhận candidate, sau đó gọi REC/ORG/PRO cần thiết để hydrate/filter quyền. Search công ty lỗi cho nhập text khi dùng trong hồ sơ; job fallback theo UC-JOB01. Không lưu query vào public analytics tự động.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-SEARCH — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

# **12 AI Service**

**Phạm vi và ownership**

- Phân tích CV của bản thân  
- Đối chiếu CV của bản thân so với nghề nghiệp đang được lựa chọn  
- Tìm kiếm các công việc liên quan bằng từ khóa hoặc đề xuất công việc phù hợp với hồ sơ bản thân  
- Trả lời tin nhắn tự động dựa vào nguồn tài liệu tích hợp sẵn của doanh nghiệp  
- Phân tích các hồ sơ ứng viên dựa trên bản tin nghề nghiệp  
- Đề xuất các cá nhân, doanh nghiệp khác có liên quan đến chủ thể (cá nhân, doanh nghiệp) và danh sách được hiển thị trong mục đề xuất các mối quan hệ  
- Lưu trữ các đoạn chat

**Dữ liệu sở hữu :** \<\<Chưa xác định được\>\>

**Công nghệ :** AI Agent (Chat GPT), Embedding, RAG

**Owner vận hành dự kiến:** Quyền truy cập đến dữ liệu sẽ do con người kiểm soát (Tài khoản doanh nghiệp và đội ngũ phát triển)

### **SFS-AI-AI01 Phân tích CV và đề xuất điểm cần cải thiện**

**Nguồn** UC-AI01 • FR-AI-001 • SRS bảng UC-AI01, khối B211 • arc42 §5. 1.9; §6.7

**Mục tiêu theo SRS** Chỉ ra các vấn đề về cấu trúc, cách diễn đạt, mức độ rõ ràng của thông tin trên CV và gợi ý bổ sung.

**Actor chính theo SRS** Ứng viên

**Tiền điều kiện theo SRS** PRE-01: Ứng viên đã đăng nhập.  
 PRE-02: Ứng viên có ít nhất 1 CV đã lưu trên hệ thống hoặc tải lên CV hợp lệ.

**Sự kiện kích hoạt theo SRS** Ứng viên chọn tính năng 'Phân tích CV bằng AI'.

**Luồng chính theo SRS** 1\. Ứng viên chọn CV để phân tích.  
 2\. Hệ thống AI tiếp nhận và đọc dữ liệu CV.  
 3\. AI đánh giá cấu trúc, cách diễn đạt và độ đầy đủ thông tin.  
 4\. AI tạo báo cáo đề xuất cải thiện (cấu trúc, từ ngữ, thông tin thiếu).  
 5\. Hệ thống hiển thị báo cáo cho ứng viên.

**Luồng ngoại lệ theo SRS** E1 — Tại bước 2, nếu CV định dạng không đọc được hoặc trống, hệ thống thông báo lỗi yêu cầu cung cấp lại CV.  
 E2 — Timeout khi AI xử lý, thông báo hệ thống bận và yêu cầu thử lại sau.

**Dữ liệu và ràng buộc theo SRS** Kích thước CV tải lên tối đa 5MB, định dạng PDF/DOCX.

**Quy tắc nghiệp vụ theo SRS** BR-AI-01: AI không tự động thay đổi nội dung CV gốc của ứng viên khi chưa được duyệt.

**Hậu điều kiện thành công theo SRS** Hiển thị đề xuất cải thiện CV thành công.

**Hậu điều kiện thất bại / hủy theo SRS** Trạng thái CV giữ nguyên, không có đề xuất nào được tạo.

**Interface đề xuất** POST /ai/cv-analyses; GET /ai/tasks/{id}

**Đầu vào và đầu ra** FileVersion, purpose=cv-improvement, operationId; trả taskId rồi report có evidence.

**Transaction và trạng thái** AI lưu task/inputVersion/modelVersion; worker ghi result, không sửa PrimaryCV.

**Cộng tác và side effect** PRO/MED kiểm CV và quyền; model adapter theo AS-07; task queue độc lập.

**Dependency trong flow** PostgreSQL ai; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit); Model/LLM adapter (provider/private inference TBD). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau tạo task/input snapshot hợp lệ, AI worker gọi inference adapter; request chỉ gồm CV/JD/criteria hoặc transcript/knowledge đúng purpose của flow. Output phải validate và lưu provenance trước event hoàn tất; MED cung cấp byte, AI không đọc Azure Blob Storage trực tiếp. Screening không tự chuyển stage; chatbot trả BotReplyProposed để MSG kiểm modeVersion.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-MODEL, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-AI-AI01-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-AI-AI01-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-AI-AI01-AC03: File trống/không đọc được trả FAILED rõ; timeout không đổi CV; task người khác không xem được; không có fake experience.

**Điểm cần xác nhận** OI-01 OI-10 OI-13

### **SFS-AI-AI02 Đề xuất điều chỉnh CV theo yêu cầu tuyển dụng**

**Nguồn** UC-AI02 • FR-AI-002 • SRS bảng UC-AI02, khối B214 • arc42 §5. 1.9; §6.7

**Mục tiêu theo SRS** Đề xuất tối ưu hóa CV sao cho phù hợp nhất với một vị trí công việc cụ thể dựa trên dữ liệu có sẵn.

**Actor chính theo SRS** Ứng viên

**Tiền điều kiện theo SRS** PRE-01: Ứng viên đã đăng nhập.  
 PRE-02: Ứng viên đang xem một vị trí tuyển dụng cụ thể.

**Sự kiện kích hoạt theo SRS** Ứng viên bấm 'Điều chỉnh CV cho vị trí này'.

**Luồng chính theo SRS** 1\. Hệ thống gửi CV hiện tại và Mô tả công việc (JD) cho AI.  
 2\. AI đối chiếu kỹ năng/kinh nghiệm trong CV với JD.  
 3\. AI đề xuất viết lại mục tiêu nghề nghiệp, làm nổi bật kỹ năng liên quan có trong dữ liệu ứng viên.  
 4\. Hệ thống hiển thị bản nháp điều chỉnh.  
 5\. (Mở rộng) Ứng viên chọn áp dụng đề xuất.

**Luồng thay thế theo SRS** A1 — Nếu ứng viên chưa có kỹ năng yêu cầu trong CV nhưng có nhắc đến trong lịch sử, AI đưa ra câu hỏi xác nhận trước khi thêm vào.

**Luồng ngoại lệ theo SRS** E1 — JD quá ngắn hoặc không rõ ràng, hệ thống cảnh báo không đủ dữ liệu để đề xuất chính xác.

**Dữ liệu và ràng buộc theo SRS** Chỉ dựa trên dữ liệu ứng viên đã cung cấp.

**Quy tắc nghiệp vụ theo SRS** BR-AI-02: AI tuyệt đối không tự tạo kinh nghiệm, kỹ năng hoặc chứng chỉ giả.

**Hậu điều kiện thành công theo SRS** Hiển thị bản nháp CV đã tối ưu.

**Hậu điều kiện thất bại / hủy theo SRS** Bản nháp bị hủy bỏ.

**Quan hệ use-case theo SRS** \<\<extend\>\> UC-AI01 (điểm mở rộng: khi ứng viên muốn áp dụng sửa đổi vào CV chính; điều kiện: chọn áp dụng đề xuất).

**Interface đề xuất** POST /ai/cv-drafts

**Đầu vào và đầu ra** CV version, jobId/JD version, operationId; trả draftId với thay đổi có căn cứ.

**Transaction và trạng thái** AI giữ draft tách primary; ghi input versions; người dùng mới quyết định áp dụng qua PRO AI05.

**Cộng tác và side effect** REC cấp JD, MED CV theo purpose; thiếu kỹ năng không tự thêm.

**Dependency trong flow** PostgreSQL ai; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit); Model/LLM adapter (provider/private inference TBD). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau tạo task/input snapshot hợp lệ, AI worker gọi inference adapter; request chỉ gồm CV/JD/criteria hoặc transcript/knowledge đúng purpose của flow. Output phải validate và lưu provenance trước event hoàn tất; MED cung cấp byte, AI không đọc Azure Blob Storage trực tiếp. Screening không tự chuyển stage; chatbot trả BotReplyProposed để MSG kiểm modeVersion.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-MODEL, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-AI-AI02-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-AI-AI02-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-AI-AI02-AC03: JD thiếu thông tin trả cảnh báo; kinh nghiệm không nguồn không được sinh thành sự thật; bỏ draft không đổi primary.

**Điểm cần xác nhận** OI-01 OI-13

### **SFS-AI-AI03 Tìm việc phù hợp với CV**

**Nguồn** UC-AI03 • FR-AI-003 • SRS bảng UC-AI03, khối B217 • arc42 §5. 1.9; §6.7

**Mục tiêu theo SRS** Tìm kiếm và sắp xếp các việc làm đang mở theo mức độ phù hợp với hồ sơ ứng viên.

**Actor chính theo SRS** Ứng viên

**Tiền điều kiện theo SRS** PRE-01: Ứng viên đã đăng nhập và có CV/Hồ sơ hợp lệ.

**Sự kiện kích hoạt theo SRS** Ứng viên truy cập mục 'Việc làm phù hợp'.

**Luồng chính theo SRS** 1\. Ứng viên thiết lập bộ lọc (tùy chọn: địa điểm, mức lương).  
 2\. Hệ thống tìm kiếm các công việc đang tuyển dụng thỏa mãn bộ lọc.  
 3\. AI tính toán điểm phù hợp giữa CV ứng viên và các công việc tìm được.  
 4\. Hệ thống sắp xếp công việc theo điểm số giảm dần.  
 5\. Hệ thống hiển thị danh sách, kèm lý do đề xuất cho mỗi công việc.

**Luồng ngoại lệ theo SRS** E1 — Không tìm thấy việc làm nào phù hợp, hệ thống gợi ý ứng viên mở rộng bộ lọc.

**Dữ liệu và ràng buộc theo SRS** Kết quả được phân trang (mặc định 20 công việc/trang).

**Quy tắc nghiệp vụ theo SRS** BR-AI-03: Lý do đề xuất phải chỉ rõ kỹ năng nào khớp với yêu cầu.

**Hậu điều kiện thành công theo SRS** Danh sách việc làm phù hợp được hiển thị.

**Hậu điều kiện thất bại / hủy theo SRS** Không hiển thị danh sách.

**Quan hệ use-case theo SRS** \<\<extend\>\> UC-AI01 (điểm mở rộng: khi ứng viên muốn cải thiện CV để khớp việc làm hơn; điều kiện: chọn phân tích CV với job này).

**Interface đề xuất** GET /ai/recommendations/jobs

**Đầu vào và đầu ra** CV/profile version, filters, cursor; trả jobs, match reasons và score.

**Transaction và trạng thái** AI giữ derived result có version; trạng thái Job hiện hành do REC chốt khi trả.

**Cộng tác và side effect** SRCH chọn candidate, REC loại closed/hidden, PRO/MED cấp dữ liệu theo quyền.

**Dependency trong flow** PostgreSQL ai; OTel Collector (telemetry best effort); Embedding model \+ pgvector (nhánh thuật toán có điều kiện). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Tại bước tính ranking/matching nếu thuật toán embedding được chọn, AI lấy profile/CV/JD hợp lệ và dùng model/vector đã version. Request GET có thể đọc kết quả đã dựng trong DB thay vì inference mỗi lần; chính sách refresh/trigger task còn TBD. Candidate từ SRCH, final eligible/hidden từ REC; không tự thêm gọi LLM bắt buộc.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-EMBED — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-AI-AI03-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-AI-AI03-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-AI-AI03-AC03: Mọi lý do có kỹ năng căn cứ; tin closed/hidden không trả; mặc định 20 theo SRS; không có kết quả gợi ý mở filter.

**Điểm cần xác nhận** OI-13

### **SFS-AI-AI04 Đối chiếu CV với yêu cầu tuyển dụng**

**Nguồn** UC-AI04 • FR-AI-004 • SRS bảng UC-AI04, khối B220 • arc42 §5. 1.9; §6.7

**Mục tiêu theo SRS** Đánh giá chi tiết mức độ đáp ứng của một CV cụ thể đối với một JD cụ thể.

**Actor chính theo SRS** Ứng viên

**Tiền điều kiện theo SRS** PRE-01: Ứng viên đã đăng nhập và có CV hợp lệ.

**Sự kiện kích hoạt theo SRS** Ứng viên chọn tính năng 'Đối chiếu CV'.

**Luồng chính theo SRS** 1\. Ứng viên chọn 1 CV và 1 Tin tuyển dụng.  
 2\. AI phân tích và đối chiếu từ khóa, kỹ năng, kinh nghiệm.  
 3\. Hệ thống hiển thị kết quả phân loại: Tiêu chí phù hợp, Tiêu chí chưa đáp ứng, Tiêu chí chưa đủ thông tin.  
 4\. Hệ thống trích dẫn căn cứ từ CV và JD cho từng đánh giá.

**Luồng ngoại lệ theo SRS** E1 — Lỗi trích xuất văn bản từ CV, hệ thống yêu cầu kiểm tra lại file.

**Dữ liệu và ràng buộc theo SRS** Phải trích dẫn được đoạn text gốc làm bằng chứng.

**Quy tắc nghiệp vụ theo SRS** BR-AI-04: Cung cấp điểm số phù hợp (Match Score %).  
 BR-AI-05: Chức năng này độc lập với việc chỉnh sửa CV.

**Hậu điều kiện thành công theo SRS** Hiển thị bảng đối chiếu chi tiết.

**Hậu điều kiện thất bại / hủy theo SRS** Không hiển thị kết quả.

**Interface đề xuất** POST /ai/cv-matches

**Đầu vào và đầu ra** CV version, jobId/JD version; trả task rồi matched/unmet/unknown và score/citations.

**Transaction và trạng thái** Result thuộc AI immutable theo inputVersion; không cập nhật draft hoặc stage.

**Cộng tác và side effect** REC JD, MED CV; thiếu căn cứ trả unknown, không suy thành không đạt.

**Dependency trong flow** PostgreSQL ai; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit); Model/LLM adapter (provider/private inference TBD); Embedding model \+ pgvector (nhánh thuật toán có điều kiện). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau tạo task/input snapshot hợp lệ, AI worker gọi inference adapter; request chỉ gồm CV/JD/criteria hoặc transcript/knowledge đúng purpose của flow. Output phải validate và lưu provenance trước event hoàn tất; MED cung cấp byte, AI không đọc Azure Blob Storage trực tiếp. Screening không tự chuyển stage; chatbot trả BotReplyProposed để MSG kiểm modeVersion. Embedding chỉ tham gia nhánh so khớp ngữ nghĩa nếu thuật toán được phê duyệt; SRS chưa bắt buộc mỗi task phải gọi embedding lẫn LLM. Model/schema threshold và fallback unknown cần chốt trước bật; không gán “không đạt” từ lỗi provider.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-MODEL, P-OUT, P-EMBED — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-AI-AI04-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-AI-AI04-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-AI-AI04-AC03: Không đọc được file thì failed; mỗi đánh giá có trích dẫn; gọi đối chiếu không làm thay CV.

**Điểm cần xác nhận** OI-13

### **SFS-AI-AI07 Sàng lọc CV và đề xuất ứng viên phù hợp**

**Nguồn** UC-AI07 • FR-AI-007 • SRS bảng UC-AI07, khối B229 • arc42 §5. 1.9; §6.7

**Mục tiêu theo SRS** Đánh giá và phân loại danh sách ứng viên gửi hồ sơ dựa trên tiêu chí thiết lập trước.

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Tiền điều kiện theo SRS** PRE-01: Có ít nhất 1 hồ sơ ứng tuyển mới.  
 PRE-02: Đã gọi UC-AI06 (hoặc dùng tiêu chí mặc định).

**Sự kiện kích hoạt theo SRS** Quản trị viên bấm 'Chạy AI Sàng lọc' hoặc hệ thống tự động chạy khi có CV mới.

**Luồng chính theo SRS** 1\. \<\<include\>\> UC-AI06 (Lấy thiết lập tiêu chí sàng lọc).  
 2\. AI phân tích từng CV trong danh sách.  
 3\. Đối chiếu CV với tiêu chí, chấm điểm (Match Score).  
 4\. Phân loại ứng viên thành các nhóm: Phù hợp, Tiềm năng, Không phù hợp.  
 5\. Đề xuất danh sách ứng viên phù hợp kèm đánh giá chi tiết (tiêu chí đạt/chưa đạt).  
 6\. Hệ thống hiển thị danh sách cho quản trị viên.

**Luồng thay thế theo SRS** A1 — Nếu chạy tự động, bước 6 sẽ là gửi thông báo 'Đã có kết quả sàng lọc' đến Quản trị viên.

**Luồng ngoại lệ theo SRS** E1 — Hệ thống AI quá tải, đưa tác vụ vào hàng đợi và thông báo 'Đang xử lý'.

**Dữ liệu và ràng buộc theo SRS** Kết quả sàng lọc lưu trong cơ sở dữ liệu để phục vụ UC-AI08.

**Quy tắc nghiệp vụ theo SRS** BR-AI-08: Ứng viên không đạt tiêu chí bắt buộc sẽ vào nhóm 'Không phù hợp'.

**Hậu điều kiện thành công theo SRS** Danh sách ứng viên được chấm điểm và phân loại.

**Hậu điều kiện thất bại / hủy theo SRS** Trạng thái ứng viên giữ nguyên 'Chưa xử lý'.

**Quan hệ use-case theo SRS** \<\<include\>\> UC-AI06 (tại bước 1).

**Interface đề xuất** POST /ai/screenings hoặc event ApplicationSubmitted

**Đầu vào và đầu ra** ApplicationIds, criteriaVersion, purpose và authorization context; trả taskId rồi kết quả từng đơn.

**Transaction và trạng thái** AI task/result theo application/input/criteria/model version; chống tạo task trùng; không ghi stage REC.

**Cộng tác và side effect** REC criteria và CV usage; MED đọc scoped; NOT báo hoàn tất khi auto; thiếu criteria mặc định đã duyệt thì chặn.

**Dependency trong flow** PostgreSQL ai; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit); Model/LLM adapter (provider/private inference TBD); Embedding model \+ pgvector (nhánh thuật toán có điều kiện). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau tạo task/input snapshot hợp lệ, AI worker gọi inference adapter; request chỉ gồm CV/JD/criteria hoặc transcript/knowledge đúng purpose của flow. Output phải validate và lưu provenance trước event hoàn tất; MED cung cấp byte, AI không đọc Azure Blob Storage trực tiếp. Screening không tự chuyển stage; chatbot trả BotReplyProposed để MSG kiểm modeVersion. Embedding chỉ tham gia nhánh so khớp ngữ nghĩa nếu thuật toán được phê duyệt; SRS chưa bắt buộc mỗi task phải gọi embedding lẫn LLM. Model/schema threshold và fallback unknown cần chốt trước bật; không gán “không đạt” từ lỗi provider.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-MODEL, P-OUT, P-EMBED — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-AI-AI07-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-AI-AI07-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-AI-AI07-AC03: Must-have không đạt phân loại không phù hợp nhưng không reject đơn; overload queued; criteria đổi kết quả cũ bị đánh dấu stale.

**Điểm cần xác nhận** OI-10 OI-13

### **SFS-AI-AI09 Cấu hình chatbot và quản lý nguồn trả lời**

**Nguồn** UC-AI09 • FR-AI-009 • SRS bảng UC-AI09, khối B235 • arc42 §5. 1.9; §6.4

**Mục tiêu theo SRS** Thiết lập nội dung và cách thức chatbot trả lời các câu hỏi về doanh nghiệp.

**Actor chính theo SRS** Quản trị trang doanh nghiệp

**Tiền điều kiện theo SRS** PRE-01: Tài khoản có quyền quản trị cài đặt AI trên trang doanh nghiệp.

**Sự kiện kích hoạt theo SRS** Quản trị viên truy cập phần 'Cài đặt Chatbot AI'.

**Luồng chính theo SRS** 1\. Quản trị viên Bật/Tắt tính năng Chatbot.  
 2\. Quản trị viên cung cấp tài liệu nguồn (FAQ, chính sách công ty, văn hóa) hoặc URL để AI học.  
 3\. Quản trị viên cài đặt điều kiện chuyển tiếp (VD: hỏi về lương \-\> chuyển cho HR).  
 4\. Hệ thống lưu cấu hình và khởi tạo chatbot theo dữ liệu mới.  
 5\. Hệ thống thông báo hoàn tất.

**Luồng ngoại lệ theo SRS** E1 — Tài liệu nguồn không hợp lệ hoặc quá dung lượng, hệ thống báo lỗi.

**Dữ liệu và ràng buộc theo SRS** Nguồn tài liệu dạng text, pdf (max 10MB).

**Quy tắc nghiệp vụ theo SRS** BR-AI-10: Chatbot chỉ được trả lời dựa trên phạm vi nguồn tài liệu đã cung cấp.

**Hậu điều kiện thành công theo SRS** Chatbot được cập nhật kiến thức và quy tắc chuyển tiếp mới.

**Hậu điều kiện thất bại / hủy theo SRS** Chatbot dùng cấu hình cũ.

**Interface đề xuất** PUT /companies/{id}/bot-config; POST /companies/{id}/knowledge-sources

**Đầu vào và đầu ra** Enabled, source text/PDF/URL, handoff rules, expectedVersion; trả config version và ingestion status.

**Transaction và trạng thái** AI staging knowledgeVersion; chỉ active sau validate/ingest thành công; thất bại giữ knowledge cũ; disable hiệu lực cho tác vụ mới.

**Cộng tác và side effect** ORG quyền AI/page; MED PDF≤10MB; URL fetch qua egress policy; MSG kiểm mode khi nhận answer.

**Dependency trong flow** PostgreSQL ai; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit); Embedding model \+ pgvector (nhánh thuật toán có điều kiện); URL adapter/nguồn URL được phép (hợp đồng TBD). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Chỉ nhánh thêm/sửa knowledge source mới fetch URL hoặc lấy PDF qua MED, parse/chunk rồi embedding; lưu bot config đơn thuần không gọi model. Vector/knowledge version được activate khi ingest hoàn tất; lỗi giữ bản hợp lệ trước đó nếu policy/quyền còn cho phép. Không có căn cứ gọi LLM chỉ để lưu config.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-EMBED, P-URL, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-AI-AI09-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-AI-AI09-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-AI-AI09-AC03: Nguồn công ty B không lọt bot A; ingestion lỗi giữ phiên bản trước; URL private/metadata bị chặn; disable không nhận câu trả lời mới.

**Điểm cần xác nhận** OI-10 OI-13

### **SFS-AI-AI10 Trao đổi với chatbot của doanh nghiệp**

**Nguồn** UC-AI10 • FR-AI-010 • SRS bảng UC-AI10, khối B238 • arc42 §5. 1.9; §6.4

**Mục tiêu theo SRS** Cho phép Thành viên tìm hiểu thông tin nhanh về doanh nghiệp thông qua AI.

**Actor chính theo SRS** Thành viên

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập.  
 PRE-02: Chatbot của trang doanh nghiệp đang ở trạng thái 'Bật' (UC-AI09).

**Sự kiện kích hoạt theo SRS** Thành viên mở khung chat với Trang doanh nghiệp.

**Luồng chính theo SRS** 1\. Thành viên đặt câu hỏi (VD: 'Quy trình phỏng vấn thế nào?').  
 2\. Hệ thống AI phân tích câu hỏi và truy xuất kiến thức (từ UC-AI09).  
 3\. AI sinh câu trả lời tự động và gửi lại.  
 4\. Tin nhắn hiển thị rõ nhãn 'Trả lời tự động bởi AI'.

**Luồng thay thế theo SRS** A1 — Nếu Thành viên bấm nút 'Yêu cầu gặp nhân viên hỗ trợ', thực hiện \<\<extend\>\> UC-AI11.

**Luồng ngoại lệ theo SRS** E1 — AI không tìm thấy câu trả lời trong nguồn tài liệu, trả lời 'Tôi chưa có thông tin về vấn đề này', sau đó \<\<extend\>\> UC-AI11.

**Dữ liệu và ràng buộc theo SRS** Lịch sử chat được lưu trữ để phục vụ chuyển tiếp.

**Quy tắc nghiệp vụ theo SRS** BR-AI-11: Chatbot không được tiết lộ thông tin mật hoặc dữ liệu nằm ngoài phạm vi đã cấu hình.

**Hậu điều kiện thành công theo SRS** Câu hỏi được trả lời.

**Hậu điều kiện thất bại / hủy theo SRS** Không có

**Quan hệ use-case theo SRS** \<\<extend\>\> UC-AI11 (điểm mở rộng: khi người dùng chủ động yêu cầu hoặc khi bot không xử lý được).

**Interface đề xuất** Handler ConversationAIRequested từ MSG

**Đầu vào và đầu ra** ConversationId, messageId, companyId, modeVersion, knowledgeVersion; trả BotReplyProposed.

**Transaction và trạng thái** AI lưu inference task; MSG mới persist transcript sau kiểm mode/current policy; label AI giữ trên message.

**Cộng tác và side effect** ORG xác nhận page/bot scope; MSG kiểm quyền hội thoại; không có nguồn trả thiếu thông tin rồi yêu cầu handoff.

**Dependency trong flow** PostgreSQL ai; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit); Model/LLM adapter (provider/private inference TBD); Embedding model \+ pgvector (nhánh thuật toán có điều kiện). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Sau tạo task/input snapshot hợp lệ, AI worker gọi inference adapter; request chỉ gồm CV/JD/criteria hoặc transcript/knowledge đúng purpose của flow. Output phải validate và lưu provenance trước event hoàn tất; MED cung cấp byte, AI không đọc Azure Blob Storage trực tiếp. Screening không tự chuyển stage; chatbot trả BotReplyProposed để MSG kiểm modeVersion. Tại retrieval knowledge trong worker, có thể tạo query embedding và tìm vector theo company/purpose/version trước inference; nếu không có nguồn đủ quyền thì không sinh câu trả lời bịa, trả thiếu thông tin/handoff theo MSG. Không log raw prompt/source.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-MODEL, P-OUT, P-EMBED — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-AI-AI10-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-AI-AI10-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-AI-AI10-AC03: Không có citation không bịa câu trả lời; mode đổi loại answer cũ; nhãn AI vẫn hiện với tin bot lịch sử khi người thật tiếp nhận.

**Điểm cần xác nhận** OI-07 OI-13

### **SFS-AI-JOB05 Xem việc làm đề xuất**

**Nguồn** UC-JOB05 • FR-JOB-007 • SRS bảng UC-JOB05, khối B339 • arc42 §5. 1.9; §6.2/7

**Mục tiêu theo SRS** Hiển thị danh sách việc làm được hệ thống gợi ý dựa trên hồ sơ, CV, kỹ năng và tùy chọn nghề nghiệp của ứng viên.

**Actor chính theo SRS** Ứng viên

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập và có ít nhất một số thông tin hồ sơ (kỹ năng, kinh nghiệm, hoặc thiết lập tìm việc).

**Sự kiện kích hoạt theo SRS** Ứng viên truy cập mục 'Việc làm phù hợp với bạn' hoặc hệ thống hiển thị tự động trên trang chủ.

**Luồng chính theo SRS** 1\. Hệ thống phân tích hồ sơ ứng viên (kỹ năng, kinh nghiệm, địa điểm, tùy chọn nghề nghiệp từ UC-PRO-15).  
 2\. Hệ thống truy vấn danh sách tin tuyển dụng còn hiệu lực phù hợp nhất.  
 3\. Hệ thống hiển thị danh sách đề xuất kèm lý do gợi ý cho từng tin (vd: 'Khớp kỹ năng Python', 'Gần địa điểm của bạn').  
 4\. Ứng viên có thể lưu (UC-JOB04) hoặc xem chi tiết (UC-JOB02) từng tin.  
 5\. Ứng viên có thể chọn 'Không phù hợp' để ẩn tin (kích hoạt UC-JOB06).

**Luồng thay thế theo SRS** A1 — Hồ sơ chưa đủ thông tin: hệ thống hiển thị gợi ý chung và nhắc nhở ứng viên bổ sung hồ sơ.

**Luồng ngoại lệ theo SRS** E1 — Không có đề xuất phù hợp: hệ thống hiển thị thông báo gợi ý cập nhật thêm kỹ năng hoặc thay đổi tùy chọn tìm việc.

**Dữ liệu và ràng buộc theo SRS** Chỉ lấy tin còn tuyển. Danh sách đề xuất phản ánh trạng thái hiện tại, không lưu snapshot cũ.

**Quy tắc nghiệp vụ theo SRS** BR-JOB-06: Đề xuất dựa trên hồ sơ và CV hiện có; nhóm này không bổ sung thêm chức năng cấu hình tùy chọn nghề nghiệp riêng.  
 BR-JOB-07: Tin đã bị ẩn (UC-JOB06) sẽ không xuất hiện lại trong đề xuất.

**Hậu điều kiện thành công theo SRS** Danh sách đề xuất được hiển thị và có thể tương tác.

**Hậu điều kiện thất bại / hủy theo SRS** Không hiển thị đề xuất.

**Quan hệ use-case theo SRS** \<\<extend\>\> UC-JOB06 (điểm mở rộng: khi ứng viên chọn 'Không phù hợp' trên một tin đề xuất; điều kiện: chọn không phù hợp).

**Interface đề xuất** GET /ai/recommendations/jobs

**Đầu vào và đầu ra** Profile/preferences hiện có, cursor; trả jobs và lý do gợi ý.

**Transaction và trạng thái** AI derived ranking; REC giữ HiddenJob và trạng thái hiện hành; không tạo preference thứ hai.

**Cộng tác và side effect** PRO cung cấp job-seeking, SRCH candidates, REC final filters.

**Dependency trong flow** PostgreSQL ai; OTel Collector (telemetry best effort); Embedding model \+ pgvector (nhánh thuật toán có điều kiện). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Tại bước tính ranking/matching nếu thuật toán embedding được chọn, AI lấy profile/CV/JD hợp lệ và dùng model/vector đã version. Request GET có thể đọc kết quả đã dựng trong DB thay vì inference mỗi lần; chính sách refresh/trigger task còn TBD. Candidate từ SRCH, final eligible/hidden từ REC; không tự thêm gọi LLM bắt buộc.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-EMBED — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-AI-JOB05-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-AI-JOB05-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-AI-JOB05-AC03: Cold-start trả gợi ý chung có nhãn; hidden không xuất hiện; AI lỗi không làm hỏng tìm kiếm/nộp đơn.

**Điểm cần xác nhận** OI-13

# **13 NOT Notification Service**

**Phạm vi và ownership** Phân phối email và thông báo trong ứng dụng từ sự kiện đã commit; lưu inbox, trạng thái gửi, retry và cấu hình kênh. Đây là supporting service suy ra từ nhiều use case, chưa có bộ UC-NOT đầy đủ trong bản SRS hiện tại.

**Dữ liệu sở hữu** Notification, DeliveryAttempt, ChannelPreference, TemplateVersion, ProcessedEvent, RecipientEndpoint; unique(eventId,recipientId,channel,templateVersion). Không sao chép nội dung CV/ghi chú nội bộ.

**Quy tắc xuyên workflow** Không phát thông báo từ chối/thu hồi/hủy kết nối trái BR-NET-03/04/06; không thông báo bookmark cho tác giả. Xóa bài không thu hồi thông báo đã gửi, nhưng bấm thông báo vẫn kiểm tra quyền hiện tại. Tắt nhận tin không chặn lưu Message.

**Owner vận hành dự kiến** Nhóm Notification; chính sách có tạo sự kiện/ai được nhận thuộc domain phát sinh.

**Danh mục dependency theo arc42 5.9** PostgreSQL not; RabbitMQ; Email Provider (Azure Communication Services Email theo arc42 §4.4.7). Callback bounce/delivery phụ thuộc hợp đồng provider, chưa coi webhook cụ thể đã tồn tại. Inbox trong DB; Redis không được gán cho NOT chỉ vì có WSS. Push/SMS provider còn TBD, chưa là dependency baseline. Căn cứ: §3.1, §5.6, §8.9; UC-A07/A12, NOT-X01–03

**Nghiệm thu chung** Áp dụng AC-C01 đến AC-C08 phù hợp thao tác, arc42 NFR-E05/E07/E08/E11/E13/E14/E19/E20; các NFR hiệu năng và AI theo loại workload ở arc42 §10. Trạng thái kiểm thử hiện tại: chưa thực thi.

### **NOT-X01 Tiếp nhận và phân phối thông báo**

**Nguồn và trạng thái** Đề xuất để review; UC-A07/A12, UC-JA03/10, UC-ORG07/08/11, UC-NET01/02, UC-MSG05, UC-AI11; arc42 §5. 1.10

**Actor và quyền** Domain event producer và delivery worker

**Đầu vào và trigger** EventId, eventType/version, resourceId, recipient references và template data tối thiểu.

**Luồng chính đề xuất** 1\. Xác thực producer/type và kiểm event schema; lấy recipient đúng purpose từ owner. 2\. Dedupe event, lọc channel preference/mute và các quy tắc cấm thông báo. 3\. Transaction NOT lưu Notification, DeliveryAttempt và inbox; ACK broker sau commit. 4\. Worker gửi email hoặc realtime signal; client đọc inbox từ NOT; cập nhật trạng thái từng kênh.

**Quy tắc và tiền điều kiện** Không gửi thông báo từ chối/thu hồi/hủy kết nối cho bên kia; không thông báo bookmark cho tác giả. Cảnh báo bảo mật không bị mute chat. Payload không có internal notes/CV.

**Dữ liệu và transaction** Notification, DeliveryAttempt, Inbox; unique eventId/recipient/channel/templateVersion. QUEUED → PROVIDER\_ACCEPTED hoặc FAILED; delivered chỉ khi có bằng chứng phù hợp.

**Interface và đầu ra** Consumer queue theo service; GET /me/notifications; WSS notification signal. Trả notificationId/trạng thái, không khẳng định người dùng đã đọc khi gửi provider thành công.

**Cộng tác** IAM địa chỉ cảnh báo; MSG mute; domain xác định đối tượng nhận; provider chỉ vận chuyển.

**Ngoại lệ và phục hồi** Producer nghiệp vụ đã commit không rollback nếu NOT lỗi; unread inbox vẫn truy được khi realtime mất.

**Hậu điều kiện** Thông báo hợp lệ xuất hiện trong đúng inbox; domain commit không phụ thuộc email.

**Acceptance criteria NOT-X01-AC01** Event trùng chỉ một notification; mute vẫn nhận message ở MSG; notification không lộ ghi chú nội bộ; event reject connection không tạo thư.

**Điểm cần xác nhận** OI-08 OI-09 OI-10

**Dependency trong flow** PostgreSQL not; OTel Collector (telemetry best effort); Email Provider/ACS Email (chỉ nhánh email); RabbitMQ (NOT-X01 consume, NOT-X02 nếu retry qua queue). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Nhánh email mới gọi Email Provider; nhánh in-app chỉ lưu DB NOT và phân phối theo channel được chọn. NOT-X02 làm việc với delivery/attempt đã tồn tại, không tạo notification thứ hai. Không tự thêm push/SMS SDK khi provider chưa chốt.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-EMAIL — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

### **NOT-X02 Gửi lại và đối soát kết quả giao thông báo**

**Nguồn và trạng thái** Đề xuất để review; UC-A12 lỗi gửi tự retry; UC-ORG-11 E5; arc42 §8.9

**Actor và quyền** Delivery worker và operator

**Đầu vào và trigger** DeliveryId, attemptId, provider idempotency key nếu hỗ trợ; callback có xác thực.

**Luồng chính đề xuất** 1\. Claim delivery có lease; lưu attempt trước gọi provider. 2\. Gửi kèm key nếu provider hỗ trợ; lưu accepted/failed/unknown theo phản hồi. 3\. Lỗi tạm retry hữu hạn có backoff; lỗi địa chỉ/schema không retry vô hạn. 4\. Callback kiểm chữ ký/nguồn, dedupe và cập nhật theo trạng thái hợp lệ; quá retry vào DLQ. 5\. Operator replay giữ business eventId và lý do, không xóa inbox để ép gửi lại.

**Quy tắc và tiền điều kiện** Timeout provider không chứng minh chưa gửi. Không cam kết exactly-once email; replay không gửi OTP hết hạn như mã còn hiệu lực.

**Dữ liệu và transaction** DeliveryAttempt, lease, nextAttemptAt, providerMessageId, callback inbox; không giảm terminal delivered về queued vì callback cũ.

**Interface và đầu ra** Internal delivery status, provider webhook; operator replay có quyền riêng. Mã lỗi an toàn trong dashboard.

**Cộng tác** Provider query đối soát nếu hỗ trợ; IAM xác nhận challenge còn hiệu lực khi cần gửi lại mã.

**Ngoại lệ và phục hồi** Unknown có thể gây gửi trùng khi provider không hỗ trợ dedupe; hiển thị và audit trạng thái không chắc chắn.

**Hậu điều kiện** Retry và DLQ có trạng thái truy vết, không mất delivery hoặc che lỗi bằng cờ thành công.

**Acceptance criteria NOT-X02-AC01** Crash sau provider accepted phải đối soát; callback trùng không ghi hai delivery; OTP hết hạn không được gửi như challenge mới.

**Điểm cần xác nhận** OI-08 OI-09

**Dependency trong flow** PostgreSQL not; OTel Collector (telemetry best effort); Email Provider/ACS Email (chỉ nhánh email); RabbitMQ (NOT-X01 consume, NOT-X02 nếu retry qua queue). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Nhánh email mới gọi Email Provider; nhánh in-app chỉ lưu DB NOT và phân phối theo channel được chọn. NOT-X02 làm việc với delivery/attempt đã tồn tại, không tạo notification thứ hai. Không tự thêm push/SMS SDK khi provider chưa chốt.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-EMAIL — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

### **NOT-X03 Đọc inbox và cấu hình kênh nhận**

**Nguồn và trạng thái** Đề xuất để review; SRS §1.4; UC-MSG05; arc42 AS-08

**Actor và quyền** Thành viên sở hữu inbox

**Đầu vào và trigger** Cursor, notificationId hoặc preference map; expectedVersion khi thay cấu hình.

**Luồng chính đề xuất** 1\. NOT xác nhận principal và tải inbox riêng; trả nội dung tối thiểu với deep link. 2\. Đánh dấu đã đọc chỉ notification thuộc chủ inbox; lặp lại giữ trạng thái. 3\. Cập nhật channel preferences theo nhóm được duyệt; loại cảnh báo bắt buộc không cho tắt. 4\. Khi mở deep link, service sở hữu tài nguyên kiểm quyền lại; thông báo cũ không cấp quyền.

**Quy tắc và tiền điều kiện** Global preferences chưa có UC đầy đủ; không tự thêm SMS/push hoặc nhóm marketing. Read notification khác read receipt MSG.

**Dữ liệu và transaction** Notification.readAt và ChannelPreference theo user; change không sửa notification của user khác.

**Interface và đầu ra** GET /me/notifications; PATCH /me/notifications/{id}/read; PUT /me/notification-preferences (đề xuất).

**Cộng tác** MSG giữ mute hội thoại; owner xử lý deep link; NOT không copy body private để bypass.

**Ngoại lệ và phục hồi** Lưu preference thất bại giữ bản trước; resource đã xóa trả unavailable khi mở.

**Hậu điều kiện** Inbox và cấu hình phản ánh đúng người dùng, không thay quyền tài nguyên.

**Acceptance criteria NOT-X03-AC01** User A không đánh dấu inbox B; read lặp no-op; notification link bài xóa không lộ bản cũ.

**Điểm cần xác nhận** OI-08 OI-09

**Dependency trong flow** PostgreSQL not; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Đọc inbox, đánh dấu đã đọc và preference chỉ dùng PostgreSQL NOT; không cần gọi Email Provider/Redis. Preference ảnh hưởng delivery kế tiếp, không thu hồi thư đã gửi; mandatory security channel còn policy TBD.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

# **14 MED Media Service**

**Phạm vi và ownership** Quản lý upload, kiểm tra MIME/chữ ký tệp, scan, biến thể ảnh và truy cập file. Lưu byte trong object storage riêng tư; domain sở hữu quyết định ai được đọc tài liệu nào. Không dùng một URL công khai chung cho CV, giấy tờ xác minh hoặc tệp tin nhắn.

**Dữ liệu sở hữu** UploadSession, FileObject, ObjectVersion, ScanResult, FileUsageReference, AccessGrant, CleanupJob; state UPLOADING→QUARANTINED→READY hoặc REJECTED. Mỗi usage có ownerService, resourceId, purpose.

**Quy tắc xuyên workflow** Limit theo purpose: CV 5MB; ảnh hồ sơ 8MB; logo công ty 2MB; featured 100MB; chatbot 10MB. Không áp dụng một giới hạn chung. Application giữ usage riêng nên đổi CV chính không làm đổi file đã nộp (AS-02).

**Owner vận hành dự kiến** Nhóm Media sở hữu storage/scan/cleanup; retention nghiệp vụ do service sở hữu usage chỉ định theo policy đã duyệt.

**Danh mục dependency theo arc42 5.9** PostgreSQL med; RabbitMQ; Private Object Storage (Azure Blob Storage theo arc42 §4.4.6); ClamAV scan worker; parser sandbox. Blob versioning/soft delete, Key Vault/Entra Workload ID và ClamAV đã có trong baseline; retention, scanner timeout và cấu hình quyền cụ thể phải kiểm chứng trước production. MED là owner truy byte; owner nghiệp vụ gọi MED. ClamAV/parser là hạ tầng trong context MED, không tự tăng số microservice. Căn cứ: §3.2, §5.6/5.8, §7.6; MED-X01–04

**Nghiệm thu chung** Áp dụng AC-C01 đến AC-C08 phù hợp thao tác, arc42 NFR-E05/E07/E08/E11/E13/E14/E19/E20; các NFR hiệu năng và AI theo loại workload ở arc42 §10. Trạng thái kiểm thử hiện tại: chưa thực thi.

### **MED-X01 Tải lên và kiểm tra tệp**

**Nguồn và trạng thái** Đề xuất để review; UC-PRO-03/04/10/14; UC-JA04; UC-MSG-02; UC-ORG-06; UC-AI09; arc42 §5.8 và §8.4

**Actor và quyền** Thành viên hoặc quản trị có quyền trên tài nguyên đích; scan worker

**Đầu vào và trigger** Purpose, ownerService, resource context, tên tệp, claimed MIME và size; nội dung tải vào upload session được cấp.

**Luồng chính đề xuất** 1\. MED xác thực principal và kiểm purpose với owner; tạo UploadSession và key ngẫu nhiên trong vùng quarantine. 2\. Client tải nội dung trong phạm vi session; complete xác minh byte thực tế, checksum, MIME/signature và giới hạn theo purpose. 3\. Lưu QUARANTINED cùng tác vụ scan; worker kiểm malware, định dạng và parser sandbox, ảnh kiểm các yêu cầu tương ứng. 4\. Chỉ kết quả đạt mới chuyển READY, tăng version và phát MediaReady; không đạt chuyển REJECTED có lý do an toàn. 5\. Client đọc status; service nghiệp vụ dùng file READY để tạo usage, chưa tự gắn file vào Profile hoặc Application.

**Quy tắc và tiền điều kiện** CV PDF/DOCX tối đa 5MB; avatar JPG/PNG/GIF tĩnh 8MB; cover JPG/PNG 8MB; logo PNG/JPG 2MB; Featured PDF/ảnh/video ngắn 100MB; chatbot text/PDF 10MB. Dung lượng message/evidence và độ dài video chưa được SRS chốt. MIME từ client không là bằng chứng. Một lần complete không tạo object version thứ hai.

**Dữ liệu và transaction** MED sở hữu UploadSession, FileObject, ObjectVersion, ScanResult và outbox. State UPLOADING → QUARANTINED → READY hoặc REJECTED. Blob và SQL không có transaction chung: session chưa xác nhận đi reconciliation, không tự báo READY.

**Interface và đầu ra** POST /media/uploads; POST /media/uploads/{id}/complete; GET /media/{id}/status. Trả uploadId, fileId, status; URL upload giới hạn key và thời gian, không phải quyền download.

**Cộng tác** Owner cấp purpose; MED → object storage/scan adapter; MediaReady/Rejected tới owner quan tâm. GOV kiểm nội dung nghiệp vụ khi cần, scan malware không thay content policy.

**Ngoại lệ và phục hồi** Upload thiếu/mismatch → reject complete; scan timeout → giữ quarantine và retry hữu hạn; không cho file lỗi trở thành avatar/CV. Session bỏ dở được dọn theo retention được duyệt.

**Hậu điều kiện** File READY có phiên bản bất biến và có thể reserve; thất bại giữ tài nguyên nghiệp vụ trước đó.

**Acceptance criteria MED-X01-AC01** Giả MIME PDF nhưng bytes executable phải bị chặn; complete lặp không tạo hai version; worker crash rồi chạy lại không phát hai hiệu ứng; principal khác không complete session.

**Điểm cần xác nhận** OI-08 OI-10; SFS-OI-03

**Dependency trong flow** PostgreSQL med; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit); Azure Blob Storage private \+ ClamAV \+ parser sandbox. Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** MED sở hữu upload session, quarantine, scan task và READY/rejected; Azure Blob Storage/ClamAV/parser tương tác đúng P-FILE. Chỉ worker scan nhận bytes; client không được đặt READY. Canonical eventType là FileReady/FileRejected theo Contract Spec; MediaReady/MediaRejected chỉ là alias chuyển đổi, không dual-publish.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-FILE, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

### **MED-X02 Giữ và xác nhận tham chiếu tệp**

**Nguồn và trạng thái** Đề xuất để review; UC-PRO-14, UC-JA03/04, UC-ORG-06, UC-MSG-02; arc42 AS-02 và §8.10

**Actor và quyền** PRO REC ORG MSG FE AI qua workload identity

**Đầu vào và trigger** OperationId, immutable fileVersion, ownerService, resourceId, purpose và principal delegation.

**Luồng chính đề xuất** 1\. MED kiểm file READY và quyền sử dụng theo purpose; tạo reservation idempotent. 2\. Owner lưu resource cùng reservationId và outbox trong transaction riêng. 3\. MED nhận commit usage từ event hoặc RPC cùng operationId; RESERVED → COMMITTED. 4\. Owner thất bại đã xác định thì gửi release; nếu chưa rõ thì MED truy trạng thái operation của owner. 5\. Chỉ release khi owner xác nhận không sử dụng hoặc đã gỡ reference; UNKNOWN giữ nguyên và cảnh báo.

**Quy tắc và tiền điều kiện** PrimaryCV và ApplicationCV có usage độc lập; cùng bytes không đồng nghĩa cùng ACL. TTL hết không đủ để xóa reservation chưa rõ commit.

**Dữ liệu và transaction** Unique ownerService/operationId/purpose; usage state RESERVED → COMMITTED → RELEASED hoặc RESERVED → RELEASED. Object không bị xóa khi còn usage/hold.

**Interface và đầu ra** RPC ReserveUsage, CommitUsage, ReleaseUsage, GetFileState; owner có GetUsageOperationStatus, REC cụ thể GetApplicationUsageStatus. Kết quả gồm reservationId, fileVersion và trạng thái.

**Cộng tác** MED và owner không gọi lồng vô hạn: reserve chỉ kiểm facts; read authorization dùng X03 riêng. Owner ACK/events có eventId và version.

**Ngoại lệ và phục hồi** RPC timeout có thể đã reserve/commit: query operation trước retry; event tới muộn vẫn nhận nếu operation còn hợp lệ; chênh state đưa reconciliation.

**Hậu điều kiện** Resource committed luôn có usage bảo vệ file; rollback nghiệp vụ không xóa file còn người dùng khác sử dụng.

**Acceptance criteria MED-X02-AC01** REC commit rồi mất event không bị cleanup mất CV; cùng key khác fileVersion bị conflict; release trùng no-op; đổi primary giữ nguyên ApplicationCV.

**Điểm cần xác nhận** OI-01 OI-10

**Dependency trong flow** PostgreSQL med; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Reserve/finalize/release đọc/ghi PostgreSQL MED, consume domain event có inbox. Không gọi Azure Blob Storage khi chỉ giữ usage vì đã biết file version READY; unknown commit gọi owner status, không tự xóa byte.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-USAGE, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

### **MED-X03 Đọc tệp theo quyền sử dụng**

**Nguồn và trạng thái** Đề xuất để review; BR-PRO-16, UC-JA08, UC-MSG-03, UC-ORG-11; arc42 §5.7 và §8.4

**Actor và quyền** Người dùng được owner cấp quyền đối với usage cụ thể

**Đầu vào và trigger** UsageId/fileVersion, principal, purpose; không chỉ objectId.

**Luồng chính đề xuất** 1\. MED kiểm identity và usage còn hợp lệ; xác định owner từ dữ liệu server. 2\. Gọi owner AuthorizeFileRead với principal, resource, purpose và version; owner kiểm quyền hiện hành. 3\. Owner trả allow/deny không gọi lại MED trong endpoint này; MED xác minh trạng thái file/hold. 4\. Allow thì stream qua proxy private, ghi audit metadata tối thiểu; deny/unknown thì không trả byte hoặc URL cấp quyền.

**Quy tắc và tiền điều kiện** Không dùng URL public cho CV/evidence/message. Quyền recruiter chỉ cho ApplicationCV trong company scope. Quy tắc ngắt stream đang chạy khi revoke phải chốt OI-03.

**Dữ liệu và transaction** Không đổi file content; MED AccessAudit ghi actor, usage, purpose, time, decision. Cache allow dài hạn bị cấm.

**Interface và đầu ra** GET /media/usages/{usageId}/content; RPC AuthorizeFileRead ở PRO/REC/ORG/MSG/FE/AI. Trả bytes hợp lệ hoặc lỗi không tiết lộ tài nguyên.

**Cộng tác** IAM trạng thái phiên, owner authorization, object storage. Retention không tự cấp quyền đọc.

**Ngoại lệ và phục hồi** Owner timeout → fail closed; object mất sau allow → báo lỗi, không chuyển sang file gần giống; không log body/CV.

**Hậu điều kiện** Người được phép đọc đúng phiên bản; người khác không nhận file hay metadata nhạy cảm.

**Acceptance criteria MED-X03-AC01** Đoán fileId không tải được; admin trang B không đọc CV trang A; quyền thu hồi chặn request mới; callback owner không tạo vòng RPC.

**Điểm cần xác nhận** OI-03 OI-10

**Dependency trong flow** PostgreSQL med; OTel Collector (telemetry best effort); Azure Blob Storage private (GET sau quyền owner). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** MED trực tiếp Azure Blob Storage GET chỉ sau owner AuthorizeFileRead; usage/company/principal phải khớp. Scan không chạy lại mỗi download; file không READY bị từ chối, không bỏ qua quyền vì object còn tồn tại.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-READFILE — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

### **MED-X04 Dọn tệp và đối soát tham chiếu**

**Nguồn và trạng thái** Đề xuất để review; UC-A13, UC-ORG10, UC-PRO-14; arc42 §7.8 và §8.9/10

**Actor và quyền** Cleanup worker và operator được phân quyền

**Đầu vào và trigger** Usage release/tombstone, retention policyVersion, cutoff và operationId.

**Luồng chính đề xuất** 1\. Chọn object ứng viên không còn usage hoạt động; khóa/đánh dấu DELETING để reserve mới không chen vào. 2\. Đối soát reservation chưa rõ với owner; kiểm retention/hold và deletion ledger. 3\. Ghi kế hoạch xóa bền vững; xóa bytes idempotent; ghi kết quả cùng audit. 4\. Reconcile khi storage đã xóa nhưng SQL chưa cập nhật; restore phải áp deletion ledger trước mở đọc.

**Quy tắc và tiền điều kiện** Không áp một TTL chung cho tất cả purpose. Chưa có retention được duyệt thì không xóa dữ liệu thật theo suy đoán. Object DELETING không nhận usage mới.

**Dữ liệu và transaction** CleanupJob, FileUsageReference, deletion tombstone. SQL và storage lỗi một phần có trạng thái retry, không atomic giả.

**Interface và đầu ra** Worker nội bộ và API operator được giới hạn; không có public DELETE object bypass usage.

**Cộng tác** Owner xác nhận operation/hold; storage delete; SRCH/AI xóa derived references theo lifecycle.

**Ngoại lệ và phục hồi** Owner UNKNOWN giữ file; storage outage giữ pending; phát hiện reference tới file thiếu cảnh báo dữ liệu, không đánh dấu thành công.

**Hậu điều kiện** Chỉ object đủ điều kiện bị xóa; còn usage thì được bảo toàn.

**Acceptance criteria MED-X04-AC01** Reserve cạnh cleanup có một kết quả hợp lệ; file có ApplicationCV không bị xóa khi primary bị gỡ; retry sau delete bytes không lỗi vĩnh viễn.

**Điểm cần xác nhận** OI-01 OI-10

**Dependency trong flow** PostgreSQL med; OTel Collector (telemetry best effort); Azure Blob Storage private (DELETE sau usage/retention guard). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** Chỉ nhánh usage/hold/retention cho phép mới gọi storage delete; không scan/parse hay email. Lifecycle ACK xóa thực chỉ sau xác nhận storage theo policy version, backup retention còn OI-10.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-DELETEFILE — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

# **15 GOV Moderation and Reporting Service**

**Phạm vi và ownership** Tiếp nhận báo cáo, quản lý case/decision, bộ quy tắc kiểm duyệt, nhật ký quản trị và projection KPI cơ bản. Reports, Moderation và Catalog/Support là các module tách biệt; phần catalog/support mới có actor-level evidence nên hợp đồng chi tiết còn OI-08.

**Dữ liệu sở hữu** AbuseReport, ModerationCase, ModerationDecision, ContentRuleVersion, AdminAudit, KPIProjection, ExportJob, BusinessCatalog (TBD). Không sở hữu trạng thái account, company verification hay post chính.

**Quy tắc xuyên workflow** Một báo cáo bài đang chờ mỗi người/bài; danh tính người báo cáo không tiết lộ cho tác giả. Gửi báo cáo không tự gỡ bài. Case giữ dấu vết khi bài bị xóa; bản evidence giới hạn quyền và thời gian giữ cần OI-10. Báo cáo công ty tối đa 3/người/trang/24h theo UC-ORG04.

**Owner vận hành dự kiến** Nhóm Governance; gộp reporting là quyết định triển khai ban đầu AS-09, không coi chúng là một aggregate. Tách worker và queue để export không chiếm tài nguyên kiểm duyệt.

**Danh mục dependency theo arc42 5.9** PostgreSQL gov; RabbitMQ. AI moderation tại SRS §3.3.10.6 chỉ được gọi qua service AI theo CT-AI, không gọi model provider trực tiếp từ GOV; automation giữ tắt đến khi policy và evaluation được duyệt. Evidence qua MED nếu policy cho phép. Xuất PDF/XLSX theo UC-ADM-09 dùng PDFBox/POI SXSSF tại GOV worker và artifact private qua MED theo arc42 §4.4.6; không gọi Blob trực tiếp. Căn cứ: §5.6, §8.9; UC-ORG04/FE17; SRS §3. 3.10; GOV-X01–03

**Nghiệm thu chung** Áp dụng AC-C01 đến AC-C08 phù hợp thao tác, arc42 NFR-E05/E07/E08/E11/E13/E14/E19/E20; các NFR hiệu năng và AI theo loại workload ở arc42 §10. Trạng thái kiểm thử hiện tại: chưa thực thi.

## **15.1 Đặc tả bổ sung nhóm quản trị hiện hành**

Các mã SFS-GOV-ADM dưới đây là định danh đặc tả bổ sung, truy về UC-ADM/FR-ADM có thật trong SRS hiện hành ngày 18 09 2026\. Không tạo thêm service hoặc mở rộng sang thanh toán dù màn hình lịch sử còn dùng từ “giao dịch”. Contract CT-GOV, cùng owner interface tương ứng.

### **SFS GOV ADM 01 02 03 Danh sách tìm kiếm và chi tiết**

**Truy vết.** SFS-GOV-ADM-01/02/03 → UC-ADM-01/02/03 và FR-ADM-001/002/003. Actor là platform admin có quyền được phân công; không mặc định có quyền xem mọi email, số điện thoại, CV hoặc tin nhắn. Input gồm filter, loại đối tượng, page/pageSize (tối đa 20 theo UC-ADM-01) hoặc targetId; history riêng có cursor; output là DTO đã lọc theo field permission, page/total và asOf khi đọc projection; history có nextCursor nếu áp dụng.

GOV truy admin projection hoặc owner API được cấp quyền; IAM trả trạng thái account, ORG trả doanh nghiệp, PRO trả thông tin hồ sơ được phép. Không dùng public search index cho dữ liệu quản trị riêng tư. Lỗi owner phải trả trạng thái thiếu dữ liệu hoặc lỗi rõ ràng; không biến timeout thành không tồn tại. Filter/count cũng phải được áp quyền; cursor gắn scope/filter, không tái sử dụng cursor của admin khác. Không có mutation nghiệp vụ khi chỉ xem/tìm; audit truy cập nhạy cảm theo policy.

**AC-ADM01–03.** Given admin thiếu một quyền trường; When xem danh sách/tìm/chi tiết; Then trường, snippet và count không làm lộ dữ liệu bị cấm. Given owner timeout; Then không hiển thị trạng thái tài khoản sai. Given đổi filter/cursor hoặc đoán targetId; Then phạm vi truy cập vẫn được kiểm lại.

### **SFS GOV ADM 06 07 Hàng đợi và quyết định kiểm duyệt**

**Truy vết.** SFS-GOV-ADM-06/07 → UC-ADM-06/07 và FR-ADM-006/007; chi tiết dùng chung GOV-X01/X02. Input là filter nguồn/loại nội dung hoặc caseId, decision, reason, expectedVersion, operationId. GOV sở hữu case/decision/audit; owner nội dung mới đổi trạng thái tài nguyên. Một case được quyết định bởi compare-and-set; lưu decision, audit và outbox atomic.

Enforcement chuyển PENDING → APPLIED khi owner xác nhận, hoặc FAILED có thể đối soát. Quyết định lưu không đồng nghĩa bài đã gỡ. Timeout owner giữ pending và truy operation trước gửi lại. AI flag là nguồn đề xuất, không tự thành quyết định của con người; nhánh tự động giữ tắt đến khi policy confidence/phạm vi/escalation được duyệt. Evidence và danh tính người báo cáo không lộ cho tác giả.

**AC-ADM06–07.** Given hai reviewer cùng version; When một duyệt giữ và một gỡ; Then chỉ một decision thắng. Given owner đã gỡ nhưng ACK mất; Then retry cùng operation trả kết quả cũ, không tạo hai lượt xử lý. Given AI/provider lỗi; Then không hiển thị đã kiểm duyệt hoặc tự công bố nội dung cần verdict bắt buộc.

### **SFS GOV ADM 08 09 Dashboard và xuất báo cáo**

**Truy vết.** SFS-GOV-ADM-08/09 → UC-ADM-08/09 và FR-ADM-008/009; dùng chung GOV-X03. Dashboard nhận kỳ/filter và trả metric, asOf, completeness. Projection lag phải hiển thị độ trễ; không nối SQL xuyên owner. Công thức “tỷ lệ ứng tuyển thành công” và mốc reset lượt vi phạm chưa được suy từ enum stage.

Xuất báo cáo là operation bền vững QUEUED → RUNNING → SUCCEEDED hoặc FAILED; retry giữ operationId/filter/scope/watermark. GOV worker tạo PDF bằng PDFBox hoặc XLSX bằng POI SXSSF, đưa qua MED giữ private usage REPORT\_EXPORT. Chỉ SUCCEEDED sau artifact sẵn sàng và usage được xác nhận; tải xuống kiểm quyền owner hiện hành. Provider/storage lỗi không xóa KPI hoặc reset metric. Quy tắc reset metric còn OI-08, mặc định không reset khi chưa được duyệt.

**AC-ADM08–09.** Given cùng filter và watermark; When tạo PDF/XLSX; Then số liệu nhất quán với snapshot cho phép. Given thu hồi quyền sau khi tạo file; When tải; Then bị chặn. Given worker crash/retry; Then không tạo hai export logic hoặc tăng/reset KPI hai lần. Given projection thiếu; Then báo incomplete, không xuất số 0 như dữ liệu đầy đủ.

**Nợ cần đóng.** PO/Security phê duyệt ma trận field permission, sanction/retention và công thức KPI; owners hoàn thiện contract máy đọc được và test. Đây là đặc tả bổ sung, chưa phải kết quả nghiệm thu phần mềm.

### **SFS-GOV-ORG04 Báo cáo trang trùng lặp hoặc giả mạo**

**Nguồn** UC-ORG04 • FR-ORG-003 • SRS bảng UC-ORG04, khối B257 • arc42 §5. 1.12; §5. 2.2

**Mục tiêu theo SRS** Giúp hệ thống duy trì tính toàn vẹn bằng cách cho phép người dùng báo cáo các trang giả mạo, vi phạm.

**Actor chính theo SRS** Thành viên

**Actor hỗ trợ theo SRS** Quản trị viên (Hệ thống)

**Tiền điều kiện theo SRS** PRE-01: Đã đăng nhập.  
 PRE-02: Đang xem một trang doanh nghiệp.

**Sự kiện kích hoạt theo SRS** Thành viên bấm nút 'Báo cáo trang này'.

**Luồng chính theo SRS** 1\. Hệ thống hiển thị form chọn lý do báo cáo (Giả mạo, Trùng lặp, Spam, Vi phạm chính sách).  
 2\. Thành viên chọn lý do, nhập mô tả (nếu cần), và gửi báo cáo.  
 3\. Hệ thống lưu báo cáo và gửi thông báo tiếp nhận thành công.  
 4\. Hệ thống chuyển báo cáo vào hàng đợi của Quản trị viên Hệ thống xử lý.

**Luồng ngoại lệ theo SRS** E1 — Thành viên bỏ trống trường bắt buộc, hệ thống yêu cầu điền đầy đủ thông tin.

**Dữ liệu và ràng buộc theo SRS** Không cho phép một người dùng gửi quá 3 báo cáo cho cùng 1 trang trong 24h.

**Quy tắc nghiệp vụ theo SRS** BR-ORG-04: Việc báo cáo không làm trang bị khóa ngay, phải chờ con người hoặc AI rà soát.

**Hậu điều kiện thành công theo SRS** Báo cáo được ghi nhận vào hệ thống.

**Hậu điều kiện thất bại / hủy theo SRS** Báo cáo không được tạo.

**Interface đề xuất** POST /reports với targetType=company

**Đầu vào và đầu ra** TargetId, reason, description, operationId; trả reportId/PENDING.

**Transaction và trạng thái** GOV kiểm quota 3/người/page/24h nguyên tử; lưu report không khóa page.

**Cộng tác và side effect** ORG xác nhận target; admin xử lý qua GOV-X01; nội dung report không đưa công khai.

**Dependency trong flow** PostgreSQL gov; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** GOV chỉ dùng DB và owner interfaces đã mô tả; không có direct AI provider hoặc Redis cho GOV; report storage đi qua MED theo baseline, không truy Blob trực tiếp. AI auto-flag trong màn hình quản trị là capability có nguồn nhưng contract/owner adapter/trigger/failure policy TBD; không mặc định gửi nội dung thật ra LLM. Sau lưu Report/Case/Decision và audit, chỉ publish request enforcement/notification theo contract đã nêu; owner FE/ORG/IAM áp hành động có quyền. Decision saved chưa có nghĩa owner đã gỡ xong; giữ pending enforcement/ACK nếu asynchronous, không tự ghi DB owner.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-GOV-ORG04-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-GOV-ORG04-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-GOV-ORG04-AC03: Báo cáo thứ tư trong cửa sổ bị chặn; thiếu reason không lưu; tạo report không tự đổi page status.

**Điểm cần xác nhận** OI-08 OI-10

### **SFS-GOV-FE-17 Báo cáo bài viết**

**Nguồn** UC-FE-17 • FR-FE-018 • SRS bảng UC-FE-17, khối B463 • arc42 §5. 1.12; §6.5

**Mục tiêu theo SRS** Cho phép thành viên gửi báo cáo về bài viết có dấu hiệu vi phạm để quản trị viên hệ thống tiếp nhận và xem xét.

**Actor chính theo SRS** Thành viên

**Actor hỗ trợ theo SRS** Không có trong luồng gửi báo cáo. Quản trị viên tiếp nhận và xử lý báo cáo ở quy trình kiểm duyệt riêng.

**Tiền điều kiện theo SRS** PRE-01: Thành viên đã đăng nhập và tài khoản được phép gửi báo cáo.  
 PRE-02: Bài viết còn tồn tại và thành viên có quyền truy cập bài viết tại thời điểm gửi.

**Sự kiện kích hoạt theo SRS** Thành viên chọn Báo cáo bài viết trong menu thao tác của bài viết trên bảng tin hoặc trang chi tiết.

**Luồng chính theo SRS** 1\. Hệ thống xác định bài viết được chọn và kiểm tra quyền gửi báo cáo của thành viên.  
 2\. Hệ thống hiển thị biểu mẫu với các lý do báo cáo và ô mô tả bổ sung.  
 3\. Thành viên chọn lý do phù hợp, nhập mô tả nếu cần và chọn Gửi báo cáo.  
 4\. Hệ thống kiểm tra lý do, nội dung nhập, tình trạng bài viết và báo cáo đang chờ của thành viên đối với bài viết đó.  
 5\. Hệ thống tạo báo cáo với mã duy nhất, người báo cáo, bài viết, lý do, mô tả, thời điểm và trạng thái Chờ xử lý; đưa vào danh sách xử lý của quản trị viên.  
 6\. Hệ thống thông báo đã tiếp nhận báo cáo và đưa thành viên trở lại màn hình đang xem.

**Luồng thay thế theo SRS** A1 — Tại bước 3, chọn lý do Khác: thành viên phải nhập mô tả cụ thể trước khi gửi.  
 A2 — Tại bước 4, đã có báo cáo đang chờ của cùng thành viên đối với bài viết: hiển thị thông báo đã tiếp nhận, không tạo báo cáo trùng.  
 A3 — Thành viên đóng biểu mẫu hoặc chọn Hủy trước khi gửi: kết thúc, không tạo báo cáo.

**Luồng ngoại lệ theo SRS** E1 — Chưa chọn lý do, lý do không hợp lệ hoặc mô tả vượt giới hạn: chỉ rõ lỗi và cho phép sửa.  
 E2 — Bài viết đã bị xóa/gỡ, mất quyền truy cập hoặc tài khoản không còn được phép báo cáo: từ chối tạo báo cáo, hiển thị trạng thái phù hợp.  
 E3 — Không lưu được báo cáo: thông báo lỗi, không báo thành công. Nếu mất kết nối khiến kết quả chưa rõ, kiểm tra báo cáo đã tiếp nhận trước khi gửi lại.

**Dữ liệu và ràng buộc theo SRS** Dữ liệu gồm mã báo cáo, mã bài viết, mã người báo cáo, lý do, mô tả, thời điểm và trạng thái. Danh mục lý do gồm spam, lừa đảo/giả mạo, quấy rối, nội dung không phù hợp và Khác theo cấu hình. Mô tả là tùy chọn, trừ lý do Khác; giới hạn độ dài theo cấu hình. Danh tính người báo cáo không hiển thị công khai hoặc cung cấp cho tác giả bài viết.

**Quy tắc nghiệp vụ theo SRS** BR-FE-17: Mỗi thành viên có tối đa một báo cáo đang chờ xử lý đối với cùng bài viết. Gửi báo cáo không tự động xóa bài, chặn tác giả hoặc kết luận bài viết vi phạm. Chỉ người được cấp quyền kiểm duyệt được xem hồ sơ báo cáo và quyết định xử lý; bài viết bị sửa hoặc xóa sau đó không làm mất báo cáo đã tiếp nhận.

**Hậu điều kiện thành công theo SRS** Báo cáo được lưu ở trạng thái Chờ xử lý và có thể được quản trị viên có quyền tiếp nhận. Thành viên nhận được xác nhận đã gửi.

**Hậu điều kiện thất bại / hủy theo SRS** Không tạo báo cáo mới khi hủy hoặc dữ liệu không hợp lệ. Nội dung và trạng thái hiển thị bài viết không bị thay đổi bởi thao tác thất bại.

**Quan hệ use-case theo SRS** Không có quan hệ include hoặc extend bắt buộc. Đây là thao tác độc lập từ menu bài viết; xem bài và đăng nhập là tiền điều kiện. Xử lý báo cáo thuộc quy trình kiểm duyệt tiếp theo.

**Interface đề xuất** POST /reports với targetType=post

**Đầu vào và đầu ra** PostId, reason, description, operationId; trả reportId/PENDING.

**Transaction và trạng thái** GOV unique pending/reporter/post; ghi evidence reference và case bền vững; source edit/delete không xóa case.

**Cộng tác và side effect** FE xác nhận quyền xem hiện tại; GOV-X01 xử lý riêng; MED hỗ trợ evidence nếu policy cho phép.

**Dependency trong flow** PostgreSQL gov; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** GOV chỉ dùng DB và owner interfaces đã mô tả; không có direct AI provider hoặc Redis cho GOV; report storage đi qua MED theo baseline, không truy Blob trực tiếp. AI auto-flag trong màn hình quản trị là capability có nguồn nhưng contract/owner adapter/trigger/failure policy TBD; không mặc định gửi nội dung thật ra LLM. Sau lưu Report/Case/Decision và audit, chỉ publish request enforcement/notification theo contract đã nêu; owner FE/ORG/IAM áp hành động có quyền. Decision saved chưa có nghĩa owner đã gỡ xong; giữ pending enforcement/ACK nếu asynchronous, không tự ghi DB owner.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

**Acceptance criteria đề xuất** SFS-GOV-FE-17-AC01: Khi tiền điều kiện và dữ liệu hợp lệ, thực hiện luồng chính thì đạt hậu điều kiện thành công nêu trên. SFS-GOV-FE-17-AC02: Với từng ngoại lệ SRS, kiểm đúng kết quả thất bại hoặc trạng thái thực đã được đối soát; không báo thành công giả. SFS-GOV-FE-17-AC03: Reason Khác thiếu mô tả bị chặn; retry trả report cũ; tác giả không biết reporter; gửi report không xóa bài.

**Điểm cần xác nhận** OI-08 OI-10

### **GOV-X01 Xét duyệt báo cáo và thực thi quyết định**

**Nguồn và trạng thái** Đề xuất để review; ACT-05; UC-FE17, UC-ORG04; arc42 §5. 1.12

**Actor và quyền** Quản trị viên được cấp quyền kiểm duyệt

**Đầu vào và trigger** CaseId, decision/reason, expectedVersion và evidence references.

**Luồng chính đề xuất** 1\. Kiểm quyền reviewer, tải report/evidence giới hạn purpose. 2\. Reviewer đối chiếu policyVersion, chọn bỏ qua hoặc đề xuất hành động trong catalogue được duyệt. 3\. Lưu decision immutable, audit và action PENDING cùng outbox. 4\. Owner IAM/FE/ORG nhận actionId idempotent và kiểm quyền lệnh; thực thi trạng thái của mình. 5\. GOV chỉ chuyển action APPLIED sau ACK; lỗi giữ FAILED/PENDING để đối soát.

**Quy tắc và tiền điều kiện** Report không tự kết luận vi phạm. GOV không trực tiếp đổi DB owner; xác minh công ty vẫn ORG-11. Danh mục sanctions, appeals và quyền reviewer chưa đầy đủ.

**Dữ liệu và transaction** ModerationCase, Decision, EnforcementAction, Audit; decision và execution state riêng; không sửa đè quyết định trước.

**Interface và đầu ra** GET /admin/reports; POST /admin/reports/{id}/decisions; owner ExecuteModerationAction RPC/event.

**Cộng tác** FE gỡ bài; IAM khóa tài khoản; ORG hành động page theo policy; MED evidence; NOT chỉ gửi kết quả được duyệt.

**Ngoại lệ và phục hồi** Owner timeout query actionId; không báo đã gỡ khi chưa ACK; evidence thiếu không phê duyệt theo suy đoán.

**Hậu điều kiện** Quyết định có lịch sử và trạng thái thực thi chính xác.

**Acceptance criteria GOV-X01-AC01** Hai reviewer một version chỉ một thắng; owner nhận lặp không áp hai lần; không lộ reporter cho tác giả; owner lỗi vẫn có decision pending.

**Điểm cần xác nhận** OI-08 OI-10

**Dependency trong flow** PostgreSQL gov; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** GOV chỉ dùng DB và owner interfaces đã mô tả; không có direct AI provider hoặc Redis cho GOV; report storage đi qua MED theo baseline, không truy Blob trực tiếp. AI auto-flag trong màn hình quản trị là capability có nguồn nhưng contract/owner adapter/trigger/failure policy TBD; không mặc định gửi nội dung thật ra LLM. Sau lưu Report/Case/Decision và audit, chỉ publish request enforcement/notification theo contract đã nêu; owner FE/ORG/IAM áp hành động có quyền. Decision saved chưa có nghĩa owner đã gỡ xong; giữ pending enforcement/ACK nếu asynchronous, không tự ghi DB owner.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

### **GOV-X02 Kiểm tra nội dung trước khi xuất bản**

**Nguồn và trạng thái** Đề xuất để review; UC-FE04/13, UC-PRO03; arc42 §5.7

**Actor và quyền** FE hoặc PRO qua workload identity

**Đầu vào và trigger** Content hash/text hoặc media inspection reference, purpose, actor và policyVersion.

**Luồng chính đề xuất** 1\. Xác thực caller và purpose; lấy bộ rule được duyệt. 2\. Kiểm nội dung đầu vào hiện hành, trả ALLOW/DENY/UNAVAILABLE kèm mã lý do an toàn và hash. 3\. Caller chỉ dùng verdict cho chính payload/version đó; khi sửa phải kiểm lại.

**Quy tắc và tiền điều kiện** Không mặc định mọi nội dung ALLOW khi engine lỗi. Bộ rule và ngưỡng không tự bịa; malware scan MED không thay kiểm duyệt nghiệp vụ.

**Dữ liệu và transaction** ContentRuleVersion và audit metadata; không tạo Post hoặc tự sửa Profile.

**Interface và đầu ra** RPC CheckContent; output decision, policyVersion, contentHash, reasonCodes.

**Cộng tác** MED cung cấp file scan facts; FE/PRO quyết định transaction xuất bản.

**Ngoại lệ và phục hồi** Timeout/không đủ rule trả UNAVAILABLE; FE04 từ chối an toàn và giữ draft.

**Hậu điều kiện** Caller nhận verdict ràng buộc nội dung và policy, chưa phải quyết định publish.

**Acceptance criteria GOV-X02-AC01** Payload hash đổi không tái dùng verdict; GOV outage không publish; không log nguyên CV hoặc chat.

**Điểm cần xác nhận** OI-08 OI-10

**Dependency trong flow** PostgreSQL gov; OTel Collector (telemetry best effort). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** GOV chỉ dùng DB và owner interfaces đã mô tả; không có direct AI provider hoặc Redis cho GOV; report storage đi qua MED theo baseline, không truy Blob trực tiếp. AI auto-flag trong màn hình quản trị là capability có nguồn nhưng contract/owner adapter/trigger/failure policy TBD; không mặc định gửi nội dung thật ra LLM.

**Pattern và transaction boundary** P-DB, P-ENTRY — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

### **GOV-X03 Tổng hợp và xuất báo cáo quản trị**

**Nguồn và trạng thái** Đề xuất để review; ACT-05; arc42 AS-09 và OI-08

**Actor và quyền** Quản trị viên có quyền chỉ số hoặc export cụ thể

**Đầu vào và trigger** MetricId được duyệt, phạm vi, thời gian, format và operationId.

**Luồng chính đề xuất** 1\. Consumer nhận events tối thiểu và cập nhật KPI projection với inbox trong transaction. 2\. Query kiểm scope/metric catalogue, trả số liệu cùng watermark và định nghĩa chỉ số. 3\. Export tạo job riêng, tính trên cutoff xác định, lưu file private và cấp quyền tải lại.

**Quy tắc và tiền điều kiện** Chưa có KPI catalogue/format được duyệt thì không coi mọi metric là chức năng đã xác nhận. Quyền export không tự cấp quyền xem CV/evidence.

**Dữ liệu và transaction** KPIProjection, ProcessedEvent, ExportJob; eventual consistency, không sửa Job/Application.

**Interface và đầu ra** GET /admin/metrics; POST /admin/exports; GET /admin/exports/{id} (đề xuất).

**Cộng tác** REC/ORG/IAM events; MED giữ export có purpose; worker riêng khỏi moderation.

**Ngoại lệ và phục hồi** Event gap phải rebuild/đối soát; job lỗi không phát link file chưa hoàn tất; không ảnh hưởng login/submit.

**Hậu điều kiện** Số liệu có định nghĩa, watermark và phạm vi quyền; export có trạng thái thật.

**Acceptance criteria GOV-X03-AC01** Event duplicate không tăng KPI hai lần; export ngoài scope bị từ chối; chưa có metric được duyệt không trả con số giả.

**Điểm cần xác nhận** OI-08 OI-10

**Dependency trong flow** PostgreSQL gov; OTel Collector (telemetry best effort); RabbitMQ (nhánh publish/consume sau commit). Microservice nội bộ được nêu riêng ở phần Cộng tác; không tính provider của callee thành provider trực tiếp của caller.

**Vị trí và điều kiện tương tác** GOV chỉ dùng DB và owner interfaces đã mô tả; không có direct AI provider hoặc Redis cho GOV; report storage đi qua MED theo baseline, không truy Blob trực tiếp. AI auto-flag trong màn hình quản trị là capability có nguồn nhưng contract/owner adapter/trigger/failure policy TBD; không mặc định gửi nội dung thật ra LLM. Nhánh nhận facts thống kê dùng inbox và projection PostgreSQL GOV rồi ACK; query dashboard không gọi broker hoặc external analytics. Xuất PDF/XLSX theo UC-ADM-09: PDFBox/POI SXSSF tại GOV worker, artifact qua MED; contract CT-GOV/CT-MED quy định operation và quyền tải. Không gọi Blob trực tiếp.

**Pattern và transaction boundary** P-DB, P-ENTRY, P-OUT — §2.5 quy định I/O, sync/async, transaction, timeout/retry, duplicate handling, bảo mật và observability cho đúng nhánh trên. Nghiệm thu AC-C01–08 và AC riêng của flow; budget/schema chưa chốt giữ TBD.

# **16 Workflow xuyên service và kế hoạch tích hợp**

### **16.1 Đăng ký xác minh và hoàn tất hồ sơ**

Owner điều phối là IAM. Luồng gồm UC-A01, A08, A07 và A09; PRO lưu dữ liệu hồ sơ, MED xử lý ảnh tùy chọn, NOT vận chuyển email. IAM ghi provisioning operation, lấy subject từ IdP, lưu account mapping và restricted session. Chấp thuận Terms và verified email là các guard độc lập với onboarding. PRO xác nhận dữ liệu bắt buộc đã commit rồi IAM mới gỡ hạn chế; chọn vai trò tuyển dụng không tạo membership doanh nghiệp.

IAM không báo tài khoản sẵn sàng chỉ vì NOT nhận yêu cầu gửi thư. Nếu PRO lỗi sau IdP tạo user, operation vẫn chờ hoàn tất; retry dùng cùng định danh. Nếu IdP timeout, IAM tra subject/operation trước tạo lại. Email provider chỉ xác nhận vận chuyển; IAM consume challenge để xác minh email.

AC-E2E01: Cho IdP thành công, PRO timeout và NOT gửi chậm; tài khoản vẫn restricted, không tạo trùng khi thử lại. Sau OTP và onboarding hợp lệ, đúng một account/profile được dùng; chưa có quyền quản trị công ty.

### **16.2 Tải CV và nộp hồ sơ**

MED-X01 chuẩn bị file READY; PRO14 lưu primary nếu người dùng muốn. REC JA03 bắt đầu bằng lựa chọn một CV qua JA04; CV tải riêng cho đơn không thay primary. REC lấy facts/quyền và MED-X02 reserve usage trước transaction. Trong transaction REC khóa Job, kiểm trạng thái, deadline, questionSetVersion và unique candidate/job, lưu Application, AnswerSnapshot, ApplicationCVReference và outbox.

Sau commit REC trả applicationId; event xác nhận usage MED và tạo NOT delivery. AI chạy sàng lọc riêng khi criteria hợp lệ. Nếu operation REC đã ABORTED và commit muộn bị fence, release reservation; nếu chưa rõ, MED hỏi trạng thái operation của REC và giữ reservation. NOT\_FOUND không chứng minh không thể commit về sau. Không dùng TTL đơn thuần để xóa file. Deadline eligibility được định nghĩa tại điểm kiểm local có khóa; OI-06 phải chốt trường hợp transaction vượt deadline trước commit để test và timeout transaction nhất quán.

AC-E2E02: Tắt broker ngay sau commit và làm mất response; retry vẫn cùng applicationId, đơn không mất và CV không bị cleanup. Đóng Job đồng thời chỉ nhận đơn nếu phép kiểm có khóa cho phép trước thao tác đóng theo thứ tự nghiệp vụ đã duyệt. Khi đổi primary về file khác, recruiter vẫn nhận bản CV của đơn đã nộp.

### **16.3 Gửi và duyệt xác minh doanh nghiệp**

ORG06 kiểm page và quyền, MED giữ evidence private, ORG lưu tối đa một pending request. Người gửi nhìn thấy Chờ xét duyệt, không phải Đã xác minh. ORG11 kiểm quyền reviewer, mở evidence qua MED-X03 rồi xác nhận decision. ORG transaction lưu request terminal state, verified flag, reviewer, timestamp, audit và outbox.

NOT chỉ nhận quyết định và lý do gửi được cho người yêu cầu; internal note giữ trong ORG. Hai reviewer cùng quyết định cạnh tranh trên expectedVersion; quyết định đã lưu không bị sửa đè. MED không tải được evidence thì chưa ra quyết định dựa trên hồ sơ chưa kiểm tra. Số lần gửi lại hồ sơ và retention evidence còn OI-10, không tự thêm giới hạn.

AC-E2E03: Hai reviewer approve/reject cùng version chỉ một người thắng; database không có request approved nhưng page chưa verified. NOT lỗi vẫn giữ kết quả đã commit và gửi lại được; admin không được cấp quyền không xem evidence.

### **16.4 Xuất bản đọc bảng tin và thu hồi quyền**

FE01/03 kiểm body qua GOV-X02, file qua MED-X01/02 và audience qua policy PRO/NET. FE ghi Post cùng outbox; worker dựng candidate feed. Khi đọc FE06/07, mọi candidate phải được hydrate và kiểm block, author state, audience, page state nếu có. Cache xếp hạng hoặc sự kiện chưa đồng bộ không thay thế quyền owner.

Repost chỉ giữ sourcePostId; người xem phải đủ quyền cả wrapper lẫn bài gốc. FE05 chặn đọc bài đã xóa ở owner, sau đó projection/usage cleanup theo event. SavedPost giữ placeholder không lộ body hoặc metadata bị hạn chế. Unfollow từ bài đi NET, không tạo một FollowEdge khác trong FE.

AC-E2E04: Giữ cache feed cũ rồi đổi bài từ public sang self hoặc chặn người xem; request mới không nhận nội dung cũ. Repost public không mở nội dung private. Thông báo cũ khi bấm vào chỉ nhận unavailable sau bài bị xóa.

### **16.5 Nhắn tin tuyển dụng và chuyển từ bot sang người thật**

Với UC-JA11, MSG lấy contact context từ REC và quyền đại diện từ ORG; NET block guard vẫn áp dụng. MSG02 lưu message và outbox trước ACK. RecruitingMessageSent cập nhật ContactHistory tại REC qua consumer idempotent; không ghi “đã liên hệ” khi người quản trị mới mở form soạn tin.

Với UC-AI10, MSG lưu transcript và gửi tác vụ AI cùng modeVersion. AI trả BotReplyProposed; MSG là điểm commit cuối và chỉ chấp nhận khi mode/knowledge policy còn hợp lệ. Handoff UC-AI11 chuyển mode sang HANDOFF\_PENDING và tăng version trước khi gọi tóm tắt hoặc NOT. Claim UC-AI12 dùng compare-and-set; khi trả về bot phải tăng version lần nữa, không chấp nhận output của phiên bot cũ.

AC-E2E05: AI đang sinh câu trả lời thì người dùng yêu cầu hỗ trợ; output cũ bị từ chối, kể cả sau return-to-bot. Hai admin claim chỉ một thắng. MSG commit lúc REC ngừng hoạt động vẫn phục hồi đúng một ContactHistory. Không admin online vẫn giữ yêu cầu hỗ trợ chờ.

### **16.6 Lifecycle xóa và phục hồi**

IAM điều phối account lifecycle; ORG điều phối company lifecycle. Trước khi đóng, phải bảo vệ last-admin, trạng thái tuyển dụng và các guard được SRS xác nhận. Saga ghi bước/policyVersion, đặt fence, thu hồi quyền truy cập và yêu cầu owners ẩn tài nguyên. Trạng thái hoàn tất chỉ được trả khi các bước bắt buộc có ACK; không đồng nhất publish event với hoàn tất toàn hệ thống.

Retention policy quyết định khi nào xóa dữ liệu của từng purpose. MED-X04 kiểm usage/hold và không xóa CV còn được đơn giữ hợp lệ. SRCH/AI loại projection/embedding; restore backup phải áp deletion ledger trước mở truy cập. Khôi phục account trong thời hạn SRS không có nghĩa đảo ngược mọi thao tác xóa đã được cho phép. Điều kiện nợ phí/quảng cáo ngoài scope vẫn là OI-04; không thêm service billing để lấp chỗ trống.

AC-E2E06: Làm một consumer lifecycle lỗi, operation còn pending và retry được; account đã revoke không truy cập bằng token cũ. Restore không làm dữ liệu đã bị xóa hợp lệ xuất hiện lại. Người cuối cùng quản trị page không được đóng account trước chuyển quyền hợp lệ.

### **16.7 Triển khai từng service trước khi nối thật**

Đầu tiên chọn một workflow có đủ nghiệp vụ để thiết kế schema, contract và handler. Dependency được khai báo thành port với stub cho allow, deny, timeout, stale version và kết quả chưa rõ. Không viết stub luôn allow rồi coi authorization đã hoàn thành. Unit/integration test local bảo vệ transaction và constraint; contract test chốt request/response/event trước khi thay stub bằng gRPC hoặc RabbitMQ thật.

Tiếp theo tích hợp lần lượt các hành trình trên staging theo arc42 §7: identity/profile/media, organization/recruitment, messaging/social, search/notification/AI và lifecycle. Không cần đợi toàn bộ một service hoàn thành mới tích hợp một workflow. Mỗi service có image/migration/deployment riêng; worker có thể scale riêng trong cùng ownership. NFR và diễn tập sự cố theo arc42 §10 là gate trước production; tài liệu này chưa tạo cluster hoặc mã ứng dụng.

# **17 Điểm cần xác nhận và quản lý thay đổi**

Các OI-01 đến OI-14 dưới đây được kế thừa từ arc42. SFS bổ sung những câu hỏi ảnh hưởng trực tiếp tới code, không tự đánh dấu chúng đã được giải quyết.

### **17.1 Điểm bổ sung riêng cho đặc tả chức năng**

SFS-OI-01 — REC, PO và QA cần chốt schema tạo Job, required fields, salary/currency, quyền duyệt/xuất bản, transition từ paused và đồ thị stage ứng tuyển. SRS liệt kê stage trong dropdown nhưng chưa quy định mọi cạnh chuyển. Chỉ triển khai transition được xác nhận; bổ sung AC cho cạnh bị cấm. Cần chốt deadline tại admission check có khóa hay commit để xử lý ranh giới thời gian. UC-JA10 ghi hậu điều kiện lỗi là không có người phụ trách, chưa rõ khi đã có phân công trước đó; SFS đề xuất giữ phân công cũ khi update thất bại, cần PO xác nhận.

SFS-OI-02 — IAM, PO và Security cần chốt cách xử lý OAuth cùng email với local account, proof liên kết tài khoản, TTL/proof consumption và nghĩa “gửi cảnh báo trước thay email” tại A12. Không tự nối hai account chỉ vì provider trả cùng email. A07 có ví dụ quota, không coi ví dụ là policy bắt buộc.

SFS-OI-03 — MED và owners cần chốt byte convention MB, limit attachment MSG/evidence ORG, số lượng file, độ dài video ngắn, định dạng scan và chính sách giữ upload bỏ dở. Chưa có giới hạn thì chưa bật purpose đó với dữ liệu thật; không dùng 5MB CV cho mọi loại file.

SFS-OI-04 — NET, MSG, PRO, FE và PO cần chốt block member/page, quyền xem lịch sử khi block, read receipt default, cửa sổ edit/recall, tự unarchive khi có tin mới, hiệu lực privacy với tab/stream đang mở. Unfollow từ bài phải tương thích FE14: bài tác giả không được quay lại chỉ vì còn connection nếu người dùng đã chủ động unfollow.

SFS-OI-05 — GOV/NOT, PO và Security cần chốt action catalogue, metric definitions, notification types/channels, mandatory security messages, support/catalogue workflows và quyền export. Actor-level evidence chưa đủ để tạo hàng loạt endpoint CRUD quản trị. Chưa có nghiệp vụ cụ thể thì giữ capability TBD.

SFS-OI-06 — PRO/AI/REC và PO cần chốt draft export, lưu CV mới, quyền giữ bản gốc, giữ CV sau rút đơn, đồng ý xử lý AI và mục đích feedback. Tạo draft không cấp phép dùng CV để huấn luyện. “Không phù hợp” do AI là phân loại, không phải trạng thái bị từ chối của REC.

SFS-OI-07 — Các owner và QA cần chốt schema event/RPC với field required, enum và version. Contract Spec chốt FileReady/FileRejected và BotReplyProposed; các alias cũ chỉ qua adapter có kiểm soát. Owner còn phải hiện thực dictionary/schema máy đọc được và routing binding duy nhất. Không gửi cả hai tên như hai sự kiện nghiệp vụ độc lập.

### **17.2 Điều kiện chuyển workflow sang sẵn sàng lập trình**

Workflow có owner được phân công, FR/UC đã trace, guard và trạng thái được duyệt, payload có kiểu/required/enum, transaction và unique constraint rõ, dependency contract có stub lỗi, acceptance criteria có expected result. OI ảnh hưởng tới workflow phải được đóng hoặc feature tương ứng được giữ tắt. Với phần đủ bằng chứng, developer có thể triển khai và kiểm thử ngay theo hợp đồng đề xuất đã được team chốt; không cần đợi các OI không liên quan.

Khi SRS thay đổi, cập nhật provenance và workflow-design.tsv hoặc supplements.py, review các service hỗ trợ, contract và AC liên quan rồi build lại Word/Markdown. Không chỉ sửa bản Word mà bỏ nguồn. Thay boundary phải qua ADR và cập nhật primary owner trong traceability trước khi đổi SFS.

### **17.3 Danh sách Open Issue kế thừa**

OI-01 CV và phiên bản. Căn cứ: S1 UC-PRO-14 chỉ một CV/ghi đè không khôi phục; UC-AI05 lưu mới và giữ gốc; hình SRS cũ có danh sách/default CV. Phương án hiện tại: Tạm giữ một primary và AI draft/usage riêng AS-02; chốt cách tải bản nháp, lịch sử và xóa. Trách nhiệm: PO \+ Profile \+ AI; trước schema CV.

OI-02 Mã FR và cấu trúc SRS. Căn cứ: UC-ORG04 dùng FR-ORG-003 giống slug; ORG-06/11 chưa có FR; FR-FE-006/018 và các số không liên tục. Phương án hiện tại: Trace theo UC \+ tên, không tự gán FR mới; kiểm lại danh mục FR gốc và mục lục. Trách nhiệm: Chủ SRS; trước baseline requirement.

OI-03 Quyền hiển thị khác giữa các nguồn. Căn cứ: SRS PRO11: public/kết nối/ẩn; page vinh: recruiter/mọi thành viên/ẩn. PRO15 có recruiter-only. FE02 còn nhóm Tùy chỉnh dù groups ngoài scope. Phương án hiện tại: Ưu tiên policy SRS; tách field privacy và job-seeking privacy; ẩn custom groups. Chốt guest access, độ tức thời khi quyền đổi và tab đã tải. Trách nhiệm: PO \+ Security; trước API profile/feed.

OI-04 Nợ phí quảng cáo ngoài phạm vi. Căn cứ: A13 và ORG10 còn điều kiện nợ phí/quảng cáo dù SRS loại ví/payment và không đặc tả ads. Phương án hiện tại: Không thêm Billing/Ads; yêu cầu bỏ hoặc thay điều kiện này trong SRS. Trách nhiệm: PO; trước lifecycle.

OI-05 Vô hiệu hóa trang. Căn cứ: ORG10 nhắc admin duyệt hoặc tự động; chưa rõ trạng thái job, bài, liên kết nhân viên. Phương án hiện tại: Saga có guard và fence AS-04; giữ tên nghề nghiệp, ẩn logo theo PRO09; chốt transition và actor duyệt. Trách nhiệm: PO \+ Organization \+ Recruitment.

OI-06 Tạo tin rút đơn và nộp lại. Căn cứ: Hình SRS có đăng tuyển/rút hồ sơ; JA02 bắt đầu khi tin đã có; JA03 chỉ một đơn/tin; JA08 nhắc đơn đã rút. Phương án hiện tại: Create draft AS-03; giữ hook withdraw nhưng không chốt thời hạn, quyền xóa hay cho nộp lại. Trách nhiệm: PO \+ Recruitment; trước flow đầy đủ.

OI-07 Chặn và policy nhắn tin. Căn cứ: MSG/NET/FE dựa BlockEdge nhưng chưa có UC tạo/bỏ chặn; chưa rõ matrix direct/request/deny và thời hạn sửa/thu hồi. Phương án hiện tại: NET sở hữu block; MSG policy mặc định an toàn. Chốt semantics lịch sử, file và mute trước triển khai. Trách nhiệm: PO \+ Network \+ Messaging.

OI-08 Admin Notification và Reporting. Căn cứ: ACT-05 nêu catalog/config/support; vu có KPI/export; SRS hiện hành đã có UC-ADM-01–09; catalog/config/support và một số định nghĩa KPI, quyền dữ liệu, automation vẫn thiếu. Phương án hiện tại: triển khai đúng các UC đã truy vết tại §18.2; không tự mở rộng capability chưa có yêu cầu. Trách nhiệm: PO \+ Governance \+ Notification.

OI-09 Auth và thông báo bảo mật. Căn cứ: A02 lockout quá5 lần; A10 ví dụ5 lần/3phút; A12 trước thay email nhưng luồng sau; OAuth bỏ Terms; SMS nhắc chưa nhất quán. Phương án hiện tại: Tham số cấu hình; lưu địa chỉ cũ và lệnh thông báo trong transaction; không bỏ Terms. Chốt provider, TTL, cooldown, kênh và ordering. Trách nhiệm: Identity \+ PO \+ Security.

OI-10 Retention và AI data governance. Căn cứ: A13 30 ngày; ORG10 tối thiểu30; chưa có retention application/chat/evidence/audit/backup, vị trí xử lý CV và nguồn AI. Phương án hiện tại: Không hứa xóa vĩnh viễn/tuân thủ pháp lý cụ thể; lập retention matrix, policy restore, consent/provider và hạn dùng dữ liệu. Trách nhiệm: PO \+ Security \+ Operations; trước dữ liệu thật.

OI-11 Actor và hình cũ. Căn cứ: ACT-04 thay recruiter riêng; JOB07/JA05 ghi Hệ thống bên ngoài; 4/7 hình SRS là quản lý sách/nhân viên/thanh toán. Phương án hiện tại: Checks nằm REC; dùng actor catalogue mới; giữ bất đồng dưới dạng lỗi tài liệu, không tạo domain sách/lương. Trách nhiệm: Chủ SRS; trước review diagram.

OI-12 Phạm vi tìm kiếm toàn cục. Căn cứ: Ảnh service nêu người/công ty/nội dung; SRS đặc tả rõ tìm job, tổ chức, kết nối cá nhân, tin nhắn. Phương án hiện tại: Chỉ mở endpoint có bằng chứng; profile/post search toàn cục cần chốt trước index dữ liệu cá nhân. Trách nhiệm: PO \+ Search \+ Privacy.

OI-13 AI criteria và chức năng phụ. Căn cứ: AI07 dùng default criteria dù AI06 cần must-have; chưa có quality threshold/model; endorsement, profile view mode thiếu UC chi tiết. Phương án hiện tại: Không tự đặt tiêu chí tuyển; lưu version/evidence, chốt fallback, fairness/evaluation và quy tắc endorsement trước release. Trách nhiệm: PO \+ AI \+ Profile.

OI-14 Stack tải và vận hành. Căn cứ: Không thấy framework, DB/broker product, cloud, concurrent users, SLA, budget hoặc tên owner service. Phương án hiện tại: Baseline công nghệ 2.1 trong arc42 §4.4/7.9 và ADR-16–21 đã chọn stack, packaging, frontend, Azure reference, AI regional, vùng và ngân sách thiết kế. Phần còn mở là lockfile/compatibility thực tế, quota, tải đo, SLA được duyệt và cá nhân owner. Benchmark AS-QA, kiểm licence/support và review vận hành trước production. Trách nhiệm: Tech Lead \+ Operations \+ PO.

### **17.4 Đối chiếu nguồn và integration TBD ngày 14 09 2026**

SRS được xuất read-only từ Google Docs đang mở, bản tham chiếu SRS\_2026-09-14\_reference.docx và SHA-256 trong sources/source-update-review.json. Đối chiếu đủ 110 bảng UC theo nội dung bỏ whitespace: A07 xác nhận OTP 6 chữ số; ORG-06 đổi tên thành Gửi yêu cầu xác minh trang doanh nghiệp. Các phần luồng nguồn trong SFS đã đồng bộ; không sửa tài liệu SRS gốc.

SRS §3.3.10.1–3 mô tả danh sách/tìm kiếm/chi tiết tài khoản cho admin. SRS hiện hành đã có UC-ADM-01–03 và FR-ADM-001–003; contract dữ liệu quản trị được tách trong Cross-Service Contract Specification, nhóm CT-GOV/CT-IAM. GOV tổng hợp qua owner API/projection được phép, IAM quyết định trạng thái account; không đưa email/phone/lịch sử riêng tư vào index OpenSearch công khai. Pagination/filter/count phải lọc quyền; owner timeout trả thiếu dữ liệu có trạng thái hoặc lỗi, không diễn giải thành account không tồn tại. Schema đọc danh sách và quyền xem lịch sử còn TBD, không tự đặt endpoint hoặc event mới.

SRS §3.3.10.4–5 yêu cầu lý do khóa tối đa 500 ký tự, cập nhật trạng thái, ghi log và thông báo; mở khóa tương tự. Bổ sung vào GOV-X01: khi target là account, GOV lưu decision/audit rồi gửi owner IAM bằng contract enforcement cần chốt; IAM mới áp lifecycle fence và Keycloak theo P-IDP. GOV không dùng Keycloak Admin API trực tiếp. Mất ACK phải truy operation trước retry; không báo đã khóa/mở chỉ từ event published. Mở khóa không phục hồi session cũ bị revoke; quy tắc cấp session mới theo IAM. Quyền platform admin không tương đương quyền page. Flow chọn/Hủy không mutation và không provider interaction. Điều phối sync hay async, state machine khóa và thời hạn còn TBD cần IAM/GOV/PO chốt, không đóng OI-08.

SRS §3.3.10.6–7 nhắc AI gắn cờ và xử lý tự động; admin có thể xử lý không qua AI. GOV-X01/X02 phải giữ hai nhánh rõ: human review dùng owner facts/evidence, quyết định+audit local rồi enforcement; AI automation chỉ bật sau xác nhận adapter owner, tiêu chí/confidence, phạm vi post/job (mô tả và dropdown còn khác nhau), input consent, timeout và human escalation. Chưa đủ bằng chứng đưa AI/LLM Provider vào direct dependency của GOV. Timeout kiểm duyệt tự động không được gắn nhãn đã duyệt; quyết định fail-open/fail-closed cho từng loại nội dung còn TBD, giữ nội dung chưa được công bố nếu flow publish đang đòi verdict bắt buộc.

SRS §3.3.10.8–9 bổ sung nguồn cho GOV-X03: dashboard theo kỳ; export PDF/XLSX theo filter hiện tại. Đọc projection GOV với asOf/watermark, không query mọi DB; lỗi projection phải báo dữ liệu thiếu/chậm. Tác vụ xuất phải giữ filter, principal, scope, watermark và trạng thái trước công việc dài; kiểm quyền lại trước giao file. Nếu xuất sync đủ nhỏ thì không cần queue/saga; nếu async cần outbox/inbox và operationId, lựa chọn còn TBD theo tải. Theo arc42 §4.4.6, GOV report worker dùng PDFBox và Apache POI SXSSF, lưu artifact qua MED; GOV không gọi Blob trực tiếp. Operation lưu filter, scope và watermark; download kiểm quyền lại. Retry cùng request không được tăng số “lượt xử lý vi phạm từ lần xuất gần nhất” lần hai; thời điểm reset metric khi tạo file hay tải thành công, công thức tỷ lệ ứng tuyển thành công và transaction marker còn TBD. Không xuất nội dung riêng tư ngoài bộ số liệu được phép.

SFS-INT-TBD01 — IAM/Security cấu hình realm/issuer/JWKS của Keycloak đã chọn, kiểm rotation, OAuth federation cụ thể và proof change/reauth. SFS-INT-TBD02 — NOT/Platform chốt Email Provider contract, timeout/status/idempotency/callback; ACS Email đã được chọn theo arc42; semantics delivery/status/callback phải kiểm thử, không đảm bảo exactly-once. SFS-INT-TBD03 — AI/PO/Security kiểm chứng model/regional deployment đã chọn tại arc42 §4.4.6, thuật toán từng flow, chất lượng tiếng Việt, consent và retention; không ghi lại model/region là chưa chọn. SFS-INT-TBD04 — MED/Platform chốt storage versioning, upload grant, scan transport/deadline và retention fence. SFS-INT-TBD05 — ORG/AI/Security chốt URL adapter, redirect/IP filtering và failure policy. SFS-INT-TBD06 — Owners/Platform chốt numeric timeout/retry/TTL/concurrency từ NFR; chỉ một tầng điều phối retry tránh nhân số lần gọi. SFS-INT-TBD07 — GOV/IAM/PO chốt admin enforcement/AI moderation/export contracts nêu trên. Các mục này không phải requirement mới đã được duyệt.

# **18 Ma trận truy vết**

Ma trận gốc dưới đây giữ 110 UC; §18.2 bổ sung 9 UC-ADM và nối yêu cầu → owner → SFS → contract → kiểm thử, tổng 119 UC hiện hành. Hỗ trợ chi tiết nằm ở phần cộng tác của từng workflow; bảng support cũ trong arc42 không có nghĩa mọi service được liệt kê đều phải được gọi ở mọi request. Workflow X có nguồn và OI riêng, không được tính vào 110 UC đã có.

### **18.1 Phạm vi review**

Ma trận gốc bao phủ 110 UC; delta 9 UC-ADM tại §18.2 bổ sung owner và đặc tả, không tính trùng các workflow X hỗ trợ. Các mâu thuẫn SRS được giữ nhãn nguồn và xử lý tạm bằng thiết kế/OI, không sửa ngầm requirement. Đủ 12 service có chương riêng. Coverage tài liệu không chứng minh phần mềm đã hoàn thành hoặc toàn bộ OI đã được đóng.

	

| 					UC 				 | 					Workflow 					và owner 				 | 					FR 					trong SRS 				 |
| :---- | :---- | :---- |
| 					UC-A01 				 | 					SFS-IAM-A01 				 | 					FR-AUTH-001 				 |
| 					UC-A02 				 | 					SFS-IAM-A02 				 | 					FR-AUTH-002 				 |
| 					UC-A03 				 | 					SFS-IAM-A03 				 | 					FR-AUTH-003 				 |
| 					UC-A04 				 | 					SFS-IAM-A04 				 | 					FR-AUTH-004 				 |
| 					UC-A05 				 | 					SFS-IAM-A05 				 | 					FR-AUTH-005 				 |
| 					UC-A06 				 | 					SFS-IAM-A06 				 | 					FR-AUTH-006 				 |
| 					UC-A07 				 | 					SFS-IAM-A07 				 | 					FR-AUTH-007 				 |
| 					UC-A08 				 | 					SFS-IAM-A08 				 | 					FR-AUTH-008 				 |
| 					UC-A09 				 | 					SFS-IAM-A09 				 | 					FR-AUTH-009 				 |
| 					UC-A10 				 | 					SFS-IAM-A10 				 | 					FR-AUTH-010 				 |
| 					UC-A11 				 | 					SFS-IAM-A11 				 | 					FR-AUTH-011 				 |
| 					UC-A12 				 | 					SFS-IAM-A12 				 | 					FR-AUTH-012 				 |
| 					UC-A13 				 | 					SFS-IAM-A13 				 | 					FR-AUTH-013 				 |
| 					UC-AI01 				 | 					SFS-AI-AI01 				 | 					FR-AI-001 				 |
| 					UC-AI02 				 | 					SFS-AI-AI02 				 | 					FR-AI-002 				 |
| 					UC-AI03 				 | 					SFS-AI-AI03 				 | 					FR-AI-003 				 |
| 					UC-AI04 				 | 					SFS-AI-AI04 				 | 					FR-AI-004 				 |
| 					UC-AI05 				 | 					SFS-PRO-AI05 				 | 					FR-AI-005 				 |
| 					UC-AI06 				 | 					SFS-REC-AI06 				 | 					FR-AI-006 				 |
| 					UC-AI07 				 | 					SFS-AI-AI07 				 | 					FR-AI-007 				 |
| 					UC-AI08 				 | 					SFS-REC-AI08 				 | 					FR-AI-008 				 |
| 					UC-AI09 				 | 					SFS-AI-AI09 				 | 					FR-AI-009 				 |
| 					UC-AI10 				 | 					SFS-AI-AI10 				 | 					FR-AI-010 				 |
| 					UC-AI11 				 | 					SFS-MSG-AI11 				 | 					FR-AI-011 				 |
| 					UC-AI12 				 | 					SFS-MSG-AI12 				 | 					FR-AI-012 				 |
| 					UC-ORG01 				 | 					SFS-ORG-ORG01 				 | 					FR-ORG-001, 					FR-ORG-003 				 |
| 					UC-ORG02 				 | 					SFS-NET-ORG02 				 | 					FR-ORG-007 				 |
| 					UC-ORG03 				 | 					SFS-PRO-ORG03 				 | 					FR-ORG-009 				 |
| 					UC-ORG04 				 | 					SFS-GOV-ORG04 				 | 					FR-ORG-003 				 |
| 					UC-ORG05 				 | 					SFS-ORG-ORG05 				 | 					FR-ORG-002 				 |
| 					UC-ORG-06 				 | 					SFS-ORG-ORG-06 				 | 					Chưa 					gán FR 				 |
| 					UC-ORG07 				 | 					SFS-ORG-ORG07 				 | 					FR-ORG-004, 					FR-ORG-005 				 |
| 					UC-ORG08 				 | 					SFS-ORG-ORG08 				 | 					FR-ORG-010 				 |
| 					UC-ORG09 				 | 					SFS-ORG-ORG09 				 | 					FR-ORG-011 				 |
| 					UC-ORG10 				 | 					SFS-ORG-ORG10 				 | 					FR-ORG-012 				 |
| 					UC-ORG-11 				 | 					SFS-ORG-ORG-11 				 | 					Chưa 					gán FR 				 |
| 					UC-PRO-01 				 | 					SFS-PRO-PRO-01 				 | 					FR-PRO-001 				 |
| 					UC-PRO-02 				 | 					SFS-PRO-PRO-02 				 | 					FR-PRO-002 				 |
| 					UC-PRO-03 				 | 					SFS-PRO-PRO-03 				 | 					FR-PRO-003 				 |
| 					UC-PRO-04 				 | 					SFS-PRO-PRO-04 				 | 					FR-PRO-004 				 |
| 					UC-PRO-05 				 | 					SFS-PRO-PRO-05 				 | 					FR-PRO-005 				 |
| 					UC-PRO-06 				 | 					SFS-PRO-PRO-06 				 | 					FR-PRO-006 				 |
| 					UC-PRO-07 				 | 					SFS-PRO-PRO-07 				 | 					FR-PRO-007 				 |
| 					UC-PRO-08 				 | 					SFS-PRO-PRO-08 				 | 					FR-PRO-008 				 |
| 					UC-PRO-09 				 | 					SFS-PRO-PRO-09 				 | 					FR-PRO-009 				 |
| 					UC-PRO-10 				 | 					SFS-PRO-PRO-10 				 | 					FR-PRO-010 				 |
| 					UC-PRO-11 				 | 					SFS-PRO-PRO-11 				 | 					FR-PRO-011 				 |
| 					UC-PRO-12 				 | 					SFS-PRO-PRO-12 				 | 					FR-PRO-012 				 |
| 					UC-PRO-13 				 | 					SFS-PRO-PRO-13 				 | 					FR-PRO-013 				 |
| 					UC-PRO-14 				 | 					SFS-PRO-PRO-14 				 | 					FR-PRO-014 				 |
| 					UC-PRO-15 				 | 					SFS-PRO-PRO-15 				 | 					FR-PRO-015 				 |
| 					UC-JOB01 				 | 					SFS-SRCH-JOB01 				 | 					FR-JOB-003 				 |
| 					UC-JOB02 				 | 					SFS-REC-JOB02 				 | 					FR-JOB-002, 					FR-JOB-010 				 |
| 					UC-JOB03 				 | 					SFS-REC-JOB03 				 | 					FR-JOB-004 				 |
| 					UC-JOB04 				 | 					SFS-REC-JOB04 				 | 					FR-JOB-004 				 |
| 					UC-JOB05 				 | 					SFS-AI-JOB05 				 | 					FR-JOB-007 				 |
| 					UC-JOB06 				 | 					SFS-REC-JOB06 				 | 					FR-JOB-007 				 |
| 					UC-JOB07 				 | 					SFS-REC-JOB07 				 | 					FR-JOB-010 				 |
| 					UC-JA03 				 | 					SFS-REC-JA03 				 | 					FR-JA-012 				 |
| 					UC-JA04 				 | 					SFS-REC-JA04 				 | 					FR-JA-007 				 |
| 					UC-JA05 				 | 					SFS-REC-JA05 				 | 					FR-JA-009 				 |
| 					UC-JA06 				 | 					SFS-REC-JA06 				 | 					FR-JA-008 				 |
| 					UC-JA01 				 | 					SFS-REC-JA01 				 | 					FR-JA-003 				 |
| 					UC-JA02 				 | 					SFS-REC-JA02 				 | 					FR-JA-004 				 |
| 					UC-JA07 				 | 					SFS-REC-JA07 				 | 					FR-JA-016 				 |
| 					UC-JA08 				 | 					SFS-REC-JA08 				 | 					FR-JA-017 				 |
| 					UC-JA09 				 | 					SFS-REC-JA09 				 | 					FR-JA-017 				 |
| 					UC-JA10 				 | 					SFS-REC-JA10 				 | 					FR-JA-017 				 |
| 					UC-JA11 				 | 					SFS-MSG-JA11 				 | 					FR-JA-017 				 |
| 					UC-MSG-01 				 | 					SFS-MSG-MSG-01 				 | 					FR-MSG-001, 					FR-MSG-012 				 |
| 					UC-MSG-02 				 | 					SFS-MSG-MSG-02 				 | 					FR-MSG-002, 					FR-MSG-003, FR-MSG-012 				 |
| 					UC-MSG-03 				 | 					SFS-MSG-MSG-03 				 | 					FR-MSG-005, 					FR-MSG-003 				 |
| 					UC-MSG-04 				 | 					SFS-MSG-MSG-04 				 | 					FR-MSG-006 				 |
| 					UC-MSG-05 				 | 					SFS-MSG-MSG-05 				 | 					FR-MSG-007 				 |
| 					UC-MSG-06 				 | 					SFS-MSG-MSG-06 				 | 					FR-MSG-008 				 |
| 					UC-MSG-07 				 | 					SFS-MSG-MSG-07 				 | 					FR-MSG-011 				 |
| 					UC-MSG-08 				 | 					SFS-MSG-MSG-08 				 | 					FR-MSG-012 				 |
| 					UC-MSG-09 				 | 					SFS-MSG-MSG-09 				 | 					FR-MSG-011 				 |
| 					UC-MSG-10 				 | 					SFS-MSG-MSG-10 				 | 					FR-MSG-010 				 |
| 					UC-MSG-11 				 | 					SFS-MSG-MSG-11 				 | 					FR-MSG-003, 					FR-MSG-010 				 |
| 					UC-NET-01 				 | 					SFS-NET-NET-01 				 | 					FR-NET-001, 					FR-NET-012 				 |
| 					UC-NET-02 				 | 					SFS-NET-NET-02 				 | 					FR-NET-002, 					FR-NET-005 				 |
| 					UC-NET-03 				 | 					SFS-NET-NET-03 				 | 					FR-NET-002 				 |
| 					UC-NET-04 				 | 					SFS-NET-NET-04 				 | 					FR-NET-003 				 |
| 					UC-NET-05 				 | 					SFS-NET-NET-05 				 | 					FR-NET-004 				 |
| 					UC-NET-06 				 | 					SFS-NET-NET-06 				 | 					FR-NET-006 				 |
| 					UC-NET-07 				 | 					SFS-NET-NET-07 				 | 					FR-NET-012 				 |
| 					UC-NET-08 				 | 					SFS-NET-NET-08 				 | 					FR-NET-005 				 |
| 					UC-NET-09 				 | 					SFS-NET-NET-09 				 | 					FR-NET-007, 					FR-NET-008 				 |
| 					UC-NET-10 				 | 					SFS-NET-NET-10 				 | 					FR-NET-009 				 |
| 					UC-NET-11 				 | 					SFS-NET-NET-11 				 | 					FR-NET-010 				 |
| 					UC-NET-12 				 | 					SFS-NET-NET-12 				 | 					FR-NET-011 				 |
| 					UC-NET-13 				 | 					SFS-NET-NET-13 				 | 					FR-NET-011 				 |
| 					UC-FE-01 				 | 					SFS-FE-FE-01 				 | 					FR-FE-012, 					FR-FE-014, FR-FE-015 				 |
| 					UC-FE-02 				 | 					SFS-FE-FE-02 				 | 					FR-FE-014 				 |
| 					UC-FE-03 				 | 					SFS-FE-FE-03 				 | 					FR-FE-013, 					FR-FE-015 				 |
| 					UC-FE-04 				 | 					SFS-FE-FE-04 				 | 					FR-FE-015 				 |
| 					UC-FE-05 				 | 					SFS-FE-FE-05 				 | 					FR-FE-013, 					FR-FE-010 				 |
| 					UC-FE-06 				 | 					SFS-FE-FE-06 				 | 					FR-FE-001, 					FR-FE-002, FR-FE-004, FR-FE-010 				 |
| 					UC-FE-07 				 | 					SFS-FE-FE-07 				 | 					FR-FE-010, 					FR-FE-011 				 |
| 					UC-FE-08 				 | 					SFS-FE-FE-08 				 | 					FR-FE-003 				 |
| 					UC-FE-09 				 | 					SFS-FE-FE-09 				 | 					FR-FE-007, 					FR-FE-011 				 |
| 					UC-FE-10 				 | 					SFS-FE-FE-10 				 | 					FR-FE-007 				 |
| 					UC-FE-11 				 | 					SFS-FE-FE-11 				 | 					FR-FE-005 				 |
| 					UC-FE-12 				 | 					SFS-FE-FE-12 				 | 					FR-FE-008 				 |
| 					UC-FE-13 				 | 					SFS-FE-FE-13 				 | 					FR-FE-009 				 |
| 					UC-FE-14 				 | 					SFS-NET-FE-14 				 | 					FR-FE-006 				 |
| 					UC-FE-15 				 | 					SFS-FE-FE-15 				 | 					FR-FE-016 				 |
| 					UC-FE-16 				 | 					SFS-FE-FE-16 				 | 					FR-FE-017 				 |
| 					UC-FE-17 				 | 					SFS-GOV-FE-17 				 | 					FR-FE-018 				 |

## **18.2 Delta truy vết hiện hành và liên kết contract**

Đối chiếu nội dung SRS ngày 18 09 2026: 119 bảng UC \= 110 UC trong ma trận gốc \+ 9 UC-ADM dưới đây. UC-ORG-11 đã nằm trong 110, không tính lại thành UC thứ 120\. Các mã FR trong bảng là mã có sẵn của SRS; SFS/CT/AC là định danh thiết kế. Không tuyên bố test đã chạy.

| Yêu cầu gốc | Owner | Đặc tả | Contract | Kiểm thử thiết kế |
| ----- | ----- | ----- | ----- | ----- |
| UC-ADM-01 FR-ADM-001 | GOV | SFS-GOV-ADM-01 | CT-GOV / CT-IAM | AC-ADM01–03 |
| UC-ADM-02 FR-ADM-002 | GOV | SFS-GOV-ADM-02 | CT-GOV / CT-ORG | AC-ADM01–03 |
| UC-ADM-03 FR-ADM-003 | GOV | SFS-GOV-ADM-03 | CT-GOV / CT-PRO | AC-ADM01–03 |
| UC-ADM-04 FR-ADM-004 | IAM | SFS-IAM-ADM-04 | CT-IAM / CT-GOV | AC-ADM04 |
| UC-ADM-05 FR-ADM-005 | IAM | SFS-IAM-ADM-05 | CT-IAM / CT-GOV | AC-ADM05 |
| UC-ADM-06 FR-ADM-006 | GOV | SFS-GOV-ADM-06 | CT-GOV | AC-ADM06–07 |
| UC-ADM-07 FR-ADM-007 | GOV | SFS-GOV-ADM-07 | CT-GOV / CT-FE / CT-REC | AC-ADM06–07 |
| UC-ADM-08 FR-ADM-008 | GOV | SFS-GOV-ADM-08 | CT-GOV | AC-ADM08–09 |
| UC-ADM-09 FR-ADM-009 | GOV | SFS-GOV-ADM-09 | CT-GOV / CT-MED | AC-ADM08–09 |

### **Liên kết các invariant xuyên service**

UC-JA03/04/05/06 và UC-JA02 → REC → §7.1, SFS-REC-JA03 và MED-X02 → CT-REC/CT-MED → AC-REC-R01–06. UC-PRO-14 → PRO → SFS-PRO-PRO-14 và MED-X02 → CT-PRO/CT-MED → AC-REC-R05.

UC-NET-02/04/08 → NET → các workflow NET tương ứng và §2.7 → CT-NET → AC-X01. UC-ORG-11 → ORG → SFS-ORG-ORG-11 → CT-ORG/CT-MED → AC-X02. UC-ORG07 và UC-A13 → ORG/IAM theo từng invariant → SFS-ORG-ORG07, SFS-IAM-A13 → CT-ORG/CT-IAM → AC-X03.

UC-AI11/12 → MSG → các workflow handoff và §2.7 → CT-MSG/CT-AI → AC-X04. UC-PRO-11, UC-FE-07 và UC-MSG-08 → owner tương ứng → workflow quyền \+ §2.7 → CT-PRO/CT-FE/CT-MSG/CT-NET → AC-X05. AC-C01–08 vẫn áp dụng cho mọi workflow phù hợp.

Với 110 UC gốc, owner/workflow/FR giữ tại ma trận trên; contract family là CT theo owner, cộng dependencies nêu trong workflow. Không mặc định mỗi UC cần một RPC công khai. Trước release, từng UC phải trỏ tới operation/schema cụ thể và test executable có kết quả trong CI; family-level mapping này không thay bằng chứng nghiệm thu.

### **18.3 Sổ hoàn tất bổ sung**

**P0 trước dữ liệu thật.** PO/Security chốt retention và consent AI, field permission quản trị, semantics revoke với request đang chạy, stage transitions và CV draft/xóa; owner ghi quyết định vào OI tương ứng, bổ sung AC rồi mới bật nhánh liên quan.

**P0 trước tích hợp.** Owners chuyển Contract Spec thành OpenAPI/.proto/AsyncAPI/schema trong repository thực, chạy lint, breaking-change check và provider/consumer tests; kiểm reservation abort/finalize, race last-admin và duplicate delivery. Điều kiện đóng là artifact có version cùng log test, không chỉ tên file đề xuất.

**P1 trước pilot.** Platform kiểm pin dependency, quota/region/model, backup restore, ngân sách và các ngưỡng tải. Native build và tối ưu hóa chưa có số đo giữ theo ADR có điều kiện. Mỗi nợ phải có cá nhân chịu trách nhiệm khi lập kế hoạch sprint.

