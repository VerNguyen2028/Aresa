# Aresa chạy demo bằng Docker Compose

Từ thư mục gốc của dự án, mở PowerShell và chạy một lệnh khi Docker Desktop đang hoạt động.

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\deploy\demo\start.ps1
```

Mở [web](http://aresa.localhost:3080) hoặc [trang quản trị](http://aresa.localhost:3080/admin). Tài khoản ứng viên và quản trị demo nằm trong `deploy/demo/.runtime/accounts.txt`. Đăng nhập qua Keycloak tại cửa ngõ. Mật khẩu demo, khóa JWT và client secret được tạo ngẫu nhiên ở lần chạy đầu và dùng lại ở các lần khởi động tiếp theo.

| Thành phần | Vai trò |
| --- | --- |
| Nginx API Gateway | Cửa vào duy nhất được công bố trên `127.0.0.1:3080`. Chuyển trang và API web tới Next.js, endpoint OIDC tới IAM và Keycloak. |
| IAM | Danh tính và phiên ứng dụng. Flyway tạo lược đồ và hai tài khoản kiểm thử. |
| ORG | Trang và xác minh doanh nghiệp. |
| REC | Tin tuyển dụng và luồng ứng tuyển. |
| MSG | Hội thoại ứng tuyển và tin nhắn trong PostgreSQL database `aresa_msg`. |
| Job Search | Lập chỉ mục từ API ORG và REC. Demo chạy tìm kiếm từ khóa trong LanceDB. |
| PostgreSQL và Keycloak | Cơ sở dữ liệu và dịch vụ xác thực cục bộ. PostgreSQL dùng volume của project Compose với database và vai trò riêng cho IAM, ORG, REC, MSG và Keycloak. |

PostgreSQL tự tạo dữ liệu mẫu lần đầu, gồm một doanh nghiệp đã xác minh và ba tin công khai. Khởi động lại giữ dữ liệu của bộ demo. Cổng 3000 và PostgreSQL đang có trên máy được tách khỏi các container.

Sau khi thêm hoặc đổi tin tuyển dụng, có thể dựng lại chỉ mục bằng cách khởi động lại riêng Job Search. Khi dừng demo, dùng lệnh `down` để giữ lại volume.

```powershell
docker compose --env-file deploy/demo/.runtime/compose.env ps
docker compose --env-file deploy/demo/.runtime/compose.env restart search
docker compose --env-file deploy/demo/.runtime/compose.env down
```
