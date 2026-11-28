# Kiến trúc C4 — Aresa: ORG, REC và Job Search

Phạm vi: hai backend `org-service` và `rec-service` cùng cấp với `frontend`, `app_mobile`, `job-search-service`. ORG dùng **2 bảng tối giản** theo xác nhận của bạn; REC dùng **3 bảng** trong sơ đồ đã gửi. Mỗi service có database PostgreSQL riêng; có thể đặt trên cùng máy chủ PostgreSQL. Các sơ đồ phân biệt code đã có và tích hợp chưa thực hiện.

C4 mô tả bốn mức Context, Container, Component và Code; không quy định Java phải có bốn lớp. Dự án chọn Controller → Service → Repository, Entity để ánh xạ database và DTO để nhận/trả API. Nguồn đối chiếu: [C4 model](https://c4model.com/), [ký hiệu sơ đồ](https://c4model.com/diagrams/notation).

## C1 — System context: Aresa

```mermaid
flowchart LR
    candidate["Ứng viên · Person<br/>Tìm việc và quản lý hồ sơ ứng tuyển"]
    recruiter["Nhà tuyển dụng · Person<br/>Xác minh doanh nghiệp, đăng việc và xét hồ sơ"]
    admin["Quản trị viên · Person<br/>Duyệt xác minh doanh nghiệp"]
    aresa["Aresa · Software System<br/>Nền tảng kết nối nghề nghiệp và tuyển dụng"]
    iam["IAM / hồ sơ người dùng · External Software System<br/>Cung cấp danh tính đã xác thực; chưa triển khai ở bước này"]
    candidate -->|Tìm việc và ứng tuyển| aresa
    recruiter -->|Quản lý doanh nghiệp và tuyển dụng| aresa
    admin -->|Chấp thuận hoặc từ chối xác minh| aresa
    aresa -.->|Kiểm chứng danh tính do IAM cấp| iam
```

Chú giải C1: ô `Person` là vai trò người dùng; ô `Software System` là hệ thống phần mềm; nét đứt là phụ thuộc bên ngoài cần cấu hình/tích hợp. Sơ đồ mô tả trách nhiệm nghiệp vụ, không khẳng định frontend đã gọi backend.

## C2 — Container: ứng dụng và database

```mermaid
flowchart TB
    users["Người dùng · Person<br/>Ứng viên, doanh nghiệp và quản trị viên"]
    iam["IAM · External Software System<br/>JWT issuer / JWK endpoint cần cấu hình"]
    subgraph aresa["Aresa — Software System boundary"]
        web["frontend · Container<br/>Next.js / React và BFF<br/>HTTP adapter cho ORG, REC, Search; chế độ cục bộ độc lập"]
        mobile["app_mobile · Container<br/>React Native / Expo<br/>Giao diện điện thoại đang dùng dữ liệu demo"]
        org["org-service · Container<br/>Java 21 / Spring Boot<br/>Doanh nghiệp, quyền chủ sở hữu, xét duyệt xác minh; cổng 8082"]
        rec["rec-service · Container<br/>Java 21 / Spring Boot<br/>Tin tuyển dụng, ứng tuyển và xử lý hồ sơ; cổng 8083"]
        search["job-search-service · Container<br/>Python / FastAPI / sentence-transformers<br/>BM25 + embedding đa ngôn ngữ + RRF; cổng 8080"]
        orgDb[("aresa_org · Container / Database<br/>PostgreSQL<br/>company_page, page_verification_request")]
        recDb[("aresa_rec · Container / Database<br/>PostgreSQL<br/>job, job_application, applicants")]
        searchData[("Search read model / index · Container / Data Store<br/>HTTP REC hoặc PostgreSQL/JSON → LanceDB<br/>Snapshot tin công khai, chỉ mục BM25/vector")]
    end
    users -->|Sử dụng qua trình duyệt| web
    users -->|Sử dụng trên điện thoại| mobile
    web -->|BFF: HTTP / JSON REST API, Bearer JWT| org
    web -->|BFF: HTTP / JSON REST API, Bearer JWT| rec
    mobile -.->|Dự kiến: HTTP / JSON REST API| rec
    web -->|BFF: HTTP / JSON search API| search
    web -.->|Adapter đăng nhập và me: HTTP / JSON, cần IAM thật| iam
    mobile -.->|Dự kiến: HTTP / JSON search API| search
    rec -->|HTTP / JSON: kiểm tra quyền và xác minh doanh nghiệp| org
    org -->|JDBC / SQL: chỉ truy cập dữ liệu ORG| orgDb
    rec -->|JDBC / SQL: chỉ truy cập dữ liệu REC| recDb
    org -.->|HTTP: lấy JWK, kiểm chữ ký JWT khi cấu hình IAM| iam
    rec -.->|HTTP: lấy JWK, kiểm chữ ký JWT khi cấu hình IAM| iam
    search -->|Python LanceDB API / psycopg SQL SELECT: nạp snapshot và tìm kiếm| searchData
    search -->|HTTP GET: chụp tin PUBLISHED khi dựng chỉ mục| rec
    search -->|HTTP GET: tên và trạng thái công ty khi dựng chỉ mục| org
```

Chú giải C2: mỗi ô `Container` là ứng dụng hoặc kho dữ liệu, không nhất thiết là Docker. Hình trụ là dữ liệu bền vững; nét liền là quan hệ đã có trong code, nét đứt là tích hợp cần bổ sung/cấu hình. HTTP/JSON là giao thức và định dạng API; ORG/REC truy cập PostgreSQL bằng JDBC/SQL, Job Search dùng SQLAlchemy/psycopg chỉ đọc. Không có FK hay JPA association xuyên database/service. Mô hình embedding chạy trong tiến trình Job Search và cache trọng số cục bộ; không cần HTTP service AI riêng.

## C3 — Component: org-service

```mermaid
flowchart LR
    client["Client / REC · Container<br/>HTTP client<br/>Đọc trang hoặc gửi yêu cầu được cấp quyền"]
    db[("aresa_org · Container / Database<br/>PostgreSQL<br/>2 bảng doanh nghiệp và xác minh")]
    subgraph org["org-service — Container boundary"]
        security["SecurityConfig + Actor · Component<br/>Spring Security / OAuth2 JWT<br/>Kiểm danh tính, issuer, audience và vai trò"]
        api["CompanyController + VerificationAdminController · Component<br/>Spring MVC / Bean Validation<br/>Nhận DTO, xác thực tham số và trả DTO/Problem Details"]
        service["CompanyService · Component<br/>Java / Spring transactions<br/>Quyền chủ sở hữu, vòng đời xác minh, idempotency và version"]
        persistence["CompanyPageRepository + PageVerificationRequestRepository · Component<br/>Spring Data JPA / Hibernate<br/>Ánh xạ Entity và khóa bản ghi cần cập nhật"]
    end
    client -->|HTTP / Bearer JWT cho API bảo vệ| security
    security -->|Java: chuyển yêu cầu hợp lệ| api
    api -->|Java: lệnh và truy vấn doanh nghiệp| service
    service -->|Java: đọc/ghi Entity trong transaction| persistence
    persistence -->|JDBC / SQL| db
```

Chú giải C3 ORG: các ô `Component` chạy trong cùng tiến trình Java; hình trụ là container database ngoài tiến trình. Trang công khai chỉ trả thông tin công khai và cờ `verified`, `canRecruit`. Bằng chứng, thông tin xác minh, lý do xử lý và dữ liệu quản trị yêu cầu đúng chủ sở hữu hoặc vai trò admin. Hai bảng tối giản không có thành viên doanh nghiệp: chỉ người tạo hoặc admin được quản lý.

## C3 — Component: rec-service

```mermaid
flowchart LR
    client["Client API · Container<br/>HTTP client<br/>Tìm việc, ứng tuyển hoặc quản lý tuyển dụng"]
    org["org-service · Container<br/>Spring Boot REST API<br/>Nguồn quyền sở hữu và trạng thái xác minh"]
    db[("aresa_rec · Container / Database<br/>PostgreSQL<br/>3 bảng tuyển dụng và ứng tuyển")]
    subgraph rec["rec-service — Container boundary"]
        security["SecurityConfig + Actor · Component<br/>Spring Security / OAuth2 JWT<br/>Kiểm danh tính và tạo ngữ cảnh người gọi"]
        api["JobController + ApplicationController · Component<br/>Spring MVC / Bean Validation<br/>Nhận/trả DTO, không xuất Entity trực tiếp"]
        service["RecruitmentService · Component<br/>Java / Spring transactions<br/>Vòng đời tin, ứng tuyển, shortlist, version và chống gửi lặp"]
        orgClient["OrgClient · Component<br/>Spring RestClient / JDK HTTP client<br/>Xác nhận quyền doanh nghiệp với timeout hữu hạn"]
        persistence["Job / Applicant / JobApplication repositories · Component<br/>Spring Data JPA / Hibernate<br/>Khóa theo ứng viên và lưu Entity"]
    end
    client -->|HTTP / Bearer JWT cho API bảo vệ| security
    security -->|Java: yêu cầu hợp lệ| api
    api -->|Java: lệnh và truy vấn tuyển dụng| service
    service -->|Java: kiểm quyền doanh nghiệp trước thao tác| orgClient
    orgClient -->|HTTP / JSON, chuyển Bearer token của người gọi cho kiểm quyền| org
    service -->|Java: đọc/ghi dữ liệu trong transaction| persistence
    persistence -->|JDBC / SQL| db
```

Chú giải C3 REC: phạm vi một ứng dụng REC; ORG và PostgreSQL là container bên ngoài tiến trình. Khi ORG lỗi/timeout, thao tác cần quyền doanh nghiệp bị từ chối với lỗi dịch vụ, không bỏ qua kiểm tra. GET tin công khai chỉ trả tin `PUBLISHED`; hồ sơ ứng tuyển chỉ dành cho ứng viên sở hữu hoặc nhà tuyển dụng có quyền tại ORG.

## C4 — Code và hợp đồng dữ liệu

ORG, REC và Job Search dùng Hexagonal (Ports & Adapters). REST và lịch tự đóng tin của REC đi qua inbound port. Nghiệp vụ khai báo outbound port cho dữ liệu và dịch vụ bên ngoài. Cấu hình runtime nối adapter tương ứng vào các port này.

| Service | Inbound port | Outbound port và adapter |
| --- | --- | --- |
| ORG | `CompanyUseCases` | `CompanyPages`, `VerificationRequests` qua Spring Data JPA |
| REC | `RecruitmentUseCases` | `Jobs`, `Applicants`, `JobApplications` qua Spring Data JPA và `RecruitmentAccess` qua HTTP đến ORG |
| Job Search | `SearchUseCases` | `SearchIndex` qua LanceDB, `CatalogSource` qua JSON/PostgreSQL/HTTP và `EmbeddingModel` qua E5 |

ORG và REC định nghĩa port trong `application/port/` và triển khai kết nối trong `adapter/`. Các entity hiện giữ ánh xạ JPA và lớp application giữ ranh giới transaction của Spring. Job Search đặt port trong `app/application/ports.py`, nghiệp vụ trong `app/application/` và kết nối trong `app/adapters/`. Cấu trúc này giữ nguyên hợp đồng HTTP và schema PostgreSQL.

| Chủ sở hữu | Bảng / khóa                                           | Trách nhiệm                                                                                                                                                                 |
| ---------- | ----------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| ORG        | `company_page.account_id` (PK), `company_id` (UNIQUE) | Giữ nguyên tên khóa trong ảnh; `account_id` là khóa bản ghi được service tạo, `company_id` là mã công ty dùng trong API/liên kết. Không tự suy diễn `account_id` là FK IAM. |
| ORG        | `page_verification_request.company_id` (PK/FK)        | Tối đa một yêu cầu hiện tại mỗi công ty; không bổ sung bảng lịch sử.                                                                                                        |
| REC        | `job.job_id` (PK)                                     | Tin tuyển dụng; `company_id` là tham chiếu logic đến ORG.                                                                                                                   |
| REC        | `applicants.id` (PK), `candidate_user_id` (UNIQUE)    | Định danh ứng viên trong REC; dữ liệu hồ sơ đầy đủ do IAM/PRO quản lý.                                                                                                      |
| REC        | `job_application.id` (PK)                             | FK nội bộ đến `job` và `applicants`; snapshot tại lúc ứng tuyển, trả lời và metadata CV.                                                                                    |

DTO không nhận `created_by_user_id`, `candidate_user_id`, quyền admin, trạng thái xác minh hay snapshot do client tự khai. Các giá trị này được lấy từ JWT đã kiểm chứng hoặc tạo trong service. `@Version` và version trong lệnh cập nhật tránh ghi đè thay đổi. Ràng buộc unique cho khóa gửi lặp và các index bổ trợ được ghi rõ trong SQL mẫu; SQL không tự chạy trên database của bạn.

## Chạy và giới hạn hiện tại

- Mỗi service có `.env.example`, Maven Wrapper và README riêng: [ORG](../org-service/README.md), [REC](../rec-service/README.md). `ddl-auto=validate` và `spring.sql.init.mode=never` giữ quyền tạo/sửa schema ở phía bạn.
- Schema đối chiếu ảnh: [ORG SQL](../org-service/docs/postgresql-schema.sql), [REC SQL](../rec-service/docs/postgresql-schema.sql). UUID tham chiếu IAM/PRO/tệp/công ty xuyên service chỉ là mã logic. Chưa kiểm tra quyền sở hữu CV tại dịch vụ tệp vì dịch vụ đó chưa có; API REC chỉ lưu metadata, không cung cấp tải tệp.
- JWT dùng chữ ký bất đối xứng từ JWK của IAM, kiểm issuer, audience, thời hạn và UUID subject. Claim `roles` là mảng `member`, `company`, `admin`. Khi chưa cấu hình IAM, API bảo vệ từ chối token; không có header giả mạo user/role hay tài khoản mặc định.
- ORG chỉ lưu yêu cầu xác minh hiện tại. Một idempotency key đã bị thay thế bởi lần nộp mới không có lịch sử vĩnh viễn; bổ sung lịch sử khi nghiệp vụ cần. REC giữ các lần ứng tuyển và khóa gửi lặp tương ứng.
- Thay đổi hồ sơ công ty đã duyệt làm mất trạng thái xác minh theo chính sách đã ghi ở ORG. Các thao tác tuyển dụng kiểm lại ORG; đọc danh sách tin công khai chưa tự đóng toàn bộ tin cũ khi công ty đổi trạng thái.
- Frontend đã có HTTP adapter và BFF tới ORG, REC, Job Search, bật bằng `NEXT_PUBLIC_DATA_SOURCE=api`. Không đọc localStorage hay hạ về dữ liệu cục bộ khi API lỗi. Mobile chưa nối ở bước này. IAM và quản lý tệp chưa triển khai. Job Search có nguồn `rec-api` lấy snapshot HTTP từ REC và ORG; phải dựng lại chỉ mục và khởi động lại sau thay đổi, chưa có đồng bộ sự kiện. [Tài liệu Job Search](../job-search-service/docs/architecture.md) mô tả chỉ mục hiện tại.

### Web BFF và ranh giới xác thực

Next.js giữ access token trong cookie HttpOnly, SameSite=Lax, Secure khi dùng HTTPS. JavaScript chỉ nhận danh tính từ `/api/auth/backend`; vai trò do IAM `/me` xác nhận. `/api/services/{org,rec,search}/...` chỉ gọi ba URL cấu hình phía server, chuyển tiếp Bearer từ cookie và Idempotency-Key, không tin các header user/role do trình duyệt tự khai. Yêu cầu ghi phải cùng origin và có JSON, giới hạn kích thước body. ORG/REC tiếp tục kiểm JWT và quyền nghiệp vụ; BFF không thay thế resource server.

Đăng ký doanh nghiệp tạo tài khoản IAM trước, sau đó mở bước tạo hồ sơ ORG và xác minh. Không giả định một transaction xuyên IAM/ORG; lỗi ở bước tạo hồ sơ có thể được thử lại độc lập. REC là nguồn dữ liệu gốc cho ứng tuyển; web luôn tải chi tiết REC bằng cùng UUID nhận từ tìm kiếm, rồi lấy tên công ty từ ORG. Bảng thống kê landing chỉ đếm tập tin đang hiển thị, không suy ra tổng thị trường từ một trang kết quả.

Các bài `frontend/tests/api-*.spec.ts` kiểm hợp đồng HTTP, version, idempotency, lỗi kết nối và ranh giới cookie bằng backend giả lập. Chưa có PostgreSQL/IAM chạy thật để xác minh tích hợp đầu cuối.
