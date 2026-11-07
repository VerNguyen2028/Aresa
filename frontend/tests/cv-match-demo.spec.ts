import { test, expect, type Page } from "@playwright/test";
import { fillTestCredentials } from "./helpers/login";

const panel = (page: Page) => page.locator(".cv-match-panel");
const analyze = (page: Page) =>
  panel(page).getByRole("button", { name: "Phân tích CV", exact: true });
const upload = (page: Page, name: string) =>
  page
    .getByLabel("Tải CV ứng tuyển", { exact: true })
    .setInputFiles({
      name,
      mimeType: name.endsWith(".pdf")
        ? "application/pdf"
        : "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
      buffer: Buffer.from("Test upload metadata"),
    });

test.beforeEach(async ({ page }) => {
  await page.goto("/login");
  await fillTestCredentials(page);
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
  await page.goto("/jobs/apply?id=j1");
});

test("CV analysis shows service availability without inventing a score", async ({
  page,
}) => {
  await expect(analyze(page)).toBeDisabled();
  await expect(panel(page).getByRole("status")).toContainText(
    "Dịch vụ phân tích CV chưa được kết nối.",
  );
  await expect(panel(page)).toContainText("React");
  await expect(page.locator(".cv-match-score")).toHaveCount(0);
  await expect(
    page.getByRole("region", { name: "Kết quả phù hợp CV" }),
  ).toHaveCount(0);
});

test("selecting another PDF or DOCX updates the filename without fabricating analysis", async ({
  page,
}) => {
  for (const name of ["cv-moi.pdf", "cv-moi.pdf", "cv-khac.docx"]) {
    await upload(page, name);
    await expect(panel(page).locator(".cv-match-file")).toHaveText(name);
    await expect(
      page.getByText("Đã chọn: " + name, { exact: true }),
    ).toBeVisible();
    await expect(analyze(page)).toBeDisabled();
    await expect(page.locator(".cv-match-score")).toHaveCount(0);
  }
});

test("CV upload validates files and analysis remains optional in the application wizard", async ({
  page,
}) => {
  await page.evaluate(() => {
    const key = "aresa.frontend.v1";
    const data = JSON.parse(localStorage.getItem(key)!);
    data.profile.cv = null;
    localStorage.setItem(key, JSON.stringify(data));
  });
  await page.reload();
  await page
    .getByLabel("Tải CV ứng tuyển", { exact: true })
    .setInputFiles({
      name: "khong-phai-cv.txt",
      mimeType: "text/plain",
      buffer: Buffer.from("unsupported"),
    });
  await expect(
    page.getByRole("alert").filter({ hasText: "Định dạng hỗ trợ" }),
  ).toBeVisible();
  await page.getByRole("button", { name: "Tiếp tục", exact: true }).click();
  await expect(
    page.getByRole("heading", { name: "Chọn CV của bạn" }),
  ).toBeVisible();
  await upload(page, "cv-hop-le.pdf");
  await page.getByRole("button", { name: "Tiếp tục", exact: true }).click();
  await expect(
    page.getByRole("heading", { name: "Thông tin cơ bản" }),
  ).toBeVisible();
  await expect(analyze(page)).toBeDisabled();
});

test("switching jobs updates requirements without carrying a generated CV score", async ({
  page,
}) => {
  await upload(page, "cv-thay-the.pdf");
  await page.evaluate(() =>
    window.history.pushState(null, "", "/jobs/apply?id=j2"),
  );
  await expect(
    page.getByRole("heading", {
      name: "Ứng tuyển UI/UX Designer",
      exact: true,
    }),
  ).toBeVisible();
  await expect(panel(page)).toContainText("Figma");
  await expect(panel(page)).not.toContainText("React");
  await expect(analyze(page)).toBeDisabled();
  await expect(page.locator(".cv-match-score")).toHaveCount(0);
});
