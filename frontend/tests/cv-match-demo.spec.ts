import { test, expect, type Page } from "@playwright/test";

const result = (page: Page) =>
  page.getByRole("region", { name: "Kết quả phù hợp CV", exact: true });
const analyze = (page: Page) =>
  page.getByRole("button", { name: "Phân tích CV", exact: true });
const upload = (page: Page, name: string, content = "Demo CV") =>
  page.getByLabel("Tải CV ứng tuyển", { exact: true }).setInputFiles({
    name,
    mimeType: name.endsWith(".pdf")
      ? "application/pdf"
      : "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    buffer: Buffer.from(content),
  });

test.beforeEach(async ({ page }) => {
  await page.goto("/login");
  await page.getByRole("button", { name: "Thành viên", exact: true }).click();
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
  await page.goto("/jobs/apply?id=j1");
  await expect(analyze(page)).toBeVisible();
});

test("CV match demo runs on demand and labels its score as an illustration", async ({
  page,
}) => {
  await expect(result(page)).toHaveCount(0);
  await expect(analyze(page)).toBeEnabled();
  await analyze(page).click();
  await expect(result(page)).toBeVisible();
  await expect(page.locator(".cv-match-panel")).toContainText(/minh hoạ/i);
  const score = (await result(page).innerText()).match(/(\d{1,3})\s*\/\s*100/);
  expect(score).not.toBeNull();
  expect(Number(score![1])).toBeGreaterThanOrEqual(0);
  expect(Number(score![1])).toBeLessThanOrEqual(100);
  await expect(
    result(page).getByRole("heading", { name: "Kỹ năng phù hợp", exact: true }),
  ).toBeVisible();
  await expect(
    result(page).getByRole("heading", { name: "Cần bổ sung", exact: true }),
  ).toBeVisible();
  await expect(
    page.getByRole("button", { name: "Phân tích lại", exact: true }),
  ).toBeEnabled();
});

test("selecting another PDF or DOCX clears the old result, including the same filename", async ({
  page,
}) => {
  await upload(page, "cv-moi.pdf", "First demo CV");
  await analyze(page).click();
  await expect(result(page)).toBeVisible();

  await upload(page, "cv-moi.pdf", "Replacement CV with the same filename");
  await expect(result(page)).toHaveCount(0);
  await expect(analyze(page)).toBeEnabled();
  await analyze(page).click();
  await expect(result(page)).toBeVisible();

  await upload(page, "cv-khac.docx");
  await expect(
    page.getByText("Đã chọn: cv-khac.docx", { exact: true }),
  ).toBeVisible();
  await expect(result(page)).toHaveCount(0);
  await expect(analyze(page)).toBeEnabled();
});

test("analysis requires a selected CV and stays optional in the application wizard", async ({
  page,
}) => {
  await page.evaluate(() => {
    const data = JSON.parse(localStorage.getItem("aresa.frontend.v1")!);
    data.profile.cv = null;
    localStorage.setItem("aresa.frontend.v1", JSON.stringify(data));
  });
  await page.reload();
  await expect(analyze(page)).toBeDisabled();
  await page.getByLabel("Tải CV ứng tuyển", { exact: true }).setInputFiles({
    name: "khong-phai-cv.txt",
    mimeType: "text/plain",
    buffer: Buffer.from("unsupported file"),
  });
  await expect(
    page.getByRole("alert").filter({ hasText: "Định dạng hỗ trợ" }),
  ).toBeVisible();
  await expect(analyze(page)).toBeDisabled();

  await upload(page, "cv-hop-le.pdf");
  await expect(analyze(page)).toBeEnabled();
  await page.getByRole("button", { name: "Tiếp tục", exact: true }).click();
  await expect(
    page.getByRole("heading", { name: "Thông tin cơ bản", exact: true }),
  ).toBeVisible();
  await expect(result(page)).toHaveCount(0);
});

test("pending results cannot follow a replacement CV or another job", async ({
  page,
}) => {
  await page.clock.install();
  await analyze(page).click();
  await upload(page, "cv-thay-the.pdf");
  await page.clock.runFor(3000);
  await expect(result(page)).toHaveCount(0);
  await expect(analyze(page)).toBeEnabled();

  await analyze(page).click();
  await page.clock.runFor(3000);
  await expect(result(page)).toBeVisible();
  await page.evaluate(() => {
    window.history.pushState(null, "", "/jobs/apply?id=j2");
  });
  await expect(
    page.getByRole("heading", {
      name: "Ứng tuyển UI/UX Designer",
      exact: true,
    }),
  ).toBeVisible();
  await expect(result(page)).toHaveCount(0);
  await expect(analyze(page)).toBeEnabled();
});
