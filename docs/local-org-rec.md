# Chạy web với ORG, REC và PostgreSQL

## Kết nối

Web gọi các route `/api/services/org/*` và `/api/services/rec/*` của Next.js.
Next.js chuyển tiếp đến ORG ở cổng 8082 và REC ở cổng 8083.
Web không nhận mật khẩu hoặc kết nối trực tiếp vào PostgreSQL.

- ORG sở hữu database `aresa_org`: `company_page`, `page_verification_request`.
- REC sở hữu database `aresa_rec`: `job`, `applicants`, `job_application`.
- Hai service dùng tài khoản database riêng, không dùng tài khoản `postgres` để chạy ứng dụng.
- Tham chiếu công ty, người dùng, tệp giữa các service là UUID; không tạo khóa ngoại xuyên database.

## Tạo database trên PostgreSQL đã cài

1. Điền thông tin tài khoản có quyền tạo role/database vào `.env.postgres.local`
   ở thư mục gốc dự án. Không commit hoặc gửi mật khẩu trong chat.
2. Từ thư mục Aresa chạy:

   ```powershell
   .\docs\initialize-postgres.ps1
   ```

   Có thể truyền `-PsqlPath` nếu PostgreSQL được cài ở vị trí khác.
3. Script tạo role/database còn thiếu, sinh mật khẩu ngẫu nhiên cho mỗi service
   và lưu trong `org-service/.env`, `rec-service/.env` được Git bỏ qua.
   Schema chỉ được áp dụng khi database chưa có bảng trong `public`.
   Script không xóa dữ liệu, không đặt lại mật khẩu role đã tồn tại,
   không thay chủ sở hữu database hiện có. Lỗi DDL sẽ rollback phần tạo bảng.
4. Trong pgAdmin, dùng kết nối PostgreSQL hiện tại rồi Refresh mục Databases.
   Hai database sẽ xuất hiện sau khi script thực sự chạy thành công.

`spring.jpa.hibernate.ddl-auto=validate` được giữ nguyên. Service sẽ báo lỗi khi
cột/kiểu dữ liệu không khớp entity, thay vì tự sửa cấu trúc database.

## Khởi chạy backend

Trong hai cửa sổ PowerShell, lần lượt ở thư mục service:

```powershell
.\mvnw.cmd spring-boot:run
```

Kiểm tra `http://127.0.0.1:8082/api/v1/health` và
`http://127.0.0.1:8083/api/v1/health`, rồi gọi các API đọc dữ liệu công khai:

- `GET http://127.0.0.1:8082/api/v1/companies`
- `GET http://127.0.0.1:8083/api/v1/jobs`

## Web và đăng nhập

`frontend/.env.local` dùng `NEXT_PUBLIC_DATA_SOURCE=api`,
`ORG_API_URL=http://127.0.0.1:8082`, `REC_API_URL=http://127.0.0.1:8083`.
Phải khởi động lại Next dev, hoặc build lại nếu dùng Next production,
sau khi thay biến `NEXT_PUBLIC_*`.

Các thao tác tạo/cập nhật doanh nghiệp, xét duyệt, đăng tin và ứng tuyển yêu cầu
JWT được IAM phát hành. Cấu hình `IAM_API_URL` cho web và
`JWT_ISSUER_URI`, `JWT_JWK_SET_URI`, `JWT_AUDIENCE=aresa-api` cho hai backend.
Web dùng cookie HttpOnly; không nhận vai trò hoặc JWT tự khai từ localStorage.
Khi chưa có IAM, đăng nhập và API cần quyền sẽ từ chối, không chuyển sang dữ liệu giả.

Trang danh sách/tìm kiếm việc làm hiện dùng `job-search-service` tại
`JOB_SEARCH_API_URL`; chi tiết công việc, quản lý tin và ứng tuyển dùng REC.
ORG/REC không thay thế IAM, MEDIA, hồ sơ ứng viên hay công cụ tìm kiếm.
Muốn kiểm thử luồng ứng tuyển có nội dung CV thật cần kết nối thêm dịch vụ lưu tệp.

## Trạng thái kiểm tra ngày 09/11/2026

- Đã tạo trực tiếp trên PostgreSQL 18.6 tại `127.0.0.1:5432`:
  `aresa_org` (2 bảng) và `aresa_rec` (3 bảng), đúng các khóa chính, khóa ngoại
  và khóa duy nhất trong hai file schema. Mỗi database thuộc role riêng của service.
- Đã chạy lại script khởi tạo thành công trên các database vừa tạo, không xóa
  hay tạo lại bảng. ORG và REC khởi động thành công với Hibernate kiểm tra schema.
- Kiểm thử Java ORG: 26 Passed; REC: 35 Passed.
- Kiểm tra trực tiếp PostgreSQL → ORG/REC → API web: 14/14 đạt, gồm đọc công ty,
  đọc tin đã đăng, ẩn tin nháp, trả 401 cho API cần đăng nhập và dọn dữ liệu kiểm thử.
  Dữ liệu kiểm thử tạm đã được xóa; không để lại công ty hoặc tin tuyển dụng giả.
- Web đang chạy tại `http://127.0.0.1:3000`; ORG và REC lần lượt ở cổng 8082, 8083.
  Cả hai health endpoint trả HTTP 200, trạng thái `UP`.
- Chưa kiểm thử thao tác tạo công ty, duyệt xác minh, đăng tuyển và ứng tuyển
  từ giao diện với người dùng đăng nhập thật: IAM/JWT chưa được cấu hình.
  Các kiểm tra đọc dữ liệu trên không chứng minh những luồng ghi này đã hoạt động.
