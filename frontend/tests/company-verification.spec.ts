import { fillTestCredentials } from "./helpers/login";
import { expect, test, type Page } from "@playwright/test";
import type { DemoData } from "../src/types";
import {
  fillVerificationInfo,
  verificationInfo,
  expectVerificationDetails,
} from "./helpers/verification";

const storageKey = "aresa.frontend.v1";

async function login(page: Page, role: "Doanh nghiệp" | "Quản trị viên") {
  const menu = page.getByRole("button", { name: "Mở menu tài khoản" });
  if (await menu.isVisible()) {
    await menu.click();
    await page.getByRole("button", { name: "Đăng xuất", exact: true }).click();
    await expect(menu).toHaveCount(0);
  }
  await page.goto("/login");
  await fillTestCredentials(page, role);
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
}

async function savedData(page: Page): Promise<DemoData> {
  return page.evaluate(
    (key) => JSON.parse(localStorage.getItem(key)!),
    storageKey,
  );
}

async function reviewRequest(
  page: Page,
  id: string,
  decision: "Phê duyệt yêu cầu" | "Từ chối",
  reason: string,
) {
  await page.goto(`/admin/requests/detail?id=${encodeURIComponent(id)}`);
  await page.getByRole("button", { name: decision, exact: true }).click();
  const dialog = page.getByRole("dialog", { name: "Xác nhận xử lý" });
  await dialog.getByLabel("Lý do xử lý").fill(reason);
  await dialog.getByRole("button", { name: "Xác nhận", exact: true }).click();
  await expect(dialog).toHaveCount(0);
}

async function fillVerification(page: Page, filename: string) {
  await fillVerificationInfo(page);
  await page.getByLabel("Giấy đăng ký doanh nghiệp").setInputFiles({
    name: filename,
    mimeType: "application/pdf",
    buffer: Buffer.from("%PDF-1.4\n%%EOF\n"),
  });
}

test("pending employers can complete their profile but private tools unlock only after admin approval", async ({
  page,
}) => {
  test.setTimeout(90000);
  await login(page, "Doanh nghiệp");
  await expect(
    page.getByLabel("Chờ xét duyệt", { exact: true }).first(),
  ).toBeVisible();
  const before = await savedData(page);

  for (const route of [
    "/company/jobs/new",
    "/company/posts/new",
    "/company/candidates",
    "/company/candidates/detail?id=a3",
    "/company/inbox",
    "/company/team",
    "/company/chatbot",
  ]) {
    await page.goto(route);
    await expect(
      page.getByRole("heading", {
        name: "Doanh nghiệp đang chờ duyệt",
        exact: true,
      }),
    ).toBeVisible();
    await expect(
      page.locator(
        "main form, main .data-table, main .post-card, main .thread-item, main .chat",
      ),
    ).toHaveCount(0);
    await expect(
      page.getByRole("link", { name: /xác minh/i }).first(),
    ).toBeVisible();
  }
  const gated = await savedData(page);
  expect(gated.jobs).toEqual(before.jobs);
  expect(gated.posts).toEqual(before.posts);
  expect(gated.applications).toEqual(before.applications);
  expect(gated.conversations).toEqual(before.conversations);

  await page.goto("/company/settings");
  await expect(page.getByLabel("Tên doanh nghiệp")).toBeVisible();
  await page.getByLabel(/^Địa chỉ/).fill("Hải Châu, Đà Nẵng");
  await page.getByRole("button", { name: "Lưu thay đổi", exact: true }).click();
  await expect
    .poll(async () => (await savedData(page)).company.location)
    .toBe("Hải Châu, Đà Nẵng");
  expect((await savedData(page)).company.verified).toBe(false);
  await page.goto("/company/preview");
  await expect(
    page.getByRole("heading", {
      name: "Xem trước trang doanh nghiệp",
      exact: true,
    }),
  ).toBeVisible();
  await page.goto("/company/verification");
  await expect(
    page.getByRole("heading", { name: "Xác minh doanh nghiệp", exact: true }),
  ).toBeVisible();
  await expect(page.getByLabel("Mã số thuế")).toHaveCount(0);

  await login(page, "Quản trị viên");
  await reviewRequest(
    page,
    "req1",
    "Phê duyệt yêu cầu",
    "Đã kiểm tra đầy đủ thông tin doanh nghiệp.",
  );
  expect((await savedData(page)).company.verified).toBe(true);
  await login(page, "Doanh nghiệp");
  await expect(
    page.getByLabel("Đã duyệt xác minh", { exact: true }).first(),
  ).toBeVisible();
  await expect(
    page.getByRole("heading", { name: "Tin tuyển dụng", exact: true }),
  ).toBeVisible();
  await page.goto("/company/posts/new");
  await expect(page.getByLabel("Nội dung bài viết")).toBeVisible();
  await page.reload();
  await expect(page.getByLabel("Nội dung bài viết")).toBeVisible();
});

test("an unsubmitted employer submits one verification request and cannot duplicate a pending request", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await login(page, "Doanh nghiệp");
  await page.evaluate((key) => {
    const data = JSON.parse(localStorage.getItem(key)!);
    data.requests = data.requests.filter(
      (request: { id: string }) => request.id !== "req1",
    );
    data.company.verified = false;
    localStorage.setItem(key, JSON.stringify(data));
  }, storageKey);
  await page.goto("/company/verification");
  await expect(
    page.getByLabel("Chưa gửi xác minh", { exact: true }).first(),
  ).toBeVisible();
  await fillVerification(page, "dang-ky-doanh-nghiep.pdf");
  await page
    .getByRole("button", { name: "Gửi yêu cầu xác minh", exact: true })
    .click();
  await expect(
    page.getByLabel("Chờ xét duyệt", { exact: true }).first(),
  ).toBeVisible();
  await expect(page.getByLabel("Mã số thuế")).toHaveCount(0);
  const pending = (await savedData(page)).requests.filter(
    (request) =>
      request.kind === "Xác minh" && request.company === "Lumi Technology",
  );
  expect(pending).toHaveLength(1);
  expect(pending[0]).toMatchObject({
    tax: "0401234567",
    evidence: "dang-ky-doanh-nghiep.pdf",
    status: "Chờ xét duyệt",
  });
  await page.reload();
  expect(
    (await savedData(page)).requests.filter(
      (request) =>
        request.kind === "Xác minh" && request.company === "Lumi Technology",
    ),
  ).toHaveLength(1);
  await expect(page.getByRole("button", { name: /Gửi.*yêu cầu/ })).toHaveCount(
    0,
  );
  await expect
    .poll(() =>
      page.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
    )
    .toBe(true);
});

test("a rejected employer sees the reason and a resubmission stays locked until the new request is approved", async ({
  page,
}) => {
  test.setTimeout(90000);
  const reason =
    "Giấy đăng ký chưa rõ mã số thuế. Vui lòng bổ sung bản đầy đủ.";
  await login(page, "Quản trị viên");
  await reviewRequest(page, "req1", "Từ chối", reason);
  await login(page, "Doanh nghiệp");
  await page.goto("/company/verification");
  await expect(
    page.getByLabel("Chưa được duyệt", { exact: true }).first(),
  ).toBeVisible();
  await expect(page.getByText(reason, { exact: false }).first()).toBeVisible();
  await fillVerification(page, "dang-ky-bo-sung.pdf");
  await page
    .getByRole("button", { name: "Gửi lại yêu cầu", exact: true })
    .click();
  await expect(
    page.getByLabel("Chờ xét duyệt", { exact: true }).first(),
  ).toBeVisible();
  const stored = await savedData(page);
  const latest = stored.requests.find(
    (request) =>
      request.kind === "Xác minh" && request.company === stored.company.name,
  )!;
  expect(latest.id).not.toBe("req1");
  expect(latest.status).toBe("Chờ xét duyệt");
  expect(
    stored.requests.find((request) => request.id === "req1"),
  ).toMatchObject({ status: "Đã từ chối", reason });

  // A stale verified flag or an older approval must not override the latest request.
  await page.evaluate((key) => {
    const data = JSON.parse(localStorage.getItem(key)!);
    data.company.verified = true;
    data.requests.find(
      (request: { id: string }) => request.id === "req1",
    ).status = "Đã phê duyệt";
    localStorage.setItem(key, JSON.stringify(data));
  }, storageKey);
  await page.goto("/company/jobs/new");
  await expect(
    page.getByRole("heading", {
      name: "Doanh nghiệp đang chờ duyệt",
      exact: true,
    }),
  ).toBeVisible();
  await expect(page.getByLabel("Chức danh tuyển dụng")).toHaveCount(0);
  expect((await savedData(page)).company.verified).toBe(false);
  await login(page, "Quản trị viên");
  await reviewRequest(
    page,
    latest.id,
    "Phê duyệt yêu cầu",
    "Đã nhận đủ giấy đăng ký bổ sung.",
  );
  await login(page, "Doanh nghiệp");
  await page.goto("/company/jobs/new");
  await expect(page.getByLabel("Chức danh tuyển dụng")).toBeVisible();
  await expect(
    page.getByLabel("Đã duyệt xác minh", { exact: true }).first(),
  ).toBeVisible();
});

test("submitted verification fields remain a snapshot and the administrator sees the complete legal and contact information", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1440, height: 1000 });
  await login(page, "Doanh nghiệp");
  await page.evaluate((key) => {
    const data = JSON.parse(localStorage.getItem(key)!);
    data.requests = data.requests.filter(
      (request: { id: string }) => request.id !== "req1",
    );
    data.company.verified = false;
    localStorage.setItem(key, JSON.stringify(data));
  }, storageKey);
  await page.goto("/company/verification");
  await fillVerification(page, "giay-dang-ky-day-du.pdf");
  await page.getByLabel("Logo doanh nghiệp", { exact: true }).setInputFiles({
    name: "logo-lumi.png",
    mimeType: "image/png",
    buffer: Buffer.from(
      "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aJZ8AAAAASUVORK5CYII=",
      "base64",
    ),
  });
  for (const width of [1440, 768, 390]) {
    await page.setViewportSize({ width, height: 1000 });
    expect(
      await page.evaluate(
        () => document.documentElement.scrollWidth <= innerWidth,
      ),
    ).toBe(true);
    await page.evaluate(() => window.scrollTo(0, 0));
    await expect.poll(() => page.evaluate(() => window.scrollY)).toBe(0);
    await page.screenshot({
      path: `.taste-skill/verification-fields/${width}-company.png`,
      fullPage: true,
    });
  }
  await page
    .getByRole("button", { name: "Gửi yêu cầu xác minh", exact: true })
    .click();
  await expect(
    page.getByRole("heading", {
      name: "Hồ sơ đang được xét duyệt",
      exact: true,
    }),
  ).toBeVisible();
  const request = (await savedData(page)).requests.find(
    (item) => item.companySlug === "lumi",
  )!;
  expect(request).toMatchObject({
    businessInfo: { ...verificationInfo, logoFileName: "logo-lumi.png" },
    senderEmail: "company@aresa.demo",
    evidence: "giay-dang-ky-day-du.pdf",
  });
  await expectVerificationDetails(
    page.locator(".verification-info-details"),
    verificationInfo,
  );
  await page.goto("/company/settings");
  await page.getByLabel(/^Địa chỉ/).fill("Địa chỉ mới sau ngày gửi hồ sơ");
  await page.getByRole("button", { name: "Lưu thay đổi", exact: true }).click();
  await expect
    .poll(async () => (await savedData(page)).company.location)
    .toBe("Địa chỉ mới sau ngày gửi hồ sơ");
  await login(page, "Quản trị viên");
  await page.goto(`/admin/requests/detail?id=${request.id}`);
  const details = page.locator(".verification-info-details");
  await expectVerificationDetails(details, verificationInfo);
  await expect(
    details
      .getByText("Logo doanh nghiệp", { exact: true })
      .locator("..")
      .locator("dd"),
  ).toHaveText("logo-lumi.png");
  await expect(page.getByRole("main")).toContainText("company@aresa.demo");
  await expect(page.getByRole("main")).toContainText("giay-dang-ky-day-du.pdf");
  await expect(details).not.toContainText("Địa chỉ mới sau ngày gửi hồ sơ");
  for (const width of [1440, 768, 390]) {
    await page.setViewportSize({ width, height: 1000 });
    await expectVerificationDetails(details, verificationInfo);
    expect(
      await page.evaluate(
        () => document.documentElement.scrollWidth <= innerWidth,
      ),
    ).toBe(true);
    await page.evaluate(() => window.scrollTo(0, 0));
    await expect.poll(() => page.evaluate(() => window.scrollY)).toBe(0);
    await page.screenshot({
      path: `.taste-skill/verification-fields/${width}-admin.png`,
      fullPage: true,
    });
  }
});

test("legacy verification requests identify missing fields without copying the current company profile", async ({
  page,
}) => {
  await page.setViewportSize({ width: 768, height: 1000 });
  await login(page, "Quản trị viên");
  const original = (await savedData(page)).requests.find(
    (item) => item.id === "req1",
  )!;
  expect(original.businessInfo).toBeUndefined();
  await page.goto("/admin/requests/detail?id=req1");
  await expectVerificationDetails(page.locator(".verification-info-details"), {
    legalName: original.company,
    taxId: original.tax,
  });
  await expect(
    page
      .locator(".verification-info-details")
      .getByText("Logo doanh nghiệp", { exact: true })
      .locator("..")
      .locator("dd"),
  ).toHaveText("Chưa cung cấp");
  await expect(
    page.getByRole("button", { name: "Phê duyệt yêu cầu", exact: true }),
  ).toBeVisible();
});
