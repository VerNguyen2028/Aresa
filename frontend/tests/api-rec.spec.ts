import { expect, test, type Page } from "@playwright/test";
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
  answers: {},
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
  await page.getByLabel("Hạn ứng tuyển").fill("2027-12-31T17:00");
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
  await page.getByRole("link", { name: "Theo dõi hồ sơ", exact: true }).click();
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

test("REC API recruiter shortlist and stage updates use the latest version", async ({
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
    await route.fulfill({ json: pageOf([initialJob()]) });
  });
  await page.goto(`/company/candidates?companyId=${companyId}&job=${jobId}`);
  await page
    .getByRole("button", { name: "Xem hồ sơ ứng viên", exact: true })
    .click();
  await page
    .getByRole("button", { name: "Thêm vào danh sách chọn", exact: true })
    .click();
  await expect(
    page.getByRole("button", { name: "Bỏ khỏi danh sách chọn", exact: true }),
  ).toBeVisible();
  await page.getByRole("button", { name: "Đang xem xét", exact: true }).click();
  await expect(
    page.getByRole("dialog").getByText("Đang xem xét", { exact: true }),
  ).toBeVisible();
  expect(versions).toEqual([0, 1]);
});
