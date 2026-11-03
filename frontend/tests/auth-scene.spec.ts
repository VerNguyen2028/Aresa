import { test, expect } from "@playwright/test";

test("career scene renders in WebGL and animates automatically without controls", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1440, height: 1000 });
  const errors: string[] = [];
  page.on("pageerror", (error) => errors.push(error.message));
  await page.goto("/login");
  const scene = page.locator('.auth-career-scene[data-scene="ready"]');
  await expect(scene).toBeVisible({ timeout: 20000 });
  const canvas = scene.locator("canvas");
  await expect(canvas).toBeVisible();
  await expect
    .poll(() =>
      page
        .locator(".auth-scene-canvas")
        .evaluate((element) => getComputedStyle(element).opacity),
    )
    .toBe("1");
  // Motion starts without a hover or click, and rendering is supersampled.
  const automaticFrame = await canvas.screenshot();
  await page.waitForTimeout(350);
  expect((await canvas.screenshot()).equals(automaticFrame)).toBe(false);
  expect(
    await canvas.evaluate(
      (element: HTMLCanvasElement) =>
        element.width / element.getBoundingClientRect().width,
    ),
  ).toBeGreaterThanOrEqual(1.74);
  await expect(scene.getByRole("button")).toHaveCount(0);
  await page.getByRole("button", { name: "Thành viên", exact: true }).click();
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(page).toHaveURL(/\/feed$/);
  await expect(page.locator(".auth-scene-canvas canvas")).toHaveCount(0);
  expect(errors).toEqual([]);
});

test("WebGL fallback leaves the login form usable", async ({ page }) => {
  await page.addInitScript(() => {
    const original = HTMLCanvasElement.prototype.getContext;
    HTMLCanvasElement.prototype.getContext = function (
      this: HTMLCanvasElement,
      type: string,
      ...args: unknown[]
    ) {
      if (type.startsWith("webgl")) return null;
      return original.apply(this, [type, ...args] as Parameters<
        typeof original
      >);
    } as typeof original;
  });
  await page.goto("/login");
  await expect(
    page.locator(
      '.auth-career-scene[data-scene="fallback"] .auth-scene-fallback',
    ),
  ).toBeVisible();
  await expect(page.locator(".auth-career-scene button")).toHaveCount(0);
  await page.getByRole("button", { name: "Doanh nghiệp", exact: true }).click();
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(page).toHaveURL(/\/company\/jobs$/);
});

test("reduced motion has a still scene and compact screens do not allocate a canvas", async ({
  page,
}) => {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/login");
  const canvas = page.locator('.auth-career-scene[data-scene="ready"] canvas');
  await expect(canvas).toBeVisible({ timeout: 20000 });
  const still = await canvas.screenshot();
  await page.waitForTimeout(200);
  expect((await canvas.screenshot()).equals(still)).toBe(true);
  await expect(page.locator(".auth-career-scene button")).toHaveCount(0);
  for (const width of [768, 390]) {
    await page.setViewportSize({ width, height: 844 });
    await expect(page.locator(".auth-scene-canvas canvas")).toHaveCount(0);
    await expect(page.getByRole("textbox", { name: /^Email/ })).toBeVisible();
    expect(
      await page.evaluate(
        () => document.documentElement.scrollWidth <= innerWidth,
      ),
    ).toBe(true);
  }
});
