import { expect, test, type Page } from "@playwright/test";
import { approveCompanyFixture } from "./helpers/company";
import { fillTestCredentials } from "./helpers/login";

async function signIn(page: Page, role: "Doanh nghiệp" | "Quản trị viên") {
  await page.goto(role === "Quản trị viên" ? "/admin" : "/login?role=company");
  await fillTestCredentials(page, role);
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
}

async function accounts(page: Page) {
  return page.evaluate(() => {
    const data = JSON.parse(localStorage.getItem("aresa.frontend.v1")!);
    return { accounts: data.accounts, companyAdmins: data.company.admins };
  });
}

test("company navigation has no delegated account controls and the old team URL is read-only", async ({
  page,
}) => {
  await signIn(page, "Doanh nghiệp");
  await approveCompanyFixture(page);
  const before = await accounts(page);
  await expect(page.locator('a[href="/company/team"]')).toHaveCount(0);
  await page.getByRole("button", { name: "Mở menu tài khoản" }).click();
  await expect(page.locator('a[href="/company/team"]')).toHaveCount(0);
  await page.goto("/company/team");
  await expect(
    page.getByRole("heading", { name: "Tài khoản doanh nghiệp", exact: true }),
  ).toBeVisible();
  await expect(page.getByRole("main")).toContainText("company@aresa.demo");
  await expect(page.getByRole("main")).toContainText(
    "Doanh nghiệp sử dụng duy nhất tài khoản đã tạo khi đăng ký.",
  );
  await expect(page.getByRole("main").locator("form")).toHaveCount(0);
  await expect(
    page.getByRole("button", {
      name: /Mời quản trị viên|Lưu lời mời|Gỡ quyền|Thêm tài khoản/,
    }),
  ).toHaveCount(0);
  expect(await accounts(page)).toEqual(before);
});

test("admin account management has no create or invite administrator action", async ({
  page,
}) => {
  await signIn(page, "Quản trị viên");
  const before = await accounts(page);
  for (const path of [
    "/admin",
    "/admin/accounts",
    "/admin/accounts/detail?id=acc3",
  ]) {
    await page.goto(path);
    await expect(
      page.getByRole("button", {
        name: /Tạo tài khoản|Thêm tài khoản|Thêm quản trị viên|Mời quản trị viên/,
      }),
    ).toHaveCount(0);
    await expect(
      page.getByRole("link", {
        name: /Đăng ký admin|Tạo quản trị viên|Thêm quản trị viên/,
      }),
    ).toHaveCount(0);
  }
  expect(await accounts(page)).toEqual(before);
});
