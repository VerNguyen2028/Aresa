import { test, expect, type Page } from "@playwright/test";
import { mkdir } from "node:fs/promises";

async function credentials(page: Page, account = "admin") {
  await page.getByRole("textbox", { name: /^Email/ }).fill(`${account}@aresa.demo`);
  await page.getByLabel("Mật khẩu", { exact: true }).fill("Aresa123!");
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
}

async function session(page: Page) {
  return page.evaluate(() => JSON.parse(localStorage.getItem("aresa.frontend.v1") || "null")?.session ?? null);
}

test("admin entry is separate from registration and redirects private admin URLs before rendering them", async ({ page }) => {
  await page.addInitScript(() => {
    const state = window as Window & { privateMounted?: boolean };
    state.privateMounted = false;
    new MutationObserver(() => {
      if (document.querySelector(".app-grid,.workspace-topbar,.data-table")) state.privateMounted = true;
    }).observe(document, { childList: true, subtree: true });
  });
  for (const route of ["/admin", "/admin/accounts", "/admin/requests/detail?id=req1"]) {
    await page.goto(route);
    await expect(page.getByRole("heading", { name: "Đăng nhập quản trị", exact: true })).toBeVisible();
    expect(new URL(page.url()).pathname).toBe("/admin");
    if (route !== "/admin") expect(new URL(page.url()).searchParams.get("next")).toBe(route);
    await expect(page.getByRole("radio")).toHaveCount(0);
    await expect(page.getByRole("link", { name: /Đăng ký/ })).toHaveCount(0);
    await expect(page.getByRole("button", { name: /Google/ })).toHaveCount(0);
    expect(await page.evaluate(() => (window as Window & { privateMounted?: boolean }).privateMounted)).toBe(false);
    expect(await session(page)).toBeNull();
  }
  await mkdir(".taste-skill/bluebird-auth", { recursive: true });
  for (const width of [1440, 390]) {
    await page.setViewportSize({ width, height: 1000 });
    await page.screenshot({ path: `.taste-skill/bluebird-auth/${width}-admin-login.png`, fullPage: true });
  }
});

test("admin account signs in through admin entry, resumes an admin destination and logs out to that entry", async ({ page }) => {
  await page.goto("/admin/accounts");
  await expect(page.getByRole("heading", { name: "Đăng nhập quản trị" })).toBeVisible();
  await credentials(page);
  await expect(page).toHaveURL(/\/admin\/accounts$/);
  await expect(page.getByRole("heading", { name: "Quản lý tài khoản", exact: true })).toBeVisible();
  expect(await session(page)).toMatchObject({ role: "admin", email: "admin@aresa.demo" });
  await page.getByRole("button", { name: "Mở menu tài khoản" }).click();
  await page.getByRole("button", { name: "Đăng xuất", exact: true }).click();
  await expect(page).toHaveURL(/\/admin$/);
  await expect(page.getByRole("heading", { name: "Đăng nhập quản trị" })).toBeVisible();
  expect(await session(page)).toBeNull();
});

test("member and company accounts cannot enter admin and admin accounts use the dedicated entry", async ({ page }) => {
  for (const account of ["member", "company"]) {
    await page.goto("/admin");
    await credentials(page, account);
    await expect(page.locator(".toast-error")).toContainText("không có quyền quản trị");
    expect(await session(page)).toBeNull();
    await expect(page.getByRole("heading", { name: "Đăng nhập quản trị" })).toBeVisible();
  }
  await page.goto("/login");
  await credentials(page);
  await expect(page.locator(".toast-error")).toContainText("tại /admin");
  await expect(page).toHaveURL(/\/login$/);
  expect(await session(page)).toBeNull();
});

test("admin login ignores external and other-role destinations", async ({ browser }) => {
  for (const next of ["https://untrusted.example/phishing", "//untrusted.example/path", "/feed"]) {
    const context = await browser.newContext();
    const page = await context.newPage();
    await page.goto(`/admin?next=${encodeURIComponent(next)}`);
    await credentials(page);
    await expect(page).toHaveURL(/\/admin$/);
    await expect(page.getByRole("button", { name: "Mở menu tài khoản" })).toBeVisible();
    expect(await session(page)).toMatchObject({ role: "admin" });
    await context.close();
  }
});
