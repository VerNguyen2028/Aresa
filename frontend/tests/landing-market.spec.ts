import { test, expect } from "@playwright/test";

test("market charts switch groups and support keyboard exploration without guest writes", async ({
  page,
}) => {
  await page.goto("/");
  const market = page.locator("#job-market");
  await expect(
    market.getByText("Dữ liệu minh hoạ", { exact: true }),
  ).toBeVisible();
  await expect(market.locator(".market-stat")).toHaveCount(3);
  await expect(market.locator(".market-heading time")).toHaveText(
    /\d{2}\/\d{2}\/\d{4}/,
  );
  const filter = market.getByRole("combobox", {
    name: "Thống kê nhu cầu tuyển dụng theo",
  });
  await expect(market.locator(".market-chart-legend")).toContainText(
    "Công nghệ thông tin",
  );
  await filter.selectOption("location");
  await expect(market.locator(".market-chart-legend")).toContainText(
    "TP. Hồ Chí Minh",
  );
  await expect(market.locator(".market-chart-legend")).not.toContainText(
    "Công nghệ thông tin",
  );
  await filter.selectOption("industry");
  await expect(market.locator(".market-chart-legend")).toContainText(
    "Công nghệ thông tin",
  );

  const chart = market.locator(".market-line-chart > svg");
  const summary = market.locator(".market-trend-summary");
  const latest = await summary.textContent();
  await chart.focus();
  await page.keyboard.press("Home");
  await expect(summary).not.toHaveText(latest!);
  const first = await summary.textContent();
  await page.keyboard.press("ArrowLeft");
  await expect(summary).toHaveText(first!);
  await page.keyboard.press("End");
  await expect(summary).toHaveText(latest!);
  await page.keyboard.press("ArrowRight");
  await expect(summary).toHaveText(latest!);
  expect(
    await market.locator(".market-line-stroke").getAttribute("d"),
  ).not.toMatch(/NaN|Infinity/);
  expect(
    await page.evaluate(() => localStorage.getItem("aresa.frontend.v1")),
  ).toBeNull();
});

test("latest market jobs preserve the requested job when asking guests to log in", async ({
  page,
}) => {
  await page.goto("/");
  const link = page.locator("#job-market .market-latest-job").first();
  await expect(link).toBeVisible();
  const href = new URL(
    (await link.getAttribute("href"))!,
    "http://127.0.0.1:3000",
  );
  const destination = href.searchParams.get("next");
  expect(destination).toMatch(/^\/jobs\/detail\?id=.+/);
  await link.click();
  await expect.poll(() => new URL(page.url()).pathname).toBe("/login");
  expect(new URL(page.url()).searchParams.get("next")).toBe(destination);
});

test("market panel fits desktop, tablet and phone widths and respects reduced motion", async ({
  page,
}) => {
  for (const width of [1440, 1024, 768, 390, 360]) {
    await page.setViewportSize({ width, height: 900 });
    await page.goto("/");
    const market = page.locator("#job-market");
    await expect(market).toBeVisible();
    await expect(market.locator(".market-stat")).toHaveCount(3);
    await expect(market.locator(".market-chart-card")).toHaveCount(2);
    expect(
      await page.evaluate(() => document.documentElement.scrollWidth),
    ).toBeLessThanOrEqual(width + 1);
    expect(
      await market.evaluate(
        (element) => element.scrollWidth - element.clientWidth,
      ),
    ).toBeLessThanOrEqual(1);
  }
  await page.emulateMedia({ reducedMotion: "reduce" });
  await expect
    .poll(() =>
      page
        .locator(".market-robot-float")
        .evaluate((element) => getComputedStyle(element).animationName),
    )
    .toBe("none");
});
