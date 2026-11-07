import { fillTestCredentials } from "./helpers/login";
import { test, expect } from "@playwright/test";
import { mkdir } from "node:fs/promises";

test("Bluebird visual is loaded beside the Aresa login form and sign-in still works", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1440, height: 1000 });
  const errors: string[] = [];
  page.on("pageerror", (error) => errors.push(error.message));
  await page.goto("/login");
  const visual = page.locator(".bluebird-visual");
  const image = visual.locator("img");
  await expect(image).toBeVisible();
  await expect(image).toHaveAttribute("src", "/auth/bluebird-auth-visual.jpg");
  await expect
    .poll(() =>
      image.evaluate((element: HTMLImageElement) => element.naturalWidth),
    )
    .toBeGreaterThan(0);
  const form = page.locator(".bluebird-form-panel");
  const visualBox = await visual.boundingBox();
  const formBox = await form.boundingBox();
  expect(visualBox).not.toBeNull();
  expect(formBox).not.toBeNull();
  expect(visualBox!.x + visualBox!.width).toBeLessThanOrEqual(formBox!.x + 1);
  await expect(page.locator(".auth-career-scene canvas")).toHaveCount(0);
  await fillTestCredentials(page, "Thành viên");
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(page).toHaveURL(/\/feed$/);
  expect(errors).toEqual([]);
});

test("account choice carries across login and registration without granting a role", async ({
  page,
}) => {
  await page.goto("/login");
  const business = page.getByRole("radio", { name: "Doanh nghiệp", exact: true });
  await business.check();
  await expect(business).toBeChecked();
  await page.getByRole("link", { name: "Đăng ký", exact: true }).click();
  await expect(page).toHaveURL(/\/register\?role=company$/);
  await expect(business).toBeChecked();
  await expect(page.getByLabel("Tên doanh nghiệp")).toBeVisible();
  await page.getByRole("navigation", { name: "Đăng nhập hoặc đăng ký" })
    .getByRole("link", { name: "Đăng nhập", exact: true }).click();
  await expect(page).toHaveURL(/\/login\?role=company$/);
  await expect(business).toBeChecked();
  await fillTestCredentials(page, "Thành viên");
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(page).toHaveURL(/\/feed$/);
});

test("switching to personal registration drops an employer-only return destination", async ({ page }) => {
  await page.goto("/login?next=%2Fcompany%2Fjobs");
  await expect(page.getByRole("radio", { name: "Doanh nghiệp", exact: true })).toBeChecked();
  await page.getByRole("radio", { name: "Ứng viên", exact: true }).check();
  await page.getByRole("navigation", { name: "Đăng nhập hoặc đăng ký" })
    .getByRole("link", { name: "Đăng ký", exact: true }).click();
  await expect(page).toHaveURL(/\/register$/);
  await expect(page.getByRole("radio", { name: "Ứng viên", exact: true })).toBeChecked();
  await expect(page.getByLabel("Tên doanh nghiệp")).toHaveCount(0);
});

test("password visibility controls preserve the password and confirmation values", async ({
  page,
}) => {
  await page.goto("/register");
  const password = page.getByLabel("Mật khẩu", { exact: true });
  const confirmation = page.getByLabel("Nhập lại mật khẩu", { exact: true });
  await password.fill("Aresa123!");
  await confirmation.fill("Aresa123!");
  await expect(password).toHaveAttribute("type", "password");
  await page.getByRole("button", { name: "Hiện mật khẩu", exact: true }).click();
  await expect(password).toHaveAttribute("type", "text");
  await expect(password).toHaveValue("Aresa123!");
  await expect(confirmation).toHaveAttribute("type", "password");
  await page
    .getByRole("button", { name: "Hiện mật khẩu xác nhận", exact: true })
    .click();
  await expect(confirmation).toHaveAttribute("type", "text");
  await expect(confirmation).toHaveValue("Aresa123!");
  await page.getByRole("button", { name: "Ẩn mật khẩu", exact: true }).click();
  await expect(password).toHaveAttribute("type", "password");
});

test("personal and business forms fit desktop, tablet and phone without horizontal scrolling", async ({
  page,
}) => {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await mkdir(".taste-skill/bluebird-auth", { recursive: true });
  for (const width of [1440, 768, 390]) {
    await page.setViewportSize({ width, height: 1000 });
    for (const path of ["/login", "/register"]) {
      for (const suffix of ["", "?role=company"]) {
        await page.goto(`${path}${suffix}`);
        await expect(page.getByRole("textbox", { name: /^Email/ })).toBeVisible();
        await expect(
          page.getByRole("radio", { name: "Doanh nghiệp", exact: true }),
        ).toBeVisible();
        await expect(page.locator(".auth-career-scene canvas")).toHaveCount(0);
        expect(
          await page.evaluate(
            () => document.documentElement.scrollWidth <= innerWidth,
          ),
          `${path}${suffix} at ${width}px`,
        ).toBe(true);
        await page.evaluate(() => document.fonts.ready);
        await page.screenshot({ path: `.taste-skill/bluebird-auth/${width}-${path.slice(1)}${suffix ? "-company" : "-personal"}.png`, fullPage: true });
      }
    }
  }
});
