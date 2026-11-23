# Đặc tả hợp đồng liên dịch vụ Aresa

## *Cross Service Contract Specification*

Phiên bản 1.0  \|  18 tháng 9 năm 2026  \|  Tầng đặc tả 3

## **Mục đích và quyết định nền tảng**

Tài liệu xác định hợp đồng giữa 12 service để developer xây dựng adapter và handler, QA thiết kế kiểm thử cạnh tranh, và service owner kiểm soát thay đổi độc lập. Mỗi hợp đồng có chủ sở hữu, kiểu dữ liệu, điều kiện cấp quyền, điểm commit và cách phục hồi khi kết quả chưa rõ. Các bất biến Job và Application, xác minh doanh nghiệp và cặp kết nối được giữ trong transaction cục bộ của owner.

Đây là baseline thiết kế, chưa được kiểm chứng production. Các tên operation và trích đoạn schema là đặc tả đề xuất để hiện thực; không phải bằng chứng đã có tệp OpenAPI, Protobuf, AsyncAPI, mã dịch vụ hoặc bộ test chạy được. Quy tắc ghi “bắt buộc” là yêu cầu chuẩn tắc trong baseline 1.0. Những lựa chọn còn cần PO hoặc Security chốt được ghi thành gate riêng.

| Căn cứ | Cách áp dụng |
| :---- | :---- |
| SRS hiện hành | 119 UC được đối chiếu; giữ nguyên 9 mã UC-ADM-01 đến UC-ADM-09 và FR-ADM-001 đến 009\. UC-ORG-11 vẫn thuộc ORG. |
| arc42 baseline công nghệ 2.1 | Kubernetes; REST OpenAPI 3.1; gRPC; RabbitMQ; AsyncAPI 3 và JSON Schema 2020-12; Azure Blob và ACS Email; AI regional. |
| Bộ tài liệu đồng bộ | Contract 1.0 phối hợp arc42 doc revision 2.2 và SFS 2.1. SFS export 2.0 là nguồn workflow; quyết định công nghệ mới theo arc42 2.1 và cập nhật đã chốt. |

## **Cách tra cứu**

Mục 1–2: giao thức, kiểu chung và tương thích. Mục 3–13: CT-IAM, CT-PRO, CT-ORG, CT-REC, CT-MED, CT-NET, CT-FE, CT-MSG, CT-SRCH, CT-AI, CT-NOT và CT-GOV. Mục 14–17: envelope, catalog event và phục hồi. Mục 18–19: CT-T01 đến CT-T26. Mục 20: truy vết SRS và SFS. Mục 21: gate phát hành, nợ ưu tiên và nguồn.

Phạm vi gồm command, query, event và callback liên service. Tài liệu không bổ sung Payment, Ads, Groups hoặc quyền quản trị không có trong SRS. Owner là nhóm chịu trách nhiệm dữ liệu và hợp đồng; tên cá nhân phê duyệt được phân công khi release.

# **1 Giao thức và ranh giới cấp quyền**

| Luồng | Hợp đồng và yêu cầu |
| :---- | :---- |
| REST công khai | HTTPS JSON, tiền tố /api/v1, OpenAPI 3.1. POST /jobs/{id}/applications được giữ nguyên đường dẫn tương đối của arc42; không đổi thành endpoint chung /applications. |
| gRPC nội bộ | HTTP/2, Protobuf, package theo owner và major version. mTLS xác thực workload; metadata xác thực delegation có audience, action và purpose. Kubernetes Service và CoreDNS discovery; không mở port gRPC ra Internet. |
| Event và realtime | RabbitMQ AMQP; AsyncAPI 3 mô tả channel, message và binding. WSS tại MSG chỉ giao tin đã commit. Redis Pub/Sub đánh thức delivery; lịch sử bền vững ở PostgreSQL MSG. |
| Provider | MED gọi Azure Blob; NOT gọi Azure Communication Services Email; AI gọi Azure OpenAI Standard/Regional Japan East. Timeout và quota riêng; không tự chuyển sang Global hoặc vùng khác. |

## **Principal và quyền tại owner**

Keycloak là nơi duy nhất giữ credential và phát token. IAM giữ account mapping, session gate, securityVersion, chấp thuận chính sách và onboarding; không phát token thay Keycloak hoặc giữ bản sao mật khẩu và refresh credential. Gateway kiểm bước đầu; mỗi callee vẫn kiểm issuer, audience, expiry, workload và quyền tài nguyên. userId, role và companyId trong body không chứng minh quyền.

ValidateSession chỉ đọc trạng thái IAM. ORG quyết định quyền theo page; NET trả facts quan hệ; owner dữ liệu quyết định allow cuối cùng. Cache, OpenSearch và event invalidation không cấp quyền. Owner quyền timeout hoặc trạng thái không xác định phải fail closed: không trả nội dung, snippet, count riêng tư hay byte file.

## **Giới hạn bảo đảm khi thu hồi quyền**

Request mới bắt đầu sau commit thu hồi tại authority phải bị từ chối khi kiểm tại owner. IAM/ORG/NET facts lấy qua RPC không thể được “kiểm lại nguyên tử” trong transaction DB của service khác. Sau check vẫn có khoảng TOCTOU trước commit hoặc stream. Nếu nghiệp vụ yêu cầu chặn tuyệt đối cả request đang chạy, phải phê duyệt policy in-flight và giao thức grant/fence giữa owner, hoặc chuyển bất biến về một owner. Đây là gate P0, không được tuyên bố đã giải quyết bằng gọi RPC thêm lần nữa.

## **Deadline và retry**

Kế thừa AS-15: budget request thông thường tối đa 3 giây, facts RPC tối đa 300 ms mỗi attempt, batch tối đa 100 ID; đây là cấu hình kiểm thử đề xuất, chưa phải SLO đạt. Caller truyền thời gian còn lại, chừa budget commit và không giữ DB lock khi gọi RPC. Chỉ một tầng retry, tối đa một lần với UNAVAILABLE cho read hoặc command idempotent khi còn budget. DEADLINE\_EXCEEDED và mất kết nối có thể xảy ra sau commit; đọc operation trước quyết định tiếp theo. Scan, AI và export dài chạy async.

# **2 Kiểu chung lỗi và tương thích**

Trong các bảng operation, mọi field đều bắt buộc trừ ký hiệu “?”. ID \= chuỗi opaque không rỗng; V \= uint64 dương, biểu diễn bằng chuỗi thập phân trong JSON để tránh mất chính xác JavaScript; T \= timestamp UTC RFC 3339\. Proto dùng uint64 và google.protobuf.Timestamp. Không suy ra quyền từ ID. Mỗi enum proto có UNSPECIFIED \= 0 và không chấp nhận giá trị này khi command cần quyết định rõ.

| Kiểu dùng chung | Field và ngữ nghĩa |
| :---- | :---- |
| CommandContext | operationId:ID; idempotencyKey:string; payloadHash:SHA256; expectedVersion?:V. Caller identity và delegation ở metadata, không cho client tự khẳng định actor. |
| OperationResult | operationId:ID; state:PREPARING\|COMMITTED\|ABORTED; version:V; resourceId?:ID; errorCode?:string. UNKNOWN là kết quả quan sát, không phải trạng thái DB. |
| FileRef và Decision | FileRef {fileId:ID, fileVersion:ID, sha256:string, sizeBytes:uint64}. Decision {allowed:bool, authorityVersion:V, evaluatedAt:T, reasonCode:string}; không là lease bảo đảm tương lai. |
| Lỗi chuẩn | code:string; message:string an toàn; correlationId:ID; traceId:string; retryable:bool; fieldErrors?:\[{field,code}\]. gRPC dùng status và details tương đương, không lộ stack hoặc payload riêng tư. |

| gRPC | HTTP | Xử lý |
| :---- | :---- | :---- |
| INVALID\_ARGUMENT | 400 | Sửa input; không retry tự động. |
| UNAUTHENTICATED / PERMISSION\_DENIED | 401 / 403 | Xác thực lại hoặc từ chối; có thể trả 404 để che tài nguyên. |
| NOT\_FOUND | 404 | Không suy thành đã abort hoặc đã release operation. |
| ALREADY\_EXISTS / ABORTED / FAILED\_PRECONDITION | 409 | Key khác payload, version cũ, job đóng, file chưa READY. If-Match sai có thể trả 412 theo OpenAPI. |
| RESOURCE\_EXHAUSTED | 429 | Budget/quota; Retry-After nếu có. |
| UNAVAILABLE / DEADLINE\_EXCEEDED | 503 / 504 | Command có thể đã commit; query operation và giữ cùng key. |

Idempotency unique theo principal hoặc workload, action, target và key. Hash được tính từ payload đã chuẩn hóa, gồm defaults, file version, questionSetVersion và answers; bỏ trace, deadline, token. Cùng key và hash trả lại cùng operation/kết quả; khác hash trả IDEMPOTENCY\_CONFLICT. Key mới vẫn chịu unique nghiệp vụ. Thời gian giữ key chưa chốt; không xóa bản ghi còn liên quan operation chưa đối soát.

Proto sẽ là artifact có thẩm quyền cho gRPC khi được tạo và duyệt; bảng trong tài liệu quy định semantics cần chuyển sang proto. Thêm field tương thích, giữ số field cũ và reserve số/tên đã xóa; enum mới cần fallback an toàn. REST không đổi nghĩa field hoặc xóa field required trong v1. Event thay đổi phá vỡ hợp đồng dùng schema major và routing mới; triển khai consumer tương thích trước producer, có kiểm old/new client.

# **3 Hợp đồng IAM và PRO**

CT-IAM do Identity sở hữu; caller là các owner, GOV hoặc flow xác thực. CT-PRO do Profile sở hữu; caller FE, SRCH, REC, AI và chính chủ. Read có thông tin nhạy cảm phải thực hiện policy hiện hành trước khi trả DTO.

| ID và operation | Input có kiểu | Output và điều kiện |
| :---- | :---- | :---- |
| CT-IAMValidateSession | sessionId:ID; subjectId:ID; action:string | active:bool; userId:ID; securityVersion:V; gates:{emailVerified:bool, termsAccepted:bool, onboardingComplete:bool}. Không gọi ngược domain. |
| CT-IAMEnforceAccountAccess | decisionId:ID; targetUserId:ID; action:LOCK\|UNLOCK; expectedVersion:V; reason?:string; CommandContext | enforcementId:ID; desiredState:ACTIVE\|LOCKED; state:PENDING\|APPLIED\|FAILED; securityVersion:V. LOCK bắt buộc reason 1–500 ký tự. |
| CT-IAMGetOperationStatus | operationId:ID | OperationResult hoặc UNKNOWN/NOT\_FOUND; chỉ caller sở hữu hoặc MED/GOV đúng scope. Chi tiết enforcement đọc riêng. |
| CT-PROBatchVisibleProfiles | viewer context; userIds:ID\[\]; fields:string\[\] | items:\[{userId,profileVersion:V,visibleFields:object}\]. Danh mục field là allowlist; không generic dump ORM. |
| CT-PROGetPrimaryCvReference | subjectId:ID; purpose:APPLICATION\|AI\_ANALYSIS; expectedProfileVersion?:V | cv:FileRef; primaryRefVersion:V; useGrantId:ID. Chỉ từ lựa chọn của chính chủ; không cấp recruiter quyền đọc primary. |
| CT-PROSetPrimaryCvReference | cv:FileRef; reservationId:ID; expectedProfileVersion:V; CommandContext | profileVersion:V; primaryUsageId:ID. Tối đa một primary; giữ usage riêng của ApplicationCV. |
| CT-PROAuthorizeFileRead | usageId:ID; resourceId:ID; purpose:string; authenticated principal | Decision cho PrimaryCV hoặc tài sản profile; endpoint này không gọi MED trở lại. |

## **Credential và vòng đời phiên**

IAM lưu operation trước gọi Keycloak để có thể đối soát mất phản hồi. Khóa account ghi lifecycle fence/securityVersion và outbox tại IAM; owner từ chối request mới từ phiên cũ ngay khi gate đã khóa, trong khi adapter hoàn tất revoke Keycloak. Trạng thái APPLIED chỉ khi các bước bắt buộc đã được xác nhận. UNLOCK không phục hồi session cũ; cấp phiên mới theo flow Keycloak và policy IAM. Đăng xuất UI không chứng minh server đã revoke.

## **CV chính và quyền hồ sơ**

PRO commit primary reference, operation và outbox trong một transaction; sau đó finalize MED và release usage cũ theo giao thức CT-MED. File application bất biến không đổi theo primary. ProfileVisibilityChanged chỉ hỗ trợ invalidation; BatchVisibleProfiles lọc từng field, kể cả preview. Việc AI tạo draft không tự tạo primary thứ hai; giữ bản gốc và retention còn OI-01/OI-10.

# **4 Hợp đồng ORG và cạnh tranh quyền trang**

CT-ORG do Organization sở hữu. REC, MSG, FE, AI và MED chỉ gọi operation cần thiết; GOV chuyển lệnh xác minh về ORG. Quyền platform admin và quyền page là hai scope độc lập.

| Operation | Input có kiểu | Output và guard |
| :---- | :---- | :---- |
| AuthorizePageActions | subjectId:ID; companyId:ID; actions:string\[\] | decisions:\[{action,allowed:bool}\]; membershipVersion:V; pageVersion:V; pageState. Chỉ facts ORG, không gọi ngược caller. |
| BatchVisibleCompanies | companyIds:ID\[\]; viewer context | items:\[{companyId,name,slug,pageVersion:V,active:bool}\]. Lọc quyền trước trả dữ liệu. |
| SubmitVerification | companyId:ID; evidence:FileRef\[\]; reservationIds:ID\[\]; CommandContext | requestId:ID; requestVersion:V; state:PENDING. Unique một pending request trên page. |
| DecideVerification | requestId:ID; expectedVersion:V; decision:APPROVE\|REJECT; reason?:string; internalNote?:string; CommandContext | requestVersion:V; pageVersion:V; state:APPROVED\|REJECTED; verified:bool. REJECT cần reason; internalNote không phát cho người gửi. |
| ChangeMembership | companyId:ID; memberId:ID; desiredRole:string; expectedVersion:V; CommandContext | membershipVersion:V; pageVersion:V. Role thuộc catalogue ORG đã phê duyệt; không thêm role tùy ý. |
| AuthorizeFileRead | usageId:ID; verificationRequestId:ID; principal; purpose:VERIFICATION\_EVIDENCE | Decision và requestVersion:V. Evidence private; chỉ người được cấp quyền xử lý/đọc hồ sơ. |

## **Quyết định xác minh có một người thắng**

Sau lấy facts ngoài transaction và kiểm hồ sơ đầy đủ, ORG bắt đầu transaction, khóa CompanyPage rồi VerificationRequest theo thứ tự cố định. Kiểm page đang hoạt động, request còn PENDING và expectedVersion khớp; CAS chuyển terminal một lần. Quyết định, reviewer, thời gian, verified flag của page, audit và outbox phải cùng commit. Không RPC dưới lock. Reviewer thứ hai nhận VERSION\_CONFLICT và quyết định đã lưu không bị ghi đè. Hủy UI không mutation.

## **Quản trị cuối cùng dùng cùng khóa trang**

Tất cả mutation có thể thay tập quản trị đủ điều kiện đều khóa cùng hàng CompanyPage trước đọc hoặc ghi membership: thêm, hạ quyền, xóa, chấp nhận lời mời, rời trang, chuyển giao và participant bước đóng tài khoản. Khóa hai membership riêng lẻ không bảo vệ được trường hợp hai Super Admin cùng rời. Dưới Page lock, đếm lại tập hợp và từ chối nếu kết quả không còn Super Admin hợp lệ; thay đổi cùng audit/outbox commit nguyên tử.

IAM đóng account cần phối hợp ORG bằng bước bền vững có fence để kiểm quản trị cuối cùng; một check remote trước khi đóng không đủ bảo đảm khi trạng thái account/membership đổi đồng thời. ORG đóng page cũng cần fence ngăn command mới tại các owner tham gia. Policy in-flight và định nghĩa “quản trị đủ điều kiện” xuyên IAM là gate P0, không coi event Closing là khóa phân tán.

# **5 Hợp đồng REC và dữ liệu ứng tuyển**

CT-REC do Recruitment sở hữu. REST nộp đơn là POST /api/v1/jobs/{id}/applications; REC suy candidateId từ principal và companyId từ Job. Trả 201 chỉ sau commit Application; 202 chỉ khi operation đã được lưu bền vững và xử lý còn tiếp tục, kèm operationId để truy trạng thái.

| Operation | Input có kiểu | Output và guard |
| :---- | :---- | :---- |
| SubmitApplication | jobId:ID; questionSetVersion:V; answers:Answer\[\]; cv:FileRef; idempotencyKey:string | applicationId:ID; applicationVersion:V; operationId:ID; admittedAt:T. Một cặp jobId/candidateId chỉ có một Application. |
| TransitionJob | jobId:ID; expectedVersion:V; transition:string; CommandContext | jobVersion:V; status:string; deadline?:T. Transition từ catalogue nghiệp vụ được duyệt; dùng cùng Job lock với nộp đơn. |
| BatchVisibleJobs | jobIds:ID\[\]; viewer context | items:\[{jobId,version:V,title,companyId,accepting:bool,deadline?:T}\]. Trạng thái hiện tại và quyền tại REC. |
| ReadScreeningInput | applicationId:ID; expectedInputVersion:V; criteriaVersion:V; purpose:SCREENING | applicationVersion:V; jobVersion:V; criteriaVersion:V; cvUsageId:ID; answers:Answer\[\]. Không kèm ghi chú tuyển dụng. |
| AuthorizeContact | applicationId:ID; companyId:ID; actor context | allowed:bool; candidateId:ID; applicationVersion:V; contactContextId:ID. MSG vẫn kiểm ORG/NET phù hợp. |
| GetOperationStatus và AuthorizeFileRead | operationId:ID hoặc usageId:ID \+ principal \+ purpose | OperationResult; hoặc Decision cho ApplicationCV đúng company scope. GetApplicationUsageStatus là alias logic của status REC, không nguồn state thứ hai. |

## **Hợp đồng trường của lần nộp**

Answer \= {questionId:ID, kind:TEXT\|SINGLE\_CHOICE\|MULTI\_CHOICE\|BOOLEAN\|NUMBER, value: kiểu tương ứng}. Đây là tagged union đề xuất: đúng một nhánh value; questionId duy nhất; optionId thuộc đúng questionSetVersion; câu bắt buộc phải có đáp án. NUMBER là decimal string theo schema câu hỏi, không dùng chuỗi tùy ý. Giới hạn câu hỏi kế thừa SRS tối đa 10; schema câu hỏi quyết định loại và constraint thực tế.

cv.fileVersion trỏ version byte bất biến đã READY; hash và size phải khớp metadata MED. Chọn primary phải resolve chính xác version trước tạo operation; retry cùng key không tự lấy primary mới. Payload gốc, answers và questionSetVersion được đóng băng; không đọc lại câu hỏi hiện hành để thay nội dung đã nộp.

Operation PREPARING/COMMITTED/ABORTED là trạng thái kỹ thuật của lần nộp. Giai đoạn xử lý ứng viên, trạng thái Job và trạng thái MED usage có state machine riêng; ABORTED không có nghĩa ứng viên bị từ chối. Chuyển stage thuộc con người có quyền tại REC; AI không được ghi stage. Chính sách rút đơn và nộp lại còn OI-06; unique không được bỏ vì đổi key hoặc rút đơn.

# **6 Giao thức nộp đơn và hàng rào commit**

## **Điểm bền vững phải có trước reserve**

1\. REC xác thực input và principal, resolve FileRef cụ thể ngoài DB lock. Trong transaction ngắn, tạo operation PREPARING có operationId, key, payloadHash, candidateId, jobId, fileVersion, answers và phiên bản câu hỏi. Unique key bảo đảm retry tìm lại đúng hàng; nếu key đã có thì so hash trước mọi side effect. Commit operation trước gọi ReserveFileUsage. Không được reserve trước rồi mới tạo dấu vết tại owner.

2\. REC gọi MED ReserveFileUsage ngoài transaction với cùng operationId và hash. MED tạo reservation hoặc trả lại kết quả đã lưu. Timeout là chưa rõ: query trạng thái và thử lại cùng operation; không tạo operation mới để né timeout. File reservation giữ byte an toàn trong lúc REC chưa có kết quả cuối.

## **Admission và commit trong REC**

3\. REC mở transaction, khóa chính hàng operation bằng SELECT FOR UPDATE, kiểm vẫn PREPARING và hash khớp, rồi khóa Job. Lệnh close/pause và sửa điều kiện nhận đơn cũng khóa hàng Job đó. Khi đã giữ Job lock, lấy thời gian tường hiện tại từ database, ví dụ PostgreSQL clock\_timestamp(), và ghi admittedAt. Không dùng thời gian bắt đầu transaction hoặc thời gian client sau khi đã chờ lock.

4\. Kiểm Job cho nhận đơn, admittedAt \< deadline nếu có deadline, questionSetVersion và answer constraints còn phù hợp. Unique(jobId,candidateId) là lớp chặn cuối. Ghi Application, AnswerSnapshot, ApplicationCVReference tới immutable fileVersion, operation COMMITTED với resourceId và outbox trong một transaction. Nếu lỗi, rollback toàn bộ transaction này. Không gọi MED, IAM, ORG, AI hoặc NOT khi giữ lock.

5\. Sau commit mới trả 201\. Outbox/worker gửi FinalizeFileUsage và các hậu xử lý. Nếu broker hoặc finalize lỗi, Application vẫn hợp lệ và reservation phải được bảo vệ; reconciliation hoàn tất usage sau. Admission trước deadline dưới Job lock được chấp nhận dù commit sau deadline; đây là lựa chọn thiết kế cần PO duyệt tại OI-06. Thời gian transaction phải có budget hữu hạn.

## **Abort phải tranh cùng hàng operation**

Worker phục hồi muốn hủy PREPARING phải khóa đúng hàng operation đó, kiểm lại terminal state rồi ghi ABORTED cùng lý do và outbox abort trong transaction. Handler commit cũng giữ hàng này đến commit: commit hoặc terminal abort thắng trước, bên còn lại không được đảo kết quả. Sau ABORTED, mọi retry Submit của cùng operation chỉ trả kết quả cũ; muốn bắt đầu mới phải theo policy, không tái sử dụng operationId.

Chỉ sau ABORTED bền vững mới yêu cầu MED AbortFileUsage. Worker bị treo có thể gửi Reserve muộn: tombstone MED sẽ chặn nếu abort tới trước; nếu Reserve tới trước thì Abort giải phóng reservation sau. UNKNOWN hoặc NOT\_FOUND từ status không chứng minh owner chưa commit. Reconciliation tiếp tục hoặc báo cần xử lý; không biến network error thành terminal abort.

## **Bốn tình huống phải quan sát được**

Đóng Job commit trước admission thì reject; admission giữ Job lock trước close thì submission có thể commit hợp lệ. Hai key khác nhau cùng job/candidate chỉ tạo một đơn. Crash sau commit nhưng mất HTTP response trả lại cùng applicationId khi retry. Crash trước reserve nhưng sau PREPARING được recovery tiếp tục hoặc abort có fence; không để một worker cũ commit sau quyết định abort.

# **7 Hợp đồng MED cho usage và đối soát**

CT-MED do Media sở hữu. Operation của owner là nguồn sự thật về resource đã commit; MED sở hữu trạng thái usage. Giao thức dùng transaction local và retry bền vững, không tạo ACID toàn cục hoặc Saga rollback nhiều database.

| Operation | Input có kiểu | Output và điều kiện |
| :---- | :---- | :---- |
| ReserveFileUsage | ownerService:enum12; operationId:ID; payloadHash:SHA256; cv/file:FileRef; purpose:string; proposedResourceId:ID; grantId:ID | reservationId:ID; usageState:RESERVED\|COMMITTED\|ABORTED\|RELEASED; usageVersion:V. Unique(ownerService,operationId,purpose); fileVersion/hash phải giữ nguyên. |
| FinalizeFileUsage | ownerService; operationId; reservationId; resourceId:ID; ownerOperationVersion:V; commitProofRef:ID | usageId:ID; usageState:COMMITTED; usageVersion:V. Bằng chứng owner đã COMMITTED và đúng resource/file; retry no-op. |
| AbortFileUsage | ownerService; operationId; purpose; payloadHash; ownerOperationVersion:V; abortProofRef:ID | usageState:ABORTED; usageVersion:V. Lưu tombstone cả khi reservation chưa tồn tại; chỉ nhận terminal ABORTED có thẩm quyền. |
| ReleaseFileUsage | usageId:ID; releaseOperationId:ID; expectedUsageVersion:V; removalProofRef:ID; policyVersion:ID | usageState:RELEASED; usageVersion:V. Dùng sau owner gỡ reference đã commit theo policy; không thay Abort cho kết quả chưa rõ. |
| GetOperationStatus | ownerService; operationId; purpose | state:RESERVED\|COMMITTED\|ABORTED\|RELEASED; fileVersion:ID; usageId?:ID; usageVersion:V; hoặc UNKNOWN/NOT\_FOUND. |

## **Xác minh proof và khóa tại MED**

ProofRef là tham chiếu tới kết quả operation bền vững của owner, không là cờ client tự khai. MED xác thực workload và binding operation/file/resource/purpose; có thể lấy status owner hoặc nhận event sau commit có ACL. Nếu cần RPC để xác minh, thực hiện ngoài lock; sau đó khóa hàng operation/usage MED và kiểm local version trước áp dụng. Operation terminal của owner không được đảo trạng thái nên proof vẫn ổn định khi retry.

RESERVED chuyển COMMITTED khi owner COMMITTED; chuyển ABORTED chỉ khi owner ABORTED. ABORTED là tombstone terminal và chặn mọi Reserve tới muộn cùng operation/purpose. COMMITTED không được Abort; muốn bỏ phải có Release operation riêng chứng minh reference đã gỡ. Lệnh mâu thuẫn giữa hai terminal states bị từ chối và cảnh báo, không last-write-wins.

## **Không xóa theo tuổi reservation**

MED quét reservation cũ để đối soát, không để TTL tự xóa. Owner COMMITTED thì finalize dù event tới muộn; owner PREPARING thì giữ và chờ recovery owner; ABORTED thì abort; UNKNOWN/NOT\_FOUND thì giữ file và escalates. Tombstone/idempotency retention phải bao phủ replay và worker cũ; chưa có policy thì không dọn mất hàng rào chống hồi sinh. Mỗi bước có attempt, nextRetryAt và lastError phục vụ vận hành.

# **8 MED upload download và vòng đời byte**

| Operation | Input có kiểu | Output có kiểu |
| :---- | :---- | :---- |
| CreateUpload | purpose:string; ownerService; resourceContext:ID; claimedMime:string; claimedSize:uint64 | uploadId:ID; fileId:ID; uploadGrant:{url,expiresAt:T}; state:UPLOADING. Grant chỉ ghi đúng blob/key. |
| CompleteUpload | uploadId:ID; clientChecksum:SHA256; idempotencyKey:string | file:FileRef; state:QUARANTINED\|READY\|REJECTED. Metadata thực tế từ storage, không tin cờ ready của client. |
| GetFileState | fileId:ID; fileVersion:ID; purpose:string | state:UPLOADING\|QUARANTINED\|READY\|REJECTED\|DELETING\|DELETED; actualSize:uint64; detectedMime:string; reasonCode?:string. |
| ReadUsageContent | usageId:ID; purpose:string; principal; range?:byteRange | Byte stream của đúng immutable version sau AuthorizeFileRead; resume cũng kiểm quyền lại. |

## **Quarantine là điểm bắt buộc kiểm dung lượng**

Azure Blob private lưu byte; browser có thể PUT bằng user delegation SAS giới hạn key/quyền/thời hạn. Không giả định SAS áp đặt max bytes của ứng dụng. Sau upload, MED đọc dung lượng thực, checksum và content signature, đối chiếu MIME/purpose rồi mới scan ClamAV và parse sandbox. Blob quá giới hạn ở quarantine bị REJECTED, không READY và không được reserve. Chỉ clean cùng parse hợp lệ mới tạo FileReady; timeout scan giữ quarantine hoặc lỗi theo retry policy.

CV kế thừa giới hạn 5 MB của SRS. Baseline kiểm thử kỹ thuật đề xuất 5 MB \= 5.000.000 byte, cần PO xác nhận trước khóa schema production; kiểm tại 4.999.999, 5.000.000 và 5.000.001 byte. Không áp ngưỡng CV cho mọi attachment. Avatar/cover 8 MB, logo 2 MB, featured 100 MB và nguồn chatbot 10 MB giữ theo purpose; quy ước byte các purpose này, attachment MSG, evidence ORG và video còn phải chốt riêng.

## **Đọc file là cấp quyền theo usage**

MED lấy ownerService và resourceId từ ledger server, gọi AuthorizeFileRead tại owner với principal/purpose và đúng usage, rồi stream qua proxy từ Azure Blob. Không trả SAS tải lại được cho CV hoặc evidence. Owner callback chỉ đọc quyền và dữ liệu local phù hợp, không gọi MED ngược tạo vòng RPC. IAM/owner unavailable thì không có byte; storage lỗi giữa stream phải ngắt, resume bằng request mới. Không thể thu hồi byte đã gửi; strictness với stream đang chạy còn policy in-flight.

## **Xóa và khôi phục**

Cleanup chỉ chọn objectVersion không còn usage bảo vệ, không có operation chưa rõ và không retention hold. Trong transaction MED khóa object, kiểm ledger rồi đánh dấu DELETING; Reserve dùng cùng object lock và từ chối khi DELETING. Xóa Blob version thực hiện ngoài DB transaction, sau đó lưu kết quả/tombstone. Timeout storage phải đối soát đúng version; không xóa toàn key có version mới.

PRO release PrimaryCV không gỡ ApplicationCV của REC. Policy giữ application, chat, evidence, audit, AI output, backup và deletion ledger chưa được duyệt; không suy 30 ngày account thành retention mọi loại. Restore phải áp deletion ledger và quyền hiện hành trước mở đọc. Chưa có retention phù hợp thì không bật cleanup dữ liệu thật.

# **9 Hợp đồng NET và FE**

| ID và operation | Input có kiểu | Output và invariant |
| :---- | :---- | :---- |
| CT-NETBatchRelationshipFacts | viewerId:ID; targetIds:ID\[\] | items:\[{pair:CanonicalPair,connected:bool,blocked:bool,following:bool,version:V}\]. Facts không gọi ngược FE/MSG. |
| CT-NETDecideInvitation | invitationId:ID; action:ACCEPT\|REJECT\|WITHDRAW; expectedVersion:V; CommandContext | invitationState:PENDING\|ACCEPTED\|REJECTED\|WITHDRAWN; pairVersion:V; connectionId?:ID. |
| CT-NETSetFollow và SetBlock | target:{kind:MEMBER\|COMPANY,id:ID}; desiredState:bool; CommandContext | effectiveState:bool; version:V. Dùng trạng thái đích, không toggle gây đảo khi retry. |
| CT-FEPublishPost và EditPost | postId?:ID; body:string; audience:string; fileRefs:FileRef\[\]; expectedVersion?:V; CommandContext | postId:ID; version:V; state:DRAFT\|PUBLISHED\|REMOVED. Audience theo SRS/policy, không mở custom group chưa đặc tả. |
| CT-FEBatchVisiblePosts | postIds:ID\[\]; viewer context | items:\[{postId,version:V,body,allowedAttachments}\]; omitted IDs không lộ lý do nhạy cảm. |
| CT-FEApplyModerationDecision | decisionId:ID; postId:ID; action:KEEP\|REMOVE; expectedVersion:V; CommandContext | enforcementId:ID; state:APPLIED\|REJECTED; postVersion:V. Quyết định trùng không gỡ lần hai. |

## **Cặp kết nối chuẩn hóa tại NET**

CanonicalPair \= {lowUserId:ID, highUserId:ID}, sắp thứ tự theo một quy tắc so sánh ID thống nhất, unique(lowUserId,highUserId). Tạo lời mời đối hướng cũng khóa/cập nhật cùng pair record; row chưa có phải insert-on-conflict rồi lấy lock. Accept và withdraw khóa canonical pair rồi invitation theo thứ tự cố định, kiểm PENDING/expectedVersion và actor. Accept ghi invitation ACCEPTED, connection, version và outbox cùng transaction. Withdraw thắng thì Accept thất bại; Accept thắng thì Withdraw không được biến thành hủy kết nối.

Một event ConnectionAccepted đại diện một thay đổi nghiệp vụ; không phát một event cho UC cha và một event cho include CreateConnection. Reject, withdraw và disconnect không tạo thông báo trái quy tắc SRS. Counter là projection, không phải bằng chứng có kết nối. Định nghĩa block và quyền lịch sử còn OI-07; endpoint chưa có policy đầy đủ phải bị giới hạn.

## **FE cấp quyền cả bài gốc và nội dung đăng lại**

Feed cache giữ candidate IDs. FE hydrate và kiểm audience, block, trạng thái tác giả/page tại owner trước trả body, attachments hoặc snippet. Repost tham chiếu sourcePostId và chỉ được đọc khi cả wrapper lẫn bài gốc cho phép. SavedPost không lưu body riêng để vượt quyền. Unfollow từ menu bài gọi NET, không tạo FollowEdge thứ hai trong FE.

GOV verdict trước publish phải gắn contentHash và policyVersion; sửa body sau verdict làm verdict cũ vô hiệu. File usage theo CT-MED. FE commit state/outbox local; gỡ bài chặn request mới tại owner trước khi index/feed hết cache. RPC quyền bên ngoài vẫn chịu giới hạn TOCTOU tại mục 1\.

# **10 Hợp đồng MSG và handoff có version**

CT-MSG do Messaging sở hữu; NET quyết định facts quan hệ, ORG quyền đại diện page, REC context liên hệ tuyển dụng. Transcript chính, thứ tự message, mode và receipts chỉ thuộc MSG.

| Operation | Input có kiểu | Output và guard |
| :---- | :---- | :---- |
| SendMessage | conversationId:ID; clientMessageId:ID; body:string; attachments:FileRef\[\]; contactContextId?:ID | messageId:ID; sequence:V; acceptedAt:T; conversationVersion:V. Unique(conversationId,senderId,clientMessageId). |
| ReadConversationContext | conversationId:ID; afterSequence?:V; purpose:BOT\_REPLY\|SUPPORT; principal | messages:\[{messageId,sequence,allowedContent}\]; mode; modeVersion:V. AI lấy tối thiểu transcript được cấp quyền. |
| RequestHandoff và ClaimHandoff | conversationId:ID; expectedModeVersion:V; CommandContext | mode:HANDOFF\_PENDING hoặc HUMAN; modeVersion:V; assigneeId?:ID. Claim CAS chỉ một admin thắng. |
| ReturnToBot và CloseConversation | conversationId:ID; expectedModeVersion:V; CommandContext | mode:BOT hoặc CLOSED; modeVersion:V tăng mới. Các transition ngoài catalogue cần nghiệp vụ duyệt. |
| BotReplyProposed | conversationId:ID; expectedModeVersion:V; replyId:ID; aiTaskId:ID; replyRef:ID; inputVersion:V | accepted:bool; messageId?:ID; sequence?:V; currentModeVersion:V; rejectionCode?:STALE\_MODE\|NOT\_BOT\|SOURCE\_REVOKED. |
| ResumeMessages | conversationId:ID; afterSequence:V; limit:uint32 | items:\[{messageId,sequence,bodyOrTombstone}\]; nextCursor?:string. Quyền participant kiểm lại mỗi lần. |

## **Mode chuẩn tắc**

Mode chỉ gồm BOT, HANDOFF\_PENDING, HUMAN, CLOSED; mỗi chuyển trạng thái tăng modeVersion. BOT → HANDOFF\_PENDING commit cùng outbox HandoffRequested trước tóm tắt/thông báo. Claim sang HUMAN kiểm quyền và CAS; trở lại BOT phải dùng version mới.

BotReplyProposed chỉ được MSG commit khi mode \= BOT và expectedModeVersion khớp, dưới khóa conversation hoặc CAS. Cùng transaction kiểm replyId chống trùng, policy nguồn/input, ghi message và outbox. Task BOT v7 trả sau handoff v8, HUMAN v9 rồi BOT v10 vẫn bị loại. Không có đường ghi bot bỏ qua handler này.

## **Delivery và tìm kiếm**

ACK accepted xác nhận commit, không phải delivered/read; hai trạng thái sau cần receipt/read cursor. Redis Pub/Sub có thể mất: reconnect đọc DB từ cursor, dedup messageId, không tạo message khi gửi lại frame. MessageRecalled giữ tombstone chống hồi sinh. Search tại PostgreSQL MSG có participant filter, không đưa transcript lên SRCH.

RecruitingMessageSent phát sau commit hợp lệ; REC inbox ghi ContactHistory một lần. AI/email lỗi không rollback message. Chốt policy edit/recall, block lịch sử và giới hạn attachment trước bật chức năng.

# **11 Hợp đồng SRCH và AI**

| ID và operation | Input có kiểu | Output và điều kiện |
| :---- | :---- | :---- |
| CT-SRCHSearchJobs | query:string; filters:JobFilter; cursor?:string; pageSize:uint32 ≤20 | items:VisibleJob\[\]; nextCursor?:string; asOf:T. REC hydrate/eligible check trước trả; count/snippet phải theo quyền. |
| CT-SRCHSuggestCompanies | prefix:string; limit:uint32 | items:\[{companyId,name,slug,version:V}\]. ORG kiểm hiện trạng; không trả toàn bộ profile riêng tư. |
| CT-SRCHStartReindex và GetReindexStatus | source:REC\|ORG; snapshotId:ID; watermark:string; CommandContext / jobId:ID | jobId:ID; state:QUEUED\|RUNNING\|SUCCEEDED\|FAILED; checkpoint:string. Operator scope, không public write index. |
| CT-AIStartAnalysis | kind:CV\_ANALYSIS\|CV\_MATCH\|SCREENING; inputRef:ID; inputVersion:V; criteriaVersion?:V; purpose:string; CommandContext | taskId:ID; state:QUEUED\|RUNNING\|SUCCEEDED\|FAILED\|CANCELLED; modelVersion:string; inputHash:SHA256. |
| CT-AIGetTaskResult | taskId:ID; actor context | state; resultRef?:ID; evidence:\[{sourceId,sourceVersion:V,locator:string}\]; unknownFields:string\[\]; safeError?:string. |
| CT-AIGenerateBotReply | conversationId:ID; expectedModeVersion:V; inputVersion:V; knowledgeVersion:V; companyId:ID; taskId:ID | Async BotReplyProposed với replyRef và version gốc; chưa phải MessageAccepted. |

## **Search chỉ chọn ứng viên kết quả**

OpenSearch là projection có thể dựng lại. Job đóng hoặc hết hạn không xuất hiện trong truy vấn mới sau authoritative filtering. Owner unavailable thì trả lỗi hoặc bỏ phần dữ liệu không xác minh được với trạng thái phù hợp, không cấp quyền theo snapshot cũ. Fallback cơ bản phải gọi REC API có budget; không query DB REC từ SRCH. Không index CV, email quản trị, internal notes hoặc tin nhắn.

## **AI dùng dữ liệu tối thiểu theo mục đích**

Baseline regional chọn Azure OpenAI Japan East: GPT-4.1 mini 2025-04-14 và text-embedding-3-small version 1, vector 1536 chiều theo arc42 2.1. Đây là lựa chọn kế thừa cần kiểm quota, vòng đời model và khả năng triển khai trước release; không tự đổi region/deployment. AI lấy CV, JD hoặc transcript qua owner/MED có purpose; không thêm email, số điện thoại, giấy tờ hay hồ sơ không cần cho tác vụ.

Output phải qua typed schema validator, lưu inputHash, input/model/prompt/criteria version và evidence; thiếu dữ liệu trả unknown. ScreeningResult là khuyến nghị, không cập nhật stage REC. Knowledge retrieval lọc companyId, quyền nguồn và version trước dùng; prompt/tài liệu không được đổi quyền hoặc ra lệnh gọi tool. Retention, consent và dùng dữ liệu cho training chưa chốt: không mặc định có quyền tái sử dụng. CV draft cần người dùng duyệt trước cập nhật PRO; request nộp đơn không chờ model.

# **12 Hợp đồng NOT và truy vấn quản trị GOV**

| ID và operation | Input có kiểu | Output và quyền |
| :---- | :---- | :---- |
| CT-NOTCreateSecurityDelivery | sourceOperationId:ID; recipientRef:ID; templateId:ID; templateVersion:V; variablesRef:ID; dedupKey:string | notificationId:ID; state:PENDING\|SENDING\|SENT\|FAILED\|UNKNOWN. Queue đích ACL chặt; không phát OTP trên domain bus. |
| CT-NOTGetDeliveryStatus | notificationId:ID; caller purpose | state; attempts:uint32; providerMessageId?:ID; updatedAt:T. SENT là provider accepted, không chứng minh đã đọc. |
| CT-NOTReadInbox và SetPreference | principal; cursor?:string / channel:IN\_APP\|EMAIL; enabled:bool; expectedVersion:V | notifications:\[{id,type,resourceRef,readAt?:T}\]; cursor / preferenceVersion:V. Không cho tắt security bắt buộc bằng preference thường. |
| CT-GOVListAdminAccounts | accountType:ALL\|CANDIDATE\|BUSINESS; status:ALL\|ACTIVE\|LOCKED; page:uint32≥1; pageSize:uint32≤20 | items:AdminAccountSummary\[\]; total:uint64; asOf:T. Quyền quản lý đúng phạm vi được giao; phân trang số theo UC-ADM-01. |
| CT-GOVSearchAdminAccounts | keyword:string; cùng filter và pagination của ListAdminAccounts | AdminAccountPage; tìm tên/email/accountId không phân biệt hoa thường, đối sánh tương đối theo UC-ADM-02. |
| CT-GOVGetAdminAccountDetail | accountId:ID; historyCursor?:string; admin principal | account:AdminAccountDetail; history:AdminActivity\[\]; nextCursor?:string. Read scope chi tiết và lịch sử được kiểm riêng. |

## **DTO quản trị có field cụ thể**

AdminAccountSummary \= {accountId:ID, displayName:string, email?:string, accountType:CANDIDATE\|BUSINESS, status:ACTIVE\|LOCKED, registeredAt:T}. Email chỉ xuất hiện khi principal có field permission. AdminAccountDetail thêm phone?:string, accountVersion:V và capability flags của admin hiện hành. AdminActivity \= {activityId:ID, type:string thuộc allowlist, occurredAt:T, resourceRef?:ID, summary:string đã lọc}. Không đưa full CV, chat hoặc nội dung ghi chú vào history.

GOV tổng hợp qua API owner hoặc projection quản trị được bảo vệ; IAM cung cấp trạng thái và email đăng nhập, PRO/ORG dữ liệu hiển thị được phép. Bản ghi doanh nghiệp là biểu diễn UI, không tạo credential doanh nghiệp hay identity realm mới. Owner nào lỗi phải trả tình trạng thiếu hoặc lỗi rõ, không biến thành “không tồn tại”. Search email admin không dùng index OpenSearch công khai.

## **Email và kết quả mơ hồ**

NOT dùng Azure Communication Services Email qua adapter, lưu attempt trước external I/O và xác thực callback. Unique(sourceEventId,recipientId,channel,templateVersion) chặn side effect local trùng. Nếu provider không có idempotency tương đương và timeout sau gửi, trạng thái UNKNOWN phải reconcile; không tuyên bố exactly-once. Callback trùng/out-of-order không được ghi lùi trạng thái đã xác nhận. Gửi email lỗi không đảo transaction tuyển dụng hoặc quyết định ORG/GOV.

# **13 GOV quyết định enforcement và báo cáo**

| Operation CT-GOV | Input có kiểu | Output và contract |
| :---- | :---- | :---- |
| ListModerationQueue | source:ALL\|USER\_REPORT\|AI\_FLAG; contentType:string thuộc allowlist; cursor?:string | items:\[{caseId,targetRef,reporterSafeRef?,reasonCode,source,createdAt:T,version:V}\]. Evidence/body đọc theo quyền riêng. |
| DecideModerationCase | caseId:ID; expectedVersion:V; action:KEEP\|REMOVE; reason?:string; CommandContext | decisionId:ID; caseVersion:V; enforcementState:PENDING\|APPLIED\|FAILED. REMOVE cần reason 1–500 ký tự. |
| RequestAccountEnforcement | accountId:ID; expectedVersion:V; action:LOCK\|UNLOCK; reason?:string; CommandContext | decisionId:ID; enforcementOperationId:ID; state:PENDING\|APPLIED\|FAILED. Gọi CT-IAM EnforceAccountAccess. |
| GetDashboardMetrics | period:DAY\|WEEK\|MONTH\|QUARTER\|YEAR\|CUSTOM; from?:T; to?:T; timezone:string | asOf:T; watermarks:map; newUsers:uint64; jobsPublished:uint64; applicationSuccessRate?:decimal; moderationCount:uint64; metricDefinitionVersion:ID. |
| RequestReportExport và GetExportStatus | format:PDF\|XLSX; filters:MetricQuery; watermark:string; metricDefinitionVersion:ID; CommandContext / exportId:ID | exportId:ID; state:QUEUED\|RUNNING\|SUCCEEDED\|FAILED; usageId?:ID; createdAt:T. Filter/scope/principal/watermark được đóng băng. |

## **Quyết định khác với đã thi hành**

GOV lưu decision, audit, operation và outbox local trước dispatch. IAM mới khóa/mở account; FE mới gỡ post; ORG mới xử lý xác minh trang. Owner command idempotent theo decisionId, có version guard và GetOperationStatus. GOV chỉ hiển thị APPLIED sau owner ACK hoặc đối soát xác nhận; publish event không đủ. Command tới muộn không ghi đè quyết định mới hơn. Hủy UI không tạo decision/enforcement.

BR-ADM-04 yêu cầu khóa lập tức hủy phiên: IAM gate chặn request mới và hoàn tất revoke Keycloak có đối soát. BR-ADM-07 quy định gỡ bài không thể hoàn tác và có thông báo lý do; hợp đồng không đưa RestorePost vào luồng này. Chính sách giữ evidence hoặc xóa byte vật lý vẫn cần retention riêng. Tự động gắn cờ AI chỉ đưa vào queue, không tự có quyền gỡ bài; automation cần policy/confidence đã duyệt.

## **Metric và export phải tái lập được**

GOV báo độ trễ/thiếu dữ liệu của projection, không thay nguồn lỗi bằng số 0\. Report lưu dataset watermark và phiên bản metric. PO cần chốt công thức tỷ lệ ứng tuyển thành công và mốc reset BR-ADM-08 tại tạo file hay tải thành công. Khi được duyệt, reset dùng CAS gắn exportId đúng một lần; retry không reset lại.

Worker PDFBox/POI tạo PDF/XLSX có title, thời gian, người xuất và kỳ thống kê theo BR-ADM-09; lưu qua CT-MED. SUCCEEDED đòi file READY và usage được xác nhận, không chứng minh browser đã tải. Kiểm quyền trước giao file và audit tải; revoke chặn request mới. Quyền report không bao gồm raw evidence hoặc CV.

# **14 Envelope sự kiện và schema dùng chung**

Envelope chuẩn dùng đúng tên eventId, eventType, schemaVersion, occurredAt, producer, aggregateId, aggregateVersion, correlationId, causationId, traceparent và payload. companyId là tùy chọn khi aggregate có phạm vi doanh nghiệp. Không đổi sang source/type/data. eventType là tên canonical trong catalog; routing key là binding riêng. eventId giữ nguyên qua retry và replay.

Trích đoạn JSON Schema dưới đây là đề xuất chuẩn tắc cho envelope v1 khi hiện thực; payload từng event phải được ràng buộc bằng schema riêng trong cùng release. Không có \$id URL giả hoặc tuyên bố schema đã được xuất bản.

{  
  "\$schema": "https\://json-schema.org/draft/2020-12/schema",  
  "type": "object",  
  "required": \["eventId", "eventType", "schemaVersion", "occurredAt",  
    "producer", "aggregateId", "aggregateVersion", "correlationId",  
    "causationId", "traceparent", "payload"\],  
  "properties": {  
    "eventId": {"type": "string", "minLength": 1},  
    "eventType": {"type": "string", "minLength": 1},  
    "schemaVersion": {"const": "1.0"},  
    "occurredAt": {"type": "string", "format": "date-time"},  
    "producer": {"enum": \["IAM", "PRO", "ORG", "REC", "NET", "FE",  
      "MSG", "SRCH", "AI", "NOT", "MED", "GOV"\]},  
    "aggregateId": {"type": "string", "minLength": 1},  
    "aggregateVersion": {"type": "string", "pattern": "^\[1-9\]\[0-9\]\*\$"},  
    "correlationId": {"type": "string", "minLength": 1},  
    "causationId": {"type": "string", "minLength": 1},  
    "traceparent": {"type": "string", "minLength": 1},  
    "companyId": {"type": "string", "minLength": 1},  
    "payload": {"type": "object"}  
  },  
  "additionalProperties": false  
}

Validator CI và runtime phải bật kiểm format date-time, kiểm occurredAt ở UTC, traceparent hợp lệ và V trong miền uint64. Event gốc dùng request/operationId làm causationId; event phát sinh từ event khác dùng eventId trước đó. producer phải khớp identity được broker cho phép publish, không chỉ tin chuỗi trong JSON.

## **Ví dụ payload ApplicationSubmitted**

{  
  "applicationId": "app\_example\_01", "jobId": "job\_example\_01",  
  "companyId": "company\_example\_01", "candidateId": "user\_example\_01",  
  "operationId": "op\_example\_01", "reservationId": "res\_example\_01",  
  "fileVersion": "file\_version\_example\_01", "inputVersion": "1",  
  "admittedAt": "2026-09-18T03:00:00Z"  
}

Ví dụ dùng ID minh họa, không phải dữ liệu người dùng. Event này do REC phát, aggregateId là applicationId; companyId payload phải bằng envelope nếu cả hai có mặt. MED đối chiếu operation để finalize, AI xin input qua REC, NOT lấy template/recipient có quyền. Không có nội dung CV hoặc answers trên bus chung.

# **15 Catalog sự kiện của IAM PRO ORG REC NET FE**

Các field payload dưới đây là required trừ “?”. ID/V/T theo mục 2\. S \= snapshot các field đã liệt kê; D \= delta; F \= fact bất biến. S chỉ thay đúng projection được định nghĩa, không phải bản sao toàn bộ aggregate. Consumer không suy field vắng mặt thành đã xóa.

| Owner và eventType | Payload có kiểu | Consumer và cách áp dụng |
| :---- | :---- | :---- |
| IAMAccountRegistered F | userId:ID; registeredAt:T; accountKind:string | GOV/NOT; khử trùng eventId. Phân loại UI doanh nghiệp không thay identity model. |
| IAMAccountAccessRevoked S | userId:ID; securityVersion:V; accessState:ACTIVE\|LOCKED\|CLOSING\|CLOSED; scope:ACCOUNT\|SESSION; sessionId?:ID | Owners invalidation; SESSION cần sessionId và có thể giữ account ACTIVE. Không thay ValidateSession. |
| PROProfileChanged S | userId:ID; profileVersion:V; publicDisplay:{displayName:string}; shareActivity:bool | FE/SRCH khi scope được duyệt; chỉ field công khai đã lọc. Privacy change dùng invalidation. |
| PROPrimaryCVChanged F | userId:ID; primaryRefVersion:V; operationId:ID | MED/AI theo ACL hẹp; không phát file bytes hoặc URL download. |
| ORGCompanyVerificationDecided F | requestId:ID; companyId:ID; decision:APPROVE\|REJECT; requestVersion:V; operationId:ID | NOT/GOV; lý do đọc qua DTO riêng, internalNote không có trong event. |
| ORGPageRoleChanged S | companyId:ID; memberId:ID; membershipVersion:V; role:string; active:bool | REC/MSG/FE/AI invalidation. Mỗi member là key projection riêng; không thay quyền live. |
| RECApplicationSubmitted F | applicationId,jobId,companyId,candidateId,operationId,reservationId,fileVersion:ID; inputVersion:V; admittedAt:T | MED/AI/NOT/GOV; payload mẫu mục 14\. Bỏ trùng, không bỏ fact chỉ vì một event khác version cao hơn. |
| RECJobChanged S | jobId,companyId:ID; jobVersion:V; status:string; title:string; deadline?:T; deleted:bool | SRCH/AI; terminal JobClosed dùng cùng version discipline. REC vẫn lọc hiện trạng. |
| NETConnectionAccepted F | connectionId,invitationId:ID; pair:{lowUserId:ID,highUserId:ID}; pairVersion:V | FE/NOT/AI; một business effect; relationship projection lấy snapshot nếu cần. |
| FEPostRemoved S | postId:ID; postVersion:V; removedAt:T; tombstone:bool=true | SRCH/FE projections/NOT; giữ tombstone và không trả nội dung cũ. |

ProfileVisibilityChanged, CompanyChanged/Deactivated, JobPublished/Closed và NetworkChanged kế thừa cùng envelope; payload schema riêng phải có field cần cho projection và version trước khi mở subscription. Không dùng một object payload vô kiểu để thay toàn bộ catalog release. Chỉ publish sự kiện thực sự cần; không nhân số event để khớp số use case.

# **16 Catalog sự kiện của MSG SRCH AI NOT MED GOV**

| Owner và eventType | Payload có kiểu | Consumer và cách áp dụng |
| :---- | :---- | :---- |
| MSGMessageAccepted F | conversationId,messageId:ID; sequence:V; mode:BOT\|HANDOFF\_PENDING\|HUMAN\|CLOSED; modeVersion:V | NOT; AI khi mode BOT theo task binding; không chat body trên domain bus. |
| MSGHandoffRequested F | conversationId,operationId:ID; modeVersion:V; requestedAt:T | NOT/AI; AI cancel best effort, MSG version guard là điểm bảo vệ cuối. |
| MSGRecruitingMessageSent F | applicationId,conversationId,messageId,contactContextId:ID; sentAt:T | REC ghi ContactHistory bằng inbox; không ghi khi chỉ mở form. |
| SRCHReindexCompleted F | reindexId:ID; source:REC\|ORG; snapshotId:ID; watermark:string; documentCount:uint64 | Operator/GOV observability scope; sự kiện kỹ thuật đề xuất, không tạo business UC mới. |
| AIAIAnalysisCompleted F | taskId,resultRef,inputRef:ID; inputVersion:V; modelVersion,promptVersion:string; criteriaVersion?:V | REC/PRO/NOT tùy task và ACL; người có quyền đọc result; không tự đổi stage. |
| AIBotReplyProposed F | replyId,taskId,conversationId,replyRef:ID; expectedModeVersion:V; inputVersion:V; knowledgeVersion:V | MSG adapter gọi cùng handler BotReplyProposed. Chọn một binding giao kết quả mỗi task, không dual side effect. |
| NOTNotificationDeliveryChanged S | notificationId:ID; state:PENDING\|SENDING\|SENT\|FAILED\|UNKNOWN; attempt:uint32; providerMessageId?:ID | Owner/operator được phép; không email address, body hoặc OTP. |
| MEDFileReady S | fileId,fileVersion:ID; purpose:string; sizeBytes:uint64; sha256:string; detectedMime:string; state:READY | Owner quan tâm; không tự gắn file vào resource. Subscription giới hạn theo purpose/owner. |
| MEDFileRejected S | fileId,fileVersion:ID; purpose:string; reasonCode:string; state:REJECTED | Owner quan tâm; lý do an toàn, không chứa file bytes hoặc parser stack. |
| GOVModerationActionRequested F | decisionId,targetId,operationId:ID; targetOwner:IAM\|FE\|ORG; action:string; expectedTargetVersion:V | Queue owner thi hành; action allowlist theo owner, không generic quyền quản trị. |
| GOVModerationActionCompleted F | decisionId,targetId,enforcementOperationId:ID; targetVersion:V; appliedAt:T | NOT/GOV reporting; chỉ sau owner ACK/đối soát APPLIED. |

Canonical BotReplyProposed thay alias BotAnswerReady. Canonical FileReady/FileRejected thay MediaReady/MediaRejected. Migration adapter có thể nhận alias từ phiên bản cũ khi được cấu hình rõ, nhưng giữ eventId và chuẩn hóa trước inbox; không publish cả hai tên cho cùng sự kiện. NotificationRequested là command đích có recipientRef/template/dedupKey, không giả làm event nguồn sự thật của domain.

# **17 Giao nhận ordering replay và phục hồi**

## **Outbox và RabbitMQ**

Owner ghi state, operation và outbox trong một transaction PostgreSQL. Relay claim bằng lease/SKIP LOCKED, publish persistent vào topic exchange domain.events.v1 với mandatory routing và publisher confirm. Mỗi consumer owner có queue riêng; các replica của cùng service cạnh tranh trên queue đó. NOT và AI không dùng chung một queue subscription. Unroutable hoặc confirm lỗi giữ pending; crash sau publish trước mark sent tạo duplicate hợp lệ.

Consumer SQL insert inbox unique(consumer,eventId), ghi projection hoặc side effect local và outbox tiếp theo cùng transaction; manual ACK sau commit. Prefetch và concurrency hữu hạn. Consumer crash sau commit trước ACK được phát lại nhưng không tăng counter lần hai. Với OpenSearch hoặc provider ngoài DB, inbox không tạo atomicity: index upsert có sourceVersion guard rồi mark inbox; gửi email có delivery ledger và đối soát riêng.

## **Ordering phải phù hợp loại payload**

occurredAt không là thứ tự toàn cục. Snapshot S áp dụng khi aggregateVersion mới hơn cho đúng projection key; version cũ không ghi lùi. Delta D chỉ áp dụng khi previousVersion bằng version local; gap thì dừng aggregate đó, lấy snapshot/replay có kiểm soát rồi tiếp tục. Counter delta không được bỏ gap hoặc cộng trùng. Fact F như ApplicationSubmitted/MessageAccepted cần xử lý từng eventId đúng một lần ở local; version cao hơn không cho phép bỏ một fact chưa xử lý.

Delta mới phải bổ sung previousVersion:V và định nghĩa phép biến đổi trong payload schema. Catalog hiện ưu tiên snapshot/fact để giảm lỗi out-of-order. Tombstone có version chống hồi sinh qua event cũ, backfill hoặc restore. Cùng version mà payload/hash khác là lỗi producer cần parking và cảnh báo, không tự chọn bản đến sau.

## **Retry DLQ và phạm vi replay**

Kế thừa retry đề xuất arc42: backoff 5 giây, 30 giây, 2 phút, tối đa 5 attempt và jitter tại scheduler; chi tiết attempt schedule phải khóa trong cấu hình release. Không hot-loop nack requeue. Lỗi schema, identity hoặc policy vĩnh viễn đi parking DLQ; lỗi hạ tầng có retry budget. Quorum queue/DLX phải được kiểm chế độ bảo toàn delivery, không suy mọi cấu hình DLX đều an toàn.

Replay chỉ actor vận hành được phân quyền, ghi lý do, filter owner/type/aggregate/window và rate cap. Giữ eventId; không xóa inbox để ép email hay command cũ chạy lần nữa. Cần xử lý lại bằng logic mới thì tạo operation bù riêng có audit và quyền nghiệp vụ. Broker không là event store vĩnh viễn: hết cửa sổ retention phải lấy snapshot owner và change stream/journal đủ bảo đảm, không hứa replay các message đã ACK.

## **Rebuild và đo lường**

SRCH tạo index mới, lấy snapshotId và watermark do owner cung cấp nhất quán, backfill rồi áp changes sau watermark theo version, kiểm count/mẫu/quyền trước đổi alias. Không dùng giờ client làm watermark. Restore REC/MED phải đối chiếu operation, usage và deletion ledger trước mở traffic. Theo dõi oldest outbox, DLQ age, unknown operations, usage mismatch, stale bot reply và auth fail-closed; log không CV, OTP, token, prompt đầy đủ hoặc chat body.

# **18 Kiểm thử hợp đồng và lỗi cạnh tranh**

CT-T01 đến CT-T26 là test specification cần hiện thực, chưa có kết quả PASS. Mỗi ca phải lưu version artifact, dữ liệu fixture, lịch interleaving, số bản ghi/outbox và response quan sát được. Dùng barrier/fault injection để điều khiển cạnh tranh; sleep ngẫu nhiên không đủ chứng minh invariant.

| Test và contract | Kích thích | Kết quả bắt buộc |
| :---- | :---- | :---- |
| CT-T01CT-IAM mọi owner | JWT hợp lệ nhưng session/account đã revoke trước request mới; giữ cache cũ. | Không byte/content/commit trái quyền; IAM gate được kiểm. Keycloak token hợp lệ không bypass lifecycle. |
| CT-T02CT-ORG PRO MED | Admin page B dùng ID đơn/CV/evidence page A; owner timeout. | Fail closed; không snippet, count, URL hoặc file ngoài scope; không fallback allow. |
| CT-T03CT-REC | Cùng key/hash mất response rồi retry; cùng key khác answers/file version. | Cùng key/hash trả cùng applicationId; khác hash 409; đúng một Application và business event. |
| CT-T04CT-REC | Hai key khác nhau cùng job/candidate nộp đồng thời. | Unique(jobId,candidateId) giữ một đơn; bên còn lại conflict, reservation thừa abort có fence. |
| CT-T05CT-REC | Close/pause Job và submit cạnh tranh hai thứ tự khóa. | Close thắng thì reject; admission thắng giữ Job lock đến commit, một thứ tự hợp lệ; không dùng job cache. |
| CT-T06CT-REC | Transaction chờ Job lock qua deadline; transaction bắt đầu trước deadline. | Dùng DB wall clock sau lấy lock để reject; không dùng transaction-start timestamp. Test đúng biên admittedAt=deadline. |
| CT-T07CT-REC MED | Crash trước/sau PREPARING, trước/sau Reserve; replay request. | Mọi Reserve có durable owner operation trước; recovery tiếp tục/abort cùng hàng, không operation vô dấu vết. |
| CT-T08CT-REC MED | Handler commit cạnh worker terminal abort trên cùng operation. | Một terminal thắng; ABORTED cấm handler cũ commit. Application, answers, CVRef, COMMITTED và outbox không cập nhật một phần. |
| CT-T09CT-MED | Abort tới trước Reserve; Reserve worker cũ tới muộn. | Tombstone chặn reserve mới. Nếu reserve trước thì abort release reservation; không xóa file của usage khác. |
| CT-T10CT-REC MED | Commit REC rồi mất HTTP response, broker down và finalize timeout. | Đơn vẫn tồn tại; query trả COMMITTED; CV được giữ và finalize sau reconcile, không TTL-delete. |
| CT-T11CT-MED | Owner status UNKNOWN/NOT\_FOUND hoặc network partition. | Giữ reservation và cảnh báo; không suy release an toàn. COMMITTED không Abort. |
| CT-T12CT-PRO MED | Đổi/xóa primary sau nộp đơn; cleanup cạnh Reserve. | ApplicationCV giữ đúng immutable version; DELETING fence chặn reserve, file có usage không bị xóa. |

# **19 Kiểm thử sự kiện quản trị và rollout**

| Test và contract | Kích thích | Kết quả bắt buộc |
| :---- | :---- | :---- |
| CT-T13CT-ORG | Approve/reject cùng requestVersion; page đóng cạnh approve. | Một decision; request/page/audit/outbox atomic; page lock và request CAS cùng bảo vệ. |
| CT-T14CT-ORG IAM | Hai Super Admin cùng rời/hạ quyền, account closure cạnh membership mutation. | Cùng Page lock; không mất quản trị cuối. Cross-owner closure chỉ đạt strictness đã phê duyệt bằng fence. |
| CT-T15CT-NET | Accept/withdraw đối đầu; lời mời hai chiều. | Canonical pair duy nhất; invitation/connection/outbox atomic; không notify hai lần. |
| CT-T16CT-MSG AI | Bot v7 trả muộn sau handoff và trở lại BOT v10; hai admin claim. | Reply v7 bị loại; một claim thắng; mọi chuyển mode tăng version. |
| CT-T17CT-MSG | Crash trước ACK, mất Redis, reconnect và resend cùng clientMessageId. | Một message durable; resume không mất tin; accepted không bị diễn giải delivered/read. |
| CT-T18Event toàn bộ | Crash relay/consumer trước sau publish/commit/ACK; duplicate event. | Outbox không mất; inbox chặn hiệu ứng local trùng; provider UNKNOWN đối soát riêng. |
| CT-T19CT-SRCH FE GOV | Snapshot đảo thứ tự, delta gap, fact cũ đến sau fact mới, replay tombstone. | Không ghi lùi; gap dừng/reconcile; fact chưa xử lý không bị bỏ; không hồi sinh dữ liệu. |
| CT-T20CT-MED | Giả MIME, scan timeout; CV byte biên 4.999.999/5.000.000/5.000.001. | Quarantine trước READY; vượt 5.000.000 reject theo test baseline chờ PO; không dựa SAS max bytes. |
| CT-T21CT-GOV IAM | Admin list/search/detail, pageSize\>20; khóa/mở rồi mất ACK. | Đúng filter và field quyền; LOCK reason bắt buộc ≤500; query status trước retry; unlock không revive session. |
| CT-T22CT-GOV FE NOT | REMOVE thiếu reason; decision đã lưu nhưng owner down; retry. | Thiếu reason reject; trạng thái PENDING đến ACK; một lần gỡ/notify local; không tự RestorePost. |
| CT-T23CT-GOV MED | Retry export, thu hồi quyền trước tải, projection lag và reset marker. | Giữ filter/watermark; không tải trái quyền; reset chỉ một lần theo policy đã chốt; READY không là downloaded. |
| CT-T24Toàn bộ contract | Client cũ/server mới, field/enum mới; proto Java/Python và event invalid. | Buf/OpenAPI/schema compatibility; reject invalid; enum unknown không mở quyền; alias không dual-publish. |
| CT-T25CT-AI | Khác tenant, nguồn revoke, output sai schema, provider quá quota. | Không thêm PII hoặc cross-company retrieval; lỗi rõ; không đổi stage/CV; không failover vùng tự động. |
| CT-T26Release và restore | Restore REC/MED/index; NetworkPolicy cấm; gRPC scale/drain; deadline/cancel. | Reconcile ledger trước traffic; auth fail closed; không mất commit; có bằng chứng budget và rollback tương thích. |

# **20 Truy vết yêu cầu nguồn**

Giữ nguyên mã và tên của SRS §3.3.10.1–9. Không biến UC-ORG-11 thành UC-ADM-10. Chín UC quản trị bổ sung làm tổng hiện hành 119 UC; các số 110 trong snapshot SFS cũ là số liệu lịch sử cần đồng bộ, không phải bộ mã mới.

| UC và FR nguồn | Tên use case nguồn | Contract và test |
| :---- | :---- | :---- |
| UC-ADM-01FR-ADM-001 | Xem danh sách người dùng và doanh nghiệp | CT-GOV ListAdminAccounts; CT-T21. pageSize ≤20, type/status filter. |
| UC-ADM-02FR-ADM-002 | Tìm kiếm Người dùng & Doanh nghiệp | CT-GOV SearchAdminAccounts; CT-T21. Tên/email/ID và filter hiện tại. |
| UC-ADM-03FR-ADM-003 | Xem chi tiết tài khoản | CT-GOV GetAdminAccountDetail; CT-T02/T21. Lịch sử theo quyền. |
| UC-ADM-04FR-ADM-004 | Khóa tài khoản | CT-GOV \+ CT-IAM EnforceAccountAccess; CT-T01/T21. Revoke và lý do. |
| UC-ADM-05FR-ADM-005 | Mở khóa tài khoản | CT-GOV \+ CT-IAM EnforceAccountAccess; CT-T21. Phiên mới theo IAM. |
| UC-ADM-06FR-ADM-006 | Xử lý vi phạm (Hàng đợi Báo cáo vi phạm) | CT-GOV ListModerationQueue; CT-T02/T22. USER\_REPORT/AI\_FLAG. |
| UC-ADM-07FR-ADM-007 | Xem xét nội dung báo cáo (Duyệt / Gỡ bỏ) | CT-GOV DecideModerationCase \+ CT-FE; CT-T22. REMOVE lý do ≤500. |
| UC-ADM-08FR-ADM-008 | Xem Dashboard Thống kê | CT-GOV GetDashboardMetrics; CT-T23. Metric/reset policy còn mở. |
| UC-ADM-09FR-ADM-009 | Xuất Báo cáo (PDF/Excel) | CT-GOV RequestReportExport \+ CT-MED; CT-T23. PDF/XLSX và watermark. |

## **Truy vết các hành trình xuyên service**

| Nguồn SRS và SFS | Contract | Test |
| :---- | :---- | :---- |
| UC-A01–A13; SFS §4 và §16.1 | CT-IAM PRO NOT | T01 T18 T21 |
| UC-PRO-14, UC-JA01–04; SFS §16.2, MED-X01–04 | CT-PRO REC MED | T03–T12 T20 |
| UC-ORG-06, UC-ORG-11, UC-ORG07; SFS §16.3 | CT-ORG MED NOT | T02 T13 T14 |
| UC-NET-01–09; UC-FE-01–17; SFS §16.4 | CT-NET FE GOV | T15 T19 T22 |
| UC-MSG-01–11, UC-AI10–12, UC-JA11; SFS §16.5 | CT-MSG AI REC | T16 T17 T25 |
| UC-JOB01, UC-AI01–09; SRCH-X01; SFS §16.6–7 | CT-SRCH AI và owners | T18 T19 T24 T26 |

Các mã T viết gọn trong bảng là CT-T cùng số. Không tự gán FR cho yêu cầu chưa có FR, đặc biệt UC-ORG-11. Locator UC cộng tên ưu tiên hơn mục lục hoặc hình cũ. Contract test không thay acceptance criteria nghiệp vụ của từng workflow SFS.

# **21 Gate phát hành và nợ thiết kế ưu tiên**

| Ưu tiên | Gate và người chịu trách nhiệm theo vai trò |
| :---- | :---- |
| P0 trước dữ liệu thật | PO/Security: policy in-flight khi revoke, closure fence và stream; retention theo purpose, consent AI, backup/restore và deletion ledger. Không tự đặt số ngày chung. |
| P0 trước workflow liên quan | PO/REC: admission tại DB wall clock và nộp lại; PO/MED: 5.000.000 byte cho CV, limit MSG/evidence; PO/GOV: metric formula và mốc reset khi export; ORG/IAM: last-admin khi account đổi trạng thái. |
| P0 trước integration release | Service owners/QA: tạo và review proto/OpenAPI/AsyncAPI/JSON Schema có kiểu; hoàn tất CT-T01–T26 phù hợp scope; operation ledger, abort tombstone, reconcile và auth fail-closed có bằng chứng. |
| P1 trước production | Platform/QA: đo AS-15/NFR-E01–E20 với tài nguyên thật; gRPC balancing/drain, broker outage/DLX, restore, certificate rotation, outbox capacity và quota provider. Chốt retry schedule và retention dedup. |
| P1 theo vòng đời baseline | AI owner: nghiệm thu tiếng Việt, prompt injection, cost/quota, vòng đời model regional. Theo arc42, đánh giá thay thế model trước 15 01 2027; kiểm lại lịch provider khi release. |

## **CI và phát hành độc lập**

CI cần lint/breaking Protobuf bằng Buf, validate OpenAPI 3.1 và JSON Schema 2020-12, kiểm AsyncAPI binding, sinh client Java/Python cùng proto rồi contract test. Testcontainers cung cấp PostgreSQL/RabbitMQ/OpenSearch; provider mock cho lỗi xác định, staging kiểm tích hợp thật. Các công cụ là lựa chọn thiết kế, chưa xác nhận pipeline tồn tại hoặc chạy đạt.

Release gate yêu cầu migration expand-contract, old/new client compatibility, image/dependency pin, SBOM và security scan theo arc42. Tách API/worker resource budget trên Kubernetes. Triển khai consumer nhận schema trước producer mới; rollback image không rollback dữ liệu đã migrate. Thay major contract phải có thời gian chuyển đổi và owner consumer xác nhận; không buộc 12 service phát hành cùng lúc.

## **Lựa chọn và đánh đổi**

gRPC giảm sai khác kiểu giữa Java/Python nhưng cần quản trị proto và deadline. RabbitMQ/outbox cho phép nghiệp vụ commit khi broker lỗi nhưng đòi inbox, reconcile và vận hành backlog. Giữ Job/Application cùng REC tránh transaction phân tán ở admission. MED usage ledger bảo vệ CV đã nộp nhưng phát sinh trạng thái chưa rõ cần đối soát. Kiểm quyền hiện hành giảm availability khi authority lỗi; fail closed là lựa chọn bắt buộc với dữ liệu nhạy cảm.

## **Nguồn đối chiếu**

[SRS Aresa  •  UC nghiệp vụ và 9 UC quản trị](https://docs.google.com/document/d/1SraZf-F62qzeRQxkC9O8IU30EvxgLMuc2ldi8I59VTk/edit)

[arc42 Aresa  •  §§4–8, ADR và baseline công nghệ 2.1](https://docs.google.com/document/d/19frtbHobKYTYmUQ9uwzVi9m-hNulMRd0aYxwDsp1KLc/edit)

[Service Functional Specification  •  workflow §§4–16 và open issues §17](https://docs.google.com/document/d/1aESGlMPQ-zm_GaXtTSvL0lPMV9JkjjqQ5WWeIhaXUdE/edit)

Contract 1.0 chốt semantic để hiện thực và review. Nghiệm thu production chỉ được ghi nhận sau khi các gate liên quan có kết quả kiểm thử, policy và người chịu trách nhiệm phê duyệt cụ thể.

# **22 Resource Ownership and Service Access Matrix**

Bản bổ sung ngày 20 tháng 9 năm 2026, matrix version 1.0. Bộ matrix này là đầu vào cho Platform chuyển thành database grants, broker permissions, workload identities, network policy và policy tại ứng dụng. Áp dụng cho 12 service Aresa và các thành phần vận hành. Chủ sở hữu dữ liệu quyết định quyền nghiệp vụ; Platform cấp quyền hạ tầng trong đúng phạm vi được duyệt.

Đây là đặc tả thiết kế có kiểm soát, chưa áp dụng ACL vào môi trường. BIND nghĩa là có cơ sở nghiệp vụ để dựng grant, còn phải gắn tên vật lý, method/schema, identity, version và bằng chứng kiểm thử trước khi enable. HOLD nghĩa là chưa cấp quyền vì hợp đồng hoặc policy chưa đủ. DENY áp dụng cho mọi cặp principal, action, resource không được liệt kê. BIND không đồng nghĩa đã được phê duyệt hoặc đang hoạt động.

Nguồn chuẩn tắc: Contract §§1–21; bản SFS 2.1 và arc42 doc revision 2.2 đang mở được đối chiếu ngày 20 09 2026\. Công nghệ theo arc42 §4.4/§7.9 và ADR-16–21: PostgreSQL 17, pgvector trong AI, RabbitMQ, OpenSearch, Azure Managed Redis, Blob, ACS Email, Key Vault và Entra Workload ID. Nhãn S3/SES và RefreshTokenHash trong tài liệu cũ không tạo grant. Kafka, MongoDB, MinIO và graph database không thuộc baseline.

## **22.1 Cách chuyển từng dòng thành grant**

| Trường bắt buộc | Quy tắc dùng khi sinh ACL |
| :---- | :---- |
| grantId và source | Giữ ID R/A/E/F/O, số mục contract, schema/API version/hash và releaseId. Một row nhiều caller/target phải expand thành các grant đơn cụ thể. |
| principal | Environment \+ service \+ component \+ Kubernetes SA \+ Entra subject/objectId hoặc DB/broker username. Danh tính service không thay user delegation. |
| resource và action | Tên đầy đủ database/schema/table, exchange/route/queue, index/alias, container/blob, API method, host/port. Không còn placeholder \<...\> hoặc {env}; cấm wildcard bao trùm mọi tài nguyên. Pattern key/index hẹp phải có phạm vi và negative test. |
| condition và enforcement | Purpose, company/owner/resource scope, field allowlist, version/expiry, source state; ghi rõ enforce ở network, engine hay ứng dụng. |
| approval và lifecycle | Named data owner \+ Platform/Security reviewer theo thay đổi; ticket, expiry nếu JIT, config hash, test evidence, rollback revision. Không để secret value trong matrix. |

Mỗi environment dev, staging, production có identity và tài nguyên độc lập. Tên logic IAM trong báo cáo CSDL là iam\_db, keycloak\_db và schemas iam\_identity, iam\_security, iam\_lifecycle; giữ mapping này khi binding, không tự migrate thành schema app. Với owner khác, đề xuất database aresa\_\<env\>\_\<service\>, schema app; namespace aresa-\<env\>-\<service\>; SA \<service\>-\<component\>. Đây là tên đề xuất, không phải tài nguyên đã tồn tại. Không cho credential môi trường thấp truy cập production. Danh sách component chỉ gồm workload được triển khai; không tạo role chung cho cả service.

# **23 Resource Ownership Matrix**

## **23.1 Dữ liệu nghiệp vụ và database của 12 service**

| ID và owner | Tài nguyên logic | Phân loại và authority | Quyền trực tiếp và giới hạn |
| :---- | :---- | :---- | :---- |
| R01 IAM Identity | Account mapping, SessionGate, securityVersion, consent, onboarding, lifecycle operation | RESTRICTED | Không chứa password hash/refresh credential; credential chỉ ở Keycloak. Runtime API/worker của IAM chỉ DML object được liệt kê trong DB owner; service khác DENY trực tiếp, kể cả SELECT. Migration/relay/audit tách theo §24. |
| R02 PRO Profile | Profile, field privacy, experience, education, skill, featured, PrimaryCVReference | MEMBER / PRIVATE | PRO quyết định quyền profile và PrimaryCV; MED giữ byte. Runtime API/worker của PRO chỉ DML object được liệt kê trong DB owner; service khác DENY trực tiếp, kể cả SELECT. Migration/relay/audit tách theo §24. |
| R03 ORG Organization | CompanyPage, PageMembership, invitation, VerificationRequest, evidence usage | PRIVATE / EVIDENCE | ORG quyết định quyền page, reviewer và xác minh; giữ internalNote riêng. Runtime API/worker của ORG chỉ DML object được liệt kê trong DB owner; service khác DENY trực tiếp, kể cả SELECT. Migration/relay/audit tách theo §24. |
| R04 REC Recruitment | Job, question/answer snapshot, Application, stage, notes, ApplicationCVReference, ContactHistory | APPLICATION PRIVATE | REC sở hữu stage và quyền ApplicationCV; AI chỉ khuyến nghị. Runtime API/worker của REC chỉ DML object được liệt kê trong DB owner; service khác DENY trực tiếp, kể cả SELECT. Migration/relay/audit tách theo §24. |
| R05 NET Networking | CanonicalPair, Invitation, Connection, FollowEdge, BlockEdge | MEMBER RESTRICTED | NET trả facts; callee quyết định quyền cuối. Runtime API/worker của NET chỉ DML object được liệt kê trong DB owner; service khác DENY trực tiếp, kể cả SELECT. Migration/relay/audit tách theo §24. |
| R06 FE Feed and Engagement | Post, audience, Comment, Reaction, Saved/HiddenPost, RepostReference, feed projection | PUBLIC / MEMBER | FE kiểm cả wrapper và bài gốc; cache chỉ là projection. Runtime API/worker của FE chỉ DML object được liệt kê trong DB owner; service khác DENY trực tiếp, kể cả SELECT. Migration/relay/audit tách theo §24. |
| R07 MSG Messaging | Conversation, Participant, Message, Receipt, cursor, modeVersion, contact context | CONVERSATION PRIVATE | MSG giữ transcript và search nội bộ; không đưa sang SRCH. Runtime API/worker của MSG chỉ DML object được liệt kê trong DB owner; service khác DENY trực tiếp, kể cả SELECT. Migration/relay/audit tách theo §24. |
| R08 SRCH Search | ReindexJob, checkpoint, owner watermark; job/company search projection | FILTERED PROJECTION | Không index CV, chat, admin email hoặc internal notes. Runtime API/worker của SRCH chỉ DML object được liệt kê trong DB owner; service khác DENY trực tiếp, kể cả SELECT. Migration/relay/audit tách theo §24. |
| R09 AI AI and Recommendation | AITask, result, input/model/prompt versions, knowledge chunks, pgvector embeddings | PURPOSE RESTRICTED | Lọc company/source/version; không trở thành owner của dữ liệu nguồn. Runtime API/worker của AI chỉ DML object được liệt kê trong DB owner; service khác DENY trực tiếp, kể cả SELECT. Migration/relay/audit tách theo §24. |
| R10 NOT Notification | Inbox notification, preference, delivery/attempt/dedup ledger, template version | DELIVERY PRIVATE | Chỉ NOT gọi ACS Email; payload security đi kênh riêng. Runtime API/worker của NOT chỉ DML object được liệt kê trong DB owner; service khác DENY trực tiếp, kể cả SELECT. Migration/relay/audit tách theo §24. |
| R11 MED Media | FileAsset/version, scan result, FileUsage, reservation, deletion ledger | FILE PRIVATE | MED quản lý bytes; quyền đọc theo usage do domain owner quyết định. Runtime API/worker của MED chỉ DML object được liệt kê trong DB owner; service khác DENY trực tiếp, kể cả SELECT. Migration/relay/audit tách theo §24. |
| R12 GOV Governance | ModerationCase/Decision, enforcement status, admin/KPI projection, export job, audit | ADMIN / AUDIT | GOV không trực tiếp ghi DB IAM/ORG/FE hoặc tự có quyền đọc CV/chat. Runtime API/worker của GOV chỉ DML object được liệt kê trong DB owner; service khác DENY trực tiếp, kể cả SELECT. Migration/relay/audit tách theo §24. |

Mỗi owner có operation/idempotency ledger, outbox, inbox và audit cần thiết cho workflow của mình; các bảng này không là kho chia sẻ. Chỉ AI database có pgvector. Runtime không là owner role, không DDL hoặc cấp quyền; physical DELETE trên business data chỉ khi retention cho phép. Audit append-only; deletion/operation ledger không bị xóa bởi generic cleanup. Không cross-schema join, foreign key xuyên service, FDW, DB link hoặc đọc read replica của service khác.

## **23.2 Tài nguyên hạ tầng và provider**

| ID và tài nguyên | Accountable owner | Principal và quyền được thiết kế | Ràng buộc bắt buộc |
| :---- | :---- | :---- | :---- |
| R13 Keycloak database and realm | Identity / Platform | keycloak runtime vào DB IdP riêng; IAM adapter chỉ admin API actions cụ thể | Cấm mọi domain DB role đọc credential; không realm-admin runtime; quyền provisioning/revoke phải có mapping endpoint và test. |
| R14 Blob quarantine | MED / Platform | med-upload cấp SAS một blob; med-scan đọc đúng upload; med-promote đọc blob sạch | Browser chỉ create/write key tạm với TTL và HTTPS; không list/read/delete; scan không tự promote khi chưa hợp lệ. |
| R15 Blob ready và file versions | MED / Platform | med-read read; med-promote write; med-cleanup delete version sau ledger gate | Domain service chỉ gọi MED. Runtime read không delete; không SAS tải CV/evidence; cleanup dữ liệu thật bị khóa khi retention chưa duyệt. |
| R16 RabbitMQ vhost, exchanges, queues, retry and DLQ | Producer \+ consumer / Platform | Relay publish event riêng; consumer read queue riêng; deployer declare/bind; replay identity theo ticket | Không guest/admin/configure cho runtime; eventType ACL cần routing ACL và topology cố định; xem §27. |
| R17 OpenSearch job/company indexes | SRCH / Platform | srch-query đọc alias cụ thể; srch-indexer ghi index cụ thể; srch-reindex tạo index và đổi alias theo release job | Không quyền engine cho FE/REC/AI/GOV; cấm cluster all, wildcard index; quyền index không thay owner filtering. |
| R18 Redis feed cache | FE / Platform | fe-cache client: feed candidate IDs và cache tái tạo thuộc FE | Namespace key aresa:\<env\>:fe:; TTL; không private body làm nguồn cấp quyền. |
| R19 Redis realtime registry and PubSub | MSG / Platform | msg-registry đọc/ghi mapping TTL; msg-delivery publish/subscribe channel MSG | Key aresa:\<env\>:msg: và channel cùng namespace; channel ACL tách key ACL; không lưu transcript bền vững. |
| R20 Redis edge rate limit | Platform | gateway-ratelimit đọc/ghi counter namespace edge | Key aresa:\<env\>:edge:; không cấp Gateway quyền cache FE/MSG hoặc database domain. |
| R21 Azure OpenAI deployments Japan East | AI / Platform | ai-inference chỉ inference/embedding trên deployment chốt | Không deployment admin, account keys hoặc Global failover; các service khác không egress model. |
| R22 ACS Email sender and callbacks | NOT / Platform | not-delivery gửi từ sender/domain đã xác minh; callback ingress có xác thực | Không cấp SEND cho IAM/GOV/REC trực tiếp; callback kiểm signature/dedup; không log OTP/body. |
| R23 Key Vault, External Secrets and certificates | Platform / Security | ESO identity đọc từng secret của môi trường/service; cert issuer cấp certificate theo identity | Pod đọc secret được mount; không list/get mọi Kubernetes Secret hoặc mọi Vault secret; rotation có revoke credential cũ. |
| R24 Kubernetes namespaces and service accounts | Platform | Mỗi service/component/env dùng service account riêng; NetworkPolicy theo luồng được duyệt | Runtime không cluster-admin, pods/exec, impersonate hay sửa RBAC/NetworkPolicy; token API không cần thì không mount. |
| R25 ACR, CI and GitOps | Platform | CI OIDC push repository/service; kubelet pull; Argo CD deploy namespace đã duyệt | CI không mặc định đọc dữ liệu production; deploy identity tách khỏi app identity và data role. |
| R26 Telemetry and audit sink | Platform \+ data owner | Runtime gửi collector; Loki và Tempo có Blob container riêng và workload identity riêng; audit append | Collector không tự có Blob role; MED không đọc telemetry containers, Loki/Tempo không đọc MED files. Không CV/token/OTP/prompt/chat body; raw audit read/export quyền riêng. |
| R27 Backup, restore and deletion ledger | Platform \+ data owner | Backup identity snapshot resource cụ thể; restore identity vào môi trường cách ly | arc42 §7.9 chốt PostgreSQL PITR và Blob soft delete 14 ngày, không phải retention nghiệp vụ. Kiểm tombstone/usage/current auth trước traffic; không restore grant cho ứng dụng. |

## **23.3 Authority của file usage**

| Usage ID và owner | Purpose route token | Điều kiện đọc | Vòng đời và gate |
| :---- | :---- | :---- | :---- |
| F01 PRO | profile-asset, primary-cv | PrimaryCV chính chủ; field privacy; APPLICATION/AI\_ANALYSIS grant chỉ sau lựa chọn | PrimaryCVReleased không xóa ApplicationCV; A23 là gate recovery. |
| F02 ORG | verification-evidence, company-asset | Reviewer/page action đúng request/company; evidence qua proxy | Không trả internalNote/giấy tờ cho service có CompanyChanged; A23 gate recovery. |
| F03 REC | application-cv | Candidate chủ đơn hoặc actor tuyển dụng đúng company/job; AI SCREENING grant | Version/hash bất biến; không giải quyết bằng quyền đọc primary của PRO. |
| F04 FE | post-attachment | Audience, block, wrapper và bài gốc hiện hành | HOLD A22 callback trước bật đọc file/usage. |
| F05 MSG | message-attachment | Participant, conversation, block policy đã chốt | HOLD A22; không có URL download lâu dài trong transcript. |
| F06 AI | knowledge-source, ai-output | Company/source/task \+ inputVersion \+ purpose/consent; AI sở hữu KnowledgeSource/CompanyBotConfig | HOLD A22/G04; quyền page qua ORG A05/A06, không đổi owner nguồn thành ORG. |
| F07 GOV | report-export | Admin report scope, filter/watermark của export; kiểm lại khi tải | HOLD A22; report scope không bao gồm raw CV/evidence. |

F tokens là tên binding đề xuất, cần ánh xạ một-một với enum purpose của schema release. Một fileVersion có thể có nhiều usage; quyền PrimaryCV và ApplicationCV luôn khác nhau. MED chọn domain authority từ ledger server, không từ ownerService do client tự khai. Container ready/quarantine là tài nguyên tách để cưỡng chế quyền; các prefix bên trong container chỉ là phân loại nếu chưa có cơ chế authorization hỗ trợ.

# **24 Workload Identity and Operational Access**

| ID và principal | Quyền tối thiểu | Điều kiện vận hành |
| :---- | :---- | :---- |
| O01 Migration mỗi service | DDL database/schema đúng owner; Flyway cho 11 service Java, Alembic cho AI | Job theo release; không login role owner gắn vào API; khóa migration ledger; không grant chéo DB. |
| O02 Outbox relay mỗi producer | SELECT/UPDATE cột lease/status trên outbox owner \+ publish E rows | Không UPDATE bảng nghiệp vụ; secret DB/broker riêng; publisher confirm và mandatory routing. |
| O03 Consumer mỗi queue | Read/ACK queue được bind \+ inbox/projection owner | Không declare/bind/delete topology; ACK sau commit; Rabbit queue read có thể cho purge, xem §27. |
| O04 MED scanner and parser | Read quarantine/job input, write scan result qua interface MED | Không egress Internet tùy ý; no ready read/delete; updater chữ ký là job tách riêng. |
| O05 MED cleanup | Delete đúng immutable Blob version đã DELETING; cập nhật ledger riêng | JIT/worker identity chuyên dụng; HOLD khi retention/hold/unknown operation chưa giải quyết. |
| O06 SRCH reindex operator | StartReindex/GetReindexStatus và worker tạo index/alias được duyệt | Không REC/ORG DB read; có watermark, kiểm quyền và rollback alias; HOLD A31 nếu snapshot API thiếu. |
| O07 DLQ inspect and replay | Inspect queue owner; replay từng route/window từ approved job | JIT hết hạn, ticket, owner duyệt; giữ eventId; không xóa inbox; không replay security để gửi OTP cũ. |
| O08 Platform provisioner | Tạo resource/role/binding đúng release manifest | Control plane không là quyền business read; credential tách khỏi runtime; log thay đổi và diff. |
| O09 Support read and incident break glass | Mặc định metrics/metadata; raw data chỉ resource/time window được duyệt | Security \+ data owner, lý do, hết hạn và hậu kiểm; không gán admin platform thành đọc mọi CV/chat. |
| O10 Backup and restore operator | Backup chọn resource; restore cách ly; riêng quyền KMS/Key Vault nếu cần | Drill có audit, reconciliation và revoke thử nghiệm; không dùng production runtime credential. |

Keycloak xác thực người dùng; Entra Workload ID cấp quyền Azure cho workload; mTLS định danh caller nội bộ. Ba cơ chế này có mapping riêng và không hoán đổi role cho nhau. Không dùng chung credential giữa API, migration, relay, scanner, cleanup hoặc replay. Background task sử dụng task grant gắn purpose/resource/version với thời hạn và hành vi revoke được duyệt; không giữ user token vô thời hạn.

# **25 Service Access Matrix cho API**

Bảng là allowlist method ở callee. A14/A15 và mọi target chứa dấu phẩy phải expand từng target; không cấp tất cả method của service. Port/proto package đầy đủ là binding G01. Các operation business từ browser đi qua Gateway tới owner, có user policy riêng; quyền chuyển tiếp mạng của Gateway không cấp cho nó quyền nội bộ của mọi service.

| ID và trạng thái | Caller tới owner | Operation | Điều kiện và nguồn |
| :---- | :---- | :---- | :---- |
| A01 BIND | PRO, ORG, REC, NET, FE, MSG, SRCH, AI, NOT, MED, GOV → IAM | ValidateSession | Mỗi request nhạy cảm; subject/session/action hợp lệ; không sử dụng service token làm quyền người dùng. Nguồn: §1, §3 |
| A02 BIND | GOV → IAM | EnforceAccountAccess GetOperationStatus | LOCK/UNLOCK theo decisionId, admin scope, expectedVersion; reason bắt buộc cho LOCK. Nguồn: §3, §13 |
| A03 BIND | FE, SRCH, REC, AI, NET, ORG, GOV → PRO | BatchVisibleProfiles | Viewer hiện hành; fields allowlist; AI phải có purpose; SRCH chưa được suy thành quyền index profile. NET/ORG/GOV chỉ DTO hiển thị theo SFS, không admin PII. Nguồn: §3; SFS §5–7, §9, §15 |
| A04 BIND | REC, AI → PRO | GetPrimaryCvReference | Chính chủ chọn version; APPLICATION hoặc AI\_ANALYSIS; không cho recruiter đọc primary tùy ý. Nguồn: §3 |
| A05 BIND | REC, MSG, FE, AI, MED → ORG | AuthorizePageActions | companyId từ tài nguyên server; actions thuộc catalogue ORG đã duyệt; ORG là authority. Nguồn: §4 |
| A06 BIND | SRCH, PRO, REC, NET, FE, AI, GOV → ORG | BatchVisibleCompanies | Viewer và trạng thái page hiện hành trước trả dữ liệu hiển thị; không membership dump, evidence hoặc internalNote. Nguồn: §4, §11; SFS §5–15 |
| A07 BIND | GOV → ORG | DecideVerification | Platform reviewer scope riêng với page role; requestVersion; lý do/internalNote theo field permission. Nguồn: §4, §13 |
| A08 BIND | PRO, ORG, FE, MSG, AI → NET | BatchRelationshipFacts | Tối đa batch contract; facts đúng viewer; AI purpose recommendation; timeout không fallback allow. Nguồn: §9; arc42 §5; SFS §6, §9 |
| A09 BIND | SRCH, AI → REC | BatchVisibleJobs | Current visibility/eligibility; AI purpose JD/match; không trả answers hoặc notes. Nguồn: §5, §11 |
| A10 BIND | AI → REC | ReadScreeningInput | applicationId/inputVersion/criteriaVersion và SCREENING grant; không notes; chỉ đơn trong task. Nguồn: §5 |
| A11 BIND | MSG → REC | AuthorizeContact | Actor đại diện đúng company và application; MSG tiếp tục kiểm ORG/NET. Nguồn: §5, §10 |
| A12 BIND | PRO, ORG, REC, FE, MSG, AI, GOV → MED | ReserveFileUsage FinalizeFileUsage AbortFileUsage ReleaseFileUsage GetOperationStatus GetFileState | Chỉ owner usage/file, purpose F01–F07; durable operation trước reserve; status khi timeout theo đúng operation; terminal state/version bảo vệ. Nguồn: §7–8 |
| A13 BIND | PRO, ORG, REC, FE, MSG, AI, GOV → MED | ReadUsageContent | usage/version cụ thể, delegation/purpose; MED lấy owner từ ledger rồi callback; không Blob credential cho caller. Nguồn: §8 |
| A14 BIND | MED → PRO,ORG,REC | AuthorizeFileRead | Callback chỉ đọc; subject/purpose/usage kiểm tại owner; không gọi MED ngược. Target tách thành 3 grant. Nguồn: §3–5, §8 |
| A15 BIND | MED → REC,IAM | GetOperationStatus | REC: đối soát usage theo operation; IAM: chỉ operation scope được contract cho phép. Không đọc mọi operation. Nguồn: §3, §5–8 |
| A16 BIND | AI → MSG | ReadConversationContext | BOT\_REPLY; chỉ conversation/task hiện hành, transcript tối thiểu, modeVersion đúng. SUPPORT cần grant riêng. Nguồn: §10–11 |
| A17 BIND | GOV → FE | ApplyModerationDecision | KEEP/REMOVE; decisionId/expectedVersion; không RestorePost. Nguồn: §9, §13 |
| A18 BIND | REC → AI | StartAnalysis GetTaskResult | SCREENING; input/criteria version và grant đúng company/application; không đổi stage; caller chỉ đọc task được giao. Nguồn: §11; SFS §8 |
| A19 BIND | MSG → AI | GenerateBotReply | Company/conversation/input/knowledge version \+ modeVersion; kết quả qua E16, không dual binding. Nguồn: §10–11 |
| A20 BIND | IAM → NOT | CreateSecurityDelivery GetDeliveryStatus | Kênh riêng, recipientRef/template allowlist; OTP không đi domain bus hoặc log; Keycloak qua IAM adapter. Nguồn: §12 |
| A21 HOLD | GOV → IAM,PRO,ORG | Admin read DTO | Thiếu operation/field allowlist có kiểu cho owner API; không thay bằng generic dump hoặc DB grant. Nguồn: §12 |
| A22 HOLD | MED → FE,MSG,AI,GOV | AuthorizeFileRead GetOperationStatus | Cần cụ thể hóa callback cho PostAttachment, MessageAttachment, AI source/output, ReportExport trước bật usage tương ứng. Nguồn: §7–8; SFS §12 |
| A23 HOLD | MED → PRO,ORG | GetOperationStatus | Ngữ nghĩa recovery có trong CT-MED nhưng chưa có method typed tại CT-PRO/ORG; phải chốt trước bật reserve của owner đó. Nguồn: §3–4, §7 |
| A24 HOLD | IAM → PRO | Onboarding projection command | Chưa có operation typed; không ghi database PRO; chỉ bật sau hợp đồng idempotent được duyệt. Nguồn: SFS §4; arc42 §5 |
| A25 HOLD | PRO → IAM | Contact verification proof | Chốt action, chứng thực một lần và target email; không cấp Keycloak admin cho PRO. Nguồn: SFS §5; arc42 §5 |
| A26 HOLD | ORG → PRO,NET | Employee association and invitation facts | Chốt DTO employee/connection được phép, actor/company scope, cardinality và method. Nguồn: SFS §7 |
| A27 HOLD | NET → AI | Recommendation ranking and feedback | Chốt input tối thiểu/consent và schema; không cấp SQL NET cho AI. Nguồn: SFS §9 |
| A28 HOLD | NOT → IAM,MSG | Recipient or challenge reference and mute query | Chốt recipient/template scope, biến security, mute contract; không broad account/transcript read. Nguồn: SFS §11 |
| A29 HOLD | IAM, ORG → PRO,REC,NET,FE,MSG,AI,NOT,MED,GOV,SRCH | Lifecycle fence and participant commands | Đây là tập ứng viên cạnh, không Cartesian allow; phải chốt riêng từng caller/target/action, ACK và grant sau revoke, in-flight policy. Nguồn: §1, §4; SFS §16 |
| A30 HOLD | FE, PRO → GOV | CheckContent | Tên logic SFS; cần typed schema gắn contentHash/policyVersion; chưa xác minh được verdict thì không publish. Nguồn: §9; SFS §5, §10 |
| A31 HOLD | SRCH → REC,ORG | Snapshot and changes after watermark | Chốt API backfill/changelog consistent với snapshot; không scan owner DB bằng credential SRCH. Nguồn: §11, §17 |
| A32 HOLD | GOV → AI | Moderation request and result | Chưa có kind trong CT-AI StartAnalysis; cần policy/confidence/evaluation, input tối thiểu và schema riêng; GOV không gọi provider trực tiếp. Nguồn: SFS live §15, §17.4 |
| A33 HOLD | GOV → REC | Moderation enforcement | Scope post/job chưa chốt; không cấp TransitionJob thay cho moderation; cần action/schema/expectedVersion và status cụ thể. Nguồn: SFS live §17.4, §18.2 |
| A34 HOLD | FE → AI | Feed ranking and recommendation | Cần method/typed input/purpose; không cấp direct model, vector hoặc dữ liệu nguồn ngoài quyền. Nguồn: SFS §10 |
| A35 BIND | AI, GOV → MED | CreateUpload CompleteUpload | Chỉ artifact do caller tạo: AI draft/output được cho phép; GOV REPORT\_EXPORT; scan/READY và usage protocol bắt buộc. Nguồn: §8, §11, §13 |
| A36 BIND | PRO → AI | GetTaskResult | Kết quả CV/draft được chính chủ chọn, task grant; cập nhật PrimaryCV vẫn qua PRO và cần người dùng chấp thuận. Nguồn: §11; SFS §5 AI05 |
| A37 BIND | PRO → SRCH | SuggestCompanies | Chỉ gợi ý company công khai/được xem; ORG hydrate; không direct index. Nguồn: §11; SFS §5 |
| A38 BIND | AI → SRCH | SearchJobs | Candidate retrieval đúng purpose; REC lọc hiện trạng/visibility; không direct OpenSearch. Nguồn: §11; SFS §6 |
| A39 BIND | PRO, GOV, NET → FE | BatchVisiblePosts | PRO featured kiểm bài gốc; GOV review theo quyền nội dung; NET post-origin context tối thiểu; không quyền đọc mọi bài. Nguồn: §9; SFS §5, §9, §15 |
| A40 HOLD | IAM → ORG | Last administrator closure guard and fence | Chốt operation/ACK bền vững và định nghĩa admin đủ điều kiện; không coi một read membership là fence. Nguồn: §4; SFS §16 |
| A41 HOLD | GOV → FE,ORG | Enforcement operation status | Cụ thể hóa method/status typed theo decisionId và owner scope; không giả GetOperationStatus đã có ở mọi service. Nguồn: §13 |
| A42 HOLD | NOT → PRO,ORG,REC,NET,FE,AI,GOV | Notification recipient and template facts | Chốt từng cạnh/source event, recipientRef, template/variables field allowlist; chỉ phát sinh từ workflow đã duyệt, không generic resource read. Nguồn: §12; SFS §11 |
| A43 HOLD | AI → REC | Full JD and recommendation context | BatchVisibleJobs chỉ có summary; cần schema field allowlist cho JD/criteria/hidden-job facts khi tác vụ cần; không đọc SQL REC. Nguồn: §5, §11; SFS §6 |
| A44 BIND | FE → NET | SetFollow | Unfollow từ menu bài; target MEMBER/COMPANY từ dữ liệu server, desiredState=false và user delegation; FE không giữ FollowEdge riêng. Nguồn: §9; SFS UC-FE-17 |
| A45 HOLD | MSG → AI | Resolve bot reply content | BotReplyProposed chỉ có replyRef; phải chốt method/DTO nội dung theo replyId/taskId/conversation/inputVersion trước consumer commit message. Không dùng generic task dump. Nguồn: §10–11, §16 |
| A46 HOLD | GOV → IAM,PRO,ORG,REC,NET,FE,MSG,AI,NOT,MED | Metric and admin activity facts | Tập ứng viên nguồn; chốt từng chỉ số, field, watermark và scope theo API/projection. Không biến dashboard thành đọc dữ liệu mọi owner; không CV/chat/notes thô. Nguồn: §12–13; SFS §15 |

A12 không bỏ qua các gate callback/status A22/A23. Khi workflow file cần callback hoặc recovery chưa có typed contract, toàn bộ enablement workflow đó giữ HOLD, dù tên ReserveFileUsage đã có. AI không được SetPrimaryCvReference, SubmitApplication thay người dùng, TransitionJob hoặc đổi application stage. GOV không được ghi trực tiếp Account, PageVerification hoặc Post; command phải đi qua owner.

Cạnh browser/Gateway tới MED gồm CreateUpload, CompleteUpload, GetFileState và ReadUsageContent với user/session/purpose/resource scope; không cấp Reserve/Finalize/Abort nội bộ trực tiếp cho browser. Browser tới AI StartAnalysis cho CV\_ANALYSIS/CV\_MATCH và GetTaskResult theo grant chính chủ; SCREENING qua REC. Những REST operation khác theo OpenAPI owner và CT §§3–13; không suy API routing thành service-to-service quyền gọi thay user. IAM gateway session check được map riêng nếu Gateway thực hiện; các owner vẫn phải gọi A01.

# **26 Event and Queue Access Matrix**

Topic exchange domain.events.v1 và exchange tác vụ tasks.v1 là tên kế thừa; tách vhost aresa.\<env\> là đề xuất binding. eventType giữ nguyên canonical catalog. Route trong bảng là allowlist đề xuất, ngoại trừ recruitment.application.submitted.v1 và profile.changed.v1 đã có ví dụ nguồn. media.file.ready.v1 trong arc42 là ví dụ thô: thay bằng route có owner/purpose để giới hạn subscriber, cần thay binding và kiểm compatibility trước release; không cấp broad route cũ song song.

Mỗi (consumer, event route literal) có queue q.\<consumer\>.\<event-token\>.v1; môi trường nằm trong vhost. Queue not.application.v1, ai.screening.v1, gov.application.v1 là ví dụ cũ có thể giữ nếu binding tương đương. Nhiều replica cùng consumer cạnh tranh trong queue; các service khác nhau có queue khác nhau. Đề xuất retry.\<consumer\>.\<event-token\>.v1 và dlq.\<consumer\>.\<event-token\>.v1; tên đầy đủ và TTL/DLX được khóa trong manifest. Runtime không tự tạo/bind queue.

| ID và producer | eventType và routing key | Consumer được thiết kế | Điều kiện và trạng thái |
| :---- | :---- | :---- | :---- |
| E01 IAM | AccountRegistered iam.account.registered.v1 | GOV, NOT | BIND. Chỉ userId, registeredAt, accountKind. Nguồn: §15 |
| E02 IAM | AccountAccessRevoked iam.account.access-revoked.v1 | PRO, ORG, REC, NET, FE, MSG, SRCH, AI, NOT, MED, GOV | BIND. Invalidation; không thay ValidateSession; scope SESSION phải có sessionId. Nguồn: §15 |
| E03 PRO | ProfileChanged profile.changed.v1 | FE | BIND. Chỉ publicDisplay/shareActivity; SRCH profile subscription giữ HOLD đến scope search được duyệt. Nguồn: §15 |
| E04 PRO | PrimaryCVChanged profile.primary-cv.changed.v1 | MED | BIND. Reconcile refs; AI chỉ subscribe khi có task/purpose grant riêng, không tự phân tích mọi CV. Nguồn: §15 |
| E05 ORG | CompanyVerificationDecided organization.verification.decided.v1 | NOT, GOV | BIND. Không internalNote; reason qua DTO riêng có quyền. Nguồn: §15 |
| E06 ORG | PageRoleChanged organization.page-role.changed.v1 | REC, MSG, FE, AI | BIND. Invalidation; company/member version, không là authority. Nguồn: §15 |
| E07 REC | ApplicationSubmitted recruitment.application.submitted.v1 | MED, AI, NOT, GOV | BIND. Giữ payload §14; không CV bytes/answers; AI phải lấy input qua A10. Nguồn: §14–15 |
| E08 REC | JobChanged recruitment.job.changed.v1 | SRCH, AI | BIND. Snapshot/version guard; eligibility cuối ở REC. Nguồn: §15 |
| E09 NET | ConnectionAccepted network.connection.accepted.v1 | FE, NOT, AI | BIND. Một fact cho một pair; AI purpose recommendation còn gate dữ liệu. Nguồn: §15 |
| E10 FE | PostRemoved feed.post.removed.v1 | FE, NOT | BIND. SRCH subscribe chỉ khi post index được duyệt; baseline job/company không cần. Nguồn: §15 |
| E11 MSG | MessageAccepted messaging.message.accepted.v1 | NOT | BIND. Chỉ IDs/mode/sequence; BOT task tới AI qua A19; không thêm subscription AI mặc định. Nguồn: §16 |
| E12 MSG | HandoffRequested messaging.handoff.requested.v1 | NOT, AI | BIND. Cancel best effort; guard cuối tại MSG. Nguồn: §16 |
| E13 MSG | RecruitingMessageSent messaging.recruiting-message.sent.v1 | REC | BIND. ContactHistory qua inbox; không chat body. Nguồn: §16 |
| E14 SRCH | ReindexCompleted search.reindex.completed.v1 | GOV | BIND. Technical observability; operator xem qua dashboard, không broker admin. Nguồn: §16 |
| E15 AI | AIAnalysisCompleted ai.analysis.completed.\<target\>.v1 | REC, PRO, NOT | BIND. Ba route literal rec/pro/not; mỗi message chỉ đến target có task scope; tách projection payload nếu recipient không cần inputRef. Nguồn: §16 |
| E16 AI | BotReplyProposed ai.bot-reply.proposed.v1 | MSG | BIND. Binding kết quả duy nhất; MSG handler kiểm modeVersion/replyId. Không thêm RPC kết quả thứ hai. Nguồn: §10, §16 |
| E17 NOT | NotificationDeliveryChanged notification.delivery.changed.\<owner\>.v1 | Chưa mở | HOLD. Expand owner từ danh sách workflow đã duyệt; unresolved owner không subscribe; không địa chỉ/body/OTP. Nguồn: §16 |
| E18 MED | FileReady media.file.ready.\<owner\>.\<purpose\>.v1 | PRO, ORG, REC, FE, MSG, AI, GOV | BIND. Tách route theo F01–F07; chỉ owner của upload/usage nhận; validator so routing với ledger/payload. Nguồn: §16 |
| E19 MED | FileRejected media.file.rejected.\<owner\>.\<purpose\>.v1 | PRO, ORG, REC, FE, MSG, AI, GOV | BIND. Như E18; reason an toàn, không bytes/parser stack. Nguồn: §16 |
| E20 GOV | ModerationActionRequested governance.action.requested.\<owner\>.v1 | IAM, FE, ORG | HOLD. HOLD: chọn RPC A02/A07/A17 cho enforcement; không mở thêm async đường ghi trùng. Nếu đổi binding phải chốt action/schema từng owner. Nguồn: §16 |
| E21 GOV | ModerationActionCompleted governance.action.completed.v1 | NOT, GOV | BIND. Chỉ sau ACK/đối soát APPLIED; không suy publish là đã thi hành. Nguồn: §16 |
| E22 PRO | ProfileVisibilityChanged profile.visibility.changed.v1 | Chưa mở | HOLD. Payload chưa khóa; chỉ mở sau schema/version và consumer scope được duyệt. Nguồn: §15 |
| E23 ORG | CompanyChanged,CompanyDeactivated organization.company.\<event\>.v1 | Chưa mở | HOLD. Tách hai literal event routes; typed payload/tombstone và consumer SRCH/AI cần phê duyệt. Nguồn: §15 |
| E24 REC | JobPublished,JobClosed recruitment.job.\<event\>.v1 | Chưa mở | HOLD. Chốt schema và dùng chung version discipline; không dual count với JobChanged. Nguồn: §15 |
| E25 NET | NetworkChanged network.changed.v1 | Chưa mở | HOLD. Chốt typed facts/snapshot và consumer; không wildcard network.\#. Nguồn: §15 |
| E26 REC | HiddenJobChanged recruitment.hidden-job.changed.v1 | Chưa mở | HOLD. Chốt consumer AI/SRCH theo use case, quyền user và payload tối thiểu. Nguồn: SFS §8, §13 |
| E27 REC | ApplicationStageChanged recruitment.application-stage.changed.v1 | Chưa mở | HOLD. Chốt NOT/GOV projection và fields; không tự bổ sung notes hoặc AI stage mutation. Nguồn: SFS §8 |
| E28 NET | FollowChanged network.follow.changed.v1 | Chưa mở | HOLD. Chốt FE/AI consumer, owner scope/version trước mở subscription. Nguồn: SFS §9 |
| E29 FE | EngagementChanged feed.engagement.changed.v1 | Chưa mở | HOLD. Chốt AI/GOV projection, kiểu fact/delta/snapshot và dedup; không publish chat/PII. Nguồn: SFS §10 |

Expand E15 thành 3 routing key literal với target rec, pro, not; mỗi queue chỉ bind target tương ứng. E18/E19 expand theo đúng từng cặp owner/purpose F01–F07 và chỉ workflow đã qua gate. Consumer riêng không tự bảo vệ payload nếu đều nhận cùng route: payload phải đủ tối thiểu cho mọi subscriber trên route đó; cần bí mật hơn thì dùng route/DTO khác được owner duyệt. Broker không kiểm companyId trong JSON; producer/consumer validator vẫn kiểm producer, eventType, schema, tenant, version và purpose trước side effect.

ApplicationSubmitted chứa candidateId, reservationId và fileVersion. Trước mở queue NOT/GOV, data owner phải xác nhận nhu cầu từng field hoặc tạo event projection/payload và routing riêng có schema được duyệt; broker không tự redact dữ liệu khi giao cùng message cho nhiều queue. Lifecycle, usage-finalization, NotificationRequested và các event chỉ có tên trong SFS nhưng chưa có typed contract giữ HOLD, không cấp quyền bằng hậu tố \# hoặc wildcard.

IAM tới NOT security delivery dùng A20 qua kênh được xác thực; không publish OTP trên domain.events.v1. tasks.v1 giữ deny khi chưa có task schema/routing/producer/consumer cụ thể. BotReplyProposed dùng E16 một đường kết quả; enforcement GOV dùng RPC A02/A07/A17, E20 giữ HOLD. Alias BotAnswerReady, MediaReady, MediaRejected không được publish; adapter migration phải có grant riêng hữu hạn và giữ eventId.

# **27 Quy tắc chuyển đổi sang ACL hạ tầng**

## **27.1 Database và broker**

PostgreSQL: provisioner tạo NOLOGIN owner role và database riêng; runtime login role chỉ CONNECT database, USAGE schema được bind tại §22.1, DML trên danh sách table/column cần thiết, USAGE sequence khi cần. Revoke PUBLIC CONNECT/TEMP theo policy của từng database và CREATE trên schema; kiểm quyền kế thừa, role membership, function EXECUTE và default privileges của đúng role tạo object. Migrate bằng role riêng; không cấp pg\_read\_all\_data, pg\_write\_all\_data, superuser, BYPASSRLS hay extension creation cho runtime. Quyền DELETE audit/ledger và physical cleanup phải tách rõ. Cùng cluster không làm mất ranh giới database \[ACL-S1\].

RabbitMQ: ACL resource configure/write/read và topic authorization phải đồng thời được cấu hình. Producer write chỉ exchange đã nêu và topic write regex escape dấu chấm, neo ^...\$ cho từng route literal; không dùng .\* hoặc prefix rộng. Consumer read chỉ queue của mình; configure rỗng không tự đủ vì binding còn kiểm resource read/write, nên topology được provision trước và runtime không có tổ hợp quyền bind. Chặn publish qua default exchange amq.default, exchange retry/DLX trái scope và queue khác. Không giả định mọi backend/protocol hỗ trợ topic permission như nhau; kiểm trên phiên bản release \[ACL-S2\].

Read queue của RabbitMQ có thể bao gồm purge; không thể tuyên bố consume-only chỉ bằng native read regex. Cần proxy/policy chặn method purge, credential custody và phát hiện purge được phê duyệt, hoặc ghi nhận residual risk trong G05. Nếu yêu cầu tuyệt đối không purge mà control chưa enforce được thì HOLD. Retry/DLX phải có danh sách source/destination chính xác, danh tính thực thi và bài test broker mất kết nối; không cấp quyền publish mọi event cho worker chỉ để retry. Deployer, retry router và replay job có identity riêng; consumer nghiệp vụ không đọc DLQ mặc định \[ACL-S2\].

Retry/replay dùng return exchange riêng của consumer, bind duy nhất queue gốc; không republish thất bại của một consumer lên domain exchange cho mọi subscriber. Topology identity có quyền khai báo và DLX tối thiểu; ACK/NACK runtime không là lý do cấp rộng write DLX. Khi thu hồi broker credential/permission, đóng connection hiện hành hoặc kiểm hiệu lực trên session cũ để tránh quyền cache tiếp tục dùng. Kiểm độ an toàn dead-letter trên quorum theo cấu hình/version thật \[ACL-S2\].

## **27.2 Redis search và storage**

Redis: chốt command allowlist theo component, key patterns và Pub/Sub channel patterns riêng. Mẫu FE gồm GET/MGET/SET/DEL/EXPIRE/TTL trên key FE; registry MSG thêm HGET/HSET/HDEL chỉ khi implementation cần; delivery MSG PUBLISH/SUBSCRIBE trên channel MSG; edge INCR/EXPIRE với atomicity được kiểm. Không \+@all, allkeys, allchannels, KEYS/SCAN/FLUSH, CONFIG, ACL, MODULE hay script tùy ý. Lua/MULTI command cần thiết phải được review thêm và kiểm toàn bộ key. Key prefix đơn thuần hoặc Redis logical database không là ranh giới bảo mật \[ACL-S3\].

Azure Managed Redis: không mặc định capability Redis OSS tồn tại trên SKU đang dùng. Custom ACL theo tài liệu Microsoft tra cứu 20 09 2026 còn preview và có hạn chế phiên bản/module. G03 bắt buộc kiểm hỗ trợ thực tế cho keys và channels; không dùng accessString mặc định rộng. Nếu không enforce được các namespace thì dùng instance riêng cho FE, MSG và edge sau phê duyệt budget/capacity, hoặc giữ tính năng shared Redis ở HOLD \[ACL-S4\].

OpenSearch: query role chỉ đọc alias/index literal job/company; indexer chỉ bulk/upsert/delete projection được owner cho phép trên index hiện hành; reindex job mới có create-index/mapping/alias switch trong prefix release được duyệt. Không dùng quyền cluster all hoặc wildcard để xử lý lỗi 403\. Map action names theo security plugin/version thực tế; bảo vệ cả underlying index khi alias đổi. pgvector chỉ trong DB AI, lọc companyId/source/version trước truy hồi và kiểm quyền nguồn; cần index không làm AI có quyền dữ liệu mới.

Blob: data-plane RBAC tách control-plane role; role cấp ở scope container hoặc nhỏ hơn khi engine hỗ trợ. Prefix không tự thành ACL trong container phẳng. MED dùng identity riêng cho read, promote và cleanup; tránh Storage Blob Data Contributor cho thành phần chỉ đọc vì role đó rộng hơn. Quyền generateUserDelegationKey có scope riêng; identity mint SAS phải bị giới hạn và kiểm server chọn một blob/quyền/expiry. Browser SAS không list/read/delete và không bảo đảm max bytes; MED kiểm kích thước/scan thực trước READY. HTTPS/CORS đúng origin; private-endpoint-only thì phải upload qua proxy, không đồng thời hứa browser Internet upload trực tiếp \[ACL-S5\].

SAS là bearer capability có thể dùng lại trong thời hạn, không tự là one-use và không chịu IAM session gate trên mỗi PUT. Đóng upload tại MED không bảo đảm hủy tức thời SAS đã phát; READY phải gắn immutable version/checksum đã scan, không dùng byte mới ghi đè. Incident revoke delegation key có phạm vi ảnh hưởng nhiều SAS và cần kiểm độ trễ hiệu lực; không hứa thu hồi đồng bộ. Download nhạy cảm luôn qua proxy kiểm owner \[ACL-S6\].

## **27.3 Network provider và secrets**

| Luồng mạng | Allow thiết kế | Điều kiện |
| :---- | :---- | :---- |
| Internet → edge / Keycloak | HTTPS 443; WSS qua edge tới MSG; OIDC public endpoints | Không public gRPC, DB, broker management, Redis, search hoặc Key Vault. Admin console IdP theo đường vận hành riêng. |
| Gateway → owner REST/WSS | Chỉ route/method công khai đã đăng ký trong OpenAPI; port release | Không cho Gateway gọi arbitrary internal API; forwarded headers không là bằng chứng principal. |
| Service → service | Chỉ API row BIND đã đạt mọi gate; gRPC HTTP/2 mTLS, port trong manifest | NetworkPolicy L3/L4 không lọc method; callee policy xử lý action/delegation. HOLD rows không mở egress. |
| Service → datastore | DB owner TLS port 5432; RabbitMQ AMQPS 5671; Redis TLS và OpenSearch HTTPS port theo manifest | Tên host/port là binding; chặn port plaintext/management. DNS chỉ tới resolver cluster được chỉ định. |
| MED → Azure Blob / browser → upload blob | HTTPS 443 endpoint storage xác định; SAS một key | Download private qua MED; không mở outbound mọi Azure endpoint vì một account. |
| NOT → ACS Email; AI → Azure OpenAI | HTTPS 443 tới endpoint chính xác; AI Japan East deployment chốt | Không egress provider từ các service khác; không automatic region/model fallback. |
| Identity / ESO / telemetry / update jobs | JWKS/OIDC, Entra token endpoint, Vault, collector, Loki/Tempo tới Blob telemetry, chữ ký AV theo component | Liệt kê FQDN/port cần thiết; dùng egress gateway/firewall hoặc tính năng CNI thực có. NetworkPolicy chuẩn không là FQDN ACL. |
| AI knowledge URL ingestion / ORG URL validation | HOLD nếu chưa có adapter/policy/endpoint list; tách fetcher khỏi inference | Nếu được bật: chặn private/link-local/metadata IP, redirect/DNS rebinding và scheme tùy ý; không biến URL người dùng thành egress allow-all. |

Vùng baseline: application, PostgreSQL, Blob, Key Vault, ACR và Managed Redis ở Southeast Asia; Azure OpenAI ở Japan East. ACS có geography/data location riêng theo cấu hình provider, không được ghi thành cam kết xử lý trong một region duy nhất. Dùng encryption managed theo baseline; không tự thêm quyền customer-managed key/decrypt cho mọi service.

Network reachability, Azure data role và policy nghiệp vụ đều phải cho phép thì request mới thành công. NetworkPolicy không chứng minh quyền user, và Entra không tự kiểm companyId trong dữ liệu. Mount secret đúng workload và environment; ESO có grant hẹp theo secret hoặc vault đã tách. Workload không mặc định có get/list secrets qua Kubernetes API. Rotation kiểm cả credential mới hoạt động và credential cũ bị từ chối; log chỉ lưu identity/resource/result, không secret value.

# **28 Bàn giao vận hành và nghiệm thu**

| Gate | Owner và bằng chứng cần chốt | Điều kiện mở quyền |
| :---- | :---- | :---- |
| G01 Binding vật lý và artifact | Platform \+ từng owner. Namespace, SA, Entra objectId/federation, DB/role/object list, broker vhost/route/queue, indexes/alias, containers, FQDN/ports; proto full method và schema hash. | Mọi BIND chưa đủ trường vẫn deny; ký theo từng grant, không duyệt một wildcard. |
| G02 Hợp đồng còn thiếu | Owner mọi API/event row trạng thái HOLD. Typed operations/payload, role/action/field/purpose allowlist; file callback/status; lifecycle fence; backfill; moderation/ranking. | Không bật workflow phụ thuộc cho tới khi có contract và negative tests. |
| G03 Phân tách Redis | Platform \+ Security. Kiểm SKU/API/region hỗ trợ key và channel ACL; Azure Managed Redis custom ACL còn preview theo tài liệu tra cứu 20 09 2026\. | Nếu không cưỡng chế được, tách instance theo trust boundary sau duyệt capacity/budget; chưa đạt thì không dùng shared instance. |
| G04 Retention và dữ liệu AI | PO \+ Security \+ MED/AI/data owners. Retention theo purpose, backup/deletion ledger, consent/reuse, in-flight revoke/stream policy. | Không bật cleanup dữ liệu thật, secondary AI processing hoặc hứa revoke byte đã gửi trước khi chốt. |
| G05 Broker isolation và retry | Platform \+ producers/consumers. Broker version/backend, topic regex, default-exchange deny, retry/DLX loss mode, purge exposure, template schedule. | Phải chứng minh không publish giả producer và không nhận queue khác; retry/DLQ không mở đường vòng. |
| G06 Nghiệm thu và rollout | QA \+ Security \+ Platform \+ owner. AT01–AT12 và CT-T liên quan, config hashes, dry-run diff, rollback và signoff định danh. | Chưa có kết quả PASS thì đây là thiết kế chuyển đổi ACL, chưa phải chứng nhận production. |

Platform tạo manifest bindings theo từng environment từ aresa\_resource\_access\_matrix.json; artifact JSON này là danh mục thiết kế, không là policy executable. Bước 1: expand từng caller/target/event route và điền tên thật, hash contract. Bước 2: dựng diff ACL/IaC, kiểm default deny và quyền kế thừa. Bước 3: owner duyệt theo resource/purpose và Security review dữ liệu nhạy cảm. Bước 4: chạy dry-run và test staging cả allow/deny. Bước 5: apply từng nhóm nhỏ với revision rollback, giám sát access denied, delivery lag và workflow lỗi. Rollback không tự mở wildcard hoặc khôi phục grant đã bị thu hồi vì sự cố.

Bản ghi signoff của một grant gồm grantId, environment, principal, resource, action, conditions, sourceSchemaHash, configRevision, requestedBy, approvedByDataOwner, approvedByPlatformOrSecurity, approvedAt, expiresAt nếu JIT, testEvidence và rollbackRevision. Tên người duyệt và cấu hình môi trường do đội vận hành điền khi release; mọi trường bắt buộc còn trống giữ disable. Ngoại lệ có ticket, lý do, phạm vi nhỏ nhất, thời hạn và hậu kiểm; không sửa baseline thành broad allow.

## **28.1 Kiểm thử bắt buộc của matrix**

| Test | Kích thích | Kết quả bắt buộc | Truy vết |
| :---- | :---- | :---- | :---- |
| AT01 DB isolation | Từng runtime truy cập DB/schema khác, CREATE/ALTER/DROP, đọc IdP credentials | DENY; own operation vẫn hoạt động; audit không DELETE/UPDATE bằng app role. | CT-T26 |
| AT02 API and identity | Caller ngoài A row; method khác cùng service; audience/purpose giả; principal thiếu delegation | DENY tại callee kể cả đi thẳng service bỏ gateway. | CT-T01/02 |
| AT03 Tenant and field scope | Page B đọc ApplicationCV/evidence/AI source page A; profile private field; foreign conversation | Không body/byte/URL/snippet/count riêng tư. | CT-T02/25 |
| AT04 Revocation and outage | Revoke trước request mới; giữ cache cũ; IAM/ORG/NET timeout; resume download | Fail closed; in-flight theo policy được duyệt, không tuyên bố atomic RPC. | CT-T01/02/23 |
| AT05 Broker publisher | Giả event producer bằng route service khác; default exchange; sai owner/purpose suffix | Broker từ chối route hoặc validator parking trước side effect; không bypass bằng tasks/retry. | CT-T18/24 |
| AT06 Broker consumer and DLQ | Read queue khác; sửa bind; route \#; declare; purge; replay không ticket | DENY các quyền bị cấm; nếu native read cho purge phải chứng minh control bù đã duyệt; giữ eventId. | CT-T18/19 |
| AT07 Blob and file usage | Service REC/AI đọc Blob trực tiếp; browser SAS read/list/delete; key ngoài upload; malware | DENY; quarantine không READY; read MED chỉ đúng usage/version; cleanup giữ unknown/hold. | CT-T09–12/20 |
| AT08 Redis isolation | FE đọc key MSG/edge; MSG subscribe channel khác; SCAN/KEYS/FLUSH/CONFIG; script ngoài allowlist | DENY bằng ACL thật hoặc instance isolation; PubSub loss vẫn resume DB. | CT-T17/26 |
| AT09 Search and vector | REC ghi index; query principal đổi alias; raw CV/chat index; AI cross-company vector retrieval | DENY; current owner filtering; tombstone không hồi sinh. | CT-T19/25 |
| AT10 Cloud secrets and egress | Wrong Entra subject; Vault secret khác; non-AI gọi model; non-NOT gửi email; vùng khác | DENY; cert/secret rotation thu hồi identity cũ; callback giả không đổi delivery. | CT-T25/26 |
| AT11 Ops and restore | Runtime dùng migrator/replay/cleanup/restore; JIT hết hạn; restore dữ liệu đã xóa | DENY; restore reconciliation/deletion ledger trước traffic; audit thay đổi tồn tại. | CT-T12/23/26 |
| AT12 Positive regression and rollback | Submit/CV finalize, review verification, message/BOT, delivery, search reindex sau ACL | Luồng hợp lệ chạy đủ; không mất commit/outbox; rollback config không mở quyền hoặc xóa dữ liệu. | CT-T03–26 |

AT01–AT12 là test specification, chưa chạy trên hạ tầng. Mỗi bằng chứng lưu principal thực, config hash, resource/action, thời điểm, response/log đã lọc, allow case đối chứng và người review. Cross-product service × resource mặc định DENY phải được kiểm bằng ca đại diện và policy lint; service mới hoặc method mới không được kế thừa quyền tự động. Theo dõi drift giữa deployed grants và release manifest; rà soát lại khi thêm service, purpose, consumer, provider hoặc thay đổi schema.

## **28.2 Nguồn kỹ thuật cho cơ chế ACL**

ACL-S1 PostgreSQL Privileges: https\://www\.postgresql.org/docs/current/ddl-priv.html

ACL-S2 RabbitMQ Access Control: https\://www\.rabbitmq.com/docs/access-control

ACL-S3 Redis ACL: https\://redis.io/docs/latest/operate/oss\_and\_stack/management/security/acl/

ACL-S4 Azure Managed Redis access permissions: https\://learn.microsoft.com/en-us/azure/redis/configure-access-permissions

ACL-S5 Azure Blob role assignment: https\://learn.microsoft.com/en-us/azure/storage/blobs/assign-azure-role-data-access

ACL-S6 Azure user delegation SAS: https\://learn.microsoft.com/en-us/rest/api/storageservices/create-user-delegation-sas

Các nguồn cơ chế được đối chiếu ngày 20 09 2026; không tự nâng phiên bản stack trong arc42. Cấu hình chính xác phải kiểm trên version/SKU/backend của manifest môi trường. Matrix phân biệt quyền hạ tầng có thể cưỡng chế với điều kiện phải kiểm tại ứng dụng; không thay thế gate production ở mục 21\.

