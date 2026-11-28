# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: verification-completion.spec.ts >> an independent admin session receives a newly submitted company verification request
- Location: tests\integration-gaps\verification-completion.spec.ts:11:5

# Error details

```
Error: expect(locator).toBeVisible() failed

Locator: getByRole('alert').filter({ hasText: 'Đã lưu thông tin doanh nghiệp' })
Expected: visible
Timeout: 5000ms
Error: element(s) not found

Call log:
  - Expect "toBeVisible" getByRole('alert').filter({ hasText: 'Đã lưu thông tin doanh nghiệp' }) with timeout 5000ms
  - waiting for getByRole('alert').filter({ hasText: 'Đã lưu thông tin doanh nghiệp' })

```

```yaml
- alert
- link "Chuyển đến nội dung chính":
  - /url: "#main-content"
- banner:
  - link "Aresa — về trang doanh nghiệp":
    - /url: /company/jobs
    - text: a aresa.
  - strong: Không gian doanh nghiệp
  - text: Công ty Kiểm thử Liên phiên 1793783103294-7
  - img
  - text: Chưa gửi xác minh
  - navigation "Điều hướng chính":
    - link "Tin tuyển dụng":
      - /url: /company/jobs
    - link "Bài viết":
      - /url: /company/posts
    - link "Ứng viên":
      - /url: /company/candidates
    - link "Hộp thư":
      - /url: /company/inbox
  - button "Mở menu tài khoản":
    - img
- complementary "Điều hướng khu vực":
  - strong: Công ty Kiểm thử Liên phiên 1793783103294-7
  - text: Không gian doanh nghiệp
  - img
  - text: Chưa gửi xác minh
  - navigation:
    - link "Tin tuyển dụng":
      - /url: /company/jobs
      - img
      - text: Tin tuyển dụng
    - link "Bài viết":
      - /url: /company/posts
      - img
      - text: Bài viết
    - link "Ứng viên":
      - /url: /company/candidates
      - img
      - text: Ứng viên
    - link "Hộp thư":
      - /url: /company/inbox
      - img
      - text: Hộp thư
    - link "Thông tin trang":
      - /url: /company/settings
      - img
      - text: Thông tin trang
    - link "Quản trị viên":
      - /url: /company/team
      - img
      - text: Quản trị viên
    - link "Xác minh trang":
      - /url: /company/verification
      - img
      - text: Xác minh trang
    - link "Trợ lý doanh nghiệp":
      - /url: /company/chatbot
      - img
      - text: Trợ lý doanh nghiệp
  - text: Aresa © 2026 Bản trải nghiệm
- main:
  - complementary "Trạng thái xác minh doanh nghiệp":
    - img
    - strong: Chưa gửi xác minh
    - paragraph: Gửi hồ sơ xác minh để được duyệt quyền đăng tin, đăng bài viết và quản lý tuyển dụng.
    - link "Xác minh ngay":
      - /url: /company/verification
      - text: Xác minh ngay
      - img
  - heading "Thông tin doanh nghiệp" [level=1]
  - paragraph: Một trang rõ ràng giúp ứng viên hiểu hơn về đội ngũ.
  - link "Xem trang":
    - /url: /company/preview
  - heading "Công ty Kiểm thử Liên phiên 1793783103294-7" [level=3]
  - img
  - text: Chưa gửi xác minh Tên doanh nghiệp *
  - textbox "Tên doanh nghiệp *": Công ty Kiểm thử Liên phiên 1793783103294-7
  - text: Lĩnh vực *
  - textbox "Lĩnh vực *": Phát triển phần mềm
  - text: Quy mô *
  - combobox "Quy mô *":
    - option "Chọn quy mô doanh nghiệp" [disabled]
    - option "1–10 nhân viên"
    - option "11–50 nhân viên" [selected]
    - option "51–200 nhân viên"
    - option "201–500 nhân viên"
    - option "Trên 500 nhân viên"
  - text: Địa chỉ *
  - textbox "Địa chỉ *": Hải Châu, Đà Nẵng
  - text: Website
  - textbox "Website"
  - text: Giới thiệu doanh nghiệp *
  - textbox "Giới thiệu doanh nghiệp *": Doanh nghiệp thử nghiệm luồng gửi hồ sơ xác minh và tiếp nhận bởi quản trị viên ở phiên độc lập.
  - button "Lưu thay đổi"
```

# Test source

```ts
  1   | import { expect, test } from "@playwright/test";
  2   | 
  3   | const check = expect.configure({ timeout: 5_000 });
  4   | 
  5   | // Valid blank one-page PDF used only as a synthetic upload fixture.
  6   | const registrationDocument = Buffer.from(
  7   |   "JVBERi0xLjQKMSAwIG9iago8PCAvVHlwZSAvQ2F0YWxvZyAvUGFnZXMgMiAwIFIgPj4KZW5kb2JqCjIgMCBvYmoKPDwgL1R5cGUgL1BhZ2VzIC9LaWRzIFszIDAgUl0gL0NvdW50IDEgPj4KZW5kb2JqCjMgMCBvYmoKPDwgL1R5cGUgL1BhZ2UgL1BhcmVudCAyIDAgUiAvTWVkaWFCb3ggWzAgMCA1OTUgODQyXSAvUmVzb3VyY2VzIDw8ID4+IC9Db250ZW50cyA0IDAgUiA+PgplbmRvYmoKNCAwIG9iago8PCAvTGVuZ3RoIDAgPj4Kc3RyZWFtCgplbmRzdHJlYW0KZW5kb2JqCnhyZWYKMCA1CjAwMDAwMDAwMDAgNjU1MzUgZiAKMDAwMDAwMDAwOSAwMDAwMCBuIAowMDAwMDAwMDU4IDAwMDAwIG4gCjAwMDAwMDAxMTUgMDAwMDAgbiAKMDAwMDAwMDIxOSAwMDAwMCBuIAp0cmFpbGVyCjw8IC9TaXplIDUgL1Jvb3QgMSAwIFIgPj4Kc3RhcnR4cmVmCjI2OAolJUVPRgo=",
  8   |   "base64",
  9   | );
  10  | 
  11  | test(
  12  |   "an independent admin session receives a newly submitted company verification request",
  13  |   { tag: "@production-acceptance" },
  14  |   async ({ browser, page: company, baseURL }, testInfo) => {
  15  |     test.setTimeout(60_000);
  16  |     const independentContext = await browser.newContext({ baseURL });
  17  |     try {
  18  |       const unique = `${Date.now()}-${testInfo.workerIndex}`;
  19  |       const companyName = `Công ty Kiểm thử Liên phiên ${unique}`;
  20  |       const email = `acceptance-org-${unique}@example.com`;
  21  |       const tax = `0${Date.now().toString().slice(-9)}`;
  22  |       const filename = `verification-${unique}.pdf`;
  23  |       await company.goto("/register");
  24  |       await company
  25  |         .getByRole("radio", { name: "Doanh nghiệp", exact: true })
  26  |         .check();
  27  |       await company.getByLabel("Tên doanh nghiệp").fill(companyName);
  28  |       await company.getByLabel("Họ và tên").fill("Nguyễn Minh Kiểm Thử");
  29  |       await company.getByRole("textbox", { name: /^Email/ }).fill(email);
  30  |       await company.getByLabel(/^Mật khẩu/).fill("AcceptanceOrg789!");
  31  |       await company.getByLabel("Nhập lại mật khẩu").fill("AcceptanceOrg789!");
  32  |       await company.getByRole("checkbox").check();
  33  |       await company
  34  |         .getByRole("button", {
  35  |           name: "Tạo tài khoản doanh nghiệp",
  36  |           exact: true,
  37  |         })
  38  |         .click();
  39  |       await check(company).toHaveURL(/\/company\/verification$/);
  40  | 
  41  |       await company.goto("/company/settings");
  42  |       await company.getByLabel("Lĩnh vực").fill("Phát triển phần mềm");
  43  |       await company.getByLabel("Quy mô").selectOption("11–50 nhân viên");
  44  |       await company.getByLabel(/^Địa chỉ/).fill("Hải Châu, Đà Nẵng");
  45  |       await company
  46  |         .getByLabel("Giới thiệu doanh nghiệp")
  47  |         .fill(
  48  |           "Doanh nghiệp thử nghiệm luồng gửi hồ sơ xác minh và tiếp nhận bởi quản trị viên ở phiên độc lập.",
  49  |         );
  50  |       await company
  51  |         .getByRole("button", { name: "Lưu thay đổi", exact: true })
  52  |         .click();
  53  |       await check(
  54  |         company
  55  |           .getByRole("alert")
  56  |           .filter({ hasText: "Đã lưu thông tin doanh nghiệp" }),
> 57  |       ).toBeVisible();
      |         ^ Error: expect(locator).toBeVisible() failed
  58  | 
  59  |       await company.goto("/company/verification");
  60  |       await company.getByLabel("Mã số thuế").fill(tax);
  61  |       await company.getByLabel("Giấy đăng ký doanh nghiệp").setInputFiles({
  62  |         name: filename,
  63  |         mimeType: "application/pdf",
  64  |         buffer: registrationDocument,
  65  |       });
  66  |       await company
  67  |         .getByRole("button", { name: "Gửi yêu cầu xác minh", exact: true })
  68  |         .click();
  69  |       await check(
  70  |         company.getByRole("heading", {
  71  |           name: "Hồ sơ đang được xét duyệt",
  72  |           exact: true,
  73  |         }),
  74  |       ).toBeVisible();
  75  |       const receipt = company.locator(".company-verification-receipt");
  76  |       await check(receipt).toContainText(companyName);
  77  |       await check(receipt).toContainText(tax);
  78  |       await check(receipt).toContainText(filename);
  79  |       await testInfo.attach("submitted-verification", {
  80  |         body: Buffer.from(
  81  |           JSON.stringify({ companyName, email, tax, filename }),
  82  |         ),
  83  |         contentType: "application/json",
  84  |       });
  85  | 
  86  |       const admin = await independentContext.newPage();
  87  |       await admin.goto("/login");
  88  |       await admin
  89  |         .getByRole("button", { name: "Quản trị viên", exact: true })
  90  |         .click();
  91  |       await admin
  92  |         .getByRole("button", { name: "Đăng nhập", exact: true })
  93  |         .click();
  94  |       await check(
  95  |         admin.getByRole("button", { name: "Mở menu tài khoản" }),
  96  |       ).toBeVisible();
  97  |       await admin.goto("/admin/requests");
  98  |       await admin.reload();
  99  |       await check(
  100 |         admin.getByRole("heading", {
  101 |           name: "Yêu cầu doanh nghiệp",
  102 |           exact: true,
  103 |         }),
  104 |       ).toBeVisible();
  105 |       await admin
  106 |         .getByRole("textbox", { name: "Tìm tên doanh nghiệp", exact: true })
  107 |         .fill(companyName);
  108 |       const request = admin
  109 |         .locator(".data-table tbody tr")
  110 |         .filter({ hasText: companyName });
  111 |       try {
  112 |         await check(
  113 |           request,
  114 |           "Quản trị viên ở phiên trình duyệt độc lập phải nhận được yêu cầu xác minh vừa gửi.",
  115 |         ).toHaveCount(1);
  116 |         await check(request).toContainText("Chờ xét duyệt");
  117 |         await request
  118 |           .getByRole("link", { name: "Xét duyệt", exact: true })
  119 |           .click();
  120 |         await check(admin.locator("main")).toContainText(companyName);
  121 |         await check(admin.locator("main")).toContainText(tax);
  122 |         await check(admin.locator("main")).toContainText(filename);
  123 |       } catch (error) {
  124 |         await testInfo.attach("independent-admin-requests", {
  125 |           body: await admin.screenshot(),
  126 |           contentType: "image/png",
  127 |         });
  128 |         throw error;
  129 |       }
  130 |     } finally {
  131 |       await independentContext.close();
  132 |     }
  133 |   },
  134 | );
  135 | 
```