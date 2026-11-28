# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: cv-completion.spec.ts >> production-acceptance: original CV and content analysis >> React CV scores above an unrelated nursing CV for the same frontend job
- Location: tests\integration-gaps\cv-completion.spec.ts:87:7

# Error details

```
Error: Cùng vị trí React/TypeScript, CV frontend phù hợp phải cao hơn CV điều dưỡng không có kinh nghiệm lập trình.

expect(received).toBeGreaterThan(expected)

Expected: > 82
Received:   82
```

# Page snapshot

```yaml
- generic [active] [ref=f1e1]:
  - alert [ref=f1e2]
  - link "Chuyển đến nội dung chính" [ref=f1e3] [cursor=pointer]:
    - /url: "#main-content"
  - banner [ref=f1e4]:
    - generic [ref=f1e5]:
      - link "Aresa — về bảng tin" [ref=f1e6] [cursor=pointer]:
        - /url: /feed
        - generic [ref=f1e7]: a
        - generic [ref=f1e9]: aresa.
      - textbox "Tìm công việc, kỹ năng" [ref=f1e14]:
        - /placeholder: Tìm kiếm trên Aresa
      - navigation "Điều hướng chính" [ref=f1e15]:
        - link "Bảng tin" [ref=f1e16] [cursor=pointer]:
          - /url: /feed
        - link "Mạng lưới" [ref=f1e22] [cursor=pointer]:
          - /url: /network
        - link "Việc làm" [ref=f1e30] [cursor=pointer]:
          - /url: /jobs
        - link "Tin nhắn" [ref=f1e36] [cursor=pointer]:
          - /url: /messages
        - link "Thông báo" [ref=f1e41] [cursor=pointer]:
          - /url: /notifications
      - button "Mở menu tài khoản" [ref=f1e49] [cursor=pointer]
  - generic [ref=f1e53]:
    - complementary "Điều hướng khu vực" [ref=f1e54]:
      - generic [ref=f1e55]:
        - link [ref=f1e58] [cursor=pointer]:
          - /url: /profile
          - strong [ref=f1e59]: Nguyễn Minh Anh
        - paragraph [ref=f1e60]: Frontend Developer · React & Next.js
        - text: Đà Nẵng, Việt Nam
        - generic [ref=f1e61]: Hồ sơ của bạn
      - navigation [ref=f1e63]:
        - link "Bảng tin" [ref=f1e64] [cursor=pointer]:
          - /url: /feed
        - link "Mạng lưới" [ref=f1e68] [cursor=pointer]:
          - /url: /network
        - link "Việc làm" [ref=f1e74] [cursor=pointer]:
          - /url: /jobs
        - link "CV của tôi" [ref=f1e79] [cursor=pointer]:
          - /url: /cv
        - link "Đã ứng tuyển" [ref=f1e83] [cursor=pointer]:
          - /url: /applications
        - link "Việc làm đã lưu" [ref=f1e87] [cursor=pointer]:
          - /url: /jobs/saved
        - link "Bài viết đã lưu" [ref=f1e90] [cursor=pointer]:
          - /url: /saved-posts
      - generic [ref=f1e93]:
        - generic [ref=f1e94]: Aresa © 2026
        - generic [ref=f1e95]: Bản trải nghiệm
    - main [ref=f1e96]:
      - generic [ref=f1e97]:
        - generic [ref=f1e98]:
          - link "Quay lại" [ref=f1e99] [cursor=pointer]:
            - /url: /jobs/detail?id=j1
          - generic [ref=f1e103]:
            - heading "Ứng tuyển Frontend Developer" [level=1] [ref=f1e104]
            - paragraph [ref=f1e105]: Lumi Technology
        - list [ref=f1e106]:
          - listitem [ref=f1e107]:
            - generic [ref=f1e108]: "1"
            - generic [ref=f1e109]: Chọn CV
          - listitem [ref=f1e112]:
            - generic [ref=f1e113]: "2"
            - generic [ref=f1e114]: Điền thông tin
          - listitem [ref=f1e117]:
            - generic [ref=f1e118]: "3"
            - generic [ref=f1e119]: Kiểm tra
        - generic [ref=f1e120]:
          - generic [ref=f1e122]:
            - generic [ref=f1e123]:
              - heading "Chọn CV của bạn" [level=2] [ref=f1e124]
              - generic [ref=f1e125]:
                - radio "Nguyen-Minh-Anh-CV.pdf CV đang dùng trong hồ sơ" [ref=f1e126]
                - generic [ref=f1e130]:
                  - strong [ref=f1e131]: Nguyen-Minh-Anh-CV.pdf
                  - paragraph [ref=f1e132]: CV đang dùng trong hồ sơ
              - generic [ref=f1e133] [cursor=pointer]:
                - strong [ref=f1e137]: Hoặc tải lên CV khác
                - generic [ref=f1e138]: PDF, DOCX · tối đa 5 MB
                - generic [ref=f1e139]: Chọn tệp CV
                - button "Tải CV ứng tuyển" [ref=f1e140]
              - paragraph [ref=f1e141]: "Đã chọn: cv-nursing.docx"
              - paragraph [ref=f1e142]: Bản trải nghiệm lưu tên CV đã chọn; tệp chưa được gửi ra ngoài.
            - button "Tiếp tục" [ref=f1e144] [cursor=pointer]
          - generic [ref=f1e147]:
            - generic [ref=f1e148]:
              - heading "Mức độ phù hợp CV" [level=2] [ref=f1e149]
              - generic [ref=f1e150]: Minh hoạ
            - paragraph [ref=f1e151]: Xem trước điểm phù hợp và gợi ý cải thiện CV cho công việc này.
            - paragraph [ref=f1e152]:
              - generic [ref=f1e156]: cv-nursing.docx
            - region "Kết quả phù hợp CV" [ref=f1e157]:
              - status "Điểm minh hoạ 82 trên 100" [ref=f1e162]:
                - strong [ref=f1e163]: "82"
                - generic [ref=f1e164]: /100
              - paragraph [ref=f1e165]: Mức phù hợp tốt · điểm minh hoạ
              - generic [ref=f1e166]:
                - heading "Kỹ năng phù hợp" [level=3] [ref=f1e167]
                - list [ref=f1e168]:
                  - listitem [ref=f1e169]: React
                  - listitem [ref=f1e170]: TypeScript
              - generic [ref=f1e171]:
                - heading "Cần bổ sung" [level=3] [ref=f1e172]
                - list [ref=f1e173]:
                  - listitem [ref=f1e174]: Next.js
              - generic [ref=f1e175]:
                - heading "Gợi ý cải thiện CV" [level=3] [ref=f1e176]
                - list [ref=f1e177]:
                  - listitem [ref=f1e178]: Thêm ví dụ dự án hoặc kinh nghiệm với Next.js.
                  - listitem [ref=f1e179]: Nêu rõ vai trò, đóng góp và kết quả đạt được trong các dự án liên quan.
            - button "Phân tích lại" [ref=f1e180] [cursor=pointer]
            - paragraph [ref=f1e183]: Điểm và nhận xét chỉ để xem trước giao diện, chưa đánh giá nội dung CV.
```

# Test source

```ts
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
> 125 |     ).toBeGreaterThan(nursingScore);
      |       ^ Error: Cùng vị trí React/TypeScript, CV frontend phù hợp phải cao hơn CV điều dưỡng không có kinh nghiệm lập trình.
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
  152 |     ).toBeVisible({ timeout: 5000 });
  153 | 
  154 |     await signIn(page, "Doanh nghiệp");
  155 |     await approveCompanyFixture(page);
  156 |     await page.goto("/company/candidates");
  157 |     await page
  158 |       .getByRole("row")
  159 |       .filter({ hasText: candidateName })
  160 |       .getByRole("link", { name: "Xem hồ sơ", exact: true })
  161 |       .click();
  162 |     await expect(
  163 |       page.getByRole("heading", { name: candidateName, exact: true }),
  164 |     ).toBeVisible({
  165 |       timeout: 5000,
  166 |     });
  167 |     await expect(
  168 |       page.locator(".file-row").filter({ hasText: path.basename(frontendCv) }),
  169 |     ).toBeVisible({ timeout: 5000 });
  170 |     await page
  171 |       .getByRole("button", { name: "Xem hồ sơ mẫu", exact: true })
  172 |       .click();
  173 |     const downloadAction = page
  174 |       .getByRole("dialog")
  175 |       .getByRole("button", { name: /^tải|download/i })
  176 |       .first();
  177 |     await expectOriginalDownload(page, downloadAction);
  178 |   });
  179 | });
  180 | 
```