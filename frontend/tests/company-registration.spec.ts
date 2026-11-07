import { expect, test, type Page } from "@playwright/test";
import { initialData } from "../src/lib/seed";
import type { DemoData } from "../src/types";
import { service } from "../src/services/aresa-service";
import { fillVerificationInfo, verificationInfo } from "./helpers/verification";

const storageKey = "aresa.frontend.v1";
const password = "EmployerPassword789!";

async function savedData(page: Page): Promise<DemoData> {
  return page.evaluate(
    (key) => JSON.parse(localStorage.getItem(key)!),
    storageKey,
  );
}

async function login(page: Page, email: string, secret = "Aresa123!") {
  const menu = page.getByRole("button", { name: "Mở menu tài khoản" });
  if (await menu.isVisible()) {
    await menu.click();
    await page.getByRole("button", { name: "Đăng xuất", exact: true }).click();
    await expect(menu).toHaveCount(0);
  }
  await page.goto(email === "admin@aresa.demo" ? "/admin" : "/login");
  await page.getByRole("textbox", { name: /^Email/ }).fill(email);
  await page.getByLabel(/^Mật khẩu/).fill(secret);
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
}

async function registerCompany(page: Page, company: string, email: string) {
  await page.getByLabel("Tên doanh nghiệp").fill(company);
  await page.getByLabel("Họ và tên").fill("Nguyễn Thanh Tùng");
  await page.getByRole("textbox", { name: /^Email/ }).fill(email);
  await page.getByLabel(/^Mật khẩu/).fill(password);
  await page.getByLabel("Nhập lại mật khẩu").fill(password);
  await page.getByRole("checkbox").check();
  await page
    .getByRole("button", { name: "Tạo tài khoản doanh nghiệp", exact: true })
    .click();
  await expect(page).toHaveURL(/\/company\/verification$/);
  await expect(
    page.getByRole("heading", { name: "Xác minh doanh nghiệp", exact: true }),
  ).toBeVisible();
}

async function approveRequest(page: Page, id: string) {
  await page.goto(`/admin/requests/detail?id=${encodeURIComponent(id)}`);
  await page
    .getByRole("button", { name: "Phê duyệt yêu cầu", exact: true })
    .click();
  const dialog = page.getByRole("dialog", { name: "Xác nhận xử lý" });
  await dialog
    .getByLabel("Lý do xử lý")
    .fill("Đã kiểm tra đầy đủ hồ sơ đăng ký doanh nghiệp.");
  await dialog.getByRole("button", { name: "Xác nhận", exact: true }).click();
  await expect(dialog).toHaveCount(0);
}

test("a new employer follows verification and keeps its workspace separate from the demo company", async ({
  page,
}) => {
  test.setTimeout(120000);
  const companyName = "Hải Đăng Digital";
  const email = "haidang@example.com";
  await page.goto("/login?next=%2Fcompany%2Fjobs%2Fnew");
  await page.getByRole("link", { name: "Đăng ký", exact: true }).click();
  expect(new URL(page.url()).searchParams.get("next")).toBe(
    "/company/jobs/new",
  );
  await expect(
    page.getByRole("radio", { name: "Doanh nghiệp", exact: true }),
  ).toBeChecked();
  await registerCompany(page, companyName, email);
  await expect(
    page.getByLabel("Chưa gửi xác minh", { exact: true }).first(),
  ).toBeVisible();
  const registered = await savedData(page);
  expect(registered.session).toMatchObject({
    email,
    name: "Nguyễn Thanh Tùng",
    role: "company",
  });
  expect(registered.company).toMatchObject({
    name: companyName,
    verified: false,
  });
  expect(registered.company.slug).not.toBe("lumi");
  expect(registered.company.admins).toEqual([
    expect.objectContaining({ email, name: "Nguyễn Thanh Tùng" }),
  ]);
  expect(registered.profile.name).toBe(initialData.profile.name);
  expect(
    registered.requests.some(
      (request) => request.companySlug === registered.company.slug,
    ),
  ).toBe(false);

  await page.goto("/company/jobs/new");
  await expect(
    page.getByRole("heading", {
      name: "Hoàn tất xác minh doanh nghiệp",
      exact: true,
    }),
  ).toBeVisible();
  await expect(page.getByLabel("Chức danh tuyển dụng")).toHaveCount(0);
  await page.goto("/company/settings");
  await expect(page.getByLabel("Tên doanh nghiệp")).toHaveValue(companyName);
  await page.getByLabel("Lĩnh vực").fill("Phát triển phần mềm");
  await page.getByLabel("Quy mô").selectOption("11–50 nhân viên");
  await page.getByLabel(/^Địa chỉ/).fill("Hải Châu, Đà Nẵng");
  await page
    .getByLabel("Giới thiệu doanh nghiệp")
    .fill(
      "Đội ngũ Hải Đăng xây dựng sản phẩm phần mềm cho các doanh nghiệp Việt Nam.",
    );
  await page.getByRole("button", { name: "Lưu thay đổi", exact: true }).click();
  await expect
    .poll(async () => (await savedData(page)).company.location)
    .toBe("Hải Châu, Đà Nẵng");
  await page.goto("/company/verification");
  await fillVerificationInfo(page, {
    legalName: companyName,
    taxId: "0407654321",
  });
  await page.getByLabel("Giấy đăng ký doanh nghiệp").setInputFiles({
    name: "hai-dang-dang-ky.pdf",
    mimeType: "application/pdf",
    buffer: Buffer.from("%PDF-1.4\n%%EOF\n"),
  });
  await page
    .getByRole("button", { name: "Gửi yêu cầu xác minh", exact: true })
    .click();
  await expect(
    page.getByLabel("Chờ xét duyệt", { exact: true }).first(),
  ).toBeVisible();
  const pending = await savedData(page);
  const request = pending.requests.find(
    (item) => item.companySlug === registered.company.slug,
  )!;
  expect(request).toMatchObject({
    company: companyName,
    kind: "Xác minh",
    tax: "0407654321",
    status: "Chờ xét duyệt",
  });
  expect(request.id).not.toBe("req1");

  await login(page, "admin@aresa.demo");
  await approveRequest(page, request.id);
  await login(page, email, password);
  await expect(
    page.getByLabel("Đã duyệt xác minh", { exact: true }).first(),
  ).toBeVisible();
  await page.goto("/company/jobs");
  await expect(
    page.getByRole("heading", { name: "Tin tuyển dụng", exact: true }),
  ).toBeVisible();
  await expect(page.locator("main .data-table tbody tr")).toHaveCount(0);
  await page.goto("/company/candidates");
  await expect(
    page.getByRole("heading", { name: "Ứng viên", exact: true }),
  ).toBeVisible();
  await expect(
    page.locator("main .data-table tbody tr, main .candidate-card"),
  ).toHaveCount(0);
  await page.goto("/company/inbox");
  await expect(
    page.getByRole("heading", { name: "Hộp thư doanh nghiệp", exact: true }),
  ).toBeVisible();
  await expect(page.locator(".thread-item")).toHaveCount(0);
  await page.goto("/company/posts");
  await expect(
    page.getByRole("heading", { name: "Bài viết doanh nghiệp", exact: true }),
  ).toBeVisible();
  await expect(page.locator(".post-card")).toHaveCount(0);
  await page.goto("/company/posts/new");
  const postContent =
    "Hải Đăng chào đón đồng đội mới sau khi hoàn tất xác minh.";
  const jobTitle = "QA Engineer tại Hải Đăng";
  await page.getByLabel("Nội dung bài viết").fill(postContent);
  await page
    .getByRole("button", { name: "Đăng bài viết", exact: true })
    .click();
  await expect(page).toHaveURL(/\/company\/posts$/);
  const companyPost = page
    .locator(".post-card")
    .filter({ hasText: postContent });
  await expect(companyPost).toContainText(companyName);
  const post = (await savedData(page)).posts.find(
    (item) => item.content === postContent,
  )!;
  expect(post).toMatchObject({
    author: companyName,
    companySlug: registered.company.slug,
    authorType: "company",
  });
  await page.goto("/company/jobs/new");
  await page.getByLabel("Chức danh tuyển dụng").fill(jobTitle);
  await page.getByLabel("Mức lương").fill("18–25 triệu");
  await page
    .getByLabel("Mô tả công việc")
    .fill("Kiểm thử và cải tiến chất lượng sản phẩm phần mềm của Hải Đăng.");
  await page
    .getByLabel("Yêu cầu ứng viên")
    .fill(
      "Có kinh nghiệm kiểm thử ứng dụng web và làm việc cùng đội ngũ phát triển.",
    );
  await page.getByLabel("Hạn nhận hồ sơ").fill("2027-12-31");
  await page
    .getByRole("button", { name: "Đăng tin tuyển dụng", exact: true })
    .click();
  await expect(
    page.getByRole("link", { name: jobTitle, exact: true }),
  ).toBeVisible();
  const job = (await savedData(page)).jobs.find(
    (item) => item.title === jobTitle,
  )!;
  expect(job).toMatchObject({
    company: companyName,
    companySlug: registered.company.slug,
    status: "Đang tuyển",
  });
  await login(page, "member@aresa.demo");
  await page.goto("/feed");
  await expect(
    page.locator(".post-card").filter({ hasText: postContent }),
  ).toContainText(companyName);
  await page.goto(`/jobs/detail?id=${job.id}`);
  await expect(
    page.getByRole("heading", { name: jobTitle, exact: true }),
  ).toBeVisible();
  await expect(page.locator("main")).toContainText(companyName);

  await login(page, "company@aresa.demo");
  await page.goto("/company/settings");
  await expect(page.getByLabel("Tên doanh nghiệp")).toHaveValue(
    initialData.company.name,
  );
  await expect(page.getByLabel(/^Địa chỉ/)).toHaveValue(
    initialData.company.location,
  );
  const legacy = await savedData(page);
  expect(legacy.company.slug).toBe("lumi");
  expect(legacy.requests.find((item) => item.id === "req1")?.status).toBe(
    "Chờ xét duyệt",
  );
  expect(legacy.company.verified).toBe(false);

  await login(page, "admin@aresa.demo");
  await approveRequest(page, "req1");
  await login(page, "company@aresa.demo");
  await page.goto("/company/jobs");
  await expect(
    page.getByRole("link", { name: jobTitle, exact: true }),
  ).toHaveCount(0);
  await page.goto(`/company/jobs/new?id=${job.id}`);
  await expect(
    page.getByRole("heading", {
      name: "Không tìm thấy tin tuyển dụng",
      exact: true,
    }),
  ).toBeVisible();
  await expect(page.getByLabel("Chức danh tuyển dụng")).toHaveCount(0);
  await page.goto("/company/posts");
  await expect(
    page.locator(".post-card").filter({ hasText: postContent }),
  ).toHaveCount(0);
  await page.goto(`/company/posts/new?id=${post.id}`);
  await expect(
    page.getByRole("heading", { name: "Không tìm thấy bài viết", exact: true }),
  ).toBeVisible();
  await expect(page.getByLabel("Nội dung bài viết")).toHaveCount(0);
  await login(page, email, password);
  await page.goto("/company/settings");
  await expect(page.getByLabel("Tên doanh nghiệp")).toHaveValue(companyName);
  await expect(page.getByLabel(/^Địa chỉ/)).toHaveValue("Hải Châu, Đà Nẵng");
  expect((await savedData(page)).company).toMatchObject({
    slug: registered.company.slug,
    verified: true,
  });
  await page.goto("/company/jobs");
  await expect(
    page.getByRole("link", { name: jobTitle, exact: true }),
  ).toBeVisible();
  await page.goto("/company/posts");
  await expect(
    page.locator(".post-card").filter({ hasText: postContent }),
  ).toHaveCount(1);
});

test("mobile role selection creates a distinct unverified company even when an approved company has the same name", async ({
  page,
}) => {
  test.setTimeout(90000);
  await page.setViewportSize({ width: 390, height: 844 });
  await login(page, "admin@aresa.demo");
  await approveRequest(page, "req1");
  await page.goto("/register");
  await expect(
    page.getByRole("radio", { name: "Ứng viên", exact: true }),
  ).toBeChecked();
  await expect(page.getByLabel("Tên doanh nghiệp")).toHaveCount(0);
  await page.getByRole("radio", { name: "Doanh nghiệp", exact: true }).check();
  await expect(page.getByLabel("Tên doanh nghiệp")).toBeVisible();
  await registerCompany(
    page,
    initialData.company.name,
    "different-lumi@example.com",
  );
  await expect(
    page.getByLabel("Chưa gửi xác minh", { exact: true }).first(),
  ).toBeVisible();
  const data = await savedData(page);
  expect(data.company.slug).not.toBe("lumi");
  expect(data.company.verified).toBe(false);
  expect(data.requests.find((request) => request.id === "req1")).toMatchObject({
    companySlug: "lumi",
    status: "Đã phê duyệt",
  });
  expect(
    data.requests.some((request) => request.companySlug === data.company.slug),
  ).toBe(false);
  await page.goto("/company/jobs/new");
  await expect(
    page.getByRole("heading", {
      name: "Hoàn tất xác minh doanh nghiệp",
      exact: true,
    }),
  ).toBeVisible();
  await expect(page.getByLabel("Chức danh tuyển dụng")).toHaveCount(0);
  await expect
    .poll(() =>
      page.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
    )
    .toBe(true);
});

test("admin approval targets the requested company and direct service calls cannot cross company workspaces", async () => {
  const windowDescriptor = Object.getOwnPropertyDescriptor(
    globalThis,
    "window",
  );
  const storageDescriptor = Object.getOwnPropertyDescriptor(
    globalThis,
    "localStorage",
  );
  const entries = new Map<string, string>([
    [storageKey, JSON.stringify(structuredClone(initialData))],
  ]);
  try {
    Object.defineProperty(globalThis, "window", {
      value: {},
      configurable: true,
    });
    Object.defineProperty(globalThis, "localStorage", {
      value: {
        getItem: (key: string) => entries.get(key) ?? null,
        setItem: (key: string, value: string) => {
          entries.set(key, value);
        },
        removeItem: (key: string) => {
          entries.delete(key);
        },
      },
      configurable: true,
    });
    const registered = await service.register(
      "Nguyễn Thanh Tùng",
      "workspace@example.com",
      password,
      { role: "company", companyName: "Công ty Workspace" },
    );
    await service.saveCompanyProfile({
      ...registered.company,
      industry: "Phần mềm",
      size: "11–50 nhân viên",
      location: "Đà Nẵng",
      about: "Đội ngũ xây dựng sản phẩm phần mềm.",
    });
    const submitted = await service.submitCompanyVerification(
      { ...verificationInfo, legalName: registered.company.name },
      "dang-ky-workspace.pdf",
    );
    const request = submitted.requests.find(
      (item) => item.companySlug === registered.company.slug,
    )!;
    await service.login("company@aresa.demo", "Aresa123!");
    await service.login("admin@aresa.demo", "Aresa123!", "admin");
    await service.moderate(
      "request",
      request.id,
      "Đã phê duyệt",
      "Đã kiểm tra hồ sơ Workspace.",
    );
    const reviewed = service.read();
    expect(reviewed.company).toMatchObject({ slug: "lumi", verified: false });
    expect(
      reviewed.companyProfiles?.find(
        (company) => company.slug === registered.company.slug,
      )?.verified,
    ).toBe(true);
    expect(reviewed.requests.find((item) => item.id === "req1")?.status).toBe(
      "Chờ xét duyệt",
    );

    await service.login("workspace@example.com", password);
    const before = service.read();
    expect(before.company).toMatchObject({
      slug: registered.company.slug,
      verified: true,
    });
    const foreignJob = before.jobs.find(
      (job) => job.owned && job.companySlug === "lumi",
    )!;
    const foreignThread = before.conversations.find(
      (thread) => thread.business && thread.companySlug === "lumi",
    )!;
    await expect(
      service.upsertJob({
        ...foreignJob,
        company: before.company.name,
        companySlug: before.company.slug,
        title: "Không được chiếm quyền tin cũ",
      }),
    ).rejects.toThrow();
    await expect(
      service.updateApplication(
        "a3",
        "Phỏng vấn",
        "Nguyễn Thanh Tùng",
        "Không được sửa ứng viên công ty khác",
      ),
    ).rejects.toThrow();
    await expect(
      service.sendMessage(foreignThread.id, "Không được gửi vào hộp thư Lumi"),
    ).rejects.toThrow();
    await expect(
      service.update((data) => {
        data.jobs.find((job) => job.id === foreignJob.id)!.title =
          "Không được sửa gián tiếp";
      }),
    ).rejects.toThrow();
    const after = service.read();
    expect(after.jobs).toEqual(before.jobs);
    expect(after.applications).toEqual(before.applications);
    expect(after.conversations).toEqual(before.conversations);
    expect(after.requests).toEqual(before.requests);
    await service.saveCompanyPost(
      "Workspace chỉ đăng bài mang tên doanh nghiệp của mình.",
    );
    expect(service.read().posts[0]).toMatchObject({
      author: before.company.name,
      companySlug: registered.company.slug,
    });
  } finally {
    await service.reset();
    if (windowDescriptor)
      Object.defineProperty(globalThis, "window", windowDescriptor);
    else Reflect.deleteProperty(globalThis, "window");
    if (storageDescriptor)
      Object.defineProperty(globalThis, "localStorage", storageDescriptor);
    else Reflect.deleteProperty(globalThis, "localStorage");
  }
});
