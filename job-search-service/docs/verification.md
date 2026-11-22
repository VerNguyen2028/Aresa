# Kiểm chứng bản Python — 02/11/2026

Môi trường: Windows, Python 3.12.8, FastAPI 0.162.0, LanceDB 0.41.0, sentence-transformers 6.2.0, PyTorch 2.15.0 CPU. Mô hình `intfloat/multilingual-e5-small`, revision `614241f622f53c4eeff9890bdc4f31cfecc418b3`, vector 384 chiều. Đây là kiểm chứng chức năng, chưa phải benchmark triển khai thật.

## Bộ kiểm thử

```powershell
$env:RUN_SEMANTIC_TESTS='1'
$env:RUN_POSTGRES_TESTS='1'
$env:RUN_SCALE_TESTS='1'
.\.venv\Scripts\python.exe -m pytest
```

87 trường hợp đã chạy thành công, bao gồm:

- JSON đọc theo luồng: kiểu dữ liệu chặt chẽ, độ dài, dữ liệu lỗi, ID lặp và thu hồi tin.
- API giữ các đường dẫn/trường cũ, tham số lỗi trả 400, tin riêng tư trả 404, lỗi backend trả 503 đã lọc chi tiết nhạy cảm, CORS.
- BM25, tiền tố, lỗi gõ, dấu tiếng Việt, C++/C#/.NET, nhiều từ khóa, bộ lọc và thứ tự kết quả.
- RRF gộp/bỏ trùng, cache, autocomplete không gọi mô hình, cursor có chữ ký và ràng buộc điều kiện/chỉ mục.
- Embedding thật: truy vấn tiếng Việt tìm các mô tả tiếng Anh thuộc phần mềm, kế toán, điều dưỡng, sửa ô tô và nấu ăn. Tập thử nhỏ, có chủ đích; không đại diện độ chính xác toàn thị trường.
- PostgreSQL 18 thật: database dùng một lần trên cluster thử nghiệm loopback cổng 15432; schema và text[] đúng hợp đồng, loại tin không công khai, transaction chỉ đọc từ chối DELETE, schema sai bị từ chối. Không truy cập database của người dùng.
- Chỉ mục ANN `IVF_HNSW_SQ` được xây và truy vấn trên 10.000 tin/vector tổng hợp để kiểm tra cơ chế lập chỉ mục và prefilter. Vector tổng hợp chỉ nằm trong test, không chứng minh chất lượng mô hình hoặc hiệu năng 1 triệu tin.

Kiểm thử ngữ nghĩa và API được chạy lại sau khi bổ sung ngữ cảnh nghề nghiệp cho truy vấn ngắn `OOP`. `pip check` và biên dịch các module Python cũng đã qua.

## Kiểm tra HTTP và giới hạn

Đã chạy API trên cổng 8080 ở chế độ `hybrid`: health, tìm kiếm, gợi ý và trang demo trả thành công. Web/mobile chưa nối API. Mọi tin trong snapshot hiện vẫn là dữ liệu demo.

Chưa đo 100.000–1 triệu tin với mô hình thật, chưa kiểm thử tải đồng thời ở quy mô triển khai hoặc dữ liệu nghề nghiệp thực tế. Snapshot chưa nhận sự kiện cập nhật từ REC; thay đổi tin cần xây lại snapshot và khởi động lại API. Tổng hybrid là tổng trong cửa sổ ứng viên, không phải tổng chính xác toàn kho tin.

## Khôi phục Java

Mã Java, Maven và benchmark trước chuyển đổi được chuyển sang thư mục dự phòng:

`C:/Users/ADMIN/Documents/Codex/2026-09-08/documents-plugin-documents-openai-primary-runtime/work/job-search-java-legacy-20261102/`

Bản ZIP mã nguồn trước khi chuyển đổi:

`C:/Users/ADMIN/Documents/Codex/2026-09-08/documents-plugin-documents-openai-primary-runtime/work/job-search-java-before-python-20261102.zip`

Các artifact Java cũ trong `target/` và chỉ mục Lucene cũ được giữ nguyên nhưng không được bản Python sử dụng. ORG/REC giữ nguyên Java Spring Boot.
