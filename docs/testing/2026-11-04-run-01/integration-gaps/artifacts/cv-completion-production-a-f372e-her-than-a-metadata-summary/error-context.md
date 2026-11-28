# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: cv-completion.spec.ts >> production-acceptance: original CV and content analysis >> employer downloads the original DOCX submitted by a candidate rather than a metadata summary
- Location: tests\integration-gaps\cv-completion.spec.ts:128:7

# Error details

```
Error: Bytes tải xuống phải trùng DOCX đã tải lên; bản tóm tắt TXT không phải CV gốc.

expect(received).toBe(expected) // Object.is equality

Expected: "7fdcb0ebb5ec4cf88426f848cfa1e862a566a25ab72e78d71e30fac2ff83cffe"
Received: "6d86036d7297ffb2345e9772b451d92aeb8192ed7f6a61b1957b2964650111bd"
```

# Page snapshot

```yaml
- generic [ref=f4e1]:
  - alert [ref=f4e2]: Hồ sơ ứng viên
  - link "Chuyển đến nội dung chính" [ref=f4e3] [cursor=pointer]:
    - /url: "#main-content"
  - banner [ref=f4e4]:
    - generic [ref=f4e5]:
      - link "Aresa — về trang doanh nghiệp" [ref=f4e6] [cursor=pointer]:
        - /url: /company/jobs
        - generic [ref=f4e7]: a
        - generic [ref=f4e9]: aresa.
      - generic [ref=f4e10]:
        - strong [ref=f4e11]: Không gian doanh nghiệp
        - generic [ref=f4e12]: Lumi Technology
        - generic "Đã duyệt xác minh" [ref=f4e13]
      - navigation "Điều hướng chính" [ref=f4e18]:
        - link "Tin tuyển dụng" [ref=f4e19] [cursor=pointer]:
          - /url: /company/jobs
        - link "Bài viết" [ref=f4e25] [cursor=pointer]:
          - /url: /company/posts
        - link "Ứng viên" [ref=f4e31] [cursor=pointer]:
          - /url: /company/candidates
        - link "Hộp thư" [ref=f4e39] [cursor=pointer]:
          - /url: /company/inbox
      - button "Mở menu tài khoản" [ref=f4e45] [cursor=pointer]
  - generic [ref=f4e49]:
    - complementary "Điều hướng khu vực" [ref=f4e50]:
      - generic [ref=f4e53]:
        - strong [ref=f4e54]: Lumi Technology
        - generic [ref=f4e55]: Không gian doanh nghiệp
        - generic "Đã duyệt xác minh" [ref=f4e56]
      - navigation [ref=f4e60]:
        - link "Tin tuyển dụng" [ref=f4e61] [cursor=pointer]:
          - /url: /company/jobs
        - link "Bài viết" [ref=f4e65] [cursor=pointer]:
          - /url: /company/posts
        - link "Ứng viên" [ref=f4e69] [cursor=pointer]:
          - /url: /company/candidates
        - link "Hộp thư" [ref=f4e75] [cursor=pointer]:
          - /url: /company/inbox
        - link "Thông tin trang" [ref=f4e78] [cursor=pointer]:
          - /url: /company/settings
        - link "Quản trị viên" [ref=f4e83] [cursor=pointer]:
          - /url: /company/team
        - link "Xác minh trang" [ref=f4e89] [cursor=pointer]:
          - /url: /company/verification
        - link "Trợ lý doanh nghiệp" [ref=f4e93] [cursor=pointer]:
          - /url: /company/chatbot
      - generic [ref=f4e96]:
        - generic [ref=f4e97]: Aresa © 2026
        - generic [ref=f4e98]: Bản trải nghiệm
    - main [ref=f4e99]:
      - generic [ref=f4e100]:
        - link "Quay lại" [ref=f4e101] [cursor=pointer]:
          - /url: /company/candidates
        - generic [ref=f4e105]:
          - heading "Hồ sơ ứng viên" [level=1] [ref=f4e106]
          - paragraph [ref=f4e107]: Frontend Developer
      - generic [ref=f4e108]:
        - generic [ref=f4e109]:
          - generic [ref=f4e110]:
            - generic [ref=f4e111]:
              - generic [aria-hidden] [ref=f4e112]: AF
              - generic [ref=f4e113]:
                - heading "CV Acceptance Frontend" [level=2] [ref=f4e114]
                - paragraph [ref=f4e115]: Frontend Developer · React & Next.js
                - paragraph [ref=f4e116]: member@aresa.demo
            - generic [ref=f4e118]:
              - generic [ref=f4e119]: Ứng tuyển ngày 4/11/2026
              - generic [ref=f4e120]: Mới
            - generic [ref=f4e121]:
              - generic [ref=f4e125]: cv-frontend.docx
              - button "Xem hồ sơ mẫu" [ref=f4e126] [cursor=pointer]
          - generic [ref=f4e127]:
            - heading "Thông tin ứng tuyển" [level=3] [ref=f4e128]
            - generic [ref=f4e130]:
              - generic [ref=f4e131]:
                - term [ref=f4e132]: Họ và tên
                - definition [ref=f4e133]: CV Acceptance Frontend
              - generic [ref=f4e134]:
                - term [ref=f4e135]: Số điện thoại
                - definition [ref=f4e136]: "0901234567"
              - generic [ref=f4e137]:
                - term [ref=f4e138]: Địa điểm mong muốn
                - definition [ref=f4e139]: Đà Nẵng
              - generic [ref=f4e140]:
                - term [ref=f4e141]: Kinh nghiệm chuyên môn
                - definition [ref=f4e142]: 3–5 năm
              - generic [ref=f4e143]:
                - term [ref=f4e144]: Ngoại ngữ
                - definition [ref=f4e145]: Không có ngoại ngữ nào
              - generic [ref=f4e146]:
                - term [ref=f4e147]: Thư xin việc
                - definition [ref=f4e148]: Tôi muốn đóng góp kinh nghiệm phát triển sản phẩm cho đội ngũ.
          - generic [ref=f4e149]:
            - heading "Câu trả lời ứng tuyển" [level=3] [ref=f4e150]
            - generic [ref=f4e151]:
              - generic [ref=f4e152]:
                - paragraph [ref=f4e153]: Bạn có bao nhiêu năm kinh nghiệm với React?
                - paragraph [ref=f4e154]: 3 năm
              - generic [ref=f4e155]:
                - paragraph [ref=f4e156]: Bạn có thể làm việc hybrid tại Đà Nẵng không?
                - paragraph [ref=f4e157]: Có
          - generic [ref=f4e158]:
            - heading "Ghi chú nội bộ" [level=3] [ref=f4e159]
            - generic [ref=f4e160]:
              - generic [ref=f4e161]:
                - generic [ref=f4e162]: Thêm ghi chú
                - textbox "Thêm ghi chú" [ref=f4e163]:
                  - /placeholder: Nhận xét sau khi xem hồ sơ…
              - button "Lưu ghi chú" [disabled] [ref=f4e164]
        - generic [ref=f4e165]:
          - generic [ref=f4e167]:
            - heading "Tiến trình tuyển dụng" [level=3] [ref=f4e168]
            - generic [ref=f4e169]:
              - generic [ref=f4e170]: Trạng thái
              - combobox "Trạng thái" [ref=f4e171]:
                - option "Mới" [selected]
                - option "Đang xem xét"
                - option "Phỏng vấn"
                - option "Đã tuyển"
                - option "Từ chối"
            - generic [ref=f4e172]:
              - generic [ref=f4e173]: Người phụ trách
              - combobox "Người phụ trách" [ref=f4e174]:
                - option "Chưa phân công" [selected]
                - option "Trần Mai"
                - option "Nguyễn Hải"
            - button "Lưu trạng thái" [ref=f4e175] [cursor=pointer]
          - generic [ref=f4e176]:
            - heading "Lịch sử" [level=3] [ref=f4e177]
            - generic [ref=f4e178]: 4/11/2026 · Đã nộp hồ sơ
          - generic [ref=f4e180]:
            - text: "Điểm phù hợp minh họa:"
            - strong [ref=f4e181]: 94/100
            - text: . Chưa có đánh giá từ AI.
      - dialog [ref=f4e183]:
        - generic [ref=f4e184]:
          - heading "Thông tin hồ sơ mẫu" [level=2] [ref=f4e185]
          - button "Đóng" [ref=f4e186] [cursor=pointer]
        - generic [ref=f4e190]:
          - generic [ref=f4e191]: Dữ liệu minh họa, chưa tải nội dung từ tệp cv-frontend.docx.
          - heading "CV Acceptance Frontend" [level=2] [ref=f4e192]
          - paragraph [ref=f4e193]: Frontend Developer · React & Next.js
          - paragraph [ref=f4e194]: Ứng tuyển Frontend Developer tại Lumi Technology.
          - button "Tải thông tin TXT" [active] [ref=f4e195] [cursor=pointer]
```

# Test source

```ts
  1   | import { createHash } from "node:crypto";
  2   | import { readFile } from "node:fs/promises";
  3   | import path from "node:path";
  4   | import { test, expect, type Locator, type Page } from "@playwright/test";
  5   | import { fillApplicationInfo } from "../helpers/application";
  6   | import { approveCompanyFixture } from "../helpers/company";
  7   | 
  8   | const frontendCv = path.resolve("tests/fixtures/cv-frontend.docx");
  9   | const nursingCv = path.resolve("tests/fixtures/cv-nursing.docx");
  10  | 
  11  | async function signIn(page: Page, role: "Thành viên" | "Doanh nghiệp") {
  12  |   await page.goto("/login");
  13  |   await page.getByRole("button", { name: role, exact: true }).click();
  14  |   await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  15  |   await expect(
  16  |     page.getByRole("button", { name: "Mở menu tài khoản" }),
  17  |   ).toBeVisible({ timeout: 5000 });
  18  | }
  19  | 
  20  | async function expectOriginalDownload(page: Page, action: Locator) {
  21  |   await expect(
  22  |     action,
  23  |     "Người dùng cần có thao tác tải lại tệp CV gốc đã chọn.",
  24  |   ).toBeVisible({ timeout: 5000 });
  25  |   const [download] = await Promise.all([
  26  |     page.waitForEvent("download", { timeout: 5000 }),
  27  |     action.click(),
  28  |   ]);
  29  |   const stream = await download.createReadStream();
  30  |   expect(stream, "Tệp tải xuống phải đọc được.").not.toBeNull();
  31  |   const chunks: Buffer[] = [];
  32  |   for await (const chunk of stream!) chunks.push(Buffer.from(chunk));
  33  |   const downloadedBytes = Buffer.concat(chunks);
  34  |   const originalBytes = await readFile(frontendCv);
  35  |   const expectedHash = createHash("sha256").update(originalBytes).digest("hex");
  36  |   const actualHash = createHash("sha256").update(downloadedBytes).digest("hex");
  37  |   await test.info().attach("original-cv-integrity", {
  38  |     body: JSON.stringify({
  39  |       originalName: path.basename(frontendCv),
  40  |       downloadedName: download.suggestedFilename(),
  41  |       originalSize: originalBytes.length,
  42  |       downloadedSize: downloadedBytes.length,
  43  |       expectedSha256: expectedHash,
  44  |       actualSha256: actualHash,
  45  |     }),
  46  |     contentType: "application/json",
  47  |   });
  48  |   expect(
  49  |     actualHash,
  50  |     "Bytes tải xuống phải trùng DOCX đã tải lên; bản tóm tắt TXT không phải CV gốc.",
> 51  |   ).toBe(expectedHash);
      |     ^ Error: Bytes tải xuống phải trùng DOCX đã tải lên; bản tóm tắt TXT không phải CV gốc.
  52  |   expect(download.suggestedFilename()).toBe(path.basename(frontendCv));
  53  | }
  54  | 
  55  | // Opt-in acceptance criteria for a completed CV workflow, beyond the demo UI.
  56  | test.describe("production-acceptance: original CV and content analysis", () => {
  57  |   test.describe.configure({ timeout: 45000 });
  58  |   test.use({ actionTimeout: 5000 });
  59  | 
  60  |   test.beforeEach(async ({ page }) => {
  61  |     await signIn(page, "Thành viên");
  62  |   });
  63  | 
  64  |   test("uploaded original DOCX remains downloadable after reloading the CV library", async ({
  65  |     page,
  66  |   }) => {
  67  |     await page.goto("/cv");
  68  |     await page.getByLabel("Tải CV", { exact: true }).setInputFiles(frontendCv);
  69  |     await expect(
  70  |       page.locator(".file-row").filter({ hasText: path.basename(frontendCv) }),
  71  |     ).toBeVisible({ timeout: 5000 });
  72  |     await page.reload();
  73  |     const savedCv = page
  74  |       .locator(".file-row")
  75  |       .filter({ hasText: path.basename(frontendCv) });
  76  |     await expect(savedCv).toBeVisible({ timeout: 5000 });
  77  |     const downloadOriginal = savedCv
  78  |       .getByRole("button", { name: /tải|download/i })
  79  |       .or(
  80  |         savedCv.getByRole("link", { name: /tải|download|cv-frontend\.docx/i }),
  81  |       )
  82  |       .or(savedCv.locator("a[download]"))
  83  |       .first();
  84  |     await expectOriginalDownload(page, downloadOriginal);
  85  |   });
  86  | 
  87  |   test("React CV scores above an unrelated nursing CV for the same frontend job", async ({
  88  |     page,
  89  |   }) => {
  90  |     await page.goto("/jobs/apply?id=j1");
  91  |     const scoreFor = async (fixture: string) => {
  92  |       await page
  93  |         .getByLabel("Tải CV ứng tuyển", { exact: true })
  94  |         .setInputFiles(fixture);
  95  |       await expect(
  96  |         page.getByText(`Đã chọn: ${path.basename(fixture)}`, { exact: true }),
  97  |       ).toBeVisible({ timeout: 5000 });
  98  |       await page
  99  |         .getByRole("button", { name: "Phân tích CV", exact: true })
  100 |         .click();
  101 |       const result = page.getByRole("region", {
  102 |         name: "Kết quả phù hợp CV",
  103 |         exact: true,
  104 |       });
  105 |       await expect(result).toBeVisible({ timeout: 5000 });
  106 |       const match = (await result.innerText()).match(/(\d{1,3})\s*\/\s*100/);
  107 |       expect(
  108 |         match,
  109 |         "Phân tích phải trả điểm phù hợp trên thang 100.",
  110 |       ).not.toBeNull();
  111 |       const score = Number(match![1]);
  112 |       expect(score).toBeGreaterThanOrEqual(0);
  113 |       expect(score).toBeLessThanOrEqual(100);
  114 |       return score;
  115 |     };
  116 |     const frontendScore = await scoreFor(frontendCv);
  117 |     const nursingScore = await scoreFor(nursingCv);
  118 |     await test.info().attach("cv-content-score-comparison", {
  119 |       body: JSON.stringify({ jobId: "j1", frontendScore, nursingScore }),
  120 |       contentType: "application/json",
  121 |     });
  122 |     expect(
  123 |       frontendScore,
  124 |       "Cùng vị trí React/TypeScript, CV frontend phù hợp phải cao hơn CV điều dưỡng không có kinh nghiệm lập trình.",
  125 |     ).toBeGreaterThan(nursingScore);
  126 |   });
  127 | 
  128 |   test("employer downloads the original DOCX submitted by a candidate rather than a metadata summary", async ({
  129 |     page,
  130 |   }) => {
  131 |     const candidateName = "CV Acceptance Frontend";
  132 |     await page.goto("/jobs/apply?id=j1");
  133 |     await page
  134 |       .getByLabel("Tải CV ứng tuyển", { exact: true })
  135 |       .setInputFiles(frontendCv);
  136 |     await page.getByRole("button", { name: "Tiếp tục", exact: true }).click();
  137 |     await fillApplicationInfo(page);
  138 |     await page.getByLabel("Họ và tên đầy đủ").fill(candidateName);
  139 |     await page
  140 |       .getByLabel("Bạn có bao nhiêu năm kinh nghiệm với React?")
  141 |       .fill("3 năm");
  142 |     await page
  143 |       .getByLabel("Bạn có thể làm việc hybrid tại Đà Nẵng không?")
  144 |       .fill("Có");
  145 |     await page.getByRole("button", { name: "Tiếp tục", exact: true }).click();
  146 |     await page.locator(".application-layout").getByRole("checkbox").check();
  147 |     await page
  148 |       .getByRole("button", { name: "Gửi hồ sơ mẫu", exact: true })
  149 |       .click();
  150 |     await expect(
  151 |       page.getByRole("heading", { name: "Hồ sơ đã sẵn sàng!", exact: true }),
```