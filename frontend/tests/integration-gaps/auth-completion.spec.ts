import { test, expect, type Page } from "@playwright/test";

const email = "member@aresa.demo";
const originalPassword = "Aresa123!";

async function login(page: Page, password = originalPassword) {
  await page.goto("/login");
  await page.getByRole("textbox", { name: /^Email/ }).fill(email);
  await page.getByLabel(/^Mật khẩu/).fill(password);
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
}

async function logoutIfSignedIn(page: Page) {
  await page.goto("/feed");
  const menu = page.getByRole("button", {
    name: "Mở menu tài khoản",
    exact: true,
  });
  await expect(menu.or(page.locator(".landing-page, .bluebird-auth"))).toBeVisible({
    timeout: 5000,
  });
  if (await menu.isVisible()) {
    await menu.click();
    await page.getByRole("button", { name: "Đăng xuất", exact: true }).click();
  }
}

async function saveResetPassword(page: Page, password: string) {
  await page.getByLabel(/^Mật khẩu/).fill(password);
  await page.getByLabel("Nhập lại mật khẩu").fill(password);
  await page.getByRole("button", { name: /^Lưu mật khẩu/ }).click();
  await page.getByRole("link", { name: "Về đăng nhập", exact: true }).click();
}

test("password change updates credentials and rejects the old password", async ({
  page,
}) => {
  test.setTimeout(30000);
  const changedPassword = "ChangedPassword2026!";
  await login(page);
  await expect(page).toHaveURL(/\/feed$/, { timeout: 5000 });
  await page.goto("/settings");
  await page
    .getByRole("link", { name: "Xem luồng đổi mật khẩu", exact: true })
    .click();
  await saveResetPassword(page, changedPassword);
  await logoutIfSignedIn(page);

  await login(page, originalPassword);
  await expect
    .soft(
      page
        .getByRole("alert")
        .filter({ hasText: /Email hoặc mật khẩu chưa đúng/ }),
      "Mật khẩu cũ phải bị từ chối sau khi đổi mật khẩu",
    )
    .toBeVisible({ timeout: 5000 });

  await logoutIfSignedIn(page);
  await login(page, changedPassword);
  await expect(page, "Mật khẩu mới phải đăng nhập được sau khi đổi").toHaveURL(
    /\/feed$/,
    { timeout: 5000 },
  );
});

test("password reset updates credentials for the requested account", async ({
  page,
}) => {
  test.setTimeout(30000);
  const resetPassword = "ResetPassword2026!";
  await page.goto("/forgot-password");
  await page.getByRole("textbox", { name: /^Email/ }).fill(email);
  await page.getByRole("button", { name: "Tiếp tục", exact: true }).click();
  await page
    .getByRole("link", { name: "Đặt lại mật khẩu", exact: true })
    .click();
  await saveResetPassword(page, resetPassword);

  await login(page, resetPassword);
  await expect
    .soft(
      page,
      "Hoàn tất luồng khôi phục phải đăng nhập được bằng mật khẩu mới",
    )
    .toHaveURL(/\/feed$/, { timeout: 5000 });

  await logoutIfSignedIn(page);
  await login(page, originalPassword);
  await expect(
    page
      .getByRole("alert")
      .filter({ hasText: /Email hoặc mật khẩu chưa đúng/ }),
    "Mật khẩu cũ phải hết hiệu lực sau khi khôi phục",
  ).toBeVisible({ timeout: 5000 });
});

test("application session survives a new browser context with cookies only", async ({
  page,
  context,
  browser,
}) => {
  test.setTimeout(30000);
  await login(page);
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản", exact: true }),
  ).toBeVisible({ timeout: 5000 });

  const restoredContext = await browser.newContext();
  try {
    await restoredContext.addCookies(await context.cookies());
    expect((await restoredContext.storageState()).origins).toEqual([]);
    const restoredPage = await restoredContext.newPage();
    await restoredPage.goto("/feed");
    await expect(
      restoredPage.getByRole("button", {
        name: "Mở menu tài khoản",
        exact: true,
      }),
      "Phiên ứng dụng phải khôi phục bằng cookie, không sao chép localStorage",
    ).toBeVisible({ timeout: 5000 });
    await expect(restoredPage).toHaveURL(/\/feed$/, { timeout: 5000 });
  } finally {
    await restoredContext.close();
  }
});
