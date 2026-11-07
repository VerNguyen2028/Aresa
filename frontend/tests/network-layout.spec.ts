import { fillTestCredentials } from "./helpers/login";
import { expect, test } from "@playwright/test";

test.beforeEach(async ({ page }) => {
  await page.goto("/login");
  await fillTestCredentials(page, "Thành viên");
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
});

test("network layout keeps its own overview and preserves navigation on other pages and mobile", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1440, height: 1000 });
  await page.goto("/network");
  await expect(
    page.getByRole("complementary", { name: "Tổng quan mạng lưới" }),
  ).toBeVisible();
  await expect(page.locator(".app-grid > .sidebar")).toBeHidden();
  await expect(
    page.getByRole("link", { name: "Xem hồ sơ Nguyễn Đức Huy" }),
  ).toBeVisible();
  await page.getByRole("button", { name: "Bỏ gợi ý Nguyễn Đức Huy" }).click();
  await expect(
    page.getByRole("button", { name: "Bỏ gợi ý Nguyễn Tuấn Kiệt" }),
  ).toBeFocused();
  await page.getByRole("tab", { name: "Đã kết nối", exact: true }).click();
  await page.getByRole("tab", { name: "Gợi ý cho bạn", exact: true }).click();
  await expect(
    page.getByRole("link", { name: "Xem hồ sơ Nguyễn Đức Huy" }),
  ).toHaveCount(0);
  await expect(
    page.getByRole("link", { name: "Xem hồ sơ Trần Hà Linh" }),
  ).toBeVisible();

  await page.goto("/feed");
  await expect(page.locator(".sidebar-profile")).toBeVisible();
  await expect(page.locator(".side-nav")).toBeVisible();

  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/network/invitations");
  await expect(
    page.getByRole("heading", { name: "Lời mời kết nối", exact: true }),
  ).toBeVisible();
  await expect
    .poll(() =>
      page.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
    )
    .toBe(true);
  await page.getByRole("button", { name: "Mở điều hướng" }).click();
  const drawer = page.locator(".sidebar.mobile-open");
  await expect(drawer).toBeVisible();
  await drawer.getByRole("link", { name: "Bảng tin", exact: true }).click();
  await expect(page).toHaveURL(/\/feed$/);
  await expect(page.locator(".sidebar.mobile-open")).toHaveCount(0);
});

test("network overview opens the right lists and updates after following and sending invitations", async ({
  page,
}) => {
  await page.goto("/network");
  await expect(
    page.getByRole("link", { name: "Lời mời đã gửi: 1", exact: true }),
  ).toBeVisible();
  await expect(
    page.getByRole("link", { name: "Kết nối: 1", exact: true }),
  ).toBeVisible();
  await expect(
    page.getByRole("link", { name: "Đang theo dõi: 1", exact: true }),
  ).toBeVisible();
  await page
    .getByRole("textbox", { name: "Tìm người trong mạng lưới" })
    .fill("Mono Studio");
  await expect(page.locator(".network-person-card")).toHaveCount(1);
  const linh = page
    .locator(".network-person-card")
    .filter({ hasText: "Trần Hà Linh" });
  await linh.getByRole("button", { name: "Theo dõi", exact: true }).click();
  await expect(
    linh.getByRole("button", { name: "Bỏ theo dõi", exact: true }),
  ).toHaveAttribute("aria-pressed", "true");
  await page.getByRole("tab", { name: "Đang theo dõi", exact: true }).click();
  await expect(
    page.getByRole("textbox", { name: "Tìm người trong mạng lưới" }),
  ).toHaveValue("Mono Studio");
  await expect(page.locator(".network-person-card")).toHaveCount(1);
  await page.getByRole("button", { name: "Xóa tìm kiếm", exact: true }).click();
  await page
    .getByRole("link", { name: "Đang theo dõi: 2", exact: true })
    .click();
  await expect(page).toHaveURL(/\/network\?tab=following$/);
  await expect(
    page.getByRole("tab", { name: "Đang theo dõi", exact: true }),
  ).toHaveAttribute("aria-selected", "true");
  await expect(page.locator(".network-person-card")).toHaveCount(2);
  await page.reload();
  await expect(
    page.getByRole("link", { name: "Xem hồ sơ Trần Hà Linh" }),
  ).toBeVisible();

  await page.getByRole("tab", { name: "Gợi ý cho bạn", exact: true }).click();
  await linh.getByRole("button", { name: "+ Kết nối", exact: true }).click();
  await page
    .getByRole("link", { name: "Lời mời đã gửi: 2", exact: true })
    .click();
  await expect(page).toHaveURL(/\/network\/invitations\?tab=sent$/);
  await expect(
    page.getByRole("tab", { name: "Đã gửi", exact: true }),
  ).toHaveAttribute("aria-selected", "true");
  await expect(page.locator(".network-person-card")).toHaveCount(2);
  await expect(
    linh.getByRole("button", { name: "Thu hồi lời mời", exact: true }),
  ).toBeVisible();
  await linh
    .getByRole("button", { name: "Thu hồi lời mời", exact: true })
    .click();
  await expect(
    page.getByRole("link", { name: "Lời mời đã gửi: 1", exact: true }),
  ).toBeVisible();
  await expect(
    page.getByRole("link", { name: "Xem hồ sơ Trần Hà Linh" }),
  ).toHaveCount(0);
});
