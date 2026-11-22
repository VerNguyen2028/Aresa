# Spring Boot OIDC BFF (Keycloak + PostgreSQL + Redis + Google OIDC)

Dự án Spring Boot 4.1.2 (Java 21 + Gradle) triển khai **đầy đủ kiến trúc OIDC BFF (Backend-for-Frontend)** theo luồng 14 bước chuẩn, kèm **Keycloak chạy với PostgreSQL 16** và **tự động tạo / liên kết người dùng vào PostgreSQL của ứng dụng (`app_db.app_users`)** khi đăng nhập thành công:

- **Keycloak + PostgreSQL (`keycloak` DB)**: khi người dùng đăng nhập qua Google OIDC, Keycloak tự động tạo bản ghi trong `user_entity` và liên kết với Google `sub` trong `federated_identity`.
- **BFF JIT User Provisioning (`app_db.app_users`)**: khi Keycloak trả `id_token` về BFF, [`KeycloakOidcUserService`](src/main/java/com/example/oidcbff/security/KeycloakOidcUserService.java) gọi [`AppUserProvisioningService`](src/main/java/com/example/oidcbff/service/AppUserProvisioningService.java) để tạo mới hoặc đồng bộ bản ghi trong bảng `app_users`, khóa liên kết bất biến qua cột `keycloak_sub` (chính là `user_entity.id` của Keycloak) và ghi nhận `identity_provider` (`google` / `keycloak`).
- **Transaction tạm trong Redis (TTL = 5 phút) + Temp Cookie (`OIDC_AUTH_TX`)**: lưu `state`, `nonce`, `code_verifier` (PKCE) tại `oidc:auth-tx:<txId>`, ràng buộc trình duyệt bằng cookie `HttpOnly; SameSite=Lax`, xóa nguyên tử (`GETDEL`) ở callback để chống Login CSRF & Replay Attack.
- **Session & OAuth2 Token trên Redis**: `APP_SESSION` (`HttpOnly`) giữ `sessionId`, toàn bộ `access_token` và `refresh_token` nằm server-side trên Redis (`oidc-bff:session:*`).

---

## 1. Cấu trúc hạ tầng Local (`docker-compose.yml`)

```text
[Trình duyệt] ──► http://localhost:8081  (Spring Boot BFF - ./gradlew bootRun)
                       │
                       ├──► localhost:6379  (Redis 7: oidc:auth-tx:* TTL 5m & session)
                       ├──► localhost:5432  (PostgreSQL 16 - database: app_db.app_users)
                       └──► http://localhost:8080  (Keycloak 26.3 - database: keycloak)
                                                 │
                                                 └──► Google OIDC
```

* [`docker/postgres/init-dbs.sql`](docker/postgres/init-dbs.sql): tự động tạo 2 role & 2 database tách biệt trong PostgreSQL (`keycloak` cho Keycloak và `app_db` cho Spring Boot BFF).
* [`docker/keycloak/realm-demo.json`](docker/keycloak/realm-demo.json): tự động import realm `demo`, client `demo-bff-app` (Confidential + PKCE `S256` + mapper `identity_provider`), Google Identity Provider (alias `google`), các role `user`, `admin`, `editor`, và user mẫu `demo-user` / `demo123`.

---

## 2. Chạy thử toàn bộ hệ thống ở Local (không cần AKS)

### Bước 1: Khởi động PostgreSQL 16 + Keycloak 26.3 + Redis 7
```bash
cd oidc-bff-demo
docker compose up -d
```
Chờ khoảng 15–20 giây để Keycloak khởi tạo schema trong PostgreSQL và import `realm-demo.json`, theo dõi log bằng:
```bash
docker compose logs -f keycloak
```

### Bước 2: Cấu hình Google Client ID/Secret (hoặc test bằng user mẫu Keycloak)
* **Nếu test bằng tài khoản Google thật (Khuyến nghị):**
  1. Trên **Google Cloud Console**, tạo OAuth 2.0 Web Client với **Authorized redirect URI**:
     `http://localhost:8080/realms/demo/broker/google/endpoint`
  2. Mở Keycloak Admin Console tại `http://localhost:8080/admin` (`admin` / `admin`) -> chọn realm **`demo`** -> **Identity providers** -> **Google** -> thay `REPLACE_WITH_GOOGLE_CLIENT_ID` và `REPLACE_WITH_GOOGLE_CLIENT_SECRET` bằng giá trị thật của bạn -> **Save**.
* **Nếu muốn test nhanh chưa cần Google:** bỏ qua bước trên và chạy Bước 3 với `KEYCLOAK_IDP_HINT=""` để đăng nhập bằng user mẫu `demo-user` / `demo123`.

### Bước 3: Khởi động Spring Boot BFF
Cấu hình mặc định trong [`application.yml`](src/main/resources/application.yml) đã trỏ sẵn tới `localhost:8080`, `localhost:5432/app_db`, `localhost:6379`. Bạn có thể chạy trực tiếp:

```bash
# Test với Google IdP (mặc định KEYCLOAK_IDP_HINT=google)
./gradlew bootRun

# Hoặc test nhanh với user cục bộ demo-user / demo123 của Keycloak:
KEYCLOAK_IDP_HINT="" ./gradlew bootRun
```

Mở trình duyệt tại `http://localhost:8081` -> bấm đăng nhập -> sau khi quay về sẽ thấy `App User ID (Postgres)`, `Identity Provider`, `Last Login (DB)` và `Keycloak Roles`.

---

## 3. Kiểm tra tạo user & liên kết trong cả 2 Database PostgreSQL

### A. Kiểm tra trong DB của Keycloak (`keycloak`)
Xem user đã được Keycloak tạo trong `user_entity` và liên kết Google trong `federated_identity`:

```bash
docker exec -it oidc-bff-postgres psql -U keycloak -d keycloak -c "
SELECT u.id AS keycloak_sub, u.username, u.email, fi.identity_provider, fi.federated_user_id, fi.federated_username
FROM user_entity u
LEFT JOIN federated_identity fi ON fi.user_id = u.id
WHERE u.realm_id = (SELECT id FROM realm WHERE name = 'demo');
"
```

### B. Kiểm tra trong DB của ứng dụng (`app_db`)
Xem bản ghi BFF tự tạo khi login và đối chiếu `keycloak_sub` trùng khớp 1-1 với `user_entity.id` ở trên:

```bash
docker exec -it oidc-bff-postgres psql -U bff_app -d app_db -c "
SELECT id AS app_user_id, keycloak_sub, email, email_verified, full_name, identity_provider, created_at, last_login_at
FROM app_users;
"
```

### C. Kiểm tra transaction tạm & session trong Redis (`redis-cli`)
```bash
# Trong lúc đang ở màn hình Google Login (TTL đếm ngược từ 300s):
docker exec -it oidc-bff-redis redis-cli KEYS "oidc:auth-tx:*"
docker exec -it oidc-bff-redis redis-cli TTL "oidc:auth-tx:<txId>"

# Sau khi đăng nhập xong (oidc:auth-tx:* đã bị GETDEL xóa):
docker exec -it oidc-bff-redis redis-cli KEYS "oidc-bff:session:*"
```

---

## 4. Triển khai lên Azure AKS (khi sẵn sàng đưa lên Cloud)

1. Cấu hình Keycloak pod trên AKS với `KC_PROXY_HEADERS=xforwarded`, `KC_HOSTNAME=https://keycloak.your-domain.com`, Google Redirect URI trỏ về `https://keycloak.your-domain.com/realms/demo/broker/google/endpoint`.
2. Build & push image từ [`Dockerfile`](Dockerfile) lên Azure Container Registry (ACR).
3. Cập nhật thông số thực tế (`KEYCLOAK_ISSUER_URI`, `APP_DB_URL` trỏ tới Azure Database for PostgreSQL, `REDIS_HOST` trỏ tới Azure Cache for Redis + `REDIS_SSL=true`, `COOKIE_SECURE=true`) trong [`k8s/configmap-secret.example.yaml`](k8s/configmap-secret.example.yaml), [`k8s/deployment.yaml`](k8s/deployment.yaml), [`k8s/service-ingress.yaml`](k8s/service-ingress.yaml) rồi `kubectl apply -f k8s/`.

---

## 5. Chạy kiểm thử (Offline) & Build JAR

Bộ test offline sử dụng H2 ở chế độ `MODE=PostgreSQL` và Redis stub trong bộ nhớ (không cần Docker đang chạy):

```bash
./gradlew test --info
./gradlew bootJar
```
