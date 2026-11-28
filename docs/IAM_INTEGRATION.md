# Kết nối IAM nhánh vu

Mã nguồn lấy từ `origin/vu`, commit `f6aa50fe3413286fb372b49b78ede30d7b4e07a7`, đặt trong `iam-service`.

## Đã cấu hình trên máy

- JDK 21: `D:\Java\jdk-21`; JAVA_HOME của tài khoản Windows đã trỏ tới đây.
- IAM: `http://127.0.0.1:8087`.
- PostgreSQL: database `aresa_iam`, schema `iam`; 7 migration đã áp dụng thành công.
- Frontend dùng chế độ API/OIDC trong `frontend/.env.local`.
- ORG/REC dùng cùng khóa HS256 với IAM, issuer `aresa-iam`, audience `aresa`.
- Các khóa và mật khẩu nằm trong file `.env` được gitignore, không nằm trong frontend public variables.

## Chạy service

Mở terminal mới để nhận JAVA_HOME. Nếu terminal cũ chưa cập nhật, chạy:

```powershell
$env:JAVA_HOME='D:\Java\jdk-21'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
```

Mỗi lệnh dưới đây chạy trong thư mục tương ứng, mỗi service một terminal:

```powershell
# iam-service
.\gradlew.bat bootRun

# org-service và rec-service
.\mvnw.cmd spring-boot:run

# frontend
npm run dev
```

Truy cập web bằng `http://127.0.0.1:3000`. Dùng cùng hostname `127.0.0.1` cho web và IAM để cookie đăng nhập được gửi đúng.

## Phần còn cần từ Keycloak

IAM này đăng nhập Google qua Keycloak, chưa có API email/mật khẩu. Cần Keycloak hoạt động và cấu hình:

- Base URL mặc định local: `http://127.0.0.1:8180`.
- Realm `aresa-iam`.
- Confidential OpenID Connect client `aresa-bff`, Standard flow bật, PKCE S256.
- Valid redirect URI: `http://127.0.0.1:8087/api/v1/auth/google/callback`.
- Google identity provider alias `google` cùng Google OAuth credentials.
- Điền client secret thật vào `KEYCLOAK_CLIENT_SECRET` trong `iam-service/.env`.

Nếu dùng Keycloak sẵn có của nhóm, thay base URL, realm, client ID và secret tương ứng. Không cần tạo service IAM mẫu khác.

Sau đăng nhập, IAM lưu account/session vào PostgreSQL và đặt cookie HttpOnly `ARESA_AUTH`. Next.js gọi `/api/v1/auth/session` để lấy tài khoản, rồi chuyển JWT dưới dạng Bearer tới ORG/REC. Người dùng mới có role `USER`; quyền `COMPANY` và `ADMIN` do IAM quản lý, không lấy từ lựa chọn phía trình duyệt.

## Kiểm tra đã thực hiện

- IAM: Gradle classes thành công; khởi động cổng 8087; endpoint CSRF trả 200; Flyway đủ 7 migration.
- ORG: 27 test đạt.
- REC: 43 test đạt, 1 test PostgreSQL bỏ qua theo điều kiện của suite.
- Frontend: TypeScript typecheck đạt; 13 test proxy API với backend mô phỏng đạt.

Chưa xác nhận đăng nhập Google end-to-end vì Keycloak cổng 8180 chưa chạy và chưa có client secret. Bộ 48 test báo cáo trong `test-web` vẫn dùng fixture/local; các kết quả trên không thay thế kết quả của bộ 48 test.

Các migration đã điều chỉnh dành cho database IAM mới trên máy này. Database đã chạy migration bản gốc trước đây cần migration nâng cấp riêng, không ghi đè lịch sử Flyway.
