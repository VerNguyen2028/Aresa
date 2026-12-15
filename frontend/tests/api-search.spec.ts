import { expect, type Page } from "@playwright/test";
import { test } from "./helpers/api-browser-session";
import { initialData } from "../src/lib/seed";

test.skip(
  process.env.ARESA_API_TESTS !== "1",
  "Requires the API-mode Next server; HTTP fixtures test UI contracts, not search relevance.",
);

const companyId = "10000000-0000-4000-8000-000000000041";
const jobId = "20000000-0000-4000-8000-000000000041";
const nextJobId = "20000000-0000-4000-8000-000000000042";
const userId = "30000000-0000-4000-8000-000000000041";
const companyName = "Công ty từ ORG";
const resultJob = (id = jobId) => ({
  id,
  title: id === jobId ? "Spring Boot Developer" : "Backend Developer",
  company: "Tên trong chỉ mục tìm kiếm",
  location: "Đà Nẵng",
  salary: "",
  mode: "Hybrid",
  level: "",
  skills: ["Java", "Spring Boot"],
  description: "Mô tả trong chỉ mục tìm kiếm",
  demo: false,
});
const recJob = (id = jobId) => ({
  jobId: id,
  companyId,
  createdByUserId: userId,
  title:
    id === jobId ? "Spring Boot Developer từ REC" : "Backend Developer từ REC",
  description: "Nội dung tuyển dụng mới nhất từ REC",
  requirements: "Spring Boot và PostgreSQL",
  location: "Đà Nẵng",
  employmentType: "Full-time",
  workMode: "Hybrid",
  skills: ["Java", "Spring Boot"],
  applicationDeadline: "2099-12-31T10:00:00Z",
  status: "PUBLISHED",
  reapplyPolicy: "NEVER",
  screeningQuestions: [],
  publishedAt: "2026-11-05T10:00:00Z",
  closedAt: null,
  version: 4,
  createdAt: "2026-11-01T10:00:00Z",
  updatedAt: "2026-11-05T10:00:00Z",
});
const result = (
  items: ReturnType<typeof resultJob>[],
  nextCursor: string | null = null,
) => ({
  query: "java",
  items,
  total: 25,
  page: 0,
  size: 10,
  totalPages: 3,
  nextCursor,
  searchMode: "hybrid",
  totalRelation: "candidate_window",
});

async function session(page: Page) {
  await page.route("**/api/auth/backend", (route) =>
    route.fulfill({
      json: {
        user: {
          id: userId,
          name: "Ứng viên API",
          email: "candidate@aresa.test",
          roles: ["member"],
        },
      },
    }),
  );
  await page.route("**/api/services/org/**", (route) =>
    route.fulfill({
      json: {
        companyId,
        name: companyName,
        verified: true,
        canRecruit: true,
        status: "VERIFIED",
      },
    }),
  );
}

test("search suggestions, filters and cursors keep REC UUIDs and load canonical job details", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1440, height: 1000 });
  await session(page);
  const searches: URL[] = [];
  const details: string[] = [];
  await page.route("**/api/services/rec/**", (route) => {
    const id = new URL(route.request().url()).pathname.split("/").at(-1)!;
    if (id === "application-status")
      return route.fulfill({ json: { alreadyApplied: false } });
    details.push(id);
    return route.fulfill({ json: recJob(id) });
  });
  await page.route("**/api/services/search/**", (route) => {
    const url = new URL(route.request().url());
    if (url.pathname.endsWith("/suggestions"))
      return route.fulfill({
        json: { query: url.searchParams.get("q"), suggestions: [resultJob()] },
      });
    searches.push(url);
    return route.fulfill({
      json: result(
        url.searchParams.get("cursor")
          ? [resultJob(), resultJob(nextJobId)]
          : [resultJob()],
        url.searchParams.get("q") && !url.searchParams.get("cursor")
          ? "opaque-next-page"
          : null,
      ),
    });
  });

  await page.goto("/jobs");
  await expect(
    page.getByRole("heading", {
      name: "Spring Boot Developer từ REC",
      exact: true,
    }),
  ).toBeVisible();
  await expect(
    page.getByText("Nội dung tuyển dụng mới nhất từ REC", { exact: true }),
  ).toBeVisible();
  const pane = page.getByRole("complementary", { name: "Chi tiết công việc" });
  await expect(
    pane.getByRole("link", { name: companyName, exact: true }),
  ).toHaveAttribute("href", `/companies/lumi?companyId=${companyId}`);
  await expect(
    pane.getByRole("link", { name: "Ứng tuyển ngay" }),
  ).toHaveAttribute("href", `/jobs/apply?id=${jobId}`);
  await page
    .getByRole("searchbox", {
      name: "Tìm việc theo kỹ năng, chức danh hoặc công ty",
    })
    .fill("java");
  await expect(
    page.getByRole("list", { name: "Gợi ý công việc" }),
  ).toBeVisible();
  await page
    .getByRole("list", { name: "Gợi ý công việc" })
    .getByRole("button")
    .click();
  await expect
    .poll(() => searches.at(-1)?.searchParams.get("q"))
    .toBe("Spring Boot Developer");
  await page.getByLabel("Địa điểm", { exact: true }).selectOption("Đà Nẵng");
  await page
    .getByLabel("Hình thức làm việc", { exact: true })
    .selectOption("Hybrid");
  await expect
    .poll(() => searches.at(-1)?.searchParams.get("mode"))
    .toBe("Hybrid");
  expect(searches.at(-1)?.searchParams.get("location")).toBe("Đà Nẵng");
  expect(searches.at(-1)?.searchParams.get("size")).toBe("10");
  await page
    .getByRole("button", { name: "Xem thêm công việc", exact: true })
    .click();
  await expect(page.locator(".jobs-list .job-card")).toHaveCount(2);
  await expect(
    page.getByText("2 gợi ý trong tập kết quả được xếp hạng", { exact: true }),
  ).toBeVisible();
  expect(searches.at(-1)?.searchParams.get("cursor")).toBe("opaque-next-page");
  expect(details).toContain(jobId);
});

test("search failures and empty results never fall back to browser sample data", async ({
  page,
}) => {
  await session(page);
  await page.addInitScript(
    (saved) => localStorage.setItem("aresa.frontend.v1", JSON.stringify(saved)),
    initialData,
  );
  let fail = true;
  await page.route("**/api/services/search/**", (route) =>
    route.fulfill(
      fail
        ? { status: 503, json: { detail: "Chỉ mục tìm kiếm đang bảo trì." } }
        : {
            json: {
              ...result([]),
              total: 0,
              totalPages: 0,
              totalRelation: "eq",
            },
          },
    ),
  );
  await page.goto("/jobs?q=khong-co-tin");
  await expect(
    page.getByRole("heading", { name: "Chưa tải được việc làm", exact: true }),
  ).toBeVisible();
  await expect(
    page.getByText("Chỉ mục tìm kiếm đang bảo trì.", { exact: true }),
  ).toBeVisible();
  await expect(page.locator(".job-card")).toHaveCount(0);
  await expect(page.getByText("MB Bank", { exact: true })).toHaveCount(0);
  fail = false;
  await page.getByRole("button", { name: "Thử lại", exact: true }).click();
  await expect(
    page.getByRole("heading", { name: "Chưa tìm thấy công việc", exact: true }),
  ).toBeVisible();
  await expect(
    page.getByText("0 công việc phù hợp", { exact: true }),
  ).toBeVisible();
  await expect(page.locator(".job-card")).toHaveCount(0);
});

test("a legacy search-only identifier cannot produce a fabricated REC application", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1440, height: 1000 });
  await session(page);
  const recRequests: string[] = [];
  await page.route("**/api/services/rec/**", (route) => {
    recRequests.push(route.request().url());
    return route.fulfill({
      status: 404,
      json: { detail: "Không có tin REC." },
    });
  });
  await page.route("**/api/services/search/**", (route) =>
    route.fulfill({ json: result([resultJob("legacy-index-id")]) }),
  );
  await page.goto("/jobs");
  await expect(
    page.getByText("Tin này chưa có dữ liệu tuyển dụng để ứng tuyển.", {
      exact: true,
    }),
  ).toBeVisible();
  await expect(page.getByRole("link", { name: "Ứng tuyển ngay" })).toHaveCount(
    0,
  );
  expect(recRequests).toEqual([]);
});

test("an active application in a previous round blocks the detail and direct apply routes", async ({ page }) => {
  await page.setViewportSize({ width: 1440, height: 1000 });
  await session(page);
  await page.route("**/api/services/search/**", (route) =>
    route.fulfill({ json: result([resultJob()]) }),
  );
  let applied = false;
  await page.route("**/api/services/rec/**", (route) =>
    route.fulfill({
      json: route.request().url().endsWith("/application-status")
        ? { alreadyApplied: applied, otherRound: applied }
        : recJob(jobId),
    }),
  );
  await page.goto("/jobs");
  const apply = page.getByRole("link", { name: "Ứng tuyển ngay" });
  await expect(apply).toBeVisible();
  applied = true;
  await page.evaluate(() => window.dispatchEvent(new Event("focus")));
  const locked = page.getByRole("button", { name: "Đã ứng tuyển", exact: true });
  await expect(locked).toBeDisabled();
  await expect(apply).toHaveCount(0);
  await expect(page.getByRole("link", { name: "Xem hồ sơ đã nộp" })).toHaveAttribute("href", "/applications");
  await page.goto(`/jobs/detail?id=${jobId}`);
  await expect(locked).toBeDisabled();
  await expect(apply).toHaveCount(0);
  await page.goto(`/jobs/apply?id=${jobId}`);
  await expect(page.getByText("Bạn đã ứng tuyển công việc này")).toBeVisible();
  await expect(page.getByText("Hồ sơ ở đợt tuyển trước vẫn đang được xử lý.")).toBeVisible();
  await expect(page.getByRole("button", { name: "Gửi hồ sơ ứng tuyển" })).toHaveCount(0);
});
