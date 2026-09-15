# Báo cáo Database + API — FE, NET

- **Người thực hiện:** Thạnh
- **Ngày:** 15/09/2026
- **Căn cứ:** arc42 v1.1 (mục 5) + Service Functional Specification v1.0
- **Stack chung:** Java 21, Spring Boot 3.3.13, PostgreSQL, `ddl-auto: update` trong cấu hình MVP, springdoc OpenAPI.
- **Chuẩn response:** `ApiResponse{code, message, data, correlationId}`. Response thành công dùng `code=SUCCESS` với message `OK` hoặc `Created`.
- **Principal hiện tại:** FE và NET nhận tùy chọn `X-User-Id` ở các endpoint có sử dụng; việc xác thực token và kiểm quyền đầy đủ thuộc gateway/IAM, chưa triển khai trong hai service này.

> Phạm vi hiện tại là MVP/skeleton. FE chưa có entity/repository để đọc dữ liệu thật; NET chưa forward HTTP request thật tới upstream service.

---

## 1. FE-service — Feed (`fedb`, port 8084)

Nguồn: code hiện tại trong `services/fe-service`. Spring MVC.

### 1.1. Database — cấu hình sẵn, chưa có bảng nghiệp vụ

| Thành phần | Cấu hình / trạng thái |
|---|---|
| Database | PostgreSQL `fedb` |
| URL mặc định | `jdbc:postgresql://localhost:5432/fedb` |
| Hibernate | `ddl-auto: update` |
| Entity | Chưa có entity nghiệp vụ |
| Repository | Chưa có repository |
| Trạng thái dữ liệu | Feed hiện trả dữ liệu mẫu trong bộ nhớ, chưa đọc PostgreSQL |

FE đã có dependency JPA và cấu hình datasource để mở rộng về sau. Hiện package `entity` chưa có class và chưa có schema nghiệp vụ được tạo bởi service.

### 1.2. API — 1 controller, 1 endpoint

Prefix chung: `/api/v1`.

**FeedController — feed mẫu:**

| Method + Path | Xử lý nghiệp vụ gì | Trạng thái |
|---|---|---|
| `GET /api/v1/feed` | Nhận tùy chọn header `X-User-Id`, trả danh sách hai bài mẫu gồm `id`, `title`, `author` | Đã có MVP |

Nếu không gửi `X-User-Id`, bài đầu tiên có `author=guest`; nếu có header, giá trị header được dùng làm author. Bài thứ hai luôn có `author=system`.

Luồng xử lý:

```text
FeedController -> FeedService.getFeed(userId) -> ApiResponse.ok(data)
```

`FeedController` chỉ tiếp nhận HTTP request và trả `ResponseEntity`; dữ liệu mẫu nằm trong `FeedService`.

### 1.3. Cấu hình liên kết NET

- `NET_SERVICE_URL` mặc định là `http://localhost:8080`.
- Swagger UI: `http://localhost:8084/swagger-ui.html`.
- OpenAPI JSON: `http://localhost:8084/v3/api-docs`.

---

## 2. NET-service — Network Gateway (`netdb`, port 8080)

Nguồn: code hiện tại trong `services/net-service`. Spring MVC.

### 2.1. Database — cấu hình sẵn, chưa có bảng nghiệp vụ

| Thành phần | Cấu hình / trạng thái |
|---|---|
| Database | PostgreSQL `netdb` trong `application.yml` |
| URL mặc định | `jdbc:postgresql://localhost:5432/netdb` |
| Entity / Repository | Chưa có |
| Vai trò | Gateway định tuyến, không sở hữu dữ liệu nghiệp vụ của các service upstream |

NET hiện không có dependency JPA trong `pom.xml`, nên cấu hình datasource/JPA chỉ là cấu hình dự kiến và chưa được service sử dụng để tạo bảng. Gateway không ghi trực tiếp vào database của service khác.

### 2.2. Cấu hình service upstream

| Service | Biến môi trường | URL mặc định |
|---|---|---|
| PRO | `PRO_SERVICE_URL` | `http://localhost:8081` |
| MSG | `MSG_SERVICE_URL` | `http://localhost:8082` |
| NOT | `NOT_SERVICE_URL` | `http://localhost:8083` |

### 2.3. API NET — 1 controller, 2 endpoint

**GatewayController — health và proxy skeleton:**

| Method + Path | Xử lý nghiệp vụ gì | Trạng thái |
|---|---|---|
| `GET /api/health` | Trả URL cấu hình của PRO, MSG và NOT trong `ApiResponse` | Đã có MVP |
| `GET /api/{service}/**` | Kiểm tra tên service là `pro`, `msg` hoặc `not`, sau đó trả thông báo gateway sẵn sàng proxy | Skeleton, chưa forward thật |

Luồng xử lý:

```text
GatewayController -> GatewayService -> chọn upstream URL -> trả response
```

`GatewayService` hỗ trợ ba service upstream:

- `pro` → `PRO_SERVICE_URL`
- `msg` → `MSG_SERVICE_URL`
- `not` → `NOT_SERVICE_URL`

Tên service khác ba giá trị trên sẽ phát sinh `IllegalArgumentException`.

### 2.4. Giới hạn hiện tại của NET

Endpoint `GET /api/{service}/**` hiện chưa thực hiện các bước sau:

- Chưa lấy và ghép phần path/query của request gốc.
- Chưa chuyển tiếp HTTP method, body và header sang upstream.
- Chưa gọi `RestTemplate` hoặc HTTP client để nhận response thật.
- Header `X-User-Id` và các header khác mới được nhận ở controller, chưa được chuyển tiếp.
- Chưa có timeout, retry, circuit breaker hoặc mapping lỗi upstream.

Vì vậy NET hiện là gateway skeleton để hoàn thiện tiếp, không nên mô tả là reverse proxy đầy đủ.

### 2.5. Cấu hình tài liệu API

- Swagger UI: `http://localhost:8080/swagger-ui.html`.
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`.

---

## 3. Xử lý lỗi và test

### 3.1. Response và exception

Hai service dùng chung mẫu `ApiResponse` với các factory method:

- `ApiResponse.ok(data)` → response thành công.
- `ApiResponse.created(data)` → response tạo mới, hiện chưa được FE/NET sử dụng.

FE có các exception class và `GlobalExceptionHandler` cho các lỗi nghiệp vụ cơ bản. NET cũng có lớp exception framework tương ứng, nhưng endpoint hiện tại chủ yếu xử lý lỗi service không hợp lệ bằng `IllegalArgumentException`.

### 3.2. Unit test

| Service | Test | Nội dung |
|---|---|---|
| FE | `FeedServiceTest` | Kiểm tra feed khi thiếu `userId` và khi có `userId` |
| NET | `GatewayServiceTest` | Kiểm tra danh sách upstream và từ chối service không hợp lệ |

Test đặt tại:

```text
services/fe-service/src/test/java/com/aresa/service/FeedServiceTest.java
services/net-service/src/test/java/com/aresa/service/GatewayServiceTest.java
```

---

## 4. Cách chạy local

### Chuẩn bị

- JDK 21.
- Maven 3.9+.
- PostgreSQL nếu cần giữ cấu hình datasource; FE chưa đọc dữ liệu thật và NET chưa dùng database.
- Các service upstream nếu muốn kiểm thử luồng gateway sau khi hoàn thiện proxy thật.

### Chạy NET

```bash
cd services/net-service
mvn spring-boot:run
```

NET chạy tại `http://localhost:8080`.

### Chạy FE

```bash
cd services/fe-service
mvn spring-boot:run
```

FE chạy tại `http://localhost:8084`.

### Kiểm tra nhanh

```bash
curl http://localhost:8080/api/health
curl http://localhost:8084/api/v1/feed
curl -H "X-User-Id: user-123" http://localhost:8084/api/v1/feed
```

---

## Phụ lục

- **Swagger:** NET `http://localhost:8080/swagger-ui.html` · FE `http://localhost:8084/swagger-ui.html`
- **Database:** FE cấu hình `fedb`; NET cấu hình `netdb`, nhưng hiện chưa có entity/repository nghiệp vụ.
- **Chưa làm trong MVP:** feed từ database thật; entity/repository FE; xác thực IAM; proxy HTTP thật của NET; truyền tiếp path/query/body/header; timeout/retry/circuit breaker; tích hợp đầy đủ với các service upstream; Flyway và kiểm thử tích hợp.

## Lmao