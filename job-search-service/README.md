# Aresa Job Search Service — Python

Backend tìm việc và gợi ý cho Aresa, chạy bằng Python/FastAPI ở cổng **8080**. ORG và REC vẫn dùng Java Spring Boot. Web có thể gọi API qua lớp proxy phía server; mobile chưa nối API.

Tìm kiếm kết hợp **BM25 + embedding đa ngôn ngữ + Reciprocal Rank Fusion (RRF)**. LanceDB lưu chỉ mục từ khóa và vector trên ổ đĩa; `sentence-transformers` chạy mô hình trong tiến trình Python, không cần API trả phí, Ollama hay JVM. Chưa có RAG sinh câu trả lời hoặc mô hình cá nhân hóa từ hành vi.

## Chạy trên Windows

Yêu cầu Python 3.12. Mở PowerShell trong `job-search-service`:

```powershell
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements-dev.txt
.\.venv\Scripts\python.exe -m app
```

- Trang thử: [http://localhost:8080/](http://localhost:8080/).
- API health: [http://localhost:8080/api/v1/health](http://localhost:8080/api/v1/health).
- OpenAPI: [http://localhost:8080/docs](http://localhost:8080/docs).
- Kiểm thử: `.\.venv\Scripts\python.exe -m pytest`.

Lần chạy đầu cần Internet để tải mô hình và thời gian xây chỉ mục. Mô hình mặc định `intfloat/multilingual-e5-small` tạo vector 384 chiều, hỗ trợ nhiều ngôn ngữ, dùng tiền tố `query: ` cho truy vấn và `passage: ` cho tin. Nội dung dài giới hạn ở 512 token; chức danh/kỹ năng được đặt trước mô tả. Trọng số cache trong `data/models/`; khi đã có mô hình và chỉ mục, suy luận chạy cục bộ. [Model card E5](https://huggingface.co/intfloat/multilingual-e5-small).

Đặt `EMBEDDING_ENABLED=false` nếu chủ động muốn chạy chế độ từ khóa. Đổi chế độ hoặc mô hình cần xây lại chỉ mục tương ứng; service không tạo vector giả hoặc âm thầm bỏ qua lỗi mô hình.

## API giữ tương thích

Các đường dẫn cũ vẫn là GET công khai. Các trường công việc giữ nguyên tên và kiểu; Entity PostgreSQL không được trả trực tiếp.

| API                                                                | Công dụng                                    |
| ------------------------------------------------------------------ | -------------------------------------------- |
| `/api/v1/jobs?q=OOP&location=da%20nang&mode=Onsite&page=0&size=10` | Tìm kiếm kết hợp, hoặc liệt kê khi q trống   |
| `/api/v1/jobs/suggestions?q=fron&limit=6`                          | Gợi ý tiền tố, không gọi embedding mỗi ký tự |
| `/api/v1/jobs/j4`                                                  | Chi tiết một tin công khai                   |
| `/api/v1/health`                                                   | Trạng thái service                           |
| `/api/v1/health/ready`                                             | HTTP 200 (`UP`) khi đọc được chỉ mục LanceDB, HTTP 503 (`DOWN`) khi chỉ mục gặp lỗi |

`q` tối đa 120 ký tự, `location` tối đa 80. `mode` nhận Hybrid/Onsite/Remote, không phân biệt hoa thường; `page` bắt đầu từ 0; `size` trong 1–50; `limit` gợi ý trong 1–20; `cursor` tối đa 1024 ký tự. Tham số sai trả 400 theo Problem Details. Tin không tồn tại/chưa công khai trả 404; lỗi tìm kiếm khi xử lý yêu cầu trả 503. Tin nháp/đóng không xuất hiện trong cả ba API công việc.

Response tìm kiếm giữ các trường cũ, thêm metadata:

```json
{
  "query": "OOP",
  "items": [],
  "total": 0,
  "page": 0,
  "size": 10,
  "totalPages": 0,
  "nextCursor": null,
  "searchMode": "hybrid",
  "totalRelation": "candidate_window"
}
```

`items` chứa `id`, `title`, `company`, `location`, `salary`, `mode`, `level`, `skills`, `description`, `demo`. Gợi ý giữ `{query, suggestions: [{id, title, company, location}]}`.

**Ý nghĩa tổng kết quả:** truy vấn có nội dung lấy tối đa `HYBRID_CANDIDATES` ứng viên từ mỗi kênh rồi gộp/bỏ trùng. `total` và `totalPages` mô tả tập ứng viên, không phải số tin gần nghĩa tuyệt đối trong toàn database; `totalRelation=candidate_window`. Với q trống, danh sách duyệt theo thứ tự ổn định và `totalRelation=eq`. `searchMode` nhận hybrid, lexical hoặc browse theo nhánh thực thi. Client nên dùng `nextCursor` và không diễn giải tổng hybrid thành toàn bộ số việc đang tuyển.

Khi dùng `nextCursor`, giữ nguyên q/location/mode/size. Cursor có chữ ký, gắn với chỉ mục/điều kiện/thứ hạng; bị sửa, sai điều kiện hoặc không còn hợp lệ trả 400. Có cursor thì page trong yêu cầu được bỏ qua. Truy cập trực tiếp bằng page chỉ cho phép offset tới 10.000; dùng cursor cho trang sâu của chế độ liệt kê. `nextCursor=null` là hết kết quả.

## Nguyên lý tìm kiếm

1. Chuẩn hóa từ khóa cho BM25: chữ thường, bỏ dấu tiếng Việt và xử lý tên công nghệ có ký hiệu. Embedding giữ nguyên nội dung ngôn ngữ.
2. Kênh từ khóa tìm trên các trường công việc đã lập chỉ mục. Gợi ý dùng chỉ mục tiền tố và sửa lỗi gõ có giới hạn.
3. Kênh vector thêm ngữ cảnh tìm việc (`Find jobs related to ...`) trước khi tạo embedding để giảm hiểu sai truy vấn ngắn. Không duy trì danh sách từ liên quan thủ công theo từng nghề. Bộ lọc địa điểm/hình thức áp dụng trước khi lấy ứng viên ở cả hai kênh.
4. RRF gộp thứ hạng: mỗi kết quả đóng góp `1 / (RRF_K + rank)` từ từng kênh. Mặc định RRF_K=60, HYBRID_CANDIDATES=200; không cộng trực tiếp điểm BM25 với cosine hoặc dùng tỷ lệ 60/30/10 tùy ý.
5. Cache có ngân sách hữu hạn: kết quả mặc định 16 MiB, gợi ý 4 MiB. Đây không phải giới hạn toàn bộ RAM của Python, mô hình và chỉ mục.

LanceDB cung cấp BM25 và tìm vector; tập từ 10.000 tin có thể xây chỉ mục ANN `IVF_HNSW_SQ`, tập nhỏ tìm vector chính xác. Đây là cấu hình ban đầu, chưa được xác nhận tối ưu trên dữ liệu thật. Embedding có thể trả tin gần nghĩa nhưng sai ý định, nhất là truy vấn ngắn như OOP; cần bộ đánh giá nhiều ngành nghề trước khi phát hành.

## Dữ liệu và snapshot

Mặc định `CATALOG_SOURCE=json` đọc `data/jobs.json`: 14 tin demo công khai và 2 tin không công khai. Có thể đặt `JOB_CATALOG_PATH` tới JSON cùng cấu trúc `{job, keywords, published}`. Dữ liệu đọc theo luồng và kiểm tra trường/độ dài; dữ liệu lỗi dừng xây chỉ mục. Với ID lặp, bản ghi cuối cùng quyết định nội dung/trạng thái.

Chỉ mục Python ở `data/python-search-index/`, tách khỏi Lucene cũ. Chưa có snapshot thì service xây lần đầu; những lần chạy sau dùng snapshot phù hợp nguồn và cấu hình embedding, tránh tạo embedding cho mọi tin mỗi lần khởi động.

Sau khi sửa/đóng/xóa tin, xây snapshot mới và khởi động lại API:

```powershell
.\.venv\Scripts\python.exe -m app.indexer
.\.venv\Scripts\python.exe -m app
```

Việc xây diễn ra trên snapshot mới và chỉ công bố khi hoàn thành; lỗi giữa chừng không thay snapshot đang dùng. Với cùng cấu hình, bộ xây có thể dùng lại vector của nội dung không đổi. Snapshot cũ có thể chiếm thêm ổ đĩa; không tự xóa khi tiến trình khác còn có thể đang đọc.

Nguồn `rec-api` nạp tin công khai từ REC và tên/trạng thái doanh nghiệp từ ORG khi xây snapshot. Chưa có event/CDC hoặc thu hồi tin tức thời. Bộ benchmark Java/Lucene trước đây không chứng minh tốc độ Python; chưa có kết quả đo 100.000–1 triệu tin cho bản mới.

## Nạp dữ liệu thật từ REC và ORG qua API

Khi REC/ORG đã có PostgreSQL và hoạt động, đặt trong `.env` của Job Search:

```dotenv
CATALOG_SOURCE=rec-api
REC_API_URL=http://127.0.0.1:8083
ORG_API_URL=http://127.0.0.1:8082
CATALOG_HTTP_TIMEOUT=10
```

Đây là URL gốc của service, không thêm `/api/v1`; có thể dùng prefix của reverse proxy nếu cần. URL chỉ nhận HTTP/HTTPS, không chứa user/password, query hoặc fragment. Xóa dòng `SPRING_PROFILES_ACTIVE=postgres`/`spring.profiles.active=postgres` cũ khi chuyển sang nguồn này. Chế độ này không cần tài khoản hoặc kết nối thẳng database của REC/ORG.

- Indexer đọc `GET REC /api/v1/jobs?page=...&size=50`, tối đa 100.001 trang theo giới hạn API REC; kiểm tra metadata phân trang, tổng ổn định và không lặp UUID. HTTP có timeout 0,1–60 giây/request, giới hạn 32 MiB/response và không theo redirect.
- `jobId` UUID của REC được giữ làm `id` tìm kiếm. Chi tiết và ứng tuyển trên web phải dùng đúng UUID này với REC; không ánh xạ ID mẫu như `j1` thành UUID tự tạo.
- Chỉ lấy `PUBLISHED`; bỏ `DRAFT`/`CLOSED` và tin có doanh nghiệp không còn `verified=true`/`canRecruit=true`. Tên công ty lấy từ `GET ORG /api/v1/companies/{companyId}`; cache tối đa 1.024 công ty trong một lần xây.
- Giữ title/location/skills; `workMode` phải là Hybrid, Onsite hoặc Remote (không phân biệt hoa thường). Location phải có giá trị để đáp ứng hợp đồng search hiện có. Dữ liệu thiếu/sai làm dừng build, không tự đoán địa điểm hoặc hình thức làm việc.
- REC chưa có salary/level, nên nguồn này trả chuỗi rỗng cho hai trường đó và `demo=false`. Nội dung yêu cầu chuyên môn đứng trước mô tả trong văn bản truy hồi, giới hạn 50.000 đơn vị UTF-16 của hợp đồng search; trang chi tiết đầy đủ vẫn đọc REC.
- Lỗi mạng, HTTP, schema hoặc dữ liệu trong lúc build không thay snapshot cũ và không chuyển về JSON mẫu. Fingerprint nguồn gắn với cả URL REC và ORG, đổi URL cần xây lại chỉ mục.

Sau khi xuất bản/đóng/sửa tin hoặc thay trạng thái doanh nghiệp, chạy `python -m app.indexer` rồi khởi động lại Job Search. Việc phân trang HTTP không phải snapshot transaction xuyên hai service; nên xây khi dữ liệu ít thay đổi. Nếu số lượng tin đổi hoặc phát hiện UUID lặp trong lúc quét, build sẽ báo lỗi để chạy lại. Đến khi reindex hoàn tất, chỉ mục đang phục vụ có thể còn tin cũ; REC vẫn kiểm tra trạng thái/quyền khi ứng tuyển. Với tải cập nhật cao cần bổ sung export versioned hoặc event/outbox sau.

## PostgreSQL và cấu hình cũ

Database vẫn do bạn tạo. [docs/postgresql-schema.sql](docs/postgresql-schema.sql) giữ hợp đồng read model `job_search_documents`; skills/keywords là PostgreSQL text[]. REC sở hữu dữ liệu gốc; Job Search đọc read model bằng tài khoản có quyền SELECT.

Sao chép `.env.example` thành `.env`, rồi điền thông tin thật:

```dotenv
CATALOG_SOURCE=postgres
DB_HOST=localhost
DB_PORT=5432
DB_NAME=aresa
DB_USERNAME=aresa_search
DB_PASSWORD=your_password
DB_POOL_SIZE=5
```

Giữ các biến DB_HOST/DB_PORT/DB_NAME/DB_USERNAME/DB_PASSWORD/DB_POOL_SIZE/DB_URL, PORT, CORS_ALLOWED_ORIGINS, JOB_CATALOG_PATH, SEARCH_INDEX_PATH, SEARCH_RESULT_CACHE_BYTES và SEARCH_SUGGESTION_CACHE_BYTES. DB_URL nhận cả `postgresql://...` và tiền tố `jdbc:postgresql://...` cũ; URL phải mã hóa ký tự đặc biệt trong user/password. Dùng biến user/password riêng thì thư viện URL xử lý mã hóa.

Cấu hình mới ưu tiên `CATALOG_SOURCE=postgres`; vẫn nhận `SPRING_PROFILES_ACTIVE=postgres` hoặc dòng `spring.profiles.active=postgres` cũ. Các tên cấu hình Java khác không tự trở thành tùy chọn Python.

`.env` nay dùng dotenv, không phải bộ phân tích Java properties: giữ đường dẫn/mật khẩu thực, không nhân đôi dấu gạch chéo ngược chỉ để escape theo Java. Không đặt bí mật trong frontend/mobile hoặc commit .env.

SQLAlchemy/psycopg dùng transaction chỉ đọc, đọc theo luồng và pool tối đa mặc định 5 kết nối. Service không chạy create_all, không tự tạo/sửa bảng, không nhận SQL thô từ API, không chuyển sang demo khi PostgreSQL lỗi. Lỗi cấu hình/thiếu bảng/sai dữ liệu làm việc nạp nguồn thất bại. Quyền SELECT ở PostgreSQL là lớp thực thi quyền đọc cuối cùng.

## Kiến trúc Hexagonal và tích hợp

```text
job-search-service/
├── app/
│   ├── main.py                   # Khởi tạo FastAPI và nối các adapter
│   ├── config.py                 # .env và cấu hình đã kiểm tra
│   ├── indexer.py                # Lệnh xây snapshot
│   ├── application/             # SearchService, DTO và các port
│   ├── domain/                  # Job, CatalogEntry và chuẩn hóa văn bản
│   └── adapters/
│       ├── inbound/http.py       # Route và validation HTTP
│       └── outbound/            # LanceDB, danh mục, entity SQLAlchemy và E5
├── data/jobs.json
├── static/index.html
├── tests/
├── docs/architecture.md
└── requirements.txt
```

Adapter FastAPI gọi `SearchUseCases`. `SearchService` áp dụng xếp hạng, cache và phân trang qua port `SearchIndex`. Adapter LanceDB hỗ trợ đọc chỉ mục và xây snapshot bằng `CatalogSource` và `EmbeddingModel`. `main.py` và `indexer.py` chọn các triển khai theo cấu hình. Xem [kiến trúc Job Search](docs/architecture.md) và [kiến trúc hệ thống](../docs/architecture.md).

Web gọi HTTP qua proxy đã cấu hình; mobile chưa nối. CORS mặc định cho localhost/127.0.0.1 cổng 3000 và 8081; đặt CORS_ALLOWED_ORIGINS để bổ sung đúng origin. Đổi cổng bằng PORT. Điện thoại thật dùng IP LAN của máy chạy API; môi trường triển khai cần HTTPS và kiểm soát truy cập mạng phù hợp.

Mã Java trước chuyển đổi đã được sao lưu ngoài thư mục service. ORG/REC không bị đổi ngôn ngữ. Thư mục Lucene và số đo Java không được tự chuyển thành chỉ mục hoặc số đo Python.

Nguồn kỹ thuật: [FastAPI](https://fastapi.tiangolo.com/), [LanceDB Python API](https://lancedb.github.io/lancedb/python/python/), [Sentence Transformers](https://www.sbert.net/), [E5 model card](https://huggingface.co/intfloat/multilingual-e5-small).
