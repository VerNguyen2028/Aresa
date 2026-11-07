import { fillTestCredentials } from "../helpers/login";
import { createHash } from "node:crypto";
import { readFile } from "node:fs/promises";
import path from "node:path";
import { test, expect, type Locator, type Page } from "@playwright/test";
import { fillApplicationInfo } from "../helpers/application";
import { approveCompanyFixture } from "../helpers/company";

const frontendCv = path.resolve("tests/fixtures/cv-frontend.docx");
const nursingCv = path.resolve("tests/fixtures/cv-nursing.docx");

async function signIn(page: Page, role: "Thành viên" | "Doanh nghiệp") {
  await page.goto("/login");
  await fillTestCredentials(page, role);
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible({ timeout: 5000 });
}

async function expectOriginalDownload(page: Page, action: Locator) {
  await expect(
    action,
    "Người dùng cần có thao tác tải lại tệp CV gốc đã chọn.",
  ).toBeVisible({ timeout: 5000 });
  const [download] = await Promise.all([
    page.waitForEvent("download", { timeout: 5000 }),
    action.click(),
  ]);
  const stream = await download.createReadStream();
  expect(stream, "Tệp tải xuống phải đọc được.").not.toBeNull();
  const chunks: Buffer[] = [];
  for await (const chunk of stream!) chunks.push(Buffer.from(chunk));
  const downloadedBytes = Buffer.concat(chunks);
  const originalBytes = await readFile(frontendCv);
  const expectedHash = createHash("sha256").update(originalBytes).digest("hex");
  const actualHash = createHash("sha256").update(downloadedBytes).digest("hex");
  await test.info().attach("original-cv-integrity", {
    body: JSON.stringify({
      originalName: path.basename(frontendCv),
      downloadedName: download.suggestedFilename(),
      originalSize: originalBytes.length,
      downloadedSize: downloadedBytes.length,
      expectedSha256: expectedHash,
      actualSha256: actualHash,
    }),
    contentType: "application/json",
  });
  expect(
    actualHash,
    "Bytes tải xuống phải trùng DOCX đã tải lên; bản tóm tắt TXT không phải CV gốc.",
  ).toBe(expectedHash);
  expect(download.suggestedFilename()).toBe(path.basename(frontendCv));
}

// Opt-in acceptance criteria for a completed CV workflow, beyond the demo UI.
test.describe("production-acceptance: original CV and content analysis", () => {
  test.describe.configure({ timeout: 45000 });
  test.use({ actionTimeout: 5000 });

  test.beforeEach(async ({ page }) => {
    await signIn(page, "Thành viên");
  });

  test("uploaded original DOCX remains downloadable after reloading the CV library", async ({
    page,
  }) => {
    await page.goto("/cv");
    await page.getByLabel("Tải CV", { exact: true }).setInputFiles(frontendCv);
    await expect(
      page.locator(".file-row").filter({ hasText: path.basename(frontendCv) }),
    ).toBeVisible({ timeout: 5000 });
    await page.reload();
    const savedCv = page
      .locator(".file-row")
      .filter({ hasText: path.basename(frontendCv) });
    await expect(savedCv).toBeVisible({ timeout: 5000 });
    const downloadOriginal = savedCv
      .getByRole("button", { name: /tải|download/i })
      .or(
        savedCv.getByRole("link", { name: /tải|download|cv-frontend\.docx/i }),
      )
      .or(savedCv.locator("a[download]"))
      .first();
    await expectOriginalDownload(page, downloadOriginal);
  });

  test("React CV scores above an unrelated nursing CV for the same frontend job", async ({
    page,
  }) => {
    await page.goto("/jobs/apply?id=j1");
    const scoreFor = async (fixture: string) => {
      await page
        .getByLabel("Tải CV ứng tuyển", { exact: true })
        .setInputFiles(fixture);
      await expect(
        page.getByText(`Đã chọn: ${path.basename(fixture)}`, { exact: true }),
      ).toBeVisible({ timeout: 5000 });
      await page
        .getByRole("button", { name: "Phân tích CV", exact: true })
        .click();
      const result = page.getByRole("region", {
        name: "Kết quả phù hợp CV",
        exact: true,
      });
      await expect(result).toBeVisible({ timeout: 5000 });
      const match = (await result.innerText()).match(/(\d{1,3})\s*\/\s*100/);
      expect(
        match,
        "Phân tích phải trả điểm phù hợp trên thang 100.",
      ).not.toBeNull();
      const score = Number(match![1]);
      expect(score).toBeGreaterThanOrEqual(0);
      expect(score).toBeLessThanOrEqual(100);
      return score;
    };
    const frontendScore = await scoreFor(frontendCv);
    const nursingScore = await scoreFor(nursingCv);
    await test.info().attach("cv-content-score-comparison", {
      body: JSON.stringify({ jobId: "j1", frontendScore, nursingScore }),
      contentType: "application/json",
    });
    expect(
      frontendScore,
      "Cùng vị trí React/TypeScript, CV frontend phù hợp phải cao hơn CV điều dưỡng không có kinh nghiệm lập trình.",
    ).toBeGreaterThan(nursingScore);
  });

  test("employer downloads the original DOCX submitted by a candidate rather than a metadata summary", async ({
    page,
  }) => {
    const candidateName = "CV Acceptance Frontend";
    await page.goto("/jobs/apply?id=j1");
    await page
      .getByLabel("Tải CV ứng tuyển", { exact: true })
      .setInputFiles(frontendCv);
    await page.getByRole("button", { name: "Tiếp tục", exact: true }).click();
    await fillApplicationInfo(page);
    await page.getByLabel("Họ và tên đầy đủ").fill(candidateName);
    await page
      .getByLabel("Bạn có bao nhiêu năm kinh nghiệm với React?")
      .fill("3 năm");
    await page
      .getByLabel("Bạn có thể làm việc hybrid tại Đà Nẵng không?")
      .fill("Có");
    await page.getByRole("button", { name: "Tiếp tục", exact: true }).click();
    await page.locator(".application-layout").getByRole("checkbox").check();
    await page.getByRole("button", { name: "Gửi hồ sơ", exact: true }).click();
    await expect(
      page.getByRole("heading", { name: "Hồ sơ đã sẵn sàng!", exact: true }),
    ).toBeVisible({ timeout: 5000 });

    await signIn(page, "Doanh nghiệp");
    await approveCompanyFixture(page);
    await page.goto("/company/candidates");
    await page
      .getByRole("row")
      .filter({ hasText: candidateName })
      .getByRole("link", { name: "Xem hồ sơ", exact: true })
      .click();
    await expect(
      page.getByRole("heading", { name: candidateName, exact: true }),
    ).toBeVisible({
      timeout: 5000,
    });
    await expect(
      page.locator(".file-row").filter({ hasText: path.basename(frontendCv) }),
    ).toBeVisible({ timeout: 5000 });
    await page
      .getByRole("button", { name: "Xem thông tin CV", exact: true })
      .click();
    const downloadAction = page
      .getByRole("dialog")
      .getByRole("button", { name: /^tải|download/i })
      .first();
    await expectOriginalDownload(page, downloadAction);
  });
});
