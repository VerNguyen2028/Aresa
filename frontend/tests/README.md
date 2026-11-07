# Test web Aresa bằng Playwright

Đây là thư mục kiểm thử trình duyệt của website. Các bài test nằm trong `*.spec.ts`; cấu hình chung ở `../playwright.config.ts`. Không cần tạo thêm dự án test.

## Bắt đầu

Mở terminal trong thư mục frontend:

```powershell
cd D:\PROJECT_LAP_TRINH\projectPBL5\Aresa\frontend
npm ci
npm run test:web:ui
```

Chỉ cần `npm ci` khi chưa cài thư viện hoặc khi lockfile thay đổi. Máy hiện đã có thư viện và Google Chrome, nên có thể chạy ngay `npm run test:web:ui`.

Trong Playwright UI, chọn một file hoặc một bài test ở cột bên trái, nhấn nút chạy và chọn từng bước để xem thao tác, kết quả và thông báo lỗi.

Nếu cổng 3000 đang chạy Aresa, bộ test dùng lại server đó. Nếu chưa chạy, Playwright tự bật web và dừng server này khi hoàn tất. `test:web:record` chỉ ghi thao tác, nên cần mở web bằng `npm run dev` trước khi dùng lệnh ghi.

## Lệnh thường dùng

| Mục đích                          | Lệnh                                                         |
| --------------------------------- | ------------------------------------------------------------ |
| Mở giao diện chọn test            | `npm run test:web:ui`                                        |
| Chạy toàn bộ                      | `npm run test:web`                                           |
| Liệt kê các bài test              | `npm run test:web -- --list`                                 |
| Chạy một file                     | `npm run test:web -- tests/application-info.spec.ts`         |
| Chạy một bài theo tên             | `npm run test:web -- --grep "application wizard validates"`  |
| Hiện cửa sổ Chrome khi chạy       | `npm run test:web -- --headed`                               |
| Debug từng thao tác               | `npm run test:web -- tests/application-info.spec.ts --debug` |
| Mở báo cáo HTML lần chạy gần nhất | `npm run test:web:report`                                    |
| Ghi thao tác thành mã test        | `npm run test:web:record`                                    |

`npm run test:e2e` là lệnh cũ, vẫn chạy cùng bộ test.

## Nghiệm thu các phần đang chờ backend

`integration-gaps/` có 8 case riêng cho mật khẩu, phiên đăng nhập, tệp CV gốc, điểm phù hợp theo nội dung CV, tin nhắn và xác minh doanh nghiệp giữa các phiên độc lập:

```powershell
npm run test:web:integration
```

Đây là tiêu chí của luồng nghiệp vụ hoàn chỉnh, chạy bằng `playwright.integration.config.ts`. Các chức năng chưa kết nối dịch vụ có thể thất bại ở bộ này. Test chạy thao tác thật, không dùng `test.fail()` hay sửa số liệu. Bộ `test:web` mặc định vẫn chỉ chạy các bài hồi quy hiện có và bỏ qua thư mục `integration-gaps/`.

Xem [Test Cases & Reports ngày 04/11/2026](../../docs/testing/2026-11-04-run-01/TEST_REPORT.md) để mở Excel, kết quả thật, phân tích lỗi và ảnh/trace của đợt kiểm thử đã lưu. DOCX trong `fixtures/` dùng dữ liệu ứng viên hư cấu, phục vụ so sánh nội dung và kiểm tra bytes tệp.

## Các nhóm hiện có

| Nhóm                                                        | File chính                                                                |
| ----------------------------------------------------------- | ------------------------------------------------------------------------- |
| Luồng tổng thể: đăng bài, ứng tuyển, nhắn tin, các màn hình | `flows.spec.ts`                                                           |
| Điền thông tin, ngoại ngữ, thư xin việc, đồng ý dữ liệu     | `application-info.spec.ts`                                                |
| Giao diện phân tích CV                                      | `cv-match-demo.spec.ts`                                                   |
| Trang giới thiệu, tìm kiếm, biểu đồ                         | `landing-*.spec.ts`                                                       |
| Khách chưa đăng nhập, đăng nhập Google                      | `guest-browsing.spec.ts`, `google-auth.spec.ts`                           |
| Mạng lưới, hồ sơ và bài đăng có ảnh                         | `network-*.spec.ts`, `identity-consistency.spec.ts`, `feed-media.spec.ts` |
| Đăng ký, xác minh, đăng bài của doanh nghiệp                | `company-*.spec.ts`                                                       |
| Phân quyền ứng viên, doanh nghiệp và admin                  | `role-workspaces.spec.ts`                                                 |
| Giao diện Bluebird và cửa đăng nhập quản trị riêng          | `auth-scene.spec.ts`, `admin-login.spec.ts`                                |

Tài khoản kiểm thử cục bộ: `member@aresa.demo`, `company@aresa.demo`, `admin@aresa.demo`; mật khẩu `Aresa123!`. Thành viên/doanh nghiệp dùng `/login`; admin dùng `/admin`. Helper `fillTestCredentials` mở đúng cửa admin khi chọn tài khoản quản trị. Helpers ở `helpers/` cũng điền thông tin ứng tuyển và tạo trạng thái doanh nghiệp đã duyệt cho tình huống cần thiết. Các tài khoản này không đăng nhập được vào IAM thật bằng cấu hình API.

Mỗi bài test dùng một phiên trình duyệt riêng và dữ liệu kiểm thử, không dùng phiên Chrome cá nhân đang mở. Luồng Google dùng mock trong bộ tự động hóa; chưa kiểm thử OAuth đầu-cuối thật.

## Kiểm tra kết nối ba service

`npm run test:web:api` chạy `api-proxy`, `api-org`, `api-rec`, `api-search` với Next.js cổng 3001 ở chế độ API, build riêng `.next-api`. Backend giả lập HTTP kiểm cookie HttpOnly, cửa admin, origin, giới hạn JSON, trạng thái lỗi, version và Idempotency-Key. Các bài giao diện kiểm tìm kiếm/gợi ý, doanh nghiệp/xác minh và vòng đời tuyển dụng/ứng tuyển.

Đây là kiểm tra hợp đồng và xử lý lỗi, chưa chứng minh JWT chữ ký thật, PostgreSQL hay chất lượng tìm kiếm embedding. Cấu hình API tự mở một server riêng, không dùng lại server giao diện cục bộ. Báo cáo riêng ở `playwright-report/api/index.html`, bằng chứng ở `test-results/api/`. Bộ test cục bộ thông thường không chạy các bài API này.

## Viết bài test mới

Tạo file, ví dụ `tests/my-feature.spec.ts`:

```ts
import { test, expect } from "@playwright/test";

test("khách mở trang đăng nhập từ trang giới thiệu", async ({ page }) => {
  await page.goto("/");
  await page
    .locator("header")
    .getByRole("link", { name: "Đăng nhập", exact: true })
    .click();
  await expect(page).toHaveURL(/\/login(?:\?|$)/);
  await expect(
    page.getByRole("button", { name: "Đăng nhập", exact: true }),
  ).toBeVisible();
});
```

Dùng `getByRole`, `getByLabel` và `expect` chờ trạng thái thật; tránh chờ bằng số giây cố định. Dùng đường dẫn tương đối như `/login` để theo `baseURL` trong cấu hình. Không import file test này vào mã giao diện.

Khi dùng **Record**, thực hiện thao tác trong cửa sổ Chrome do Playwright mở, sao chép mã sang file `*.spec.ts`, rồi bổ sung `expect` cho kết quả cần kiểm tra. Có thể lưu trực tiếp vào một file mới:

```powershell
npm run test:web:record -- --output tests/my-feature.spec.ts
```

Chọn tên file chưa tồn tại để tránh ghi đè test đang có.

## Đọc kết quả

- `playwright-report/web/index.html`: báo cáo của lần chạy bằng dòng lệnh, mở bằng `npm run test:web:report`.
- `test-results/web/`: ảnh chụp và trace của test thất bại. Trong báo cáo, chọn bài lỗi rồi mở **Trace** để xem từng thao tác.
- Các thư mục kết quả đã được bỏ qua trong Git. File `*.spec.ts` và helpers là mã nguồn cần lưu trong Git.

Nếu muốn kiểm tra production, chạy `npm run build` và `npm run start` trước, sau đó chạy test ở terminal khác. Cấu hình dùng cổng 3000; nếu cổng này chạy một ứng dụng khác, dừng ứng dụng đó hoặc đổi đồng thời `baseURL`, `webServer.url` và cổng trong `webServer.command`.
