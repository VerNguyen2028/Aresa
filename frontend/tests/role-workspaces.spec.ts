import { fillTestCredentials } from "./helpers/login";
import { test, expect, type Page } from "@playwright/test";
import { screens } from "../src/lib/routes";
import type { Role } from "../src/types";
import { approveCompanyFixture } from "./helpers/company";

const roles = [
  { role: "member", label: "Thành viên", home: "/feed" },
  { role: "company", label: "Doanh nghiệp", home: "/company/jobs" },
  { role: "admin", label: "Quản trị viên", home: "/admin" },
] as const;

async function signIn(page: Page, label: string, next?: string) {
  await page.goto(`/login${next ? `?next=${encodeURIComponent(next)}` : ""}`);
  await fillTestCredentials(page, label);
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
}

async function expectOwnLinks(page: Page, role: Role) {
  const hrefs = await page
    .locator(".top-nav a, .sidebar a, #account-menu a")
    .evaluateAll((links) => links.map((link) => link.getAttribute("href")!));
  expect(hrefs.length).toBeGreaterThan(0);
  for (const href of hrefs) {
    const path = new URL(href, "http://127.0.0.1").pathname;
    const screen = screens.find((item) => item.path === path);
    expect(
      screen?.area === role || (role === "member" && path === "/verify-email"),
      `Unexpected ${href} in ${role} navigation`,
    ).toBe(true);
  }
}

for (const { role, label, home } of roles) {
  test(`${role} has its own navigation, account menu and blocked foreign screens`, async ({
    page,
  }) => {
    test.setTimeout(120000);
    await signIn(page, label);
    await expect(page).toHaveURL(new RegExp(`${home}$`));
    const trigger = page.getByRole("button", { name: "Mở menu tài khoản" });
    await trigger.click();
    await expectOwnLinks(page, role);
    if (role !== "member") {
      await expect(
        page.locator(".header-search, .sidebar-profile"),
      ).toHaveCount(0);
      await expect(page.locator("#account-menu")).not.toContainText(
        /CV của tôi|Hồ sơ đã ứng tuyển|Bài đăng và hoạt động|Xem hồ sơ/,
      );
    }
    await page.keyboard.press("Escape");
    await expect(trigger).toBeFocused();
    await page.locator("header .brand").click();
    await expect(page).toHaveURL(new RegExp(`${home}$`));
    const before = await page.evaluate(() =>
      localStorage.getItem("aresa.frontend.v1"),
    );
    for (const screen of screens.filter(
      (item) =>
        ["member", "company", "admin"].includes(item.area) &&
        item.area !== role,
    )) {
      await page.goto(screen.path);
      await expect(
        page.getByRole("heading", { name: "Khu vực cần quyền truy cập" }),
      ).toBeVisible();
      await expect(
        page.locator(
          "main .post-card, main .job-card, main .data-table, main .profile-hero, main .person-card, main .chat",
        ),
      ).toHaveCount(0);
      await expectOwnLinks(page, role);
    }
    expect(
      await page.evaluate(() => localStorage.getItem("aresa.frontend.v1")),
    ).toBe(before);
    await page
      .getByRole("link", { name: "Về khu vực của bạn", exact: true })
      .click();
    await expect(page).toHaveURL(new RegExp(`${home}$`));
    await page.setViewportSize({ width: 390, height: 844 });
    const mobile = page.getByRole("button", { name: "Mở điều hướng" });
    await mobile.click();
    await expect(mobile).toHaveAttribute("aria-expanded", "true");
    await expect(page.locator(".sidebar.mobile-open")).toBeVisible();
    await expectOwnLinks(page, role);
    expect(
      await page.evaluate(
        () => document.documentElement.scrollWidth <= innerWidth,
      ),
    ).toBe(true);
  });
}

test("login preserves matching destinations and ignores another role's destination", async ({
  browser,
}) => {
  for (const account of roles) {
    for (const requested of roles) {
      const context = await browser.newContext();
      const page = await context.newPage();
      await signIn(page, account.label, requested.home);
      await expect(page).toHaveURL(
        new RegExp(
          `${account.role === requested.role ? requested.home : account.home}$`,
        ),
      );
      await context.close();
    }
  }
});

test("company preview keeps management actions and candidate inbox isolated", async ({
  page,
}) => {
  await signIn(page, "Doanh nghiệp");
  await approveCompanyFixture(page);
  await page.goto("/company/settings");
  await page.getByRole("link", { name: "Xem trang", exact: true }).click();
  await expect(page).toHaveURL(/\/company\/preview$/);
  await expect(
    page.getByRole("heading", { name: "Xem trước trang doanh nghiệp" }),
  ).toBeVisible();
  await expect(page.getByRole("button", { name: /Theo dõi/ })).toHaveCount(0);
  await page.getByRole("tab", { name: "Việc làm", exact: true }).click();
  await expect(
    page.getByRole("link", { name: "Xem ứng viên", exact: true }).first(),
  ).toBeVisible();
  await expect(
    page.locator('main a[href^="/jobs/"], main a[href^="/cv"], main .job-card'),
  ).toHaveCount(0);
  await page.goto("/company/inbox");
  await expect(
    page.getByRole("heading", { name: "Hộp thư doanh nghiệp" }),
  ).toBeVisible();
  const businessNames = await page.evaluate(() =>
    JSON.parse(localStorage.getItem("aresa.frontend.v1")!)
      .conversations.filter((item: { business: boolean }) => item.business)
      .map((item: { name: string }) => item.name),
  );
  const names = await page.locator(".thread-item strong").allTextContents();
  expect(names.every((name) => businessNames.includes(name))).toBe(true);
});
