import { test, expect, type Page } from "@playwright/test";

const storageKey = "aresa.frontend.v1";
async function expectGuestStorageUntouched(page: Page) {
  expect(
    await page.evaluate((key) => localStorage.getItem(key), storageKey),
  ).toBeNull();
}

test("landing search resumes the jobs page with keyword and location after login", async ({
  page,
}) => {
  await page.goto("/");
  const search = page.getByRole("form", { name: "Tìm việc làm", exact: true });
  await search
    .getByRole("textbox", { name: "Từ khóa công việc" })
    .fill("React");
  await search
    .getByRole("combobox", { name: "Địa điểm làm việc" })
    .selectOption("Hà Nội");
  await search
    .getByRole("textbox", { name: "Từ khóa công việc" })
    .press("Enter");
  await expect.poll(() => new URL(page.url()).pathname).toBe("/login");
  const destination = new URL(
    new URL(page.url()).searchParams.get("next")!,
    "http://127.0.0.1",
  );
  expect(destination.pathname).toBe("/jobs");
  expect(destination.searchParams.get("q")).toBe("React");
  expect(destination.searchParams.get("location")).toBe("Hà Nội");
  await expectGuestStorageUntouched(page);
  await page.getByRole("button", { name: "Thành viên", exact: true }).click();
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page.getByRole("searchbox", {
      name: "Tìm việc theo kỹ năng, chức danh hoặc công ty",
    }),
  ).toHaveValue("React");
  await expect(
    page.getByRole("combobox", { name: "Địa điểm", exact: true }),
  ).toHaveValue("Hà Nội");
  await expect(page.locator(".job-card")).toHaveCount(1);
  await expect(page.locator(".job-card")).toContainText("MB Bank");
});

test("landing categories and quick searches lead to login instead of removed lists", async ({
  page,
}) => {
  for (const [label, query] of [
    ["Frontend", "Frontend"],
    ["Backend", "Backend"],
    ["Thiết kế UI/UX", "UI/UX"],
    ["Fullstack", "Fullstack"],
  ]) {
    await page.goto("/");
    await page
      .locator("#categories")
      .getByRole("button", { name: label, exact: true })
      .click();
    await expect.poll(() => new URL(page.url()).pathname).toBe("/login");
    const destination = new URL(
      new URL(page.url()).searchParams.get("next")!,
      "http://127.0.0.1",
    );
    expect(destination.pathname).toBe("/jobs");
    expect(destination.searchParams.get("q")).toBe(query);
  }
  for (const term of ["React", "UI/UX", "Java"]) {
    await page.goto("/");
    await page
      .locator(".landing-quick-search")
      .getByRole("button", { name: term, exact: true })
      .click();
    await expect.poll(() => new URL(page.url()).pathname).toBe("/login");
    const destination = new URL(
      new URL(page.url()).searchParams.get("next")!,
      "http://127.0.0.1",
    );
    expect(destination.searchParams.get("q")).toBe(term);
  }
  await page.goto("/");
  await page
    .getByRole("form", { name: "Tìm việc làm", exact: true })
    .getByRole("button", { name: "Tìm kiếm", exact: true })
    .click();
  await expect.poll(() => new URL(page.url()).pathname).toBe("/login");
  expect(new URL(page.url()).searchParams.get("next")).toBe("/jobs");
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
      page.getByRole("form", { name: "Tìm việc làm", exact: true }),
    ).toBeVisible();
    await expect(
      page.locator(
        "#demo-jobs, #companies, .landing-job-card, .landing-company-card",
      ),
    ).toHaveCount(0);
    const brokenAnchors = await page
      .locator('a[href^="#"]')
      .evaluateAll((links) =>
        links
          .filter((link) => !document.querySelector(link.getAttribute("href")!))
          .map((link) => link.getAttribute("href")),
      );
    expect(brokenAnchors).toEqual([]);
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
