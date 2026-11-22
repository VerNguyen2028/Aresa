# Aresa Frontend

Frontend Next.js cho website tuyển dụng kết hợp mạng xã hội nghề nghiệp. Thiết kế tiếng Việt, nền sáng, tông xanh nước biển và bố cục ưu tiên chức năng chính. Có trang giới thiệu dành cho khách và các màn hình thuộc ba khu vực: thành viên, doanh nghiệp, quản trị hệ thống.

Ảnh chân dung và logo được lưu tại `public/demo`; nguồn ảnh được ghi tại `public/demo/README.md`. Đường dẫn tài nguyên được giữ ổn định để các hồ sơ đã lưu tiếp tục tải ảnh.

## Khởi động

Yêu cầu Node.js 20.9 trở lên và npm.

```powershell
cd frontend
npm install
npm run dev
```

Mở http://127.0.0.1:3000. Khi chưa đăng nhập, trang đầu giới thiệu Aresa. Nếu cổng 3000 đã dùng, chạy `npm run dev -- --port 3001`.

Next.js lưu cache và bản build web ở `.next-web/`; bộ kiểm thử API dùng `.next-api/` riêng. Thư mục `.next/` cũ không còn được dùng vì một số file thuộc tài khoản sandbox Windows cũ, gây lỗi quyền khi build.

Khách xem trang giới thiệu cùng các trang đăng nhập, đăng ký và khôi phục mật khẩu. Truy cập trực tiếp bảng tin, mạng lưới, việc làm, hồ sơ hoặc khu vực quản lý khi chưa đăng nhập sẽ trở về trang giới thiệu. Thao tác xem công việc yêu cầu đăng nhập và mở đúng chi tiết sau khi đăng nhập thành công. Đăng xuất đưa người dùng về trang giới thiệu.

Trang giới thiệu có tìm kiếm theo vị trí, kỹ năng, công ty và địa điểm; giới thiệu CV, mạng lưới và khu vực nhà tuyển dụng. Các nút chức năng đưa đến đăng nhập rồi mở đúng màn hình đã chọn.

Không có cấu hình môi trường thì web giữ chế độ giao diện cục bộ. Chế độ API dưới đây dùng quyền và dữ liệu từ backend; không lấy tài khoản hoặc tin tuyển dụng cục bộ để thay thế khi API lỗi.

Chạy bản production:

```powershell
npm run build
npm run start
```

## Kết nối ORG, REC và Job Search

Sao chép `.env.example` thành `.env.local`, giữ `NEXT_PUBLIC_DATA_SOURCE=api` và điền các URL server. Khởi động lại Next.js sau khi đổi chế độ. Đổi thành `local` khi cần làm giao diện cục bộ; chỉ dùng tài khoản kiểm thử của trình duyệt trong chế độ này.

| Cấu hình server | Mặc định | Trách nhiệm |
| --- | --- | --- |
| `ORG_API_URL` | `http://127.0.0.1:8082` | Hồ sơ công ty, xác minh và quyết định xét duyệt |
| `REC_API_URL` | `http://127.0.0.1:8083` | Tin tuyển dụng, ứng tuyển và xử lý hồ sơ |
| `JOB_SEARCH_API_URL` | `http://127.0.0.1:8080` | Tìm kiếm, gợi ý và phân trang cursor |
| `IAM_API_URL` | Chưa cấu hình | Đăng nhập, đăng ký và kiểm tra danh tính |

Trình duyệt gọi `/api/services/org/...`, `/rec/...`, `/search/...` trên cùng origin. Next.js chuyển tiếp tới `/api/v1/...` của service tương ứng. Token chỉ nằm trong cookie HttpOnly, không trả token cho JavaScript. URL nội bộ và thông tin PostgreSQL không được đặt trong biến `NEXT_PUBLIC_*`.

IAM là dịch vụ riêng, **chưa có trong ba service này**. Adapter hiện chờ hợp đồng:

- `POST /api/v1/auth/login`: `{email,password}`. Web BFF nhận thêm `entry:"admin"` từ form `/admin`, kiểm quyền từ `/me` trước khi tạo cookie; không chuyển trường này thành vai trò IAM.
- `POST /api/v1/auth/register`: `{name,email,password,role}`; tự đăng ký chỉ nhận `member` hoặc `company`.
- Hai API trên trả `{accessToken,expiresIn}`; `GET /api/v1/auth/me` nhận Bearer token và trả `{id,name,email,roles}`. `id` phải là UUID, `roles` là mảng vai trò `member`, `company`, `admin` do IAM xác nhận.

Chọn “Doanh nghiệp” trên form là ý định đăng ký, không tự cấp quyền khi đăng nhập. Backend ORG/REC vẫn kiểm chữ ký JWT, issuer, audience, quyền sở hữu và trạng thái xác minh. Cần cấu hình PostgreSQL và JWT trong từng backend trước khi chạy các thao tác bảo vệ. Nếu IAM chưa có, web báo chưa kết nối; không giả lập đăng nhập thành công.

Các màn hình đã nối: công ty công khai/quản lý, gửi và duyệt xác minh, tạo/sửa/đăng/đóng việc làm, tìm kiếm/gợi ý, ứng tuyển, rút hồ sơ, xem hồ sơ, shortlist và cập nhật giai đoạn. API gửi kèm version để phát hiện xung đột; gửi ứng tuyển và xác minh giữ Idempotency-Key khi thử lại cùng nội dung. REC chưa có API tải tệp: hiện biểu mẫu gửi thông tin ứng tuyển và câu trả lời, không đính kèm CV. Chờ MEDIA để nối tải tệp và kiểm quyền sở hữu tệp.

Form xác minh thu thập tên pháp lý, mã số thuế, địa chỉ trụ sở, tỉnh/thành phố, ngành nghề, email và điện thoại liên hệ. Quy mô, website, giới thiệu và logo là thông tin bổ sung. Doanh nghiệp và admin xem cùng bản thông tin đã gửi; việc sửa trang công ty sau đó không thay đổi nội dung hồ sơ xác minh. Hồ sơ cũ thiếu trường mới hiển thị “Chưa cung cấp”. API dùng `businessInfo`/`evidence` hiện có của ORG, không cần thêm bảng. Logo và giấy tờ hiện chỉ có tên/mã tham chiếu tệp, chưa tải nội dung tệp lên MEDIA.

Mỗi doanh nghiệp dùng tài khoản chủ sở hữu tạo lúc đăng ký; không có chức năng mời hoặc thêm người quản trị trang. Đường dẫn cũ `/company/team` hiển thị thông tin tài khoản dạng chỉ đọc. Admin hệ thống quản lý tài khoản hiện có; form công khai không cho tạo thêm tài khoản admin.

Để tìm kiếm dùng cùng UUID công việc với REC, đặt `CATALOG_SOURCE=rec-api` trong Job Search và cấu hình `REC_API_URL`, `ORG_API_URL`. Sau khi có dữ liệu, chạy lệnh dựng lại chỉ mục theo [README Job Search](../job-search-service/README.md), rồi khởi động lại dịch vụ. Đồng bộ hiện là snapshot thủ công; chưa cập nhật theo thời gian thực. Không đọc trực tiếp database của ORG/REC.

Quản lý tin tuyển dụng: chọn ngày kết thúc tuyển (hết ngày theo giờ Việt Nam). Tin hết hạn tự đóng và dừng nhận hồ sơ. Gia hạn mở lại tin cũ, giữ lịch sử ứng viên; đăng tuyển lại tạo một đợt mới; xóa tin đã đóng gỡ khỏi danh sách và vẫn giữ hồ sơ đã nộp. Cả chế độ API và giao diện cục bộ có cùng các thao tác này. Chạy bộ kiểm thử riêng bằng `npx playwright test --config playwright.jobs.config.ts`; kiểm thử hợp đồng API nằm trong `tests/api-rec.spec.ts`.

Thư mời phỏng vấn ở chế độ local: trong hồ sơ ứng viên của doanh nghiệp đã xác minh, chọn Phỏng vấn rồi bấm Gửi thông báo cho ứng viên. Biểu mẫu nhận tệp PDF/DOCX tối đa 5 MB, lịch phỏng vấn, hình thức, địa điểm/liên kết họp, liên hệ và lời nhắn. Gửi thành công đồng thời lưu trạng thái, lịch sử và thông báo theo email trong hồ sơ ứng tuyển. Ứng viên đăng nhập đúng email trong cùng dữ liệu trình duyệt sẽ mở và tải được tệp thư mời thực tế. Ô Người phụ trách đã được bỏ khỏi phần tiến trình tuyển dụng.

Tệp và thông báo hiện lưu trong localStorage, chưa gửi email hay chuyển qua NOT/MEDIA/API; dung lượng tệp khả dụng còn phụ thuộc quota trình duyệt. Nếu không lưu được tệp, hệ thống báo lỗi và không ghi trạng thái/thông báo dở. Kiểm thử luồng này: `npx playwright test --config playwright.interview.config.ts` (máy chủ kiểm thử riêng ở cổng 3005).

SOC/bảng tin, tin nhắn, hồ sơ cá nhân, lưu việc và phân tích CV chưa có API trong ba service này. Trong chế độ API, các thao tác đó báo chưa hỗ trợ, không ghi dữ liệu giả. `app_mobile` chưa nối API trong đợt này.

Kiểm tra lớp HTTP và các màn hình API bằng `npm run test:web:api`: dùng Next.js cổng 3001, chỉ mục build riêng và backend giả lập cục bộ. Đây là kiểm tra hợp đồng và xử lý lỗi; không thay thế kiểm thử với PostgreSQL/IAM chạy thật.

## Giao diện đăng nhập và đăng ký

Thiết kế được ghép từ [Bluebird Welcome Portal](https://github.com/vinhdong123/bluebird-welcome-portal) vào Next.js hiện tại, dùng thương hiệu Aresa. Ảnh nền và nguồn được lưu tại `public/auth/`. Không cài thêm TanStack, Tailwind hay bộ component của repo nguồn. Luồng khôi phục mật khẩu và Google chỉ khả dụng khi dịch vụ tương ứng đã được tích hợp.

`/login` và `/register` dành cho cá nhân/doanh nghiệp. Quản trị viên nhập trực tiếp `/admin` để mở form quản trị riêng; không có đăng ký admin trên form công khai. Đăng nhập tại `/admin` kiểm tra vai trò quản trị do tài khoản/IAM cấp, sau đó mở dashboard hoặc trang admin trong `next`. Khách mở `/admin/...` được chuyển về cửa đăng nhập này. Tài khoản cá nhân/doanh nghiệp không được cấp quyền admin chỉ vì truy cập URL.

## Đăng nhập Google / Gmail (chế độ cục bộ)

Nút **Tiếp tục với Google** có ở trang đăng nhập và đăng ký. Nếu chưa cấu hình, nút hiện trạng thái chưa khả dụng, không giả lập đăng nhập thành công.

1. Trong Google Cloud / Google Auth Platform, cấu hình thông tin ứng dụng, đối tượng sử dụng và tạo OAuth Client ID loại **Web application**. Nếu ứng dụng ở chế độ thử nghiệm, thêm tài khoản thử trong phần Audience.
2. Thêm **Authorized JavaScript origins**: `http://localhost` và `http://localhost:3000`. Khi triển khai, thêm origin HTTPS chính xác của website. Luồng popup này không cần redirect URI hay Client Secret.
3. Sao chép `.env.example` thành `.env.local`, điền `GOOGLE_CLIENT_ID=...apps.googleusercontent.com` và đặt `NEXT_PUBLIC_DATA_SOURCE=local` để kiểm tra adapter Google hiện tại.
4. Khởi động lại Next.js và mở **http://localhost:3000/login**. Google dùng origin phải khớp cấu hình, vì vậy dùng localhost khi thử đăng nhập Google.

Google Identity Services trả ID token; route `POST /api/auth/google` kiểm tra chữ ký, audience, issuer, hạn token và nonce gắn với cookie HttpOnly. Request phải cùng origin. Không lưu ID token vào localStorage hoặc log. Route trả danh tính đã xác minh; phiên ứng dụng phía server cần được tích hợp riêng. Tài khoản Google được nhận diện theo `sub`, chỉ vào vai trò thành viên, không tự liên kết hoặc cấp quyền từ email trùng.

**Trạng thái tích hợp:** đã xác minh danh tính Google, nhưng phiên ứng dụng phía server và cơ sở dữ liệu người dùng chưa được kết nối. Cần thay `service.loginWithGoogle` bằng việc tạo phiên HttpOnly, lưu tài khoản và kiểm tra quyền trên server.

Tài liệu: [Thiết lập Google Identity Services](https://developers.google.com/identity/gsi/web/guides/get-google-api-clientid), [Xác minh ID token](https://developers.google.com/identity/gsi/web/guides/verify-google-id-token).

## Đăng nhập và đăng ký

Vào `/login`, nhập email và mật khẩu. Đăng ký hỗ trợ tài khoản ứng viên hoặc doanh nghiệp; khu vực được mở theo vai trò của tài khoản. Thông tin đăng nhập phục vụ tự động hóa kiểm thử được ghi riêng trong [hướng dẫn Playwright](tests/README.md).

## Những thao tác trong chế độ giao diện cục bộ

- Menu ảnh đại diện: hồ sơ, xác minh, cài đặt, trợ giúp, bài đăng, CV, hồ sơ ứng tuyển, khu vực theo vai trò và đăng xuất. Đóng bằng Escape hoặc bấm bên ngoài.
- Bảng tin: tạo/sửa/xóa bài của mình, đính kèm ảnh, lưu nháp nội dung, thích, bình luận, lưu bài, sao chép liên kết, báo cáo.
- Việc làm: tìm kiếm, lọc địa điểm/hình thức/cấp bậc, lưu việc làm, xem chi tiết và ứng tuyển ba bước; tránh nộp trùng.
- Hồ sơ: chỉnh sửa giới thiệu, kinh nghiệm, học vấn, chứng chỉ, kỹ năng và mong muốn nghề nghiệp.
- CV: chọn tệp và kiểm tra định dạng/dung lượng, tạo bản CV từ hồ sơ, sửa nội dung, in/lưu PDF bằng trình duyệt.
- Mạng lưới: gửi/thu hồi/chấp nhận/bỏ qua lời mời, theo dõi, mở cuộc trò chuyện.
- Tin nhắn: gửi tin, thu hồi, chấp nhận yêu cầu, lưu trữ, lưu tùy chọn tắt thông báo; doanh nghiệp có trạng thái tiếp nhận hỗ trợ.
- Thông báo: đánh dấu đã đọc, lọc chưa đọc, xóa và mở nội dung liên quan.
- Doanh nghiệp: chỉnh sửa trang, xem tài khoản chủ sở hữu và yêu cầu xác minh, cấu hình trợ lý, tạo/sửa/đăng/tạm dừng tin, xem và cập nhật ứng viên, ghi chú, xuất CSV.
- Admin: thống kê từ dữ liệu hiện có, tra cứu/khóa/mở khóa tài khoản, xử lý báo cáo và yêu cầu xác minh; quyết định có lý do và lịch sử.

## Phạm vi bản frontend

**Chế độ cục bộ:** dữ liệu ứng dụng lưu ở localStorage với khóa `aresa.frontend.v1`. Các giới hạn bên dưới áp dụng cho chế độ này; phạm vi kết nối API đã ghi ở trên.

- Dữ liệu giữa các phiên trình duyệt chưa được đồng bộ qua cơ sở dữ liệu chung.
- Phân quyền frontend chỉ phục vụ trải nghiệm giao diện. Backend phải kiểm tra phiên đăng nhập, quyền sở hữu, RBAC và mọi thao tác ghi khi triển khai thật.
- Đăng nhập/đăng ký hiện xử lý dữ liệu tại trình duyệt. SHA-256 phía client không thay thế cơ chế lưu mật khẩu trên server. Luồng quên/đổi mật khẩu và gửi email cần dịch vụ xác thực.
- Phân tích CV và trợ lý tuyển dụng chỉ có thể trả kết quả khi dịch vụ tương ứng được kết nối; không dùng điểm cố định thay cho kết quả phân tích nội dung.
- CV và giấy tờ chỉ lưu metadata (tên, dung lượng, ngày). Chưa tải bytes lên máy chủ, chưa xem được nội dung PDF/DOCX gốc. Bản CV in được tạo từ hồ sơ Aresa, không chuyển đổi từ tài liệu đã chọn.
- Tin nhắn, lời mời và hồ sơ ứng tuyển chỉ cập nhật trên trình duyệt. Chưa có email, WebSocket, thông báo đẩy hay tích hợp bên ngoài.
- Tùy chọn riêng tư, thông báo và quyền thành viên doanh nghiệp được lưu để nối dịch vụ; chưa thực thi giữa các tài khoản thật.
- Chưa nhập mã xuất từ Stitch: giao diện được dựng theo yêu cầu bo góc, tối giản, phong cách mạng xã hội nghề nghiệp; không cam kết trùng từng pixel với các bản thiết kế chưa được cung cấp.

## Cấu trúc để phát triển tiếp

```text
src/
  app/                  # App Router, layout, route động và trạng thái lỗi
  components/           # Shell, menu tài khoản, UI dùng chung, context dữ liệu
  features/             # Auth, feed, jobs, profile, community, company, recruitment, admin
  lib/routes.ts         # Trang giới thiệu và 44 màn hình ứng dụng
  lib/seed.ts           # Dữ liệu minh họa
  services/aresa-service.ts  # Adapter dữ liệu mẫu và các thao tác nghiệp vụ
  types/                # Kiểu dữ liệu TypeScript
tests/                  # Các luồng kiểm tra trình duyệt
scripts/visual-check.mjs # Ảnh desktop/mobile và kiểm tra tràn ngang
```

CSS dùng biến màu/khoảng cách và các component chung. Khi thay đổi diện mạo, bắt đầu từ `src/app/globals.css` và `src/components/ui.tsx`.

Các adapter HTTP nằm trong `services/org-api.ts`, `rec-api.ts`, `search-api.ts` và `backend-service.ts`; màn hình `features/api-*.tsx` dùng các DTO backend. Khi mở rộng các nhóm dịch vụ còn thiếu, thêm phương thức nghiệp vụ thay vì chuyển `service.update(...)` thành một API ghi toàn bộ dữ liệu.

Chế độ API dùng cookie HttpOnly tại Next.js; service nghiệp vụ xác thực và phân quyền độc lập. Không dùng dữ liệu quyền trong localStorage cho chế độ này.

## Test web bằng Playwright

Bộ kiểm thử nằm trong [`tests/`](tests/README.md). Mở giao diện Playwright để chọn và chạy từng bài:

```powershell
npm run test:web:ui
```

Chạy toàn bộ và xem báo cáo:

```powershell
npm run test:web
npm run test:web:report
```

Playwright dùng Chrome đã cài trên máy. Khi chưa có web trên cổng 3000, bộ test tự khởi chạy Next.js ở chế độ development; nếu web đang chạy thì dùng lại. Không cần build trước cho quy trình này. `npm run test:e2e` vẫn chạy cùng bộ kiểm thử.

Xem [hướng dẫn test web](tests/README.md) để chạy một file, debug, ghi thao tác thành test và đọc ảnh/trace khi lỗi.

Bộ nghiệm thu các luồng còn chờ backend chạy riêng bằng `npm run test:web:integration`. Xem [Test Cases & Reports](../docs/testing/2026-11-04-run-01/TEST_REPORT.md) để lấy Excel chi tiết, số liệu Pass/Fail thực tế và bằng chứng Playwright.

## Kiểm tra mã và bản production

```powershell
npm run typecheck
npm run build
```

Để kiểm thử bản production, chạy `npm run start` sau khi build, rồi chạy `npm run test:web` ở terminal khác. Bộ test sẽ dùng lại server đang chạy trên cổng 3000.

Xem ảnh bằng `node scripts/visual-check.mjs` khi ứng dụng đang chạy. Ảnh lưu vào `../outputs/aresa-preview/`.

## Các nhóm màn hình

| Nhóm                   | Đường dẫn                                                                                                                                                                                       |
| ---------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Xác thực (6)           | `/login`, `/register`, `/verify-email`, `/forgot-password`, `/reset-password`, `/onboarding`                                                                                                    |
| Tài khoản và hồ sơ (5) | `/settings`, `/profile`, `/profile/edit`, `/cv`, `/career-preferences`                                                                                                                          |
| Cộng đồng (9)          | `/feed`, `/posts/detail`, `/posts/new`, `/saved-posts`, `/network`, `/network/invitations`, `/messages`, `/company/inbox`, `/notifications`                                                     |
| Việc làm và CV (7)     | `/jobs`, `/jobs/detail`, `/jobs/saved`, `/jobs/apply`, `/applications`, `/cv/analysis`, `/cv/editor`                                                                                            |
| Doanh nghiệp (9)       | `/companies/lumi`, `/company/settings`, `/company/team`, `/company/verification`, `/company/chatbot`, `/company/jobs`, `/company/jobs/new`, `/company/candidates`, `/company/candidates/detail` |
| Admin (7)              | `/admin`, `/admin/accounts`, `/admin/accounts/detail`, `/admin/reports`, `/admin/reports/detail`, `/admin/requests`, `/admin/requests/detail`                                                   |

Trang chi tiết dùng tham số `?id=...`, ví dụ `/jobs/detail?id=j1`, `/posts/detail?id=p1`. Dữ liệu không tồn tại hiển thị trạng thái rỗng; đường dẫn ngoài danh sách trả về trang 404.
