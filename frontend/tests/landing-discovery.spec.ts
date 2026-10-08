import { test, expect, type Page } from "@playwright/test";
import { initialData } from "../src/lib/seed";

const storageKey = "aresa.frontend.v1";
const demoJobs = initialData.jobs.filter((job) => job.status === "Đang tuyển");

async function expectJobs(page: Page, ids: string[]) {
  const cards = page.locator(".landing-job-card");
  await expect(cards).toHaveCount(ids.length);
  for (const id of ids) {
    const job = demoJobs.find((item) => item.id === id)!;
    await expect(
      cards.getByRole("heading", {
        name: job.title.replace(/ · Tin mẫu$/, ""),
        exact: true,
      }),
    ).toHaveCount(1);
  }
}

async function expectGuestStorageUntouched(page: Page) {
  expect(
    await page.evaluate((key) => localStorage.getItem(key), storageKey),
  ).toBeNull();
}

test("landing search combines normalized company or skills with location and supports Enter", async ({
  page,
}) => {
  await page.goto("/");
  await expectJobs(
    page,
    demoJobs.map((job) => job.id),
  );
  const search = page.getByRole("form", { name: "Tìm việc làm demo" });
  const keyword = search.getByRole("textbox", { name: "Từ khóa công việc" });
  const location = search.getByRole("combobox", {
    name: "Địa điểm làm việc",
  });

  await keyword.fill("LÚMI TECHNÓLOGY");
  await location.selectOption("Đà Nẵng");
  // Editing a search draft does not filter until the form is submitted.
  await expectJobs(
    page,
    demoJobs.map((job) => job.id),
  );
  await keyword.press("Enter");
  await expectJobs(page, ["j1", "j4"]);
  expect(new URL(page.url()).pathname).toBe("/");
  expect(new URL(page.url()).hash).toBe("#demo-jobs");

  await keyword.fill("RÉACT");
  await location.selectOption("Hà Nội");
  await search.getByRole("button", { name: "Tìm kiếm", exact: true }).click();
  await expectJobs(page, ["j-mb-demo"]);

  await keyword.fill("POSTGRESQL");
  await search.getByRole("button", { name: "Tìm kiếm", exact: true }).click();
  await expectJobs(page, ["j3"]);
  await expectGuestStorageUntouched(page);
});

test("empty search, reset, categories and location tabs keep filter state coherent", async ({
  page,
}) => {
  await page.goto("/");
  const keyword = page.getByRole("textbox", { name: "Từ khóa công việc" });
  const location = page.getByRole("combobox", { name: "Địa điểm làm việc" });
  const categories = page.locator("#categories");
  const tabs = page.locator(".landing-job-filters");

  await keyword.fill("Công việc chưa có trong dữ liệu demo");
  await keyword.press("Enter");
  await expectJobs(page, []);
  await expect(
    page.getByRole("heading", { name: "Chưa có công việc demo phù hợp" }),
  ).toBeVisible();
  await page.getByRole("button", { name: "Xóa bộ lọc", exact: true }).click();
  await expectJobs(
    page,
    demoJobs.map((job) => job.id),
  );
  await expect(keyword).toHaveValue("");
  await expect(location).toHaveValue("");

  await keyword.fill("Figma");
  await keyword.press("Enter");
  await expectJobs(page, ["j2"]);
  await tabs.getByRole("button", { name: "Hà Nội", exact: true }).click();
  await expectJobs(page, ["j-mb-demo", "j3"]);
  await expect(keyword).toHaveValue("");
  await expect(location).toHaveValue("Hà Nội");

  await categories
    .getByRole("button", { name: "Backend", exact: true })
    .click();
  await expectJobs(page, ["j4"]);
  await expect(
    categories.getByRole("button", { name: "Backend", exact: true }),
  ).toHaveAttribute("aria-pressed", "true");
  await expect(keyword).toHaveValue("");
  await expect(location).toHaveValue("");

  // Location tabs preserve the chosen industry, so Hanoi has no backend demo.
  await tabs.getByRole("button", { name: "Hà Nội", exact: true }).click();
  await expectJobs(page, []);
  await tabs.getByRole("button", { name: "Đà Nẵng", exact: true }).click();
  await expectJobs(page, ["j4"]);
  await page.getByRole("button", { name: "Xóa bộ lọc", exact: true }).click();
  await expectJobs(
    page,
    demoJobs.map((job) => job.id),
  );
  await expect(
    categories.getByRole("button", { name: "Backend", exact: true }),
  ).toHaveAttribute("aria-pressed", "false");

  await categories
    .getByRole("button", { name: "Thiết kế UI/UX", exact: true })
    .click();
  await expectJobs(page, ["j2"]);
  // A new hero search starts a broad search instead of inheriting a category.
  await keyword.fill("Java");
  await keyword.press("Enter");
  await expectJobs(page, ["j4"]);
  await expect(
    categories.getByRole("button", { name: "Thiết kế UI/UX", exact: true }),
  ).toHaveAttribute("aria-pressed", "false");
  await expectGuestStorageUntouched(page);
});

test("career tools and employer CTAs require login with the requested destination", async ({
  page,
}) => {
  for (const { section, name, destination } of [
    { section: "#career-tools", name: "Tạo CV", destination: "/cv" },
    {
      section: "#career-tools",
      name: "Khám phá mạng lưới",
      destination: "/network",
    },
    {
      section: "#employers",
      name: "Dành cho nhà tuyển dụng",
      destination: "/company/jobs",
    },
  ]) {
    await page.goto("/");
    await page
      .locator(section)
      .getByRole("link", { name, exact: true })
      .click();
    await expect.poll(() => new URL(page.url()).pathname).toBe("/login");
    expect(new URL(page.url()).searchParams.get("next")).toBe(destination);
    await expectGuestStorageUntouched(page);
  }

  await page.goto("/cv");
  await expect.poll(() => new URL(page.url()).pathname).toBe("/");
  expect(new URL(page.url()).searchParams.get("next")).toBe("/cv");
  await page
    .locator("header")
    .getByRole("link", { name: "Đăng nhập", exact: true })
    .click();
  await expect.poll(() => new URL(page.url()).pathname).toBe("/login");
  expect(new URL(page.url()).searchParams.get("next")).toBe("/cv");
  await page.getByRole("button", { name: "Thành viên", exact: true }).click();
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(page).toHaveURL(/\/cv$/);
  await expect(page.locator(".app-grid")).toBeVisible();
  await expect(page.locator(".landing-page")).toHaveCount(0);
});

test("landing discovery sections fit mobile, tablet and desktop without runtime errors", async ({
  page,
}) => {
  const errors: string[] = [];
  page.on("pageerror", (error) => errors.push(error.message));
  for (const viewport of [
    { width: 360, height: 800 },
    { width: 768, height: 900 },
    { width: 1280, height: 900 },
  ]) {
    await page.setViewportSize(viewport);
    await page.goto("/");
    await expect(page.locator(".landing-page")).toBeVisible();
    await expect(
      page.getByRole("form", { name: "Tìm việc làm demo" }),
    ).toBeVisible();
    await expectJobs(
      page,
      demoJobs.map((job) => job.id),
    );
    await expect(page.locator(".landing-company-card")).toHaveCount(4);
    for (const selector of [
      "#categories",
      "#career-tools",
      "#employers",
      "footer",
    ]) {
      await expect(page.locator(selector)).toBeVisible();
    }
    await expect
      .poll(() =>
        page.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
      )
      .toBe(true);
    await expect(
      page.locator(".app-grid, .post-card, .person-profile-hero"),
    ).toHaveCount(0);
  }
  expect(errors).toEqual([]);
  await expectGuestStorageUntouched(page);
});
