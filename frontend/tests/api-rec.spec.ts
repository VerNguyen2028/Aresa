import { expect, type Page } from "@playwright/test";
import { test } from "./helpers/api-browser-session";
import { fillApplicationInfo } from "./helpers/application";

test.skip(
  process.env.ARESA_API_TESTS !== "1",
  "Requires the explicitly enabled API-mode web server; services are mocked in these contract tests.",
);

const companyId = "11111111-1111-4111-8111-111111111111";
const jobId = "22222222-2222-4222-8222-222222222222";
const applicationId = "33333333-3333-4333-8333-333333333333";
const userId = "44444444-4444-4444-8444-444444444444";
const now = "2026-11-05T08:00:00Z";
const pageOf = <T>(items: T[]) => ({
  items,
  total: items.length,
  page: 0,
  size: 50,
  totalPages: items.length ? 1 : 0,
});
const initialJob = () => ({
  jobId,
  companyId,
  createdByUserId: userId,
  title: "Java Developer",
  description: "Xây dựng API tuyển dụng",
  requirements: "Java và PostgreSQL",
  location: "Đà Nẵng",
  employmentType: "Full-time",
  workMode: "Hybrid",
  skills: ["Java"],
  applicationDeadline: "2027-12-31T10:00:00Z",
  status: "PUBLISHED",
  reapplyPolicy: "NEVER",
  screeningQuestions: ["Khi nào bạn có thể bắt đầu?"],
  publishedAt: now,
  closedAt: null,
  version: 0,
  createdAt: now,
  updatedAt: now,
});
const initialApplication = () => ({
  id: applicationId,
  jobId,
  companyId,
  applicantId: userId,
  candidateUserId: userId,
  status: "SUBMITTED",
  jobSnapshot: { ...initialJob(), companyName: "Công ty kiểm thử API" },
  answers: { applicationDetails: { fullName: "Nguyễn Minh Châu" } },
  cvFileId: null,
  cvFileVersion: null,
  cvFileName: null,
  cvMimeType: null,
  cvSizeBytes: null,
  shortlisted: false,
  shortlistedByUserId: null,
  shortlistedAt: null,
  submittedAt: now,
  withdrawnAt: null,
  withdrawReason: null,
  version: 0,
  updatedAt: now,
});

async function mockIdentity(page: Page, role: "member" | "company") {
  await page.route("**/api/auth/backend", (route) =>
    route.fulfill({
      json: {
        user: {
          id: userId,
          name: "Ứng viên kiểm thử",
          email: "candidate@example.test",
          roles: [role],
        },
      },
    }),
  );
  await page.route("**/api/services/org/companies/managed/list**", (route) =>
    route.fulfill({
      json: pageOf([
        {
          company: {
            companyId,
            name: "Công ty kiểm thử API",
            canRecruit: true,
          },
          version: 0,
        },
      ]),
    }),
  );
}

test("REC API recruiter creates, edits, publishes and closes using server versions", async ({
  page,
}) => {
  await mockIdentity(page, "company");
  const jobs: ReturnType<typeof initialJob>[] = [];
  const writes: {
    method: string;
    path: string;
    body: Record<string, unknown>;
  }[] = [];
  await page.route("**/api/services/rec/**", async (route) => {
    const request = route.request();
    const path = new URL(request.url()).pathname;
    if (request.method() === "GET")
      return route.fulfill({ json: pageOf(jobs) });
    const body = request.postDataJSON();
    writes.push({ method: request.method(), path, body });
    if (path.endsWith(`/companies/${companyId}/jobs`)) {
      jobs.push({ ...initialJob(), ...body, status: "DRAFT", version: 0 });
    } else if (request.method() === "PUT") {
      expect(body.version).toBe(jobs[0].version);
      Object.assign(jobs[0], body, { version: jobs[0].version + 1 });
    } else {
      expect(body.version).toBe(jobs[0].version);
      jobs[0] = {
        ...jobs[0],
        status: path.endsWith("/publish") ? "PUBLISHED" : "CLOSED",
        version: jobs[0].version + 1,
      };
    }
    await route.fulfill({ json: jobs[0] });
  });
  await page.goto(`/company/jobs/new?companyId=${companyId}`);
  await page.getByLabel("Tiêu đề công việc").fill("Java Developer");
  await page.getByLabel("Mô tả công việc").fill("Xây dựng API tuyển dụng");
  await page.getByLabel("Kỹ năng", { exact: true }).fill("Java, Spring Boot");
  await expect(
    page.getByLabel("Kỹ năng", { exact: true }),
  ).toHaveAccessibleDescription("Phân cách các kỹ năng bằng dấu phẩy.");
  await page.getByLabel("Hạn ứng tuyển").fill("2027-12-31");
  await page.getByLabel("Câu hỏi sàng lọc").fill("Khi nào bạn có thể bắt đầu?");
  await page.getByRole("button", { name: "Lưu tin nháp", exact: true }).click();
  await expect(page).toHaveURL(/\/company\/jobs\?companyId=/);
  await page.getByRole("link", { name: "Chỉnh sửa", exact: true }).click();
  await page.getByLabel("Tiêu đề công việc").fill("Java Developer Senior");
  await page.getByRole("button", { name: "Lưu tin nháp", exact: true }).click();
  await page.getByRole("button", { name: "Xuất bản", exact: true }).click();
  await expect(page.getByText("Đang tuyển", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Đóng tin", exact: true }).click();
  await page
    .getByRole("button", { name: "Xác nhận đóng tin", exact: true })
    .click();
  await expect(page.getByText("Đã đóng", { exact: true })).toBeVisible();
  expect(writes.map((entry) => [entry.method, entry.body.version])).toEqual([
    ["POST", undefined],
    ["PUT", 0],
    ["POST", 1],
    ["POST", 2],
  ]);
  expect(writes[0].body).toMatchObject({
    skills: ["Java", "Spring Boot"],
    screeningQuestions: ["Khi nào bạn có thể bắt đầu?"],
  });
  expect(writes[0].body).not.toHaveProperty("createdByUserId");
  expect(writes[0].body).not.toHaveProperty("status");
});

test("REC API expired jobs can renew, repost and delete with version conflict recovery", async ({
  page,
}) => {
  await mockIdentity(page, "company");
  let jobs = [
    {
      ...initialJob(),
      applicationDeadline: "2020-01-01T00:00:00Z",
      version: 2,
    },
  ];
  let conflict = true;
  const writes: {
    path: string;
    method: string;
    body: Record<string, unknown>;
  }[] = [];
  await page.route("**/api/services/rec/**", async (route) => {
    const request = route.request();
    const path = new URL(request.url()).pathname;
    if (request.method() === "GET")
      return route.fulfill({ json: pageOf(jobs) });
    const body = request.postDataJSON();
    writes.push({ path, method: request.method(), body });
    if (path.endsWith("/renew") && conflict) {
      conflict = false;
      jobs[0].version++;
      return route.fulfill({
        status: 409,
        json: {
          detail: "Dữ liệu đã thay đổi. Hãy tải lại phiên bản mới nhất.",
        },
      });
    }
    expect(body.version).toBe(jobs[0].version);
    if (request.method() === "DELETE") {
      jobs = jobs.slice(1);
      return route.fulfill({ status: 204 });
    }
    const saved = {
      ...jobs[0],
      applicationDeadline: body.applicationDeadline,
      status: "PUBLISHED",
      version: jobs[0].version + 1,
    };
    if (path.endsWith("/renew")) jobs[0] = saved;
    else
      jobs.push({
        ...saved,
        jobId: "55555555-5555-4555-8555-555555555555",
        version: 0,
      });
    return route.fulfill({ json: path.endsWith("/renew") ? jobs[0] : jobs[1] });
  });
  await page.goto(`/company/jobs?companyId=${companyId}`);
  await expect(page.getByText("Đã đóng", { exact: true })).toBeVisible();
  for (const width of [1440, 768, 390]) {
    await page.setViewportSize({ width, height: 1000 });
    await expect(page.getByRole("button", { name: "Xóa bài đăng tuyển", exact: true })).toBeVisible();
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1)).toBe(true);
    await page.screenshot({ path: `.taste-skill/jobs-lifecycle/api-${width}-management.png`, fullPage: true });
  }
  await page.setViewportSize({ width: 1440, height: 1000 });
  await page
    .getByRole("button", { name: "Gia hạn thời gian", exact: true })
    .click();
  await page.getByLabel("Ngày kết thúc tuyển mới").fill("2027-12-31");
  const confirm = page.getByRole("button", {
    name: "Xác nhận gia hạn",
    exact: true,
  });
  await confirm.click();
  await expect(page.getByRole("dialog").getByRole("alert")).toContainText(
    "Dữ liệu đã thay đổi",
  );
  await expect.poll(() => jobs[0].version).toBe(3);
  await expect(page.getByRole("status")).toHaveCount(0);
  await confirm.click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(page.getByText("Đang tuyển", { exact: true })).toBeVisible();
  expect(writes[1].body).toEqual({
    applicationDeadline: "2027-12-31T16:59:59.999Z",
    version: 3,
  });
  jobs[0].status = "CLOSED";
  await page.reload();
  await page
    .getByRole("button", { name: "Đăng tuyển lại", exact: true })
    .click();
  await page.getByLabel("Ngày kết thúc tuyển mới").fill("2028-01-31");
  await page.getByRole("button", { name: "Xác nhận đăng tuyển lại" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(
    page.getByRole("heading", { name: "Java Developer", exact: true }),
  ).toHaveCount(2);
  await page
    .getByRole("button", { name: "Xóa bài đăng tuyển", exact: true })
    .click();
  await page.getByRole("button", { name: "Xác nhận xóa tin" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(
    page.getByRole("heading", { name: "Java Developer", exact: true }),
  ).toHaveCount(1);
  expect(writes.at(-1)).toMatchObject({
    method: "DELETE",
    path: `/api/services/rec/jobs/${jobId}`,
    body: { version: 4 },
  });
});

test("REC API expired application pages cannot submit a new application", async ({
  page,
}) => {
  await mockIdentity(page, "member");
  await page.route("**/api/services/rec/**", (route) => {
    expect(route.request().method()).toBe("GET");
    if (new URL(route.request().url()).pathname.endsWith("/application-status"))
      return route.fulfill({ json: { alreadyApplied: false } });
    return route.fulfill({
      json: { ...initialJob(), applicationDeadline: "2020-01-01T00:00:00Z" },
    });
  });
  await page.goto(`/jobs/apply?id=${jobId}`);
  await expect(
    page.getByRole("heading", { name: "Tin đã đóng hoặc hết hạn nhận hồ sơ" }),
  ).toBeVisible();
  await expect(
    page.getByRole("button", { name: "Gửi hồ sơ ứng tuyển", exact: true }),
  ).toHaveCount(0);
});

test("REC API candidate retries the same submission key and withdraws the submitted application", async ({
  page,
}) => {
  await mockIdentity(page, "member");
  let application = initialApplication();
  const attempts: { key: string | undefined; body: Record<string, unknown> }[] =
    [];
  await page.route("**/api/services/rec/**", async (route) => {
    const request = route.request();
    const path = new URL(request.url()).pathname;
    if (
      request.method() === "POST" &&
      path.endsWith(`/jobs/${jobId}/applications`)
    ) {
      attempts.push({
        key: request.headers()["idempotency-key"],
        body: request.postDataJSON(),
      });
      if (attempts.length === 1)
        return route.fulfill({
          status: 503,
          json: { detail: "Dịch vụ tạm thời không khả dụng." },
        });
      application = { ...application, answers: request.postDataJSON().answers };
      return route.fulfill({ json: application });
    }
    if (request.method() === "POST" && path.endsWith("/withdraw")) {
      expect(request.postDataJSON()).toEqual({
        version: 0,
        reason: "Thay đổi kế hoạch",
      });
      application = { ...application, status: "WITHDRAWN", version: 1 };
      return route.fulfill({ json: application });
    }
    if (path.endsWith("/me/cvs"))
      return route.fulfill({ json: [] });
    if (path.endsWith("/application-status"))
      return route.fulfill({ json: { alreadyApplied: attempts.length >= 2 } });
    if (path.endsWith("/applications/mine"))
      return route.fulfill({ json: pageOf([application]) });
    if (path.endsWith(`/applications/${applicationId}`))
      return route.fulfill({ json: application });
    await route.fulfill({ json: initialJob() });
  });
  await page.goto(`/jobs/apply?id=${jobId}`);
  await fillApplicationInfo(page);
  await page.getByLabel("Khi nào bạn có thể bắt đầu?").fill("Trong hai tuần");
  await page
    .getByRole("checkbox", { name: /Tôi đồng ý gửi thông tin ứng tuyển/ })
    .check();
  await page
    .getByRole("button", { name: "Gửi hồ sơ ứng tuyển", exact: true })
    .click();
  await expect(page.getByRole("main").getByRole("alert")).toHaveText(
    "Dịch vụ tạm thời không khả dụng.",
  );
  await page
    .getByRole("button", { name: "Gửi hồ sơ ứng tuyển", exact: true })
    .click();
  await expect(
    page.getByRole("heading", { name: "Đã gửi hồ sơ ứng tuyển", exact: true }),
  ).toBeVisible();
  expect(attempts).toHaveLength(2);
  expect(attempts[0].key).toBeTruthy();
  expect(attempts[1]).toEqual(attempts[0]);
  expect(attempts[0].body).not.toHaveProperty("candidateUserId");
  expect(attempts[0].body).not.toHaveProperty("cvFileName");
  expect(attempts[0].body).toHaveProperty("answers.applicationDetails.preferredLocations", [initialJob().location]);
  await page.reload();
  await expect(page.getByRole("heading", { name: "Bạn đã ứng tuyển công việc này" })).toBeVisible();
  await page.getByRole("link", { name: "Xem hồ sơ đã nộp", exact: true }).click();
  await page.getByRole("button", { name: "Xem hồ sơ", exact: true }).click();
  await page.getByRole("button", { name: "Rút hồ sơ", exact: true }).click();
  await page.getByLabel("Lý do rút hồ sơ").fill("Thay đổi kế hoạch");
  await page
    .getByRole("button", { name: "Xác nhận rút hồ sơ", exact: true })
    .click();
  await expect(
    page.getByRole("dialog").getByText("Đã rút", { exact: true }),
  ).toBeVisible();
  await expect(
    page.getByRole("button", { name: "Rút hồ sơ", exact: true }),
  ).toHaveCount(0);
});

test("REC API recruiter stage updates use the latest version", async ({
  page,
}) => {
  await mockIdentity(page, "company");
  let application = initialApplication();
  const versions: number[] = [];
  await page.route("**/api/services/rec/**", async (route) => {
    const request = route.request();
    const path = new URL(request.url()).pathname;
    if (request.method() === "PATCH") {
      const body = request.postDataJSON();
      versions.push(body.version);
      expect(body.version).toBe(application.version);
      application = {
        ...application,
        ...body,
        version: application.version + 1,
      };
      return route.fulfill({ json: application });
    }
    if (path.endsWith("/applications"))
      return route.fulfill({ json: pageOf([application]) });
    if (path.endsWith(`/applications/${applicationId}`))
      return route.fulfill({ json: application });
    await route.fulfill({ json: pageOf([initialJob()]) });
  });
  await page.goto(`/company/candidates?companyId=${companyId}&job=${jobId}`);
  await expect(page.getByRole("row", { name: /Nguyễn Minh Châu/ })).toBeVisible();
  await page.getByRole("link", { name: "Xem hồ sơ", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Nguyễn Minh Châu" })).toBeVisible();
  await expect(page.getByRole("button", { name: /danh sách chọn/i })).toHaveCount(0);
  await page.getByLabel("Trạng thái").selectOption("REVIEWING");
  await page.getByRole("button", { name: "Lưu trạng thái", exact: true }).click();
  await expect(page.getByRole("button", { name: "Lưu trạng thái", exact: true })).toBeDisabled();
  await page.getByLabel("Trạng thái").selectOption("REJECTED");
  await page.getByRole("button", { name: "Lưu trạng thái", exact: true }).click();
  await expect(page.getByRole("button", { name: "Lưu trạng thái", exact: true })).toHaveCount(0);
  expect(versions).toEqual([0, 1]);
});

test("REC creates role-specific CVs and submits just the chosen saved file", async ({ page }) => {
  await mockIdentity(page, "member");
  const files: import("../src/services/cv-api").SavedCv[] = [];
  let submitted: Record<string, unknown> | undefined;
  await page.route("**/api/services/rec/**", async (route) => {
    const request = route.request();
    const path = new URL(request.url()).pathname;
    if (path.endsWith("/me/cvs")) {
      if (request.method() === "GET") return route.fulfill({ json: files });
      const bytes = request.postDataBuffer()!;
      expect(bytes.subarray(0, 2).toString()).toBe("PK");
      const cv = {
        cvFileId: crypto.randomUUID(),
        cvFileName: decodeURIComponent(request.headers()["x-cv-name"]),
        cvFileVersion: "v1",
        cvSizeBytes: bytes.length,
        cvMimeType: "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        createdAt: now,
      };
      files.unshift(cv);
      return route.fulfill({ json: cv });
    }
    if (path.endsWith("/application-status")) return route.fulfill({ json: { alreadyApplied: false } });
    if (path.endsWith("/applications") && request.method() === "POST") {
      submitted = request.postDataJSON();
      return route.fulfill({ json: { ...initialApplication(), ...submitted } });
    }
    return route.fulfill({ json: initialJob() });
  });
  await page.goto("/cv");
  for (const position of ["Java Developer", "Data Scientist"]) {
    await page.getByRole("link", { name: "Tạo CV mới" }).click();
    await page.getByLabel("Vị trí ứng tuyển").fill(position);
    await page.getByLabel("Giới thiệu", { exact: true }).fill("   ");
    await page.getByRole("button", { name: "Lưu CV" }).click();
    await expect(page.getByRole("main").getByRole("alert")).toContainText("ít nhất một mục");
    await page.getByLabel("Kỹ năng", { exact: true }).fill("SQL và phân tích dữ liệu");
    await page.getByRole("button", { name: "Lưu CV" }).click();
    await expect(page.locator(".cv-list")).toContainText(position);
  }
  await page.reload();
  await expect(page.locator(".cv-list li")).toHaveCount(2);
  await page.goto(`/jobs/apply?id=${jobId}`);
  const picker = page.getByLabel("Chọn CV đã lưu");
  await expect(picker.locator("option").nth(1)).toContainText("Java Developer");
  await expect(picker).toHaveValue("");
  await picker.selectOption(files[1].cvFileId);
  await fillApplicationInfo(page);
  await page.getByLabel("Khi nào bạn có thể bắt đầu?").fill("Trong hai tuần");
  await page.getByRole("checkbox", { name: /Tôi đồng ý gửi thông tin ứng tuyển/ }).check();
  await page.getByRole("button", { name: "Gửi hồ sơ ứng tuyển" }).click();
  await expect(page.getByRole("heading", { name: "Đã gửi hồ sơ ứng tuyển" })).toBeVisible();
  const { createdAt: _, ...attachment } = files[1];
  expect(submitted).toMatchObject(attachment);
});
