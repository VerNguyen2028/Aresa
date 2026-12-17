# Aresa ORG service

Spring Boot 4.1.2 / Java 21+, PostgreSQL. Quản lý trang doanh nghiệp và xác minh; cổng mặc định `8082`. Cùng cấp với `frontend`, `app_mobile`, `rec-service` và `job-search-service`.

## Kiến trúc Hexagonal và phạm vi

```text
com.aresa.org
├── adapter/in/web/         Controller, ánh xạ JWT và lỗi HTTP
├── adapter/out/persistence/ Spring Data JPA, khóa và phân trang
│   └── entity/            Ánh xạ JPA và chuyển đổi sang thực thể nghiệp vụ
├── adapter/in/web/dto/     Kiểm tra dữ liệu yêu cầu HTTP
├── application/dto/       Dữ liệu đầu vào, đầu ra chung cho các use case
├── domain/model/          Thực thể, trạng thái và quy tắc nghiệp vụ
├── application/           CompanyService và transaction nghiệp vụ
│   └── port/               in/CompanyUseCases, out/CompanyPages, out/VerificationRequests
├── security/     Actor chứa danh tính và vai trò đã xác thực
├── config/       SecurityConfig
└── exception/    OrgException
```

HTTP gọi inbound port `CompanyUseCases`. `CompanyService` triển khai port này và truy cập dữ liệu qua `CompanyPages` và `VerificationRequests`. Adapter JPA triển khai hai outbound port và giữ các truy vấn, khóa và thứ tự phân trang. Các cổng lưu trữ dùng mô hình domain. Adapter persistence giữ ánh xạ JPA, cơ chế khóa và cột version. Xem [kiến trúc chung](../docs/architecture.md).

ORG tạo khóa chính `company_page.account_id` và mã `company_id` để REC tham chiếu. Trường `created_by_user_id` lưu mã tài khoản đã tạo trang và xác định người nhận thông báo. Khóa chính `page_verification_request.company_id` cũng là khóa ngoại đến `company_page.company_id`, nên mỗi trang có tối đa một yêu cầu xác minh hiện tại. Bảng `verification_notice_queue` lưu các sự kiện từ chối cho đến khi NOT nhận thành công. NOT lưu riêng lý do của từng lần từ chối, kể cả sau khi doanh nghiệp nộp lại hồ sơ.

## Database và chạy service

1. Tạo database `aresa_org` (hoặc dùng tên của bạn).
2. Đối chiếu và áp dụng thủ công [docs/postgresql-schema.sql](docs/postgresql-schema.sql) vào schema mới/đã xác nhận. Đây là hợp đồng tham khảo từ ảnh; không chạy đè lên dữ liệu cũ. Ứng dụng dùng `ddl-auto=validate`, không tạo/sửa/xóa bảng, không tự chạy SQL mẫu.
3. Sao chép `.env.example` thành `.env` ngay trong thư mục service và điền thông tin PostgreSQL/IAM. `.env` dùng cú pháp Java properties, không thêm `export` hay dấu nháy quanh giá trị; `\` cần viết `\\`. Có thể cấp biến môi trường thay cho file.
4. Áp dụng [verification-notices.sql](docs/verification-notices.sql) cho cả cơ sở dữ liệu mới và đang dùng. Đặt `NOT_API_URL` và `NOT_EVENT_TOKEN` trùng với cấu hình nhận sự kiện của NOT. ORG lưu thông báo từ chối cùng giao dịch xét duyệt và gửi lại nếu NOT tạm thời gián đoạn.
5. Chạy từ thư mục `org-service`:

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

`DB_URL` có thể thay `DB_HOST`/`DB_PORT`/`DB_NAME`. Cấp cho tài khoản cơ sở dữ liệu ORG quyền đọc và ghi trên các bảng của ORG, bao gồm quyền xóa sự kiện đã gửi trong `verification_notice_queue`. Các UUID người dùng và file là tham chiếu logic đến IAM/MEDIA, không có foreign key xuyên database.

## Xác thực và quyền quản lý

API ghi và API dữ liệu riêng tư dùng `Authorization: Bearer <JWT>`. Cấu hình `JWT_ISSUER_URI`, `JWT_JWK_SET_URI` và `JWT_AUDIENCE` theo IAM của bạn; chưa cấu hình thì JWT bị từ chối, không có chế độ giả danh qua header. Token phải có chữ ký hợp lệ, `sub` là UUID tài khoản, `roles` là mảng gồm vai trò `member`, `company`, `admin`, và có thời hạn hợp lệ. Service không phát hành token hay tự tạo tài khoản IAM.

Người tạo trang và quản trị viên được quản lý trang. Tài khoản `member` không được tạo hoặc quản lý doanh nghiệp.

## API

| Method | Đường dẫn                                                   | Quyền / nội dung                                                                                                |
| ------ | ----------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------- |
| GET    | `/api/v1/health`                                            | Công khai; trạng thái ứng dụng                                                                                  |
| GET    | `/api/v1/health/ready`                                      | Công khai; HTTP 200 (`UP`) khi PostgreSQL khả dụng, HTTP 503 (`DOWN`) khi mất kết nối                                 |
| GET    | `/api/v1/companies?page=0&size=20`                          | Công khai; chỉ liệt kê trang `VERIFIED`                                                                         |
| GET    | `/api/v1/companies/{companyId}`                             | Hồ sơ công khai, trạng thái và `verified`/`canRecruit`; không trả email/số điện thoại nội bộ hay hồ sơ xác minh |
| POST   | `/api/v1/companies`                                         | `company`/`admin`; tạo trang `UNVERIFIED`, trả ID và version                                                    |
| GET    | `/api/v1/companies/managed/list?page=0&size=20`             | Người tạo xem các trang của mình kể cả chưa xác minh; admin xem tất cả                                          |
| GET    | `/api/v1/companies/{companyId}/manage`                      | Người tạo/admin; hồ sơ quản lý, contact và version                                                              |
| PUT    | `/api/v1/companies/{companyId}/manage`                      | Người tạo/admin; `{version, profile}`                                                                           |
| GET    | `/api/v1/companies/{companyId}/recruitment-access`          | Người tạo/admin; hợp đồng REC kiểm tra quyền và duyệt xác minh                                                  |
| GET    | `/api/v1/companies/{companyId}/verification`                | Người tạo/admin; hồ sơ xác minh hiện tại                                                                        |
| POST   | `/api/v1/companies/{companyId}/verification`                | Người tạo/admin; gửi hồ sơ với idempotency key                                                                  |
| GET    | `/api/v1/admin/verifications?status=PENDING&page=0&size=20` | Chỉ admin; hàng chờ xét duyệt                                                                                   |
| POST   | `/api/v1/admin/verifications/{companyId}/decision`          | Chỉ admin; duyệt/từ chối                                                                                        |
| POST   | `/api/v1/companies/{companyId}/deactivate`                  | Người tạo/admin; ngừng hoạt động                                                                                |

Mọi danh sách giới hạn `size` từ 1–50 và `page` từ 0–100.000. HTTP `400` cho dữ liệu sai, `401` thiếu/sai xác thực, `403` thiếu quyền, `404` không tìm thấy, `409` xung đột phiên bản/trạng thái/slug/idempotency key. Lỗi nghiệp vụ trả Problem Details và không trả SQL/stack trace.

Tạo trang:

```json
{
  "slug": "aresa-company",
  "name": "Aresa Company",
  "description": "Phát triển sản phẩm công nghệ",
  "industry": "Phần mềm",
  "location": "Đà Nẵng",
  "contactEmail": "business@example.com",
  "contactPhone": "0901234567",
  "website": "https://example.com",
  "followEnabled": true,
  "messagingEnabled": true
}
```

`logoFileId`/`coverFileId` là UUID file đã có ở MEDIA; không có upload file trong service này. Các trường tùy chọn có thể bỏ hoặc gửi `null`. `slug` chỉ gồm chữ thường, số và dấu `-`, tối đa 80 ký tự; website chỉ nhận HTTP/HTTPS. Client không được gửi UUID người tạo, trạng thái duyệt hay ngày xác minh để tự cấp quyền.

Gửi hồ sơ xác minh (lấy `companyVersion` từ GET quản lý):

```json
{
  "companyVersion": 0,
  "idempotencyKey": "verify-2026-0001",
  "businessInfo": { "taxId": "123456789", "legalName": "Aresa Company" },
  "evidence": [{ "fileId": "11111111-1111-1111-1111-111111111111" }]
}
```

`businessInfo` phải là object không rỗng; `evidence` là object hoặc array không rỗng. Mỗi trường giới hạn 64.000 ký tự, 1.000 node, sâu tối đa 12 mức. Ảnh chưa quy định cấu trúc pháp lý/tài liệu bên trong JSON nên ví dụ trên không áp đặt thêm cột hoặc tự xác minh giấy phép.

Gửi lại **cùng key và cùng dữ liệu** trả yêu cầu hiện tại, kể cả version cũ hoặc yêu cầu đã được duyệt; cùng key với dữ liệu khác trả `409`. Gửi key mới khi đang `PENDING` bị từ chối. Sau `REJECTED` có thể bổ sung hồ sơ bằng key mới và version mới. Theo thiết kế một hàng cho mỗi công ty, chỉ giữ key hiện tại; không bảo đảm retry key cũ sau khi đã thay bằng lần gửi mới.

Admin duyệt (lấy company version từ GET quản lý, verification version từ hàng chờ/hồ sơ):

```json
{
  "companyVersion": 1,
  "verificationVersion": 0,
  "approved": true,
  "reason": "Đã kiểm tra hồ sơ"
}
```

Từ chối cần `approved: false` và lý do không rỗng. `@Version` chống cập nhật đè; các thao tác cùng trang khóa hàng công ty trong giao dịch để không duyệt và thay hồ sơ đồng thời.

## Trạng thái và hợp đồng với REC

- Công ty: `UNVERIFIED → PENDING → VERIFIED` hoặc `REJECTED`; `DEACTIVATED` không được tuyển dụng. Yêu cầu xác minh: `PENDING`, `APPROVED`, `REJECTED`.
- Chỉ `VERIFIED` với `verified_at` có giá trị và chưa ngừng hoạt động mới có `canRecruit=true`.
- Khi đang chờ duyệt, không cho sửa hồ sơ trang. Thay đổi nội dung trang đã duyệt đưa về `UNVERIFIED`, xóa hiệu lực `verified_at` và yêu cầu xác minh lại. Quy tắc thận trọng này áp dụng cả thay đổi hồ sơ/hình ảnh để việc duyệt không bị tái sử dụng cho trang đã thay nội dung.
- Ngừng hoạt động bằng `{"version": 2, "reason": "Lý do"}`; không xóa cứng và chưa có API kích hoạt lại.
- Hồ sơ xác minh đang chờ của trang đã ngừng hoạt động được giữ lại để đối chiếu nhưng không xuất hiện trong hàng chờ xét duyệt.
- REC gọi endpoint recruitment-access bằng bearer token của người đang thao tác. ORG kiểm tra quyền sở hữu trước khi trả `{companyId, name, verified, canRecruit}`. Không được đọc thẳng bảng ORG từ REC hoặc tin `companyId`/cờ đã duyệt do client tự gửi.

Web/mobile hiện vẫn dùng dữ liệu demo và chưa gọi các API này. Cần nối IAM và MEDIA hiện có khi tích hợp thực tế; không thêm các service đó ở bước này.
