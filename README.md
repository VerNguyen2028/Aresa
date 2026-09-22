# Aresa

Dự án hệ thống phân tán (Microservices) — mạng xã hội định hướng nghề nghiệp.

Tài liệu kiến trúc: **arc42 v1.1**
Đặc tả chức năng: **Service Functional Specification v1.0**

## Phân công thành viên

| Thành viên | Service phụ trách | Thư mục                                                                  |
| ---------- | ----------------- | ------------------------------------------------------------------------ |
| Vũ         | IAM, AI, SEARCH   | `services/iam-service`, `services/ai-service`, `services/search-service` |
| Thạnh      | FE, NET           | `services/fe-service`, `services/net-service`                            |
| Vinh       | ORG, REC          | `services/org-service`, `services/rec-service`                           |
| Hiếu       | GOV, MED          | `services/gov-service`, `services/med-service`                           |

> Phần của Thạnh phát triển trên nhánh riêng, tập trung vào **FE Service** và **NET Service**.

---

## Điều kiện tiên quyết

Cần cài đặt:

* **JDK 21**
* **Maven 3.9+**
* **PostgreSQL**
* PostgreSQL đang chạy trước khi khởi động các service
* Build tool thống nhất toàn team: **Maven**

Kiểm tra Java:

```bash
java -version
javac -version
```

Kiểm tra Maven:

```bash
mvn -version
```

---

## Service của Thạnh

### FE Service — Content and Feed Service

Thư mục:

```text
services/fe-service
```

Port:

```text
8084
```

Database:

```text
fedb
```

FE chịu trách nhiệm các nghiệp vụ liên quan đến nội dung và bảng tin, bao gồm:

* Tạo bài viết
* Xem bài viết
* Chỉnh sửa bài viết
* Xóa bài viết
* Quản lý phạm vi hiển thị bài viết
* Lấy bảng tin người dùng
* Reaction bài viết
* Bình luận và trả lời bình luận
* Lưu bài viết
* Ẩn bài viết
* Repost

Các entity chính:

```text
Post
PostAudience
Comment
Reaction
SavedPost
HiddenPost
RepostReference
```

---

### NET Service — Professional Network Service

Thư mục:

```text
services/net-service
```

Port:

```text
8080
```

Database:

```text
netdb
```

NET chịu trách nhiệm quản lý mạng lưới quan hệ nghề nghiệp giữa người dùng, bao gồm:

* Gửi lời mời kết nối
* Chấp nhận lời mời kết nối
* Từ chối lời mời kết nối
* Thu hồi lời mời kết nối
* Xem danh sách lời mời
* Xem danh sách kết nối
* Hủy kết nối
* Follow người dùng hoặc doanh nghiệp
* Unfollow
* Kiểm tra quan hệ giữa hai người dùng
* Kiểm tra trạng thái block

Các entity chính:

```text
ConnectionInvitation
Connection
FollowEdge
BlockEdge
```

> **Lưu ý:** NET là **Professional Network Service**, không phải API Gateway. Việc routing các microservice thuộc thành phần hạ tầng Gateway riêng của hệ thống.

---

## Cấu hình Database

| Service       | PostgreSQL Database |   Port |
| ------------- | ------------------- | -----: |
| `net-service` | `netdb`             | `8080` |
| `fe-service`  | `fedb`              | `8084` |

### Tạo Database

Mở PostgreSQL và tạo hai database:

```sql
CREATE DATABASE fedb;
CREATE DATABASE netdb;
```

Hibernate được cấu hình:

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: update
```

Khi service khởi động thành công, Hibernate sẽ tự tạo hoặc cập nhật các bảng cần thiết.

---

## Cấu hình `.env`

Trong mỗi service có file:

```text
.env.example
```

Tạo file `.env` từ file mẫu.

### Windows CMD

```bat
copy services\fe-service\.env.example services\fe-service\.env
copy services\net-service\.env.example services\net-service\.env
```

### Linux / Git Bash

```bash
cp services/fe-service/.env.example services/fe-service/.env
cp services/net-service/.env.example services/net-service/.env
```

Nội dung:

```env
POSTGRES_PASSWORD=mat_khau_postgres_cua_ban
```

Ví dụ:

```env
POSTGRES_PASSWORD=postgres
```

`spring-dotenv` sẽ đọc biến môi trường này khi chạy service.

File `.env` chứa thông tin riêng của máy nên **không được commit lên Git**.

---

## Cấu hình FE

File:

```text
services/fe-service/src/main/resources/application.yml
```

Cấu hình chính:

```yaml
server:
  port: 8084

spring:
  application:
    name: fe-service

  datasource:
    url: jdbc:postgresql://localhost:5432/fedb
    username: postgres
    password: ${POSTGRES_PASSWORD:postgres}
    driver-class-name: org.postgresql.Driver
```

FE có thể gọi NET qua:

```yaml
app:
  services:
    net-url: ${NET_SERVICE_URL:http://localhost:8080}
```

---

## Cấu hình NET

File:

```text
services/net-service/src/main/resources/application.yml
```

Cấu hình chính:

```yaml
server:
  port: 8080

spring:
  application:
    name: net-service

  datasource:
    url: jdbc:postgresql://localhost:5432/netdb
    username: postgres
    password: ${POSTGRES_PASSWORD:postgres}
    driver-class-name: org.postgresql.Driver
```

NET không cấu hình:

```text
PRO_SERVICE_URL
MSG_SERVICE_URL
NOT_SERVICE_URL
```

vì NET không phải Gateway.

---

## Build Service

### Build NET

```bash
cd services/net-service
mvn clean compile
```

Kết quả thành công:

```text
BUILD SUCCESS
```

### Build FE

```bash
cd services/fe-service
mvn clean compile
```

Kết quả thành công:

```text
BUILD SUCCESS
```

---

## Cách chạy 2 Service

Nên mở **2 terminal riêng biệt**.

### Terminal 1 — NET Service

```bash
cd services/net-service
mvn spring-boot:run
```

Khi chạy thành công:

```text
NET Service
http://localhost:8080
```

### Terminal 2 — FE Service

```bash
cd services/fe-service
mvn spring-boot:run
```

Khi chạy thành công:

```text
FE Service
http://localhost:8084
```

---

## Swagger UI

Sau khi service chạy thành công:

### NET

```text
http://localhost:8080/swagger-ui.html
```

### FE

```text
http://localhost:8084/swagger-ui.html
```

---

## REST API chính — NET

### Connection Invitation

```text
POST /api/v1/connections/invitations
```

Gửi lời mời kết nối.

```text
POST /api/v1/connections/invitations/{id}/accept
```

Chấp nhận lời mời.

```text
POST /api/v1/connections/invitations/{id}/reject
```

Từ chối lời mời.

```text
POST /api/v1/connections/invitations/{id}/withdraw
```

Thu hồi lời mời.

```text
GET /api/v1/connections/invitations/received
```

Lấy lời mời đã nhận.

```text
GET /api/v1/connections/invitations/sent
```

Lấy lời mời đã gửi.

### Connection

```text
GET /api/v1/connections
```

Lấy danh sách kết nối.

```text
DELETE /api/v1/connections/{id}
```

Hủy kết nối.

### Follow

```text
PUT /api/v1/follows/{type}/{targetId}
```

Follow người dùng hoặc doanh nghiệp.

```text
DELETE /api/v1/follows/{type}/{targetId}
```

Unfollow.

### Relationship

```text
GET /api/v1/network/{userId}/relationship
```

Kiểm tra quan hệ giữa người dùng hiện tại và một người dùng khác.

---

## REST API chính — FE

### Post

```text
POST /api/v1/posts
```

Tạo bài viết.

```text
GET /api/v1/posts/{id}
```

Xem bài viết.

```text
PATCH /api/v1/posts/{id}
```

Chỉnh sửa bài viết.

```text
DELETE /api/v1/posts/{id}
```

Xóa bài viết.

### Feed

```text
GET /api/v1/feed
```

Lấy bảng tin của người dùng.

### Reaction

```text
PUT /api/v1/posts/{postId}/reaction
```

Thêm hoặc thay đổi reaction.

```text
DELETE /api/v1/posts/{postId}/reaction
```

Gỡ reaction.

### Comment

```text
POST /api/v1/posts/{postId}/comments
```

Bình luận hoặc trả lời bình luận.

```text
GET /api/v1/posts/{postId}/comments
```

Lấy danh sách bình luận.

```text
DELETE /api/v1/comments/{commentId}
```

Xóa bình luận.

### Saved Post

```text
PUT /api/v1/me/saved-posts/{postId}
```

Lưu bài viết.

```text
DELETE /api/v1/me/saved-posts/{postId}
```

Bỏ lưu bài viết.

### Hidden Post

```text
PUT /api/v1/me/hidden-posts/{postId}
```

Ẩn bài viết khỏi bảng tin.

---

## Header dùng khi test API

Trong giai đoạn phát triển hiện tại, các API sử dụng header:

```text
X-User-Id
```

Ví dụ:

```text
X-User-Id: user-001
```

Ví dụ gửi lời mời kết nối:

```json
{
  "targetId": "user-002",
  "message": "Xin chào"
}
```

Ví dụ tạo bài viết:

```json
{
  "body": "Bài viết đầu tiên trên Aresa",
  "audience": "PUBLIC",
  "draft": false
}
```

---

## Cấu trúc xử lý nghiệp vụ

Các service áp dụng mô hình:

```text
REST Request
     ↓
Controller
     ↓
Service
     ↓
Repository
     ↓
PostgreSQL
```

Trong đó:

* **Controller** nhận request và trả response.
* **Service** chứa xử lý nghiệp vụ.
* **Repository** truy cập database.
* **Entity** ánh xạ dữ liệu PostgreSQL.
* **DTO** dùng cho request/response.
* **Exception Handler** xử lý lỗi API.

---

## Lưu ý

* Không commit file `.env`.
* Không lưu mật khẩu PostgreSQL trực tiếp vào source code.
* Không sửa `application.yml` chỉ để thay mật khẩu riêng của từng máy.
* Khi sửa `pom.xml`, cần reload Maven/Java project trong IDE.
* Có thể kiểm tra service bằng `mvn clean compile` trước khi chạy.
* Khi database chưa tồn tại hoặc PostgreSQL chưa chạy, Spring Boot sẽ không khởi động được.
* Hibernate với `ddl-auto: update` tự tạo bảng phục vụ môi trường phát triển.
* Các database của các microservice độc lập với nhau.
* FE không truy cập trực tiếp database của NET và ngược lại.
* Những kiểm tra quan hệ mạng lưới của FE phải thực hiện qua API của NET.
* Phần xác thực hiện tại sử dụng `X-User-Id` phục vụ phát triển; khi tích hợp IAM sẽ sử dụng identity đã được xác thực.
* Các service IAM, AI, SEARCH, ORG, REC, GOV và MED do các thành viên tương ứng bổ sung hướng dẫn cấu hình và chạy.
