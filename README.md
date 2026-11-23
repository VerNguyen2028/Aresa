# Aresa

Dự án hệ thống phân tán (microservices) — mạng xã hội định hướng nghề nghiệp.
Tài liệu kiến trúc: arc42 v1.1 · Đặc tả chức năng: Service Functional Specification v1.0.

## Phân công thành viên

| Thành viên | Service phụ trách | Thư mục |
|---|---|---|
| Vũ | IAM, AI, SEARCH | `services/iam-service`, `services/ai-service`, `services/search-service` |
| Cường | PRO, MSG, NOT | `services/pro-service`, `services/msg-service`, `services/not-service` |
| Vinh | ORG, REC | `services/org-service`, `services/rec-service` |
| Hiếu | GOV, MED | `services/gov-service`, `services/med-service` |
| Thạnh | FE, NET | `services/fe-service`, `services/net-service` |

> Phần của Thạnh phát triển trên nhánh riêng của Thạnh. Các thành viên khác làm trên nhánh riêng của mình.

## Kiến trúc bên trong FE và NET

Aresa dùng kiến trúc microservices ở cấp hệ thống. FE và NET phân tách domain, application và adapters theo Hexagonal Architecture (Ports and Adapters):

- `domain` chứa model và rule nghiệp vụ thuần; JPA entity được đặt trong `adapter/out/persistence/entity`.
- `application/port/in` khai báo use case và application-owned command/view models; HTTP DTO nằm trong `adapter/in/web/dto` và được mapping tại controller.
- `application/port/out` khai báo các port lưu trữ, messaging và dịch vụ bên ngoài; persistence adapter mapping giữa domain model và JPA entity.
- `application/service` hiện thực use case. NET hiện không import adapter types trong application, nhưng vẫn dùng Spring `@Transactional` và Spring `Page`/`Pageable`.
- `adapter/in/web` tiếp nhận HTTP; `adapter/in/messaging` tiếp nhận sự kiện RabbitMQ.
- `adapter/out/persistence` hiện thực JPA repository; `adapter/out/messaging` và `adapter/out/http` kết nối RabbitMQ, NET hoặc dịch vụ bên ngoài.
- Spring configuration và mapping JPA được đặt ở các package `adapter/config`, `adapter/out/persistence` hoặc các package adapter tương ứng.

Application/domain không phụ thuộc trực tiếp vào adapter; các framework-specific transaction và pagination còn lại ở NET là phần cần tiếp tục tách nếu yêu cầu application hoàn toàn độc lập Spring.

## Điều kiện tiên quyết (chung)

- JDK 21, Maven 3.9+, PostgreSQL đang chạy.
- RabbitMQ chỉ cần khi bật outbox relay/consumer (`OUTBOX_PUBLISHER_ENABLED=true`, `CONSUMER_ENABLED=true`); mặc định tắt nên thiếu RabbitMQ app vẫn chạy bình thường.
- Port mặc định: NET `8080`, FE `8084`. FE gọi NET nên **chạy NET trước FE**.
- Build tool thống nhất toàn team: **Maven**.

## Cấu hình Database — phần của Thạnh (FE, NET)

| Service | Database PostgreSQL |
|---|---|
| `net-service` | `netdb` |
| `fe-service` | `fedb` |

### Chuẩn bị DB

1. Tạo 2 database trống trên PostgreSQL:

   ```sql
   CREATE DATABASE netdb;
   CREATE DATABASE fedb;
   ```

2. Trong mỗi thư mục service, copy file mẫu `.env.example` thành `.env`:

   ```bash
   cp services/net-service/.env.example services/net-service/.env
   cp services/fe-service/.env.example services/fe-service/.env
   ```

3. Mở từng file `.env` và điền mật khẩu PostgreSQL của máy bạn:

   ```env
   POSTGRES_PASSWORD=mat_khau_postgres_cua_ban
   ```

   File `.env` đã bị chặn trong `.gitignore` nên không bao giờ bị push lên Git. FE có thêm `NET_SERVICE_URL` (mặc định `http://localhost:8080`).

## Cách chạy 2 service của Thạnh

Thư viện `spring-dotenv` tự đọc file `.env` theo **thư mục làm việc hiện tại** (working directory).

### Cách 1: Terminal (khuyên dùng)

Mở 2 tab terminal riêng, chạy NET trước:

```bash
cd services/net-service
mvn spring-boot:run
```

```bash
cd services/fe-service
mvn spring-boot:run
```

### Cách 2: IDE (IntelliJ / VS Code)

Ở Run/Debug Configurations của từng service chỉnh **Working directory** trỏ thẳng vào thư mục service đó, rồi Run `NetServiceApplication`, `FeServiceApplication`.

### Swagger UI

- NET: `http://localhost:8080/swagger-ui.html`
- FE: `http://localhost:8084/swagger-ui.html`

## Lưu ý

- Khi service khởi động thành công, Hibernate (`ddl-auto: update`) tự tạo các bảng trong database tương ứng. Index bổ sung chạy thủ công từ `src/main/resources/manual-migration-*.sql` (NET: dọn lời mời PENDING trùng trước khi chạy).
- Header `X-User-Id` là danh tính tạm thời, chưa được xác thực; chỉ dùng trong môi trường nội bộ cho tới khi có IAM/Gateway.
- Đăng bài (PUBLISHED) mặc định bị chặn vì chưa nối IAM/GOV/MED; bản nháp vẫn dùng được. Lab cô lập có thể đặt `DEMO_BYPASS_EXTERNAL_CHECKS=true` trong `.env` của FE.
- NET là Professional Network Service, không phải API Gateway.
- Chi tiết bảng và API: `docs/Báo cáo thạnh/13-10-2026.md` (báo cáo mới nhất).
- Không sửa `application.yml` nếu không cần thiết; mật khẩu riêng của từng máy chỉ nằm ở file `.env`.
- Các nhóm service khác (IAM, AI, SEARCH, ORG, REC, GOV, MED) bổ sung hướng dẫn tương tự trong thư mục của mình khi có code.
