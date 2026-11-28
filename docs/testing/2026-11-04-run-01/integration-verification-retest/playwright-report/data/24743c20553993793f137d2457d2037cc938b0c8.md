# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: verification-completion.spec.ts >> an independent admin session receives a newly submitted company verification request
- Location: tests\integration-gaps\verification-completion.spec.ts:11:5

# Error details

```
Error: Quản trị viên ở phiên trình duyệt độc lập phải nhận được yêu cầu xác minh vừa gửi.

expect(locator).toHaveCount(expected) failed

Locator:  locator('.data-table tbody tr').filter({ hasText: 'Công ty Kiểm thử Liên phiên 1793783349155-0' })
Expected: 1
Received: 0
Timeout:  5000ms

Call log:
  - Quản trị viên ở phiên trình duyệt độc lập phải nhận được yêu cầu xác minh vừa gửi. locator('.data-table tbody tr').filter({ hasText: 'Công ty Kiểm thử Liên phiên 1793783349155-0' }) with timeout 5000ms
  - waiting for locator('.data-table tbody tr').filter({ hasText: 'Công ty Kiểm thử Liên phiên 1793783349155-0' })
    14 × locator resolved to 0 elements
       - unexpected value "0"

```

# Page snapshot

```yaml
- generic [active] [ref=f3e1]:
  - alert [ref=f3e2]
  - link "Chuyển đến nội dung chính" [ref=f3e3] [cursor=pointer]:
    - /url: "#main-content"
  - banner [ref=f3e4]:
    - generic [ref=f3e5]:
      - link "Aresa — về trang doanh nghiệp" [ref=f3e6] [cursor=pointer]:
        - /url: /company/jobs
        - generic [ref=f3e7]: a
        - generic [ref=f3e9]: aresa.
      - generic [ref=f3e10]:
        - strong [ref=f3e11]: Không gian doanh nghiệp
        - generic [ref=f3e12]: Công ty Kiểm thử Liên phiên 1793783349155-0
        - generic "Chờ xét duyệt" [ref=f3e13]
      - navigation "Điều hướng chính" [ref=f3e18]:
        - link "Tin tuyển dụng" [ref=f3e19] [cursor=pointer]:
          - /url: /company/jobs
        - link "Bài viết" [ref=f3e25] [cursor=pointer]:
          - /url: /company/posts
        - link "Ứng viên" [ref=f3e31] [cursor=pointer]:
          - /url: /company/candidates
        - link "Hộp thư" [ref=f3e39] [cursor=pointer]:
          - /url: /company/inbox
      - button "Mở menu tài khoản" [ref=f3e45] [cursor=pointer]:
        - generic [aria-hidden] [ref=f3e46]: KT
  - generic [ref=f3e49]:
    - complementary "Điều hướng khu vực" [ref=f3e50]:
      - generic [ref=f3e51]:
        - generic [aria-hidden] [ref=f3e52]: p1
        - generic [ref=f3e53]:
          - strong [ref=f3e54]: Công ty Kiểm thử Liên phiên 1793783349155-0
          - generic [ref=f3e55]: Không gian doanh nghiệp
          - generic "Chờ xét duyệt" [ref=f3e56]
      - navigation [ref=f3e60]:
        - link "Tin tuyển dụng" [ref=f3e61] [cursor=pointer]:
          - /url: /company/jobs
        - link "Bài viết" [ref=f3e65] [cursor=pointer]:
          - /url: /company/posts
        - link "Ứng viên" [ref=f3e69] [cursor=pointer]:
          - /url: /company/candidates
        - link "Hộp thư" [ref=f3e75] [cursor=pointer]:
          - /url: /company/inbox
        - link "Thông tin trang" [ref=f3e78] [cursor=pointer]:
          - /url: /company/settings
        - link "Quản trị viên" [ref=f3e83] [cursor=pointer]:
          - /url: /company/team
        - link "Xác minh trang" [ref=f3e89] [cursor=pointer]:
          - /url: /company/verification
        - link "Trợ lý doanh nghiệp" [ref=f3e93] [cursor=pointer]:
          - /url: /company/chatbot
      - generic [ref=f3e96]:
        - generic [ref=f3e97]: Aresa © 2026
        - generic [ref=f3e98]: Bản trải nghiệm
    - main [ref=f3e99]:
      - generic [ref=f3e100]:
        - generic [ref=f3e103]:
          - heading "Xác minh doanh nghiệp" [level=1] [ref=f3e104]
          - paragraph [ref=f3e105]: Xác nhận thông tin để bắt đầu tuyển dụng và kết nối với ứng viên.
        - generic [ref=f3e106]:
          - generic [ref=f3e107]:
            - generic [ref=f3e114]:
              - heading "Công ty Kiểm thử Liên phiên 1793783349155-0" [level=2] [ref=f3e115]
              - generic "Chờ xét duyệt" [ref=f3e116]
            - generic [ref=f3e121]:
              - generic [ref=f3e126]:
                - heading "Hồ sơ đang được xét duyệt" [level=2] [ref=f3e127]
                - paragraph [ref=f3e128]: Bạn không cần gửi lại yêu cầu. Các tính năng sẽ được mở sau khi quản trị viên phê duyệt.
              - generic [ref=f3e129]:
                - generic [ref=f3e130]:
                  - term [ref=f3e131]: Doanh nghiệp
                  - definition [ref=f3e132]: Công ty Kiểm thử Liên phiên 1793783349155-0
                - generic [ref=f3e133]:
                  - term [ref=f3e134]: Mã số thuế
                  - definition [ref=f3e135]: "0783349155"
                - generic [ref=f3e136]:
                  - term [ref=f3e137]: Ngày gửi
                  - definition [ref=f3e138]: 4/11/2026
                - generic [ref=f3e139]:
                  - term [ref=f3e140]: Tài liệu đã chọn
                  - definition [ref=f3e141]:
                    - generic [ref=f3e145]: verification-1793783349155-0.pdf
              - paragraph [ref=f3e146]: Trong lúc chờ, bạn vẫn có thể cập nhật thông tin doanh nghiệp.
              - link "Cập nhật thông tin" [ref=f3e147] [cursor=pointer]:
                - /url: /company/settings
          - complementary [ref=f3e148]:
            - generic [ref=f3e149]:
              - heading "Quy trình xác minh" [level=2] [ref=f3e150]
              - list [ref=f3e151]:
                - listitem [ref=f3e152]:
                  - generic [ref=f3e156]:
                    - strong [ref=f3e157]: Thông tin doanh nghiệp
                    - paragraph [ref=f3e158]: Cập nhật tên, lĩnh vực, quy mô, địa chỉ và giới thiệu.
                - listitem [ref=f3e159]:
                  - generic [ref=f3e163]:
                    - strong [ref=f3e164]: Gửi hồ sơ xác minh
                    - paragraph [ref=f3e165]: Cung cấp mã số thuế và giấy đăng ký doanh nghiệp.
                - listitem [ref=f3e166]:
                  - generic [ref=f3e167]: "3"
                  - generic [ref=f3e168]:
                    - strong [ref=f3e169]: Quản trị viên xét duyệt
                    - paragraph [ref=f3e170]: Được duyệt để bắt đầu sử dụng các tính năng.
              - paragraph [ref=f3e176]: Chỉ doanh nghiệp đã được duyệt mới được đăng tin tuyển dụng, đăng bài viết và sử dụng các công cụ tuyển dụng.
```

# Test source

```ts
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
  55  |           .getByRole("status")
  56  |           .filter({ hasText: "Đã lưu thông tin doanh nghiệp" }),
  57  |       ).toBeVisible();
  58  |       await company.reload();
  59  |       await check(company.getByLabel("Tên doanh nghiệp")).toHaveValue(
  60  |         companyName,
  61  |       );
  62  |       await check(company.getByLabel("Lĩnh vực")).toHaveValue(
  63  |         "Phát triển phần mềm",
  64  |       );
  65  |       await check(company.getByLabel("Quy mô")).toHaveValue("11–50 nhân viên");
  66  |       await check(company.getByLabel(/^Địa chỉ/)).toHaveValue(
  67  |         "Hải Châu, Đà Nẵng",
  68  |       );
  69  | 
  70  |       await company.goto("/company/verification");
  71  |       await company.getByLabel("Mã số thuế").fill(tax);
  72  |       await company.getByLabel("Giấy đăng ký doanh nghiệp").setInputFiles({
  73  |         name: filename,
  74  |         mimeType: "application/pdf",
  75  |         buffer: registrationDocument,
  76  |       });
  77  |       await company
  78  |         .getByRole("button", { name: "Gửi yêu cầu xác minh", exact: true })
  79  |         .click();
  80  |       await check(
  81  |         company.getByRole("heading", {
  82  |           name: "Hồ sơ đang được xét duyệt",
  83  |           exact: true,
  84  |         }),
  85  |       ).toBeVisible();
  86  |       const receipt = company.locator(".company-verification-receipt");
  87  |       await check(receipt).toContainText(companyName);
  88  |       await check(receipt).toContainText(tax);
  89  |       await check(receipt).toContainText(filename);
  90  |       await testInfo.attach("submitted-verification", {
  91  |         body: Buffer.from(
  92  |           JSON.stringify({ companyName, email, tax, filename }),
  93  |         ),
  94  |         contentType: "application/json",
  95  |       });
  96  | 
  97  |       const admin = await independentContext.newPage();
  98  |       await admin.goto("/login");
  99  |       await admin
  100 |         .getByRole("button", { name: "Quản trị viên", exact: true })
  101 |         .click();
  102 |       await admin
  103 |         .getByRole("button", { name: "Đăng nhập", exact: true })
  104 |         .click();
  105 |       await check(
  106 |         admin.getByRole("button", { name: "Mở menu tài khoản" }),
  107 |       ).toBeVisible();
  108 |       await admin.goto("/admin/requests");
  109 |       await admin.reload();
  110 |       await check(
  111 |         admin.getByRole("heading", {
  112 |           name: "Yêu cầu doanh nghiệp",
  113 |           exact: true,
  114 |         }),
  115 |       ).toBeVisible();
  116 |       await admin
  117 |         .getByRole("textbox", { name: "Tìm tên doanh nghiệp", exact: true })
  118 |         .fill(companyName);
  119 |       const request = admin
  120 |         .locator(".data-table tbody tr")
  121 |         .filter({ hasText: companyName });
  122 |       try {
  123 |         await check(
  124 |           request,
  125 |           "Quản trị viên ở phiên trình duyệt độc lập phải nhận được yêu cầu xác minh vừa gửi.",
> 126 |         ).toHaveCount(1);
      |           ^ Error: Quản trị viên ở phiên trình duyệt độc lập phải nhận được yêu cầu xác minh vừa gửi.
  127 |         await check(request).toContainText("Chờ xét duyệt");
  128 |         await request
  129 |           .getByRole("link", { name: "Xét duyệt", exact: true })
  130 |           .click();
  131 |         await check(admin.locator("main")).toContainText(companyName);
  132 |         await check(admin.locator("main")).toContainText(tax);
  133 |         await check(admin.locator("main")).toContainText(filename);
  134 |       } catch (error) {
  135 |         await testInfo.attach("independent-admin-requests", {
  136 |           body: await admin.screenshot(),
  137 |           contentType: "image/png",
  138 |         });
  139 |         throw error;
  140 |       }
  141 |     } finally {
  142 |       await independentContext.close();
  143 |     }
  144 |   },
  145 | );
  146 | 
```