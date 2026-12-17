import { expect, type Page } from "@playwright/test";
import { test } from "./helpers/api-browser-session";
import {
  fillVerificationInfo,
  verificationInfo,
  expectVerificationDetails,
} from "./helpers/verification";

test.skip(
  process.env.ARESA_API_TESTS !== "1",
  "Requires the web server in NEXT_PUBLIC_DATA_SOURCE=api mode.",
);

const companyId = "10000000-0000-4000-8000-000000000001";
const userId = "20000000-0000-4000-8000-000000000001";
const fileId = "30000000-0000-4000-8000-000000000001";
const company = {
  companyId,
  slug: "cong-ty-ket-noi",
  name: "Công ty Kết Nối",
  description: "Phát triển sản phẩm nghề nghiệp.",
  industry: "Phần mềm",
  location: "Đà Nẵng",
  logoFileId: null,
  coverFileId: null,
  website: "https://aresa.vn",
  followEnabled: true,
  messagingEnabled: true,
  status: "UNVERIFIED",
  verified: false,
  canRecruit: false,
  createdAt: "2026-11-01T10:00:00Z",
  updatedAt: "2026-11-01T10:00:00Z",
};
const management = {
  company,
  accountId: companyId,
  contactEmail: "contact@aresa.vn",
  contactPhone: "0901234567",
  createdByUserId: userId,
  version: 7,
  verifiedAt: null,
  deactivatedAt: null,
  deactivationReason: null,
};
const verification = {
  companyId,
  requestedByUserId: userId,
  idempotencyKey: "request-1",
  businessInfo: {
    ...verificationInfo,
    taxId: "1234567890",
    legalName: company.name,
  },
  evidence: [{ fileId }],
  status: "PENDING",
  reviewedByUserId: null,
  reviewedAt: null,
  decisionReason: null,
  version: 4,
  submittedAt: "2026-11-02T10:00:00Z",
};
const pageOf = <T>(items: T[]) => ({
  items,
  total: items.length,
  page: 0,
  size: 20,
  totalPages: items.length ? 1 : 0,
});

async function session(page: Page, role: "member" | "company" | "admin") {
  await page.route("**/api/auth/backend", (route) =>
    route.fulfill({
      json: {
        user: {
          id: userId,
          name: "Người dùng kiểm thử",
          email: "test@aresa.vn",
          roles: [role],
        },
      },
    }),
  );
}

test("ORG public company list opens the real UUID instead of a seeded company", async ({
  page,
}) => {
  await session(page, "member");
  await page.route("**/api/services/org/**", async (route) => {
    const path = new URL(route.request().url()).pathname;
    await route.fulfill({
      json: path.endsWith(`/${companyId}`)
        ? { ...company, status: "VERIFIED", verified: true, canRecruit: true }
        : pageOf([
            {
              ...company,
              status: "VERIFIED",
              verified: true,
              canRecruit: true,
            },
          ]),
    });
  });
  await page.goto("/companies/lumi");
  await expect(
    page.getByRole("heading", { name: "Công ty Kết Nối", exact: true }),
  ).toBeVisible();
  await page
    .getByRole("link", { name: "Xem doanh nghiệp", exact: true })
    .click();
  await expect(page).toHaveURL(new RegExp(`companyId=${companyId}`));
  await expect(
    page.getByText("Phát triển sản phẩm nghề nghiệp.", { exact: true }),
  ).toBeVisible();
  await expect(page.getByText("Lumi Technology", { exact: true })).toHaveCount(
    0,
  );
});

test("ORG profile update sends its version and keeps conflicts visible", async ({
  page,
}) => {
  await session(page, "company");
  let update: Record<string, unknown> | undefined;
  await page.route("**/api/services/org/**", async (route) => {
    const request = route.request();
    if (request.method() === "PUT") {
      expect(new URL(request.url()).pathname).toBe(
        `/api/services/org/companies/${companyId}/manage`,
      );
      update = request.postDataJSON();
      await route.fulfill({
        status: 409,
        json: { detail: "Phiên bản đã thay đổi. Hãy tải lại hồ sơ." },
      });
    } else
      await route.fulfill({
        json: new URL(request.url()).pathname.endsWith("/managed/list")
          ? pageOf([management])
          : management,
      });
  });
  await page.goto(`/company/settings?companyId=${companyId}`);
  await page
    .getByLabel("Tên doanh nghiệp", { exact: true })
    .fill("Công ty Kết Nối Mới");
  await page.getByRole("button", { name: "Lưu thay đổi", exact: true }).click();
  await expect(page.getByRole("main").getByRole("alert")).toContainText(
    "Phiên bản đã thay đổi",
  );
  expect(update).toMatchObject({
    version: 7,
    profile: { name: "Công ty Kết Nối Mới", slug: company.slug },
  });
  expect(update).not.toHaveProperty("status");
  expect(update).not.toHaveProperty("verified");
  await expect(
    page.getByText("Đã lưu thông tin doanh nghiệp.", { exact: true }),
  ).toHaveCount(0);
});

test("ORG verification retries the same request key and never approves itself", async ({
  page,
}) => {
  await session(page, "company");
  const submissions: Record<string, unknown>[] = [];
  let submitted = false;
  await page.route("**/api/services/org/**", async (route) => {
    const request = route.request();
    const path = new URL(request.url()).pathname;
    if (request.method() === "POST") {
      expect(path).toBe(
        `/api/services/org/companies/${companyId}/verification`,
      );
      const raw = request.postDataBuffer();
      if (!raw) throw new Error("Verification submission is missing its multipart body");
      const form = await new Request(request.url(), {
        method: "POST",
        headers: request.headers(),
        body: new Uint8Array(raw),
      }).formData();
      const details = form.get("request");
      const document = form.get("document");
      if (!(details instanceof File) || !(document instanceof File)) throw new Error("Missing verification form part");
      expect(document.name).toBe("registration.pdf");
      expect(await document.text()).toBe("%PDF-1.4\n%%EOF\n");
      submissions.push(JSON.parse(await details.text()));
      if (submissions.length === 1)
        return route.fulfill({
          status: 503,
          json: { detail: "Chưa thể gửi hồ sơ. Hãy thử lại." },
        });
      submitted = true;
      return route.fulfill({ json: verification });
    }
    if (path.endsWith("/verification"))
      return route.fulfill({
        status: submitted ? 200 : 404,
        json: submitted ? verification : { detail: "Chưa có hồ sơ xác minh." },
      });
    const current = submitted
      ? {
          ...management,
          version: 8,
          company: { ...company, status: "PENDING" },
        }
      : management;
    return route.fulfill({
      json: path.endsWith("/managed/list") ? pageOf([current]) : current,
    });
  });
  await page.goto(`/company/verification?companyId=${companyId}`);
  await fillVerificationInfo(page, verification.businessInfo);
  await page.getByLabel("Giấy chứng nhận đăng ký doanh nghiệp", { exact: true }).setInputFiles({
    name: "registration.pdf",
    mimeType: "application/pdf",
    buffer: Buffer.from("%PDF-1.4\n%%EOF\n"),
  });
  await page
    .getByRole("button", { name: "Gửi hồ sơ xác minh", exact: true })
    .click();
  await expect(page.getByRole("main").getByRole("alert")).toContainText(
    "Chưa thể gửi hồ sơ",
  );
  await page
    .getByRole("button", { name: "Gửi hồ sơ xác minh", exact: true })
    .click();
  await expect(
    page.getByRole("button", { name: "Gửi hồ sơ xác minh", exact: true }),
  ).toHaveCount(0);
  expect(submissions).toHaveLength(2);
  expect(submissions[1]).toEqual(submissions[0]);
  expect(submissions[0]).toMatchObject({
    companyVersion: 7,
    businessInfo: verification.businessInfo,
  });
  expect(submissions[0]).not.toHaveProperty("approved");
  await expect(
    page.getByText("Đang chờ xét duyệt", { exact: true }).first(),
  ).toBeVisible();
  await expectVerificationDetails(
    page.locator(".verification-info-details"),
    verification.businessInfo,
  );
});

test("ORG administrator reviews both versions before deciding", async ({
  page,
}) => {
  await session(page, "admin");
  let decision: Record<string, unknown> | undefined;
  await page.route("**/api/services/org/**", async (route) => {
    const request = route.request();
    const path = new URL(request.url()).pathname;
    if (request.method() === "POST") {
      expect(path).toBe(
        `/api/services/org/admin/verifications/${companyId}/decision`,
      );
      decision = request.postDataJSON();
      return route.fulfill({
        json: { ...verification, status: "REJECTED", version: 5 },
      });
    }
    if (path.endsWith("/manage"))
      return route.fulfill({
        json: {
          ...management,
          version: 12,
          company: { ...company, status: "PENDING" },
        },
      });
    if (path.endsWith("/verification"))
      return route.fulfill({ json: verification });
    return route.fulfill({ json: pageOf(decision ? [] : [verification]) });
  });
  await page.goto("/admin/requests");
  await page.getByRole("button", { name: "Xem hồ sơ", exact: true }).click();
  await expect(
    page
      .getByRole("dialog")
      .getByRole("heading", { name: company.name, exact: true }),
  ).toBeVisible();
  const dialog = page.getByRole("dialog");
  await expectVerificationDetails(
    dialog.locator(".verification-info-details"),
    verification.businessInfo,
  );
  await expect(dialog.locator("pre")).toHaveCount(0);
  await expect(dialog).toContainText(fileId);
  const reason = dialog.getByLabel("Lý do từ chối xác minh", { exact: true });
  const reject = dialog.getByRole("button", { name: "Từ chối xác minh", exact: true });
  const confirm = dialog.getByRole("button", { name: "Xác nhận từ chối", exact: true });
  await expect(reason).toBeHidden();
  await reject.click();
  await reason.fill("   ");
  await expect(confirm).toBeDisabled();
  await dialog.getByRole("button", { name: "Hủy", exact: true }).click();
  await expect(reason).toBeHidden();
  await reject.click();
  await expect(reason).toHaveValue("");
  await reason.fill("Cần tài liệu rõ thông tin đăng ký.");
  await confirm.click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  expect(decision).toEqual({
    companyVersion: 12,
    verificationVersion: 4,
    approved: false,
    reason: "Cần tài liệu rõ thông tin đăng ký.",
  });
  await expect(
    page.getByText("Không có hồ sơ trong trạng thái này", { exact: true }),
  ).toBeVisible();
});

test("ORG legacy verification fields stay visibly missing instead of using the current company profile", async ({
  page,
}) => {
  await session(page, "admin");
  const legacy = {
    ...verification,
    businessInfo: { legalName: company.name, taxId: "1234567890" },
  };
  await page.route("**/api/services/org/**", async (route) => {
    const path = new URL(route.request().url()).pathname;
    return route.fulfill({
      json: path.endsWith("/manage")
        ? management
        : path.endsWith("/verification")
          ? legacy
          : pageOf([legacy]),
    });
  });
  await page.goto("/admin/requests");
  await page.getByRole("button", { name: "Xem hồ sơ", exact: true }).click();
  const dialog = page.getByRole("dialog");
  await expectVerificationDetails(
    dialog.locator(".verification-info-details"),
    legacy.businessInfo,
  );
  await expect(dialog.locator("pre")).toHaveCount(0);
  await expect(dialog.locator(".verification-info-details")).not.toContainText(
    management.contactEmail,
  );
});
