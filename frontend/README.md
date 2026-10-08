# Aresa Frontend

Frontend Next.js cho website tuyển dụng kết hợp mạng xã hội nghề nghiệp. Thiết kế tiếng Việt, nền sáng, màu đỏ–đen, các khung bo góc và bố cục ưu tiên chức năng chính. Có trang giới thiệu dành cho khách và 44 đường dẫn màn hình thuộc ba khu vực: thành viên, doanh nghiệp, quản trị hệ thống.

Đã có ảnh chân dung demo, logo các công ty mẫu và logo MB Bank trong tin tuyển dụng minh họa. Các tệp ảnh nằm ở `public/demo`; nguồn ảnh được ghi tại `public/demo/README.md`. Dữ liệu đã lưu được giữ lại khi bổ sung tin mẫu MB Bank.

## Khởi động

Yêu cầu Node.js 20.9 trở lên và npm.

```powershell
cd frontend
npm install
npm run dev
```

Mở http://127.0.0.1:3000. Khi chưa đăng nhập, trang đầu giới thiệu Aresa cùng các công ty và công việc demo. Nếu cổng 3000 đã dùng, chạy `npm run dev -- --port 3001`.

Khách chỉ xem trang giới thiệu với các công ty và công việc mẫu cố định, cùng các trang đăng nhập, đăng ký và khôi phục mật khẩu. Truy cập trực tiếp bảng tin, mạng lưới, việc làm, hồ sơ hoặc khu vực quản lý khi chưa đăng nhập sẽ trở về trang giới thiệu. Nút xem công việc demo yêu cầu đăng nhập và mở đúng chi tiết công việc sau khi đăng nhập thành công. Đăng xuất đưa người dùng về trang giới thiệu; các phiên đăng nhập đã lưu vẫn được giữ lại khi tải lại trang.

Trang giới thiệu có tìm kiếm việc làm demo theo vị trí, kỹ năng, công ty và địa điểm; bộ lọc địa điểm và nhóm chuyên môn; công ty mẫu; giới thiệu CV, mạng lưới và khu vực nhà tuyển dụng. Tìm kiếm hỗ trợ nhập không dấu và chỉ lọc dữ liệu mẫu cố định. Các nút sử dụng chức năng đưa đến đăng nhập rồi mở đúng màn hình đã chọn.

Quyền truy cập và dữ liệu ứng dụng hiện vẫn được mô phỏng ở frontend; khi tích hợp backend cần áp dụng cùng quy tắc trên API.

Chạy bản production:

```powershell
npm run build
npm run start
```

## Đăng nhập Google / Gmail

Nút **Tiếp tục với Google** có ở trang đăng nhập và đăng ký. Nếu chưa cấu hình, nút hiện trạng thái chưa khả dụng, không giả lập đăng nhập thành công.

1. Trong Google Cloud / Google Auth Platform, cấu hình thông tin ứng dụng, đối tượng sử dụng và tạo OAuth Client ID loại **Web application**. Nếu ứng dụng ở chế độ thử nghiệm, thêm tài khoản thử trong phần Audience.
2. Thêm **Authorized JavaScript origins**: `http://localhost` và `http://localhost:3000`. Khi triển khai, thêm origin HTTPS chính xác của website. Luồng popup này không cần redirect URI hay Client Secret.
3. Sao chép `.env.example` thành `.env.local`, điền `GOOGLE_CLIENT_ID=...apps.googleusercontent.com`.
4. Khởi động lại Next.js và mở **http://localhost:3000/login**. Google dùng origin phải khớp cấu hình, vì vậy dùng localhost khi thử đăng nhập Google.

Google Identity Services trả ID token; route `POST /api/auth/google` kiểm tra chữ ký, audience, issuer, hạn token và nonce gắn với cookie HttpOnly. Request phải cùng origin. Không lưu ID token vào localStorage hoặc log. Route chỉ trả danh tính đã xác minh để đi tiếp trong bản frontend demo. Tài khoản Google được nhận diện theo `sub`, chỉ vào vai trò thành viên, không tự liên kết hoặc cấp quyền từ email trùng. Tài khoản Google không dùng được mật khẩu mẫu.

**Giới hạn hiện tại:** xác minh danh tính Google có tích hợp thật nhưng vẫn chưa có phiên ứng dụng phía server hoặc cơ sở dữ liệu người dùng. Dữ liệu và quyền ứng dụng vẫn là demo trong trình duyệt. Khi viết backend, thay `service.loginWithGoogle` bằng việc tạo phiên HttpOnly, lưu tài khoản và kiểm tra quyền trên server.

Tài liệu: [Thiết lập Google Identity Services](https://developers.google.com/identity/gsi/web/guides/get-google-api-clientid), [Xác minh ID token](https://developers.google.com/identity/gsi/web/guides/verify-google-id-token).

## Tài khoản trải nghiệm

Vào `/login`, chọn một trong ba nút tài khoản mẫu rồi bấm **Đăng nhập**.

| Vai trò      | Email              | Mật khẩu  |
| ------------ | ------------------ | --------- |
| Thành viên   | member@aresa.demo  | Aresa123! |
| Doanh nghiệp | company@aresa.demo | Aresa123! |
| Admin        | admin@aresa.demo   | Aresa123! |

Người đăng ký mới có thể đăng nhập lại bằng mật khẩu đã tạo trên cùng trình duyệt. Mã xác minh email dùng thử: **123456**. Đây là mô phỏng xác thực frontend; không sử dụng tài khoản hoặc thông tin nhạy cảm thật.

## Những thao tác đã có

- Menu ảnh đại diện: hồ sơ, xác minh, cài đặt, trợ giúp, bài đăng, CV, hồ sơ ứng tuyển, khu vực theo vai trò và đăng xuất. Đóng bằng Escape hoặc bấm bên ngoài.
- Bảng tin: tạo/sửa/xóa bài của mình, đính kèm ảnh, lưu nháp nội dung, thích, bình luận, lưu bài, sao chép liên kết, báo cáo.
- Việc làm: tìm kiếm, lọc địa điểm/hình thức/cấp bậc, lưu việc làm, xem chi tiết và ứng tuyển ba bước; tránh nộp trùng.
- Hồ sơ: chỉnh sửa giới thiệu, kinh nghiệm, học vấn, chứng chỉ, kỹ năng và mong muốn nghề nghiệp.
- CV: chọn tệp và kiểm tra định dạng/dung lượng, tạo bản CV từ hồ sơ, sửa nội dung, in/lưu PDF bằng trình duyệt.
- Mạng lưới: gửi/thu hồi/chấp nhận/bỏ qua lời mời, theo dõi, mở cuộc trò chuyện.
- Tin nhắn: gửi tin mẫu, thu hồi, chấp nhận yêu cầu, lưu trữ, lưu tùy chọn tắt thông báo; doanh nghiệp có trạng thái tiếp nhận hỗ trợ.
- Thông báo: đánh dấu đã đọc, lọc chưa đọc, xóa và mở nội dung liên quan.
- Doanh nghiệp: chỉnh sửa trang, lưu lời mời quản trị viên, gỡ quyền, xem yêu cầu xác minh, cấu hình trợ lý, tạo/sửa/đăng/tạm dừng tin, xem và cập nhật ứng viên, ghi chú, xuất CSV.
- Admin: thống kê từ dữ liệu mẫu, tra cứu/khóa/mở khóa tài khoản, xử lý báo cáo và yêu cầu xác minh; quyết định có lý do và lịch sử.

## Phạm vi bản frontend

**Chưa có backend nghiệp vụ.** Chỉ có route xác minh danh tính Google; dữ liệu ứng dụng vẫn lưu ở localStorage với khóa `aresa.frontend.v1`. Có thể đặt lại trong Cài đặt → Tài khoản → Đặt lại dữ liệu mẫu.

- Các vai trò dùng chung một bộ dữ liệu demo để xem xuyên suốt luồng ứng viên → doanh nghiệp → admin. Chưa tách dữ liệu nhiều người dùng hay nhiều doanh nghiệp.
- Phân quyền frontend chỉ phục vụ trải nghiệm giao diện. Backend phải kiểm tra phiên đăng nhập, quyền sở hữu, RBAC và mọi thao tác ghi khi triển khai thật.
- Đăng nhập/đăng ký bằng mật khẩu mô phỏng ở trình duyệt; SHA-256 của mật khẩu tài khoản mới chỉ phục vụ demo, không phải giải pháp lưu mật khẩu production. Google xác minh danh tính qua route riêng khi có Client ID, sau đó dùng phiên ứng dụng demo. Quên/đổi mật khẩu chỉ có luồng xem trước, không gửi email hoặc đổi mật khẩu thật.
- Điểm đối chiếu CV, đánh giá ứng viên và câu trả lời chatbot là mẫu có nhãn minh họa; chưa gọi AI hoặc đọc tài liệu.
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

Để nối backend, thay các phương thức trong `aresa-service.ts` bằng lời gọi API và tách `service.update(...)` tại tính năng thành các phương thức nghiệp vụ cụ thể. Giữ các kiểu dữ liệu ổn định hoặc ánh xạ DTO sang chúng. Các nhóm dịch vụ dự kiến: auth, profiles, posts, jobs/applications, network, conversations, notifications, companies, moderation, uploads và AI.

Phiên thật nên do server quản lý bằng cookie HttpOnly. Bổ sung kiểm tra quyền và xác thực dữ liệu ở API; các thao tác hiện tại hoàn toàn ở client.

## Kiểm tra

```powershell
npm run typecheck
npm run build
npm run test:e2e
```

Playwright dùng Chrome đã cài trên máy, tự chạy production server trên cổng 3000 nếu chưa có. Nếu chưa có Chrome, cài Chromium bằng `npx playwright install chromium` và bỏ `channel: "chrome"` trong `playwright.config.ts`.

Các kiểm tra bao gồm xem công khai trên máy tính/điện thoại, ẩn nội dung dành cho kết nối và tin nháp, yêu cầu đăng nhập cho thao tác cá nhân, trở lại đúng trang sau đăng nhập/đăng ký/Google, đăng bài/bình luận/lưu qua tải lại, ứng tuyển và chống trùng, menu bằng bàn phím, chặn vai trò khác, quản trị báo cáo/xác minh, đăng tuyển/cập nhật ứng viên, mạng lưới/tin nhắn trên điện thoại, và tải đủ 44 màn hình không có lỗi JavaScript.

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
