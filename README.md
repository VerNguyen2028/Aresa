# Aresa

Dự án hệ thống phân tán (microservices) — mạng xã hội định hướng nghề nghiệp.
Tài liệu kiến trúc: arc42 v1.1 · Đặc tả chức năng: Service Functional Specification v1.0.

## Phân công thành viên

| Thành viên | Service phụ trách | Thư mục |
|---|---|---|
| Vũ | IAM, AI, SEARCH | `services/iam-service`, `services/ai-service`, `services/search-service` |
| Cường | PRO, MSG, NOT | `pro-service`, `msg-service`, `not-service` |
| Vinh | ORG, REC | `services/org-service`, `services/rec-service` |
| Hiếu | GOV, MED | `services/gov-service`, `services/med-service` |
| Thạnh | FE, NET | `services/fe-service`, `services/net-service` |

> Phần của Cường phát triển trên nhánh `cuong`. Các thành viên khác làm trên nhánh riêng của mình.

## Kiến trúc bên trong PRO, MSG và NOT

Aresa dùng kiến trúc microservices ở cấp hệ thống. PRO, MSG và NOT áp dụng
Hexagonal Architecture (Ports and Adapters) bên trong từng service:

- `adapter.inbound` tiếp nhận HTTP, sự kiện RabbitMQ ở NOT và kết nối WebSocket ở MSG.
  Các entry point có nghiệp vụ gọi qua interface trong `core.port.in`.
- `core.application` hiện thực các use case và giữ ranh giới giao dịch Spring.
  Các use case truy cập dữ liệu qua interface do `core.port.out` định nghĩa.
- `adapter.outbound.persistence` dùng Spring Data JPA để hiện thực các port lưu trữ.
  Mapping PostgreSQL nằm ở `src/main/resources/META-INF/orm.xml`. Các model
  trong `core.model` dùng được độc lập với JPA.

## Điều kiện tiên quyết (chung)

- JDK 21, Maven 3.9+, PostgreSQL đang chạy.
- MSG và NOT cần thêm RabbitMQ + Redis để chạy đủ tính năng realtime/consumer (thiếu thì app vẫn lên nhưng các tính năng đó báo lỗi kết nối).
- Port mặc định: PRO `8081`, MSG `8082`, NOT `8083`.
- Build tool thống nhất toàn team: **Maven**.

## Cấu hình Database — phần của Cường (PRO, MSG, NOT)

| Service | Database PostgreSQL |
|---|---|
| `pro-service` | `prodb` |
| `msg-service` | `msgdb` |
| `not-service` | `notdb` |

### Chuẩn bị DB

1. Tạo 3 database trống trên PostgreSQL:

   ```sql
   CREATE DATABASE prodb;
   CREATE DATABASE msgdb;
   CREATE DATABASE notdb;
   ```

2. Trong mỗi thư mục service, copy file mẫu `.env.example` thành `.env`:

   ```bash
   cp pro-service/.env.example pro-service/.env
   cp msg-service/.env.example msg-service/.env
   cp not-service/.env.example not-service/.env
   ```

3. Mở từng file `.env` và điền mật khẩu PostgreSQL của máy bạn:

   ```env
   POSTGRES_PASSWORD=mat_khau_postgres_cua_ban
   ```

   File `.env` đã bị chặn trong `.gitignore` nên không bao giờ bị push lên Git.

## Cách chạy 3 service của Cường

Thư viện `spring-dotenv` tự đọc file `.env` theo **thư mục làm việc hiện tại** (working directory).

### Cách 1: Terminal (khuyên dùng)

Mở 3 tab terminal riêng:

```bash
cd pro-service
mvn spring-boot:run
```

```bash
cd msg-service
mvn spring-boot:run
```

```bash
cd not-service
mvn spring-boot:run
```

### Cách 2: IDE (IntelliJ / VS Code)

Mở project vào IDE, ở Run/Debug Configurations của từng service chỉnh **Working directory** trỏ thẳng vào thư mục service đó (ví dụ `.../pro-service`), rồi Run các class `ProServiceApplication`, `MsgServiceApplication`, `NotServiceApplication`.

### Swagger UI

- PRO: `http://localhost:8081/swagger-ui.html`
- MSG: `http://localhost:8082/swagger-ui.html`
- NOT: `http://localhost:8083/swagger-ui.html`

## Lưu ý

- Khi service khởi động thành công, Hibernate (`ddl-auto: update`) tự tạo các bảng trong database tương ứng. Bảng mới tạo đang trống — gọi API để nhập dữ liệu test.
- Không sửa `application.yml` nếu không cần thiết; mật khẩu riêng của từng máy chỉ nằm ở file `.env`.
- Các nhóm service khác (IAM, AI, SEARCH, ORG, REC, GOV, MED, FE, NET) bổ sung hướng dẫn tương tự trong thư mục của mình khi có code.
