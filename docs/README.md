# Tài liệu dự án Aresa

Aresa là nền tảng mạng xã hội nghề nghiệp. Ứng viên tạo hồ sơ, tìm việc và theo dõi hồ sơ đã nộp. Doanh nghiệp quản lý trang, đăng tin và xử lý hồ sơ. Quản trị viên thực hiện các tác vụ theo quyền được cấp.

Tài liệu mô tả các thành phần có mã nguồn trên nhánh `vinh` và phân biệt cấu hình Windows với bản demo Docker Compose.

## Đọc theo nhu cầu

| Tài liệu | Nội dung |
|---|---|
| [Kiến trúc microservices](kien-truc-microservices.md) | Ranh giới service, sơ đồ triển khai, giao tiếp và đánh đổi |
| [Kiến trúc hexagonal](kien-truc-hexagonal.md) | Ports & Adapters, cấu trúc thư mục, repository và luồng xử lý REC |
| [Frontend web và cách gọi API](web-va-api.md) | Next.js, React, BFF, path/query/body/header, Swagger và một số endpoint ngoài REC |
| [Dữ liệu và các luồng xử lý](du-lieu-va-luong-xu-ly.md) | Quyền sở hữu dữ liệu, đăng nhập, ứng tuyển, tìm kiếm và thông báo |
| [Tham chiếu API REC](rec-api.md) | Các phương thức, tham số, kiểu body, header và mã phản hồi |
| [ERD và sơ đồ lớp PRO, MSG, NOT](diagrams/README.md) | Đối chiếu mô hình dữ liệu với mã nguồn và các thay đổi schema |
| [Chạy demo bằng Docker Compose](../deploy/demo/README.md) | Cách chạy và truy cập bộ demo |

## Phạm vi triển khai

| Thành phần trong thiết kế | Trách nhiệm | Mã nguồn phía server trong nhánh |
|---|---|---|
| IAM | Danh tính, vai trò, đăng nhập và phiên ứng dụng | [iam-service](../iam-service/) |
| PRO | Hồ sơ nghề nghiệp và tùy chọn của ứng viên | [pro-service](../pro-service/) |
| MED | Quản lý tệp, phiên bản và quyền truy cập tệp | [med-service](../med-service/) |
| ORG | Trang doanh nghiệp, logo và hồ sơ xác minh | [org-service](../org-service/) |
| REC | Tin tuyển dụng, hồ sơ ứng tuyển và xử lý ứng viên | [rec-service](../rec-service/) |
| Job Search (SRCH) | Tìm tin tuyển dụng trên chỉ mục | [job-search-service](../job-search-service/) |
| NET | Theo dõi, kết nối và lời mời kết nối nghề nghiệp | [net-service](../net-service/) |
| FE | Bảng tin, bài đăng và tương tác | [fe-service](../fe-service/) |
| MSG | Tin nhắn | [msg-service](../msg-service/) |
| NOT | Hộp thư thông báo và trạng thái đọc | [not-service](../not-service/) |
| GOV | Báo cáo vi phạm và quyết định kiểm duyệt | [gov-service](../gov-service/) |

[start-all.ps1](../start-all.ps1) khởi động **11 service nghiệp vụ** trên Windows cùng Next.js, Keycloak và gateway NGINX. Script kiểm tra PostgreSQL và khởi động Windows service của PostgreSQL khi cần. [Docker Compose](../docker-compose.yml) chạy **6 service nghiệp vụ** gồm IAM, ORG, REC, MSG, GOV và Job Search, cùng NGINX, Next.js, Keycloak và PostgreSQL. Các luồng phụ thuộc PRO, FE, MED, NOT và NET cần chạy các service đó theo cấu hình môi trường. Nhánh này không triển khai AI như một service riêng.

## Chạy Aresa bằng một lệnh trên Windows

Mở PowerShell trong thư mục gốc repo rồi chạy.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\start-all.ps1
```

Lệnh dùng PostgreSQL và dữ liệu đã cấu hình trong `.env.postgres.local`, khởi động các service còn thiếu và chờ kiểm tra kết nối trước khi hiện địa chỉ web. Mở [Aresa qua gateway](http://127.0.0.1:3080) khi NGINX đã cài, hoặc [Next.js local](http://127.0.0.1:3000) theo URL mà script in ra. Log nằm trong `.logs/`.

Máy cần cài sẵn PostgreSQL, Keycloak, JDK, Node.js và Python theo cấu hình của dự án, cùng các JAR, thư viện frontend và môi trường Python đã chuẩn bị. Với máy có nhiều Windows service PostgreSQL, thêm `-PostgresService` và tên service cần dùng. [Script khởi động](../start-all.ps1)

## Công nghệ và các lớp

- **Web** dùng Next.js App Router, React và TypeScript. Next.js có Route Handlers làm Backend for Frontend (BFF).
- **Mobile** có mã nguồn riêng trong [app_mobile](../app_mobile/).
- **Backend** dùng Java và Spring Boot cho các service như IAM, ORG, REC. Job Search dùng Python, FastAPI và LanceDB.
- **Hạ tầng** dùng PostgreSQL cho dữ liệu nghiệp vụ, Keycloak cho xác thực và NGINX làm cửa vào của bản demo Compose.
- **Kiểm thử và hợp đồng API** dùng Playwright cho web, Maven test cho REC, và OpenAPI với Swagger UI để tra cứu API REC.

Trong Compose, NGINX chuyển phần lớn lưu lượng web đến Next.js và định tuyến các đường dẫn xác thực tới IAM hoặc Keycloak và kết nối WebSocket `/messaging` tới MSG. Next.js BFF gọi các service qua mạng nội bộ. Khi chạy local từng tiến trình, Next.js dùng URL service từ cấu hình, chẳng hạn REC mặc định ở `127.0.0.1:8083`. [Cấu hình NGINX](../deploy/demo/gateway.conf) · [Route chuyển tiếp của BFF](../frontend/src/app/api/services/%5Bservice%5D/%5B...path%5D/route.ts)

## Các kịch bản dùng khi demo hoặc bảo vệ

| Kịch bản | Bằng chứng nên trình bày |
|---|---|
| Nộp hồ sơ, tải lại trang | Phản hồi API nộp hồ sơ, sau đó trạng thái từ API kiểm tra ứng tuyển và mục Đã ứng tuyển |
| Gửi lại cùng lượt nộp | Cùng `Idempotency-Key` và nội dung trả hồ sơ cũ. Cùng khóa với nội dung khác trả `409` |
| Tin vừa đóng vẫn xuất hiện trên kết quả tìm kiếm | REC kiểm tra trạng thái tin trong transaction khi nhận hồ sơ. Đối chiếu kết quả Search với REC |
| NOT tạm ngừng khi có sự kiện phỏng vấn | Kiểm tra sự kiện còn chờ ở REC, khôi phục NOT và kiểm tra thông báo được chuyển tiếp |
| Đo hiệu năng nộp hồ sơ | Ghi môi trường, tải đồng thời, tỷ lệ lỗi và độ trễ p95 trước khi so với mục tiêu trong báo cáo |

`GET /api/v1/health` và `GET /api/v1/health/ready` là điểm kiểm tra tiến trình và mức sẵn sàng của REC. Kết quả kiểm tra nghiệp vụ và số đo tải cần kịch bản riêng. [HealthController.java](../rec-service/src/main/java/com/aresa/rec/adapter/in/web/HealthController.java) · [Báo cáo kiểm thử ngày 04/11/2026](testing/2026-11-04-run-01/TEST_REPORT.md)
