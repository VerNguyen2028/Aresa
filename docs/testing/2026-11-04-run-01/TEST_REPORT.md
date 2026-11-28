# 5. Test Cases & Reports

## 5.1. Tài liệu và bằng chứng

- [Bộ test case và kết quả Excel](ARESA_Test_Cases_and_Reports_2026-11-04.xlsx)
- [Báo cáo Playwright hồi quy giao diện](playwright-report/index.html)
- [Báo cáo nghiệm thu phần chờ backend](integration-gaps/playwright-report/index.html)
- [Kết quả JSON hồi quy](results.json), [JSON nghiệm thu](integration-gaps/results.json), [catalog và mã băm nguồn](test-case-catalog.json).

Đây là các tệp trong dự án. Khi nộp báo cáo trực tuyến, tải thư mục này lên Drive/SharePoint và lấy liên kết chia sẻ; hiện chưa có liên kết công khai.

## 5.2. Kết quả thực thi ngày 04/11/2026

Các kết quả dưới đây ghi nhận trước đợt cập nhật giao diện và cách trình bày ngày 04/11/2026. Chưa chạy lại toàn bộ sau cập nhật. Các log gốc được giữ nguyên để đối chiếu.

| Phạm vi | Tổng | Pass | Fail |
| --- | ---: | ---: | ---: |
| UI-01: Hồi quy giao diện | 70 | 68 | 2 |
| INT-01: Nghiệm thu tính năng chờ backend | 8 | 0 | 8 |
| INT-02: Nghiệm thu: chạy lại sau sửa selector test | 1 | 0 | 1 |
| **Kết quả cuối, không đếm trùng** | **78** | **68** | **10** |

Tỷ lệ Pass trên case đã thực thi: **87.18%**. SKIPPED: 0; NOT RUN: 0; FLAKY: 0; INTERRUPTED: 0. Không retry tự động; một case chạy lại sau sửa selector. Thống kê dùng kết quả mới nhất của từng case; không đổi nhãn để đạt tỷ lệ định trước.

Môi trường: Microsoft Windows 10 Pro, Chrome 156.0.8078.80, Node v24.18.0, Next.js 16.3.5, Playwright 1.63.0. Web chạy ở http://127.0.0.1:3000, chế độ development, lưu trữ dữ liệu cục bộ. Tổng thời gian các lượt chạy: 922.58 giây. Ba lượt chạy được giữ riêng. Một case chạy lại sau khi sửa role của toast trong test, không sửa sản phẩm. Dòng tổng đếm case duy nhất theo kết quả cuối, không cộng trùng lần chạy lại.

## 5.3. Các case chưa đạt

### TC-047. Trang giới thiệu không làm lộ hồ sơ, bài đăng hoặc tin tuyển dụng đã lưu

Phạm vi: Hồi quy giao diện. Nguồn: tests/guest-browsing.spec.ts:204.

Error: expect(locator).toHaveCount(expected) failed
Locator:  getByText('Tin riêng đã đăng không đưa vào quảng cáo', { exact: true })
Expected: 0
Received: 1
Timeout:  10000ms
Call log:
  - Expect "toHaveCount" getByText('Tin riêng đã đăng không đưa vào quảng cáo', { exact: true }) with timeout 10000ms

[Bằng chứng Playwright](playwright-report/index.html#?testId=be700ef9a3eed8081d62-8915ec510501bd899299)

### TC-062. Nâng cấp hồ sơ kiểm thử trong mạng lưới một lần và giữ hoạt động cũ

Phạm vi: Hồi quy giao diện. Nguồn: tests/network-demo.spec.ts:7.

Error: expect(received).toEqual(expected) // deep equality
- Expected  -  0
+ Received  + 44
@@ -7,10 +7,11 @@
        "name": "Nguyễn Minh Anh",
        "role": "Thành viên",
        "status": "Đang hoạt động",

[Bằng chứng Playwright](playwright-report/index.html#?testId=196bde875dbbe2d5a2cf-e3c6cf1c00b1b8eb9c2e)

### TC-071. Nghiệm thu đổi mật khẩu: mật khẩu mới đăng nhập được, mật khẩu cũ hết hiệu lực

Phạm vi: Nghiệm thu tính năng chờ backend. Nguồn: tests/integration-gaps/auth-completion.spec.ts:35.

Error: Mật khẩu cũ phải bị từ chối sau khi đổi mật khẩu
expect(locator).toBeVisible() failed
Locator: getByRole('alert').filter({ hasText: /Email hoặc mật khẩu chưa đúng/ })
Expected: visible
Timeout: 5000ms
Error: element(s) not found
Call log:

[Bằng chứng Playwright](integration-gaps/playwright-report/index.html#?testId=44de35007fbae316e81e-072f2879cda2075bb5a7)

### TC-072. Nghiệm thu khôi phục mật khẩu: hoàn tất luồng phải cập nhật đúng tài khoản

Phạm vi: Nghiệm thu tính năng chờ backend. Nguồn: tests/integration-gaps/auth-completion.spec.ts:67.

Error: Hoàn tất luồng khôi phục phải đăng nhập được bằng mật khẩu mới
expect(page).toHaveURL(expected) failed
Expected pattern: /\/feed$/
Received string:  "http://127.0.0.1:3000/login"
Timeout: 5000ms
Call log:
  - Hoàn tất luồng khôi phục phải đăng nhập được bằng mật khẩu mới with timeout 5000ms

[Bằng chứng Playwright](integration-gaps/playwright-report/index.html#?testId=44de35007fbae316e81e-d00312370a85abc2ee65)

### TC-073. Nghiệm thu phiên máy chủ: khôi phục đăng nhập bằng cookie, không dùng localStorage cũ

Phạm vi: Nghiệm thu tính năng chờ backend. Nguồn: tests/integration-gaps/auth-completion.spec.ts:98.

Error: Phiên ứng dụng phải khôi phục bằng cookie, không sao chép localStorage
expect(locator).toBeVisible() failed
Locator: getByRole('button', { name: 'Mở menu tài khoản', exact: true })
Expected: visible
Timeout: 5000ms
Error: element(s) not found
Call log:

[Bằng chứng Playwright](integration-gaps/playwright-report/index.html#?testId=44de35007fbae316e81e-9b4c35a47a05972a6c6c)

### TC-074. Lịch sử tin nhắn của cùng tài khoản được lưu và hiển thị ở phiên trình duyệt độc lập

Phạm vi: Nghiệm thu tính năng chờ backend. Nguồn: tests/integration-gaps/chat-completion.spec.ts:19.

Error: Tin đã gửi phải có trong lịch sử của cùng tài khoản ở phiên trình duyệt độc lập sau khi tải lại.
expect(locator).toBeVisible() failed
Locator: locator('.chat-messages').getByText('Kiểm thử đồng bộ tin nhắn 1793783050231-3', { exact: true })
Expected: visible
Timeout: 5000ms
Error: element(s) not found
Call log:

[Bằng chứng Playwright](integration-gaps/playwright-report/index.html#?testId=1c72118132ab56a6d3dd-457beeb5174e1b076150)

### TC-075. Nghiệm thu production: tải lại đúng bản gốc DOCX sau khi nạp lại kho CV

Phạm vi: Nghiệm thu tính năng chờ backend. Nguồn: tests/integration-gaps/cv-completion.spec.ts:64.

Error: Người dùng cần có thao tác tải lại tệp CV gốc đã chọn.
expect(locator).toBeVisible() failed
Locator: locator('.file-row').filter({ hasText: 'cv-frontend.docx' }).getByRole('button', { name: /tải|download/i }).or(locator('.file-row').filter({ hasText: 'cv-frontend.docx' }).getByRole('link', { name: /tải|download|cv-frontend\.docx/i })).or(locator('.file-row').filter({ hasText: 'cv-frontend.docx' }).locator('a[download]')).first()
Expected: visible
Timeout: 5000ms
Error: element(s) not found
Call log:

[Bằng chứng Playwright](integration-gaps/playwright-report/index.html#?testId=fc81918fda931f778d44-bc6e1480262754ee9589)

### TC-076. Nghiệm thu production: điểm CV phản ánh nội dung phù hợp với công việc

Phạm vi: Nghiệm thu tính năng chờ backend. Nguồn: tests/integration-gaps/cv-completion.spec.ts:87.

Error: Cùng vị trí React/TypeScript, CV frontend phù hợp phải cao hơn CV điều dưỡng không có kinh nghiệm lập trình.
expect(received).toBeGreaterThan(expected)
Expected: > 82
Received:   82
  123 |       frontendScore,
  124 |       "Cùng vị trí React/TypeScript, CV frontend phù hợp phải cao hơn CV điều dưỡng không có kinh nghiệm lập trình.",
> 125 |     ).toBeGreaterThan(nursingScore);

[Bằng chứng Playwright](integration-gaps/playwright-report/index.html#?testId=fc81918fda931f778d44-8593f5422b1b92f869a4)

### TC-077. Nghiệm thu production: doanh nghiệp nhận đúng CV gốc mà ứng viên đã nộp

Phạm vi: Nghiệm thu tính năng chờ backend. Nguồn: tests/integration-gaps/cv-completion.spec.ts:128.

Error: Bytes tải xuống phải trùng DOCX đã tải lên; bản tóm tắt TXT không phải CV gốc.
expect(received).toBe(expected) // Object.is equality
Expected: "7fdcb0ebb5ec4cf88426f848cfa1e862a566a25ab72e78d71e30fac2ff83cffe"
Received: "6d86036d7297ffb2345e9772b451d92aeb8192ed7f6a61b1957b2964650111bd"
  49 |     actualHash,
  50 |     "Bytes tải xuống phải trùng DOCX đã tải lên; bản tóm tắt TXT không phải CV gốc.",
> 51 |   ).toBe(expectedHash);

[Bằng chứng Playwright](integration-gaps/playwright-report/index.html#?testId=fc81918fda931f778d44-562a68e6c69bf15aea72)

### TC-078. Quản trị viên ở phiên độc lập nhận được yêu cầu xác minh doanh nghiệp vừa gửi

Phạm vi: Nghiệm thu: chạy lại sau sửa selector test. Nguồn: tests/integration-gaps/verification-completion.spec.ts:11.

Error: Quản trị viên ở phiên trình duyệt độc lập phải nhận được yêu cầu xác minh vừa gửi.
expect(locator).toHaveCount(expected) failed
Locator:  locator('.data-table tbody tr').filter({ hasText: 'Công ty Kiểm thử Liên phiên 1793783349155-0' })
Expected: 1
Received: 0
Timeout:  5000ms
Call log:

[Bằng chứng Playwright](integration-verification-retest/playwright-report/index.html#?testId=e57d60d154ecef85e5cb-8ba3afaaaf5a290b72e1)


## 5.4. Phân tích và bước tiếp theo

- Ưu tiên kiểm tra nguồn dữ liệu ở trang giới thiệu để tách tin tài khoản cục bộ khỏi dữ liệu quảng cáo công khai.
- Đối chiếu failure migration với các trường mới được bổ sung hợp lệ; cập nhật tiêu chí test nếu không có mất dữ liệu, kiểm tra riêng hoạt động đã lưu của người dùng.
- Các bài INT-01 là tiêu chí nghiệm thu sản phẩm hoàn chỉnh. CV hiện lưu metadata, điểm phù hợp chưa dựa trên nội dung CV ở thời điểm kiểm thử, xác thực và luồng giữa các phiên độc lập chưa dùng backend chung. Hoàn thiện dịch vụ rồi chạy lại, không bỏ assertion để làm xanh báo cáo.
- Phạm vi đã chạy không thay thế kiểm thử database/API nghiệp vụ, hiệu năng, tải lớn, OAuth thật, Safari/Firefox hoặc thiết bị di động thật.

## 5.5. Chạy lại

Từ frontend:

```powershell
npm run test:web
npm run test:web:integration
npx playwright show-report "../docs/testing/2026-11-04-run-01/playwright-report"
npx playwright show-report "../docs/testing/2026-11-04-run-01/integration-gaps/playwright-report"
```

Giữ nguyên thư mục report, results.json và artifacts để xem ảnh/trace. File Excel là ảnh chụp kết quả ngày 04/11/2026; sửa trạng thái trong Excel chỉ cập nhật thống kê của file, không phải kết quả chạy mới.

## 5.6. Kiểm tra sau cập nhật giao diện

Sau khi chuẩn hóa cách trình bày, đã chạy 14 case liên quan và đều đạt: đăng nhập, ứng tuyển, trạng thái dịch vụ phân tích CV, thống kê theo tin đang hiển thị, phân quyền, doanh nghiệp và admin. Kiểm tra giao diện tại 1440, 768 và 390px không ghi nhận tràn ngang hay lỗi JavaScript. Đây là lượt kiểm tra phạm vi hẹp, không cộng vào hoặc thay thế thống kê 78 case ở mục 5.2.
