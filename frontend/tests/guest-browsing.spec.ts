import { test, expect, type Page } from "@playwright/test";
import { initialData } from "../src/lib/seed";
import { screens } from "../src/lib/routes";

const storageKey = "aresa.frontend.v1";
const appSurfaces =
  ".app-grid, .topbar, .sidebar, .post-card, .jobs-split, .person-profile-hero, .chat";
const demoJobs = initialData.jobs.filter((job) => job.status === "Đang tuyển");

function demoJobCard(page: Page, title: string) {
  return page.locator(".landing-job-card").filter({
    has: page.getByRole("heading", {
      name: title.replace(/ · Tin mẫu$/, ""),
      exact: true,
    }),
  });
}

async function signIn(
  page: Page,
  role: "Thành viên" | "Doanh nghiệp" | "Quản trị viên" = "Thành viên",
) {
  await page.getByRole("button", { name: role, exact: true }).click();
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
}

async function signOut(page: Page) {
  await page.getByRole("button", { name: "Mở menu tài khoản" }).click();
  await page.getByRole("button", { name: "Đăng xuất", exact: true }).click();
  await expectLanding(page);
}

async function expectLanding(page: Page, destination?: string) {
  await expect.poll(() => new URL(page.url()).pathname).toBe("/");
  await expect(page.locator(".landing-page")).toBeVisible();
  await expect(page.locator(appSurfaces)).toHaveCount(0);
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toHaveCount(0);
  if (destination)
    expect(new URL(page.url()).searchParams.get("next")).toBe(destination);
}

async function expectLogin(page: Page, destination: string) {
  await expect.poll(() => new URL(page.url()).pathname).toBe("/login");
  expect(new URL(page.url()).searchParams.get("next")).toBe(destination);
}

test("guests see only company and job demos on a responsive marketing page", async ({
  page,
}) => {
  const errors: string[] = [];
  page.on("pageerror", (error) => errors.push(error.message));
  for (const viewport of [
    { width: 1280, height: 900 },
    { width: 360, height: 800 },
  ]) {
    await page.setViewportSize(viewport);
    await page.goto("/");
    await expectLanding(page);
    const jobs = page.locator(".landing-job-card");
    const companies = page.locator(".landing-company-card");
    await expect(jobs).toHaveCount(demoJobs.length);
    await expect(companies).toHaveCount(4);
    for (const job of demoJobs) {
      const card = demoJobCard(page, job.title);
      await expect(card).toHaveCount(1);
      await expect(card).toContainText(job.company);
      await expect(card).toContainText(/demo/i);
      const href = await card
        .getByRole("link", { name: "Xem công việc", exact: true })
        .getAttribute("href");
      const url = new URL(href!, page.url());
      expect(url.pathname).toBe("/login");
      expect(url.searchParams.get("next")).toBe(`/jobs/detail?id=${job.id}`);
    }
    await expect(companies.filter({ hasText: "MB Bank" })).toHaveCount(1);
    await expect(
      companies.filter({ hasText: "MB Bank" }).locator("img"),
    ).toHaveAttribute("src", "/demo/companies/mb-bank.png");
    await expect
      .poll(() =>
        companies
          .locator("img")
          .evaluateAll(
            (images) =>
              images.length === 4 &&
              images.every(
                (image) => (image as HTMLImageElement).naturalWidth > 0,
              ),
          ),
      )
      .toBe(true);
    await expect(
      page
        .locator("header")
        .getByRole("link", { name: "Đăng nhập", exact: true }),
    ).toBeVisible();
    await expect(
      page
        .locator("header")
        .getByRole("link", { name: "Đăng ký", exact: true }),
    ).toBeVisible();
    await expect
      .poll(() =>
        page.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
      )
      .toBe(true);
  }
  expect(errors).toEqual([]);
  expect(
    await page.evaluate((key) => localStorage.getItem(key), storageKey),
  ).toBeNull();
});

test("all application and account-setup routes redirect guests before private UI mounts", async ({
  page,
}) => {
  test.setTimeout(120000);
  await page.addInitScript((selectors) => {
    const state = window as Window & { privateUiMounted?: boolean };
    state.privateUiMounted = false;
    new MutationObserver(() => {
      if (document.querySelector(selectors)) state.privateUiMounted = true;
    }).observe(document, { childList: true, subtree: true });
  }, `${appSurfaces}, .auth-page`);
  const publicPaths = new Set([
    "/",
    "/login",
    "/register",
    "/forgot-password",
    "/reset-password",
  ]);
  const queries: Record<string, string> = {
    "/posts/detail": "?id=p1",
    "/jobs": "?q=React&location=H%C3%A0+N%E1%BB%99i",
    "/jobs/detail": "?id=j1",
    "/jobs/apply": "?id=j1",
    "/network/profile": "?id=u1",
    "/messages": "?id=m1",
    "/company/candidates/detail": "?id=a3",
    "/admin/accounts/detail": "?id=ac1",
  };
  for (const viewport of [
    { width: 1280, height: 900 },
    { width: 360, height: 800 },
  ]) {
    await page.setViewportSize(viewport);
    for (const screen of screens.filter(
      (screen) => !publicPaths.has(screen.path),
    )) {
      const route = screen.path + (queries[screen.path] ?? "");
      await page.goto(route);
      await expectLanding(page, screen.area === "auth" ? undefined : route);
      expect(
        await page.evaluate(
          () =>
            (window as Window & { privateUiMounted?: boolean })
              .privateUiMounted,
        ),
        `Private content mounted while visiting ${route}`,
      ).toBe(false);
    }
  }
  expect(
    await page.evaluate((key) => localStorage.getItem(key), storageKey),
  ).toBeNull();
  for (const route of [
    "/login",
    "/register",
    "/forgot-password",
    "/reset-password",
  ]) {
    await page.goto(route);
    await expect(page.locator(".auth-page")).toBeVisible();
    expect(new URL(page.url()).pathname).toBe(route);
  }
});

test("a demo job prompts login and resumes the exact job detail without guest mutations", async ({
  page,
}) => {
  await page.goto("/");
  const job = demoJobs[0];
  await demoJobCard(page, job.title)
    .getByRole("link", { name: "Xem công việc", exact: true })
    .click();
  await expectLogin(page, `/jobs/detail?id=${job.id}`);
  expect(
    await page.evaluate((key) => localStorage.getItem(key), storageKey),
  ).toBeNull();
  await signIn(page);
  await expect(page).toHaveURL(new RegExp(`/jobs/detail\\?id=${job.id}$`));
  await expect(
    page.getByRole("heading", { name: job.title, exact: true }),
  ).toBeVisible();
  await page.reload();
  await expect(
    page.getByRole("heading", { name: job.title, exact: true }),
  ).toBeVisible();
});

test("marketing login, session reload, logout and browser back use the correct pages", async ({
  page,
}) => {
  await page.goto("/");
  await page
    .locator("header")
    .getByRole("link", { name: "Đăng nhập", exact: true })
    .click();
  await expect.poll(() => new URL(page.url()).pathname).toBe("/login");
  expect(new URL(page.url()).searchParams.get("next")).toBeNull();
  await signIn(page);
  await expect(page).toHaveURL(/\/feed$/);
  await page.reload();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
  await page.goto("/");
  await expect(page).toHaveURL(/\/feed$/);
  await page.goto("/jobs");
  await signOut(page);
  expect(
    await page.evaluate(
      (key) => JSON.parse(localStorage.getItem(key)!).session,
      storageKey,
    ),
  ).toBeNull();
  await page.goBack();
  await expectLanding(page);
  await page.reload();
  await expectLanding(page);
});

test("marketing demos ignore persisted private profile, post and recruitment data", async ({
  page,
}) => {
  const data = structuredClone(initialData);
  data.profile.name = "Tên cá nhân không công khai";
  data.profile.headline = "Chuyên môn riêng tư";
  data.company.name = "Doanh nghiệp đã chỉnh sửa";
  data.posts.unshift({
    ...data.posts[0],
    id: "private-post",
    content: "Bài đăng riêng tư không hiển thị",
    audience: "Kết nối",
    own: true,
  });
  data.jobs.forEach((job) => {
    job.title = `Tên tuyển dụng cá nhân ${job.id}`;
    job.company = "Công ty trong tài khoản";
    job.status = "Nháp";
    job.saved = true;
  });
  data.jobs.unshift({
    ...data.jobs[0],
    id: "custom-active-job",
    title: "Tin riêng đã đăng không đưa vào quảng cáo",
    status: "Đang tuyển",
  });
  await page.goto("/");
  await page.evaluate(
    ({ key, saved }) => localStorage.setItem(key, JSON.stringify(saved)),
    { key: storageKey, saved: data },
  );
  await page.reload();
  await expectLanding(page);
  for (const text of [
    data.profile.name,
    data.profile.headline,
    data.company.name,
    data.posts[0].content,
    data.jobs[0].title,
    data.jobs[1].title,
    "Công ty trong tài khoản",
  ])
    await expect(page.getByText(text, { exact: true })).toHaveCount(0);
  await expect(page.locator(".landing-job-card")).toHaveCount(demoJobs.length);
  for (const job of demoJobs)
    await expect(demoJobCard(page, job.title)).toHaveCount(1);
  const before = await page.evaluate(
    (key) => localStorage.getItem(key),
    storageKey,
  );
  await page.goto("/posts/detail?id=private-post");
  await expectLanding(page, "/posts/detail?id=private-post");
  expect(
    await page.evaluate((key) => localStorage.getItem(key), storageKey),
  ).toBe(before);
});

test("registration and onboarding preserve the selected demo job", async ({
  page,
}) => {
  const job = demoJobs[1];
  await page.goto("/");
  await demoJobCard(page, job.title)
    .getByRole("link", { name: "Xem công việc", exact: true })
    .click();
  await expectLogin(page, `/jobs/detail?id=${job.id}`);
  await page
    .locator(".auth-switch")
    .getByRole("link", { name: "Đăng ký", exact: true })
    .click();
  expect(new URL(page.url()).searchParams.get("next")).toBe(
    `/jobs/detail?id=${job.id}`,
  );
  await page.getByLabel("Họ và tên").fill("Khách đăng ký mới");
  await page
    .getByRole("textbox", { name: /^Email/ })
    .fill("guest-register@example.com");
  await page.getByLabel(/^Mật khẩu/).fill("DemoPassword789!");
  await page.getByLabel("Nhập lại mật khẩu").fill("DemoPassword789!");
  await page.getByRole("checkbox").check();
  await page
    .getByRole("button", { name: "Tạo tài khoản", exact: true })
    .click();
  await expect(page).toHaveURL(/\/verify-email\?next=/);
  await page.getByLabel(/Mã xác minh/).fill("123456");
  await page
    .getByRole("button", { name: "Xác minh email", exact: true })
    .click();
  await expect(page).toHaveURL(/\/onboarding\?next=/);
  await page
    .getByRole("button", { name: "Bắt đầu khám phá", exact: true })
    .click();
  await expect(page).toHaveURL(new RegExp(`/jobs/detail\\?id=${job.id}$`));
  await expect(
    page.getByRole("heading", { name: job.title, exact: true }),
  ).toBeVisible();
});

test("unsafe return URLs are rejected and signed-in root visits follow the account role", async ({
  page,
}) => {
  test.setTimeout(90000);
  for (const next of [
    "https://untrusted.example/phishing",
    "//untrusted.example/path",
    "/\\untrusted.example/path",
  ]) {
    await page.goto(`/?next=${encodeURIComponent(next)}`);
    await expectLanding(page);
    const login = page
      .locator("header")
      .getByRole("link", { name: "Đăng nhập", exact: true });
    const href = new URL((await login.getAttribute("href"))!, page.url());
    expect(href.pathname).toBe("/login");
    expect(href.searchParams.get("next")).toBeNull();
    await page.goto(`/login?next=${encodeURIComponent(next)}`);
    await signIn(page);
    await expect(page).toHaveURL(/\/feed$/);
    await signOut(page);
  }
  for (const [role, home] of [
    ["Thành viên", "/feed"],
    ["Doanh nghiệp", "/company/jobs"],
    ["Quản trị viên", "/admin"],
  ] as const) {
    await page.goto("/login");
    await signIn(page, role);
    await expect.poll(() => new URL(page.url()).pathname).toBe(home);
    await page.goto("/");
    await expect.poll(() => new URL(page.url()).pathname).toBe(home);
    await expect(page.locator(".landing-page")).toHaveCount(0);
    await signOut(page);
  }
});
