# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: cv-completion.spec.ts >> production-acceptance: original CV and content analysis >> uploaded original DOCX remains downloadable after reloading the CV library
- Location: tests\integration-gaps\cv-completion.spec.ts:64:7

# Error details

```
Error: Người dùng cần có thao tác tải lại tệp CV gốc đã chọn.

expect(locator).toBeVisible() failed

Locator: locator('.file-row').filter({ hasText: 'cv-frontend.docx' }).getByRole('button', { name: /tải|download/i }).or(locator('.file-row').filter({ hasText: 'cv-frontend.docx' }).getByRole('link', { name: /tải|download|cv-frontend\.docx/i })).or(locator('.file-row').filter({ hasText: 'cv-frontend.docx' }).locator('a[download]')).first()
Expected: visible
Timeout: 5000ms
Error: element(s) not found

Call log:
  - Người dùng cần có thao tác tải lại tệp CV gốc đã chọn. locator('.file-row').filter({ hasText: 'cv-frontend.docx' }).getByRole('button', { name: /tải|download/i }).or(locator('.file-row').filter({ hasText: 'cv-frontend.docx' }).getByRole('link', { name: /tải|download|cv-frontend\.docx/i })).or(locator('.file-row').filter({ hasText: 'cv-frontend.docx' }).locator('a[download]')).first() with timeout 5000ms
  - waiting for locator('.file-row').filter({ hasText: 'cv-frontend.docx' }).getByRole('button', { name: /tải|download/i }).or(locator('.file-row').filter({ hasText: 'cv-frontend.docx' }).getByRole('link', { name: /tải|download|cv-frontend\.docx/i })).or(locator('.file-row').filter({ hasText: 'cv-frontend.docx' }).locator('a[download]')).first()

```

```yaml
- alert
- link "Chuyển đến nội dung chính":
  - /url: "#main-content"
- banner:
  - link "Aresa — về bảng tin":
    - /url: /feed
    - text: a aresa.
  - img
  - textbox "Tìm công việc, kỹ năng":
    - /placeholder: Tìm kiếm trên Aresa
  - navigation "Điều hướng chính":
    - link "Bảng tin":
      - /url: /feed
    - link "Mạng lưới":
      - /url: /network
    - link "Việc làm":
      - /url: /jobs
    - link "Tin nhắn":
      - /url: /messages
    - link "Thông báo":
      - /url: /notifications
  - button "Mở menu tài khoản":
    - img
- complementary "Điều hướng khu vực":
  - link "Nguyễn Minh Anh":
    - /url: /profile
    - strong: Nguyễn Minh Anh
  - paragraph: Frontend Developer · React & Next.js
  - text: Đà Nẵng, Việt Nam Hồ sơ của bạn
  - navigation:
    - link "Bảng tin":
      - /url: /feed
      - img
      - text: Bảng tin
    - link "Mạng lưới":
      - /url: /network
      - img
      - text: Mạng lưới
    - link "Việc làm":
      - /url: /jobs
      - img
      - text: Việc làm
    - link "CV của tôi":
      - /url: /cv
      - img
      - text: CV của tôi
    - link "Đã ứng tuyển":
      - /url: /applications
      - img
      - text: Đã ứng tuyển
    - link "Việc làm đã lưu":
      - /url: /jobs/saved
      - img
      - text: Việc làm đã lưu
    - link "Bài viết đã lưu":
      - /url: /saved-posts
      - img
      - text: Bài viết đã lưu
  - text: Aresa © 2026 Bản trải nghiệm
- main:
  - heading "CV của tôi" [level=1]
  - paragraph: Chuẩn bị một hồ sơ rõ ràng cho cơ hội tiếp theo.
  - link "Tạo CV từ hồ sơ":
    - /url: /cv/editor
  - img
  - strong: Chọn CV từ thiết bị
  - text: PDF, DOCX · dung lượng tối đa 5 MB Chọn tệp
  - button "Tải CV"
  - paragraph: Bản trải nghiệm lưu thông tin CV trên trình duyệt này. Tệp chưa được tải lên.
  - img
  - strong: cv-frontend.docx
  - paragraph: 1 KB · Cập nhật 4/11/2026
  - button "Xóa CV":
    - img
  - link "Mong muốn nghề nghiệp":
    - /url: /career-preferences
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
> 24  |   ).toBeVisible({ timeout: 5000 });
      |     ^ Error: Người dùng cần có thao tác tải lại tệp CV gốc đã chọn.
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
  51  |   ).toBe(expectedHash);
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
```