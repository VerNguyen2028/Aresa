# Kiến trúc C4 — Aresa / Job Search Python

Phạm vi: job-search-service chuyển sang Python/FastAPI, tìm kiếm BM25 + embedding đa ngôn ngữ + RRF. ORG và REC vẫn là Java/Spring Boot. Web có lớp proxy HTTP; mobile chưa tích hợp. Indexer có thể đọc API REC/ORG khi xây snapshot, chưa có đồng bộ sự kiện hoặc thu hồi tức thời. C4 mô tả ranh giới, trách nhiệm và giao thức; DTO/Entity không phải container độc lập.

## C1 — System context

```mermaid
flowchart LR
    candidate["Ứng viên · Person<br/>Tìm việc và khám phá nghề nghiệp"]
    recruiter["Nhà tuyển dụng · Person<br/>Đăng và quản lý tin tuyển dụng"]
    admin["Quản trị viên · Person<br/>Xác minh doanh nghiệp"]
    aresa["Aresa · Software System<br/>Nền tảng nghề nghiệp và tuyển dụng"]
    candidate -->|Tìm công việc phù hợp| aresa
    recruiter -->|Cung cấp tin tuyển dụng| aresa
    admin -->|Kiểm duyệt doanh nghiệp| aresa
```

Chú giải: Person là vai trò người dùng; Software System là toàn bộ sản phẩm. Mức này mô tả nghiệp vụ, không khẳng định mọi tích hợp đã hoàn tất.

## C2 — Container

```mermaid
flowchart LR
    candidate["Ứng viên · Person<br/>Tìm việc"]
    subgraph aresa["Aresa — Software System boundary"]
        web["frontend · Container<br/>Next.js / React<br/>Giao diện và proxy HTTP"]
        mobile["app_mobile · Container<br/>React Native / Expo<br/>Giao diện ứng viên"]
        rec["rec-service · Container<br/>Java / Spring Boot<br/>Sở hữu dữ liệu tuyển dụng"]
        org["org-service · Container<br/>Java / Spring Boot<br/>Trang và trạng thái doanh nghiệp"]
        search["job-search-service · Container<br/>Python / FastAPI / sentence-transformers<br/>API công khai và tìm kiếm kết hợp; cổng 8080"]
        pg[("Search read model · Container / Database<br/>PostgreSQL<br/>job_search_documents, chỉ đọc")]
        index[("Search snapshot · Container / Data Store<br/>LanceDB / filesystem<br/>Tin công khai, chỉ mục BM25/vector")]
        models[("Model cache · Container / Data Store<br/>Filesystem<br/>Trọng số E5 được tải và cache")]
    end
    candidate -->|Trình duyệt| web
    candidate -->|Ứng dụng điện thoại| mobile
    web -->|HTTP / JSON GET API qua proxy| search
    mobile -.->|Dự kiến: HTTP / JSON GET API| search
    rec -.->|Chưa triển khai: đồng bộ tin công khai| pg
    search -->|HTTP GET khi xây snapshot: tin published| rec
    search -->|HTTP GET khi xây snapshot: tên và quyền tuyển dụng| org
    search -->|SQLAlchemy / psycopg / SQL SELECT khi nạp nguồn| pg
    search -->|LanceDB API: xây snapshot và truy vấn| index
    search -->|Đọc trọng số, suy luận trong tiến trình Python| models
```

Chú giải: container là ứng dụng hoặc kho dữ liệu, không nhất thiết Docker. Hình trụ là kho dữ liệu; nét liền là quan hệ có trong code; nét đứt là tích hợp chưa triển khai. Nguồn mặc định là JSON nội bộ; PostgreSQL hoặc REC/ORG HTTP chỉ dùng khi cấu hình. Lần tải mô hình cần Internet, suy luận sau đó chạy cục bộ. Embedding không phải HTTP service riêng.

## C3 — Component bên trong Job Search

```mermaid
flowchart LR
    caller["API client / trang demo · Container<br/>Trình duyệt hoặc HTTP client"]
    pg[("PostgreSQL · Container / Database<br/>Read model công khai")]
    sources["REC + ORG · Containers<br/>REST API công khai"]
    files[("LanceDB snapshot · Container / Data Store<br/>Chỉ mục BM25/vector bất biến")]
    weights[("Model cache · Container / Data Store<br/>E5 weights")]
    subgraph api["job-search-service — Container boundary"]
        controller["Controller + DTO · Component<br/>FastAPI / Pydantic<br/>Kiểm tham số, trả response và Problem Details"]
        service["SearchService · Component<br/>Python / cachetools<br/>Điều phối, RRF, cache, cursor có chữ ký"]
        repository["SearchRepository · Component<br/>LanceDB Python API<br/>BM25, vector và prefilter"]
        embedding["EmbeddingService · Component<br/>sentence-transformers / PyTorch<br/>Embedding truy vấn/tin, cache truy vấn"]
        catalog["CatalogRepository + JobSearchDocument · Component<br/>ijson / SQLAlchemy / urllib<br/>Đọc JSON/PostgreSQL/HTTP, kiểm dữ liệu"]
        indexer["Indexer · Component<br/>Python CLI / snapshot builder<br/>Xây và công bố snapshot hoàn chỉnh"]
    end
    caller -->|HTTP / JSON: GET jobs, suggestions, detail, health| controller
    controller -->|Python: gọi nghiệp vụ tìm kiếm| service
    service -->|Python: kết quả và metadata phân trang| repository
    repository -->|Python: embedding truy vấn ngữ nghĩa| embedding
    indexer -->|Python: CatalogEntry đã kiểm tra| catalog
    indexer -->|Python: embedding nội dung tin| embedding
    indexer -->|LanceDB API: xây snapshot mới| files
    repository -->|LanceDB API: đọc snapshot phục vụ| files
    catalog -->|SQL SELECT / transaction chỉ đọc| pg
    catalog -->|HTTP / JSON: phân trang REC, tra doanh nghiệp ORG| sources
    embedding -->|Đọc trọng số, suy luận trên device cấu hình| weights
```

Chú giải: component là nhóm chức năng trong ứng dụng Python; Indexer có thể được gọi bằng CLI riêng. model.Job là dữ liệu nội bộ; entity.JobSearchDocument ánh xạ read model PostgreSQL; dto.* là hợp đồng API. JSON/PostgreSQL/REC+ORG HTTP là ba lựa chọn cấu hình của cùng repository.

## Quy tắc dữ liệu và vận hành

- Chỉ published=true được công bố vào snapshot; tin nháp/đóng không xuất hiện ở tìm kiếm, gợi ý hoặc chi tiết.
- Job Search chỉ đọc nguồn, không sửa database ORG/REC, không có FK xuyên service và không trả Entity qua API. Nguồn HTTP giữ UUID REC để liên kết chi tiết/ứng tuyển; tra tên và cờ verified/canRecruit từ ORG. Không chạy create_all, migration hoặc SQL tạo bảng tự động. Cấp SELECT tại PostgreSQL; transaction chỉ đọc bổ sung bảo vệ.
- Catalog đọc theo luồng/trang hữu hạn, kiểm cấu trúc/độ dài. HTTP có timeout, giới hạn kích thước response, không theo redirect; cache công ty hữu hạn. Dữ liệu/kết nối lỗi làm nạp nguồn thất bại; không chuyển sang demo khi PostgreSQL hoặc REC/ORG lỗi.
- BM25/vector đều áp dụng bộ lọc trước khi lấy ứng viên. RRF gộp thứ hạng có giới hạn; totalRelation=candidate_window diễn tả tổng trong tập ứng viên, còn liệt kê q trống có tổng chính xác.
- Gợi ý dùng tiền tố/sửa lỗi có giới hạn, không gọi embedding mỗi ký tự. Truy vấn và chỉ mục phải cùng cấu hình/fingerprint mô hình; không dùng vector giả khi mô hình lỗi.
- E5 mặc định tạo 384 chiều, tiền tố query/passage và giới hạn 512 token. Cần đánh giá ngữ nghĩa trên nhiều ngành nghề; chưa có benchmark 1 triệu tin cho Python.
- Snapshot mới chỉ công bố khi hoàn tất; API dùng snapshot phù hợp cấu hình. Thay dữ liệu cần chạy python -m app.indexer rồi khởi động lại API. Chưa có event/CDC hoặc thu hồi tức thời.
- Cursor ký và ràng buộc chỉ mục/điều kiện/thứ hạng; cache kết quả/gợi ý có ngân sách hữu hạn.
- .env riêng ở backend; biến database/cổng/CORS/catalog/cache cũ được giữ, biến embedding mới ghi ở [README](../README.md). Không dùng chung thư mục LanceDB và Lucene cũ.

## C4 — Code

Code theo Hexagonal. `app/adapters/inbound/http.py` gọi `SearchUseCases`. `app/application/search.py` chỉ dùng port `SearchIndex` để truy vấn. `app/adapters/outbound/` chứa LanceDB, catalog và E5. Adapter LanceDB xây snapshot qua hai port `CatalogSource` và `EmbeddingModel`. Các kiểu tin và quy tắc chuẩn hóa văn bản nằm trong `app/domain/`. [postgresql-schema.sql](postgresql-schema.sql) giữ hợp đồng read model và không được tự thực thi.

Nguồn: [C4 model](https://c4model.com/), [System context](https://c4model.com/diagrams/system-context), [Container](https://c4model.com/diagrams/container), [Component](https://c4model.com/diagrams/component), [Code](https://c4model.com/diagrams/code).
