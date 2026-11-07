import { test, expect } from "@playwright/test";
import { initialData } from "../src/lib/seed";

test("market statistics reflect active jobs and show missing history without guest writes", async ({
  page,
}) => {
  await page.goto("/");
  const market = page.locator("#job-market");
  await expect(
    market.getByText("Thống kê từ các tin đang hiển thị", { exact: true }),
  ).toBeVisible();
  await expect(market.locator(".market-stat")).toHaveCount(3);
  await expect(market.locator(".market-heading time")).toHaveText(
    /\d{2}\/\d{2}\/\d{4}/,
  );
  const jobs = initialData.jobs.filter(
    (job) =>
      job.status === "Đang tuyển" &&
      new Date(job.deadline + "T23:59:59") >= new Date(),
  );
  for (const [label, count] of [
    ["Việc làm đang tuyển", jobs.length],
    [
      "Công ty đang tuyển",
      new Set(jobs.map((job) => job.companySlug ?? job.company)).size,
    ],
    ["Địa điểm tuyển dụng", new Set(jobs.map((job) => job.location)).size],
  ] as const) {
    await expect(
      market
        .locator(".market-stat")
        .filter({ hasText: label })
        .locator("strong"),
    ).toHaveText(String(count));
  }
  await expect(
    market.getByText("Chưa có dữ liệu lịch sử theo ngày.", { exact: true }),
  ).toBeVisible();
  await expect(market.locator(".market-line-stroke")).toHaveCount(0);
  const filter = market.getByRole("combobox", {
    name: "Thống kê nhu cầu tuyển dụng theo",
  });
  await expect(filter).toHaveValue("location");
  const locationTotal = (
    await market.locator(".market-chart-legend strong").allTextContents()
  ).reduce((sum, value) => sum + Number(value), 0);
  expect(locationTotal).toBe(jobs.length);
  await filter.selectOption("industry");
  await expect(
    market.getByText("Chưa có dữ liệu phân loại ngành nghề.", { exact: true }),
  ).toBeVisible();
  await expect(market.locator(".market-chart-legend")).toHaveCount(0);
  await filter.selectOption("location");
  await expect(market.locator(".market-chart-legend")).toBeVisible();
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
