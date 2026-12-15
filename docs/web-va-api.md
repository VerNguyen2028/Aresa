# Frontend web và cách gọi API

## Next.js trong Aresa

| Cấu trúc hoặc API | Cách Aresa sử dụng |
|---|---|
| `src/app/layout.tsx` | Bố cục gốc, React Provider, metadata chung và font Inter qua `next/font/local` |
| `src/app/[[...slug]]/page.tsx` | Route gom nhiều đường dẫn. Chọn màn hình từ `src/lib/routes.ts`, dùng `generateMetadata()` đặt tiêu đề |
| `cookies()`, `redirect()`, `notFound()` | Kiểm tra cookie và phiên trên server, chuyển tới luồng đăng nhập nếu cần, trả trang 404 cho đường dẫn lạ |
| `<Link>`, `useRouter()`, `usePathname()` | Điều hướng theo menu, điều hướng bằng code và xác định mục điều hướng đang mở |
| `useSearchParams()` | Đọc query từ URL. Trang `/jobs?q=AI` lấy `q` làm từ khóa |
| `dynamic()` và `"use client"` | Tải mã màn hình theo nhu cầu và đánh dấu các component cần tương tác phía client |
| `src/app/api/**/route.ts` | Route Handlers chạy phía server Next.js. Handler dùng `NextRequest` và `NextResponse` để nhận và trả HTTP |
| `src/features/`, `src/components/`, `src/services/` | Lần lượt chứa màn hình theo tính năng, component chung và hàm gọi API |

`useState()`, `useEffect()` và `useContext()` là hook React. `fetch()` gửi HTTP request. `jsonRequest()` của Aresa đọc response, phân tích JSON và dùng nội dung lỗi từ backend khi HTTP trả lỗi. [App Router](../frontend/src/app/%5B%5B...slug%5D%5D/page.tsx) · [Tải màn hình theo nhu cầu](../frontend/src/features/screen-renderer.tsx) · [HTTP client](../frontend/src/services/backend-api.ts)

## Request đi qua BFF

Ứng dụng web dùng HTTP và thường trao đổi JSON. Endpoint mô tả một tài nguyên như tin tuyển dụng hoặc hồ sơ. Phương thức `GET`, `POST`, `PUT`, `PATCH` hoặc `DELETE` mô tả thao tác.

1. Màn hình gọi hàm trong `src/services/`. Ví dụ `recApi.apply(jobId, payload, key)` gửi `POST /api/services/rec/jobs/{jobId}/applications`.
2. Trình duyệt tự gửi cookie xác thực khi gọi cùng origin. BFF lấy token từ cookie, gắn `Authorization: Bearer <token>` khi chuyển request sang REC và đổi tiền tố đường dẫn thành `/api/v1`.
3. REC kiểm tra token, quyền và dữ liệu nghiệp vụ. Phản hồi HTTP đi ngược qua BFF. React cập nhật trạng thái màn hình từ kết quả.

[Hàm ứng tuyển](../frontend/src/services/rec-api.ts) · [Route BFF](../frontend/src/app/api/services/%5Bservice%5D/%5B...path%5D/route.ts)

| Phần của request | Ví dụ trong Aresa | Cách Spring MVC nhận |
|---|---|---|
| Path | `jobId` trong `/jobs/{jobId}/applications` | `@PathVariable` |
| Query | `?page=0&size=20` trong API hồ sơ đã nộp | `@RequestParam` |
| Body | JSON chứa `answers` và thông tin CV khi có | `@RequestBody` |
| Header | `Idempotency-Key` để nhận biết lần gửi lại, `Content-Type` để mô tả kiểu body | `@RequestHeader` khi controller cần lấy trực tiếp |
| Multipart | `details` và `file` trong yêu cầu gửi thư mời | `@RequestPart` |

Ví dụ, màn hình Đã ứng tuyển gọi `GET /api/services/rec/applications/mine?page=0&size=20`. REC lấy mã ứng viên từ claim `sub` trong JWT để lọc hồ sơ.

## Ví dụ API của các service khác

Đường dẫn trong bảng là endpoint trực tiếp của service, có tiền tố `/api/v1`.

| Service | Endpoint | Tham số |
|---|---|---|
| Job Search | `GET /api/v1/jobs` | Query `q`, `location`, `mode`, `page`, `size`, `cursor` |
| Job Search | `GET /api/v1/jobs/suggestions` | Query `q`, `limit` |
| ORG | `GET /api/v1/companies/{companyId}` | Path `companyId` |
| ORG | `GET /api/v1/companies/logos/{fileId}` | Path `fileId` |
| FE | `GET /api/v1/posts/{id}` | Path `id` của bài đăng |
| NOT | `PATCH /api/v1/me/notifications/{id}/read` | Path `id` của thông báo |
| IAM | `GET /api/v1/auth/google` | Query `entry` để chọn luồng vào phù hợp |

[Job Search HTTP](../job-search-service/app/adapters/inbound/http.py) · [ORG controller](../org-service/src/main/java/com/aresa/org/adapter/in/web/CompanyController.java) · [FE controller](../fe-service/src/main/java/com/aresa/feed/adapter/in/web/FeedController.java) · [NOT controller](../not-service/src/main/java/com/aresa/adapter/inbound/http/NotificationController.java) · [IAM controller](../iam-service/src/main/java/com/aresa/iam_service/auth/AuthController.java)

## Quản trị hệ thống

Trang `/admin` đọc số tài khoản từ IAM, số hồ sơ xác minh từ ORG và số báo cáo từ GOV. GOV nghe cổng `8089` khi chạy cục bộ. Cấu hình `GOV_API_URL` trong frontend và `IAM_SERVICE_URL` trong GOV để kết nối đúng môi trường.

ORG lưu giấy đăng ký doanh nghiệp theo hồ sơ trong PostgreSQL. Với cơ sở dữ liệu ORG có sẵn, chạy migration trước khi khởi động phiên bản này. Doanh nghiệp tải PDF, PNG hoặc JPEG tối đa 5 MB, Admin mở giấy tờ để đối chiếu trước khi duyệt. [Migration giấy tờ xác minh](../org-service/docs/verification-documents.sql)

Với báo cáo bài viết, quản trị viên có thể gửi yêu cầu để chủ bài tự gỡ hoặc gỡ bài trực tiếp. Khi gỡ trực tiếp, FE ẩn bài cùng ảnh đính kèm và giữ bản ghi để đối chiếu quyết định. GOV ghi nhận quyết định là đã thực thi sau khi NOT xác nhận đã lưu thông báo. Doanh nghiệp xem thông báo tại `/company/notifications`.

Để bật xử lý bài viết, đặt `GOV_POST_MODERATION_ENABLED=true` trong môi trường GOV. Dùng cùng `GOV_MODERATION_TOKEN` có ít nhất 32 ký tự cho GOV, FE và ORG. GOV dùng `NOT_EVENT_TOKEN` do NOT cấu hình và gọi các dịch vụ qua `FEED_API_URL`, `ORG_API_URL` và `NOT_API_URL`. Giữ các API `/internal/` trong mạng nội bộ.

## Tra cứu hợp đồng API

**OpenAPI** lưu mô tả endpoint, schema và phương thức xác thực dưới dạng máy đọc được. **Swagger UI** hiển thị mô tả và cho phép gọi thử. REC dùng `springdoc-openapi` để sinh tài liệu từ controller và DTO.

- [Swagger UI của REC](http://127.0.0.1:8083/swagger-ui.html)
- [OpenAPI JSON của REC](http://127.0.0.1:8083/v3/api-docs)
- [Bảng tham chiếu tham số API REC](rec-api.md)

Các địa chỉ trên áp dụng khi REC chạy local ở cổng mặc định `8083`.
