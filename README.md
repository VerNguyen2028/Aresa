# Aresa

Dự án hệ thống phân tán (microservices) — mạng xã hội định hướng nghề nghiệp.
Tài liệu kiến trúc: arc42 v1.1 · Đặc tả chức năng: Service Functional Specification v1.0.

## Phân công thành viên

| Thành viên | Service phụ trách | Thư mục |
|---|---|---|
| Vũ | IAM, AI, SEARCH | `services/iam-service`, `services/ai-service`, `services/search-service` |
| Thạnh | FE, NET | `services/fe-service`, `services/net-service` |
| Vinh | ORG, REC | `services/org-service`, `services/rec-service` |
| Hiếu | GOV, MED | `services/gov-service`, `services/med-service` |

> Phần của Thạnh phát triển trên nhánh riêng của mình.

## Điều kiện tiên quyết (chung)

- JDK 21, Maven 3.9+, PostgreSQL đang chạy.
- NET là gateway ở port `8080`; FE chạy ở port `8084`.
- NET định tuyến tới PRO `8081`, MSG `8082`, NOT `8083`.
- Build tool thống nhất toàn team: **Maven**.

## Cấu hình Database — phần của Thạnh (FE, NET)

| Service | Database PostgreSQL |
|---|---|
| `fe-service` | `fedb` |
| `net-service` | `netdb` |

### Chuẩn bị DB

1. Tạo 2 database trống trên PostgreSQL:

   ```sql
   CREATE DATABASE fedb;
   CREATE DATABASE netdb;
   ```

2. Trong mỗi thư mục service, copy file mẫu `.env.example` thành `.env`:

   ```bash
   cp services/fe-service/.env.example services/fe-service/.env
   cp services/net-service/.env.example services/net-service/.env
   ```

3. Mở từng file `.env` và điền mật khẩu PostgreSQL của máy bạn:

   ```env
   POSTGRES_PASSWORD=mat_khau_postgres_cua_ban
   ```

   File `.env` đã bị chặn trong `.gitignore` nên không bao giờ bị push lên Git.

## Cách chạy 2 service của Thạnh

Thư viện `spring-dotenv` tự đọc file `.env` theo **thư mục làm việc hiện tại** (working directory).

### Cách 1: Terminal (khuyên dùng)

Mở 2 tab terminal riêng:

```bash
cd services/net-service
mvn spring-boot:run
```

```bash
cd services/fe-service
mvn spring-boot:run
```

### Cách 2: IDE (IntelliJ / VS Code)

Mở project vào IDE, ở Run/Debug Configurations của từng service chỉnh **Working directory** trỏ thẳng vào thư mục service đó, rồi Run các class `NetServiceApplication` và `FeServiceApplication`.

### Swagger UI

- NET: `http://localhost:8080/swagger-ui.html`
- FE: `http://localhost:8084/swagger-ui.html`

## Lưu ý

- Khi service khởi động thành công, Hibernate (`ddl-auto: update`) tự tạo các bảng trong database tương ứng. Bảng mới tạo đang trống — gọi API để nhập dữ liệu test.
- Không sửa `application.yml` nếu không cần thiết; mật khẩu riêng của từng máy chỉ nằm ở file `.env`.
- Các nhóm service khác (IAM, AI, SEARCH, ORG, REC, GOV, MED) bổ sung hướng dẫn tương tự trong thư mục của mình khi có code.
