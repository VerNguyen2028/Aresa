import { expect, test, type Page } from "@playwright/test";
import { initialData } from "../src/lib/seed";
import {
  deadlineExpired,
  deadlineISO,
  deadlineTime,
} from "../src/lib/job-deadline";

const key = "aresa.frontend.v1";
const title = "Kỹ sư phần mềm Aresa";
async function employer(
  page: Page,
  deadline = "2026-11-08",
  status = "Đang tuyển",
) {
  const data = structuredClone(initialData);
  data.session = {
    name: "Trần Mai",
    email: "company@aresa.demo",
    role: "company",
  };
  data.company.verified = true;
  Object.assign(
    data.requests.find((item) => item.id === "req1")!,
    {
      company: data.company.name,
      companySlug: data.company.slug,
      kind: "Xác minh",
      status: "Đã phê duyệt",
      reviewedAt: "2026-11-01T00:00:00Z",
      reviewedBy: "admin@aresa.demo",
    },
  );
  Object.assign(
    data.jobs.find((job) => job.id === "j1")!,
    { title, deadline, status },
  );
  await page.addInitScript(
    ({ key, data }) => {
      if (!localStorage.getItem(key))
        localStorage.setItem(key, JSON.stringify(data));
    },
    { key, data },
  );
  await page.clock.install({ time: new Date("2026-11-09T16:00:00Z") });
  await page.goto("/company/jobs");
  await expect(
    page.getByRole("heading", { name: "Tin tuyển dụng", exact: true }),
  ).toBeVisible();
  return page.getByRole("row").filter({ hasText: title });
}

test("date-only deadlines use Vietnam end-of-day and reject invalid dates", () => {
  const end = Date.parse("2026-11-09T16:59:59.999Z");
  expect(deadlineTime("2026-11-09")).toBe(end);
  expect(deadlineExpired("2026-11-09", end - 1)).toBe(false);
  expect(deadlineExpired("2026-11-09", end)).toBe(true);
  expect(() => deadlineISO("")).toThrow();
  expect(() => deadlineISO("invalid")).toThrow();
  expect(() => deadlineISO("2027-02-31")).toThrow();
});

test("expiry exposes lifecycle actions; renewal preserves ID and applications", async ({
  page,
}) => {
  const row = await employer(page);
  await expect(row).toContainText("Đã đóng");
  for (const name of [
    "Gia hạn thời gian",
    "Đăng tuyển lại",
    "Xóa bài đăng tuyển",
  ])
    await expect(row.getByRole("button", { name, exact: true })).toBeVisible();
  const before = await page.evaluate(
    (key) => JSON.parse(localStorage.getItem(key)!).applications,
    key,
  );
  await row.getByRole("button", { name: "Gia hạn thời gian" }).click();
  const dialog = page.getByRole("dialog");
  await dialog.getByLabel("Ngày kết thúc tuyển mới").fill("2026-11-12");
  await dialog.getByRole("button", { name: "Xác nhận gia hạn" }).click();
  await expect(dialog).toHaveCount(0);
  await expect(row).toContainText("Đang tuyển");
  const after = await page.evaluate(
    (key) => JSON.parse(localStorage.getItem(key)!),
    key,
  );
  expect(after.applications).toEqual(before);
  expect(
    after.jobs.find((job: { id: string }) => job.id === "j1"),
  ).toMatchObject({ status: "Đang tuyển", deadline: "2026-11-12" });
});

test("renewal cannot shorten a manually closed posting and cancellation changes nothing", async ({
  page,
}) => {
  const row = await employer(page, "2026-12-31", "Đã đóng");
  await row.getByRole("button", { name: "Gia hạn thời gian" }).click();
  const dialog = page.getByRole("dialog");
  await dialog.getByLabel("Ngày kết thúc tuyển mới").fill("2026-11-12");
  await dialog.getByRole("button", { name: "Xác nhận gia hạn" }).click();
  await expect(dialog.getByRole("alert")).toHaveText(
    "Hạn mới phải sau hạn tuyển dụng cũ.",
  );
  await dialog.getByRole("button", { name: "Hủy", exact: true }).click();
  await expect(row).toContainText("Đã đóng");
});

test("reposting creates a new round; deleting the original retains application history", async ({
  page,
}) => {
  const row = await employer(page);
  const before = await page.evaluate(
    (key) => JSON.parse(localStorage.getItem(key)!).applications,
    key,
  );
  await row
    .getByRole("button", { name: "Đăng tuyển lại", exact: true })
    .click();
  await page.getByLabel("Ngày kết thúc tuyển mới").fill("2026-11-15");
  await page.getByRole("button", { name: "Xác nhận đăng tuyển lại" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(page.getByRole("row").filter({ hasText: title })).toHaveCount(2);
  const after = await page.evaluate(
    (key) => JSON.parse(localStorage.getItem(key)!),
    key,
  );
  const copy = after.jobs.find(
    (job: { title: string; id: string }) =>
      job.title === title && job.id !== "j1",
  );
  expect(copy).toMatchObject({ status: "Đang tuyển", deadline: "2026-11-15" });
  expect(after.applications).toEqual(before);
  const closed = page
    .getByRole("row")
    .filter({ hasText: title })
    .filter({ hasText: "Đã đóng" });
  await closed.getByRole("button", { name: "Xóa bài đăng tuyển" }).click();
  await page
    .getByRole("dialog")
    .getByRole("button", { name: "Hủy", exact: true })
    .click();
  await expect(closed).toBeVisible();
  await closed.getByRole("button", { name: "Xóa bài đăng tuyển" }).click();
  await page.getByRole("button", { name: "Xác nhận xóa tin" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(page.getByRole("row").filter({ hasText: title })).toHaveCount(1);
  const saved = await page.evaluate(
    (key) => JSON.parse(localStorage.getItem(key)!),
    key,
  );
  expect(saved.applications).toEqual(before);
  expect(saved.jobs.find((job: { id: string }) => job.id === "j1").status).toBe(
    "Đã xóa",
  );
  await page.evaluate((key) => {
    const data = JSON.parse(localStorage.getItem(key)!);
    data.session = {
      role: "member",
      name: "Nguyễn Minh Anh",
      email: "member@aresa.demo",
    };
    localStorage.setItem(key, JSON.stringify(data));
  }, key);
  await page.goto("/jobs/detail?id=j1");
  await expect(
    page.getByRole("heading", { name: "Không tìm thấy công việc" }),
  ).toBeVisible();
});

test("a posting closes on screen at the deadline without reloading", async ({
  page,
}) => {
  const row = await employer(page, "2026-11-09");
  await expect(row).toContainText("Đang tuyển");
  await expect(
    row.getByRole("button", { name: "Gia hạn thời gian" }),
  ).toHaveCount(0);
  await page.clock.fastForward(3600000);
  await expect(row).toContainText("Đã đóng");
  await expect(
    row.getByRole("button", { name: "Gia hạn thời gian" }),
  ).toBeVisible();
  await page.evaluate((key) => {
    const data = JSON.parse(localStorage.getItem(key)!);
    data.session = {
      role: "member",
      name: "Nguyễn Minh Anh",
      email: "member@aresa.demo",
    };
    localStorage.setItem(key, JSON.stringify(data));
  }, key);
  await page.goto("/jobs/apply?id=j1");
  await expect(
    page.getByRole("heading", { name: "Tin đã đóng hoặc hết hạn nhận hồ sơ" }),
  ).toBeVisible();
});

test("creation requires an end date and rejects a date in the past", async ({
  page,
}) => {
  await employer(page);
  await page.goto("/company/jobs/new");
  const deadline = page.getByLabel("Hạn nhận hồ sơ");
  await expect(deadline).toHaveAttribute("required", "");
  await expect(deadline).toHaveAttribute("min", "2026-11-09");
  await page
    .getByLabel("Chức danh tuyển dụng")
    .fill("Chuyên viên tuyển dụng Aresa");
  await page.getByLabel("Mức lương").fill("Thỏa thuận");
  await page.getByLabel("Mô tả công việc").fill("Tìm kiếm ứng viên phù hợp.");
  await page.getByLabel("Yêu cầu ứng viên").fill("Kinh nghiệm tuyển dụng.");
  await deadline.fill("2026-11-08");
  await page
    .getByRole("button", { name: "Đăng tin tuyển dụng", exact: true })
    .click();
  await expect(page).toHaveURL(/\/company\/jobs\/new$/);
  await deadline.fill("2026-11-10");
  await page
    .getByRole("button", { name: "Đăng tin tuyển dụng", exact: true })
    .click();
  await expect(page).toHaveURL(/\/company\/jobs$/);
  await expect(
    page.getByRole("row").filter({ hasText: "Chuyên viên tuyển dụng Aresa" }),
  ).toContainText("Đang tuyển");
});

test("management actions and date dialogs fit desktop tablet and phone", async ({
  page,
}) => {
  const row = await employer(page);
  for (const width of [1440, 768, 390]) {
    await page.setViewportSize({ width, height: 1000 });
    await page.screenshot({
      path: `.taste-skill/jobs-lifecycle/${width}-management.png`,
      fullPage: true,
    });
    expect(
      await page.evaluate(
        () => document.documentElement.scrollWidth <= innerWidth + 1,
      ),
    ).toBe(true);
    await row
      .getByRole("button", { name: "Gia hạn thời gian", exact: true })
      .click();
    const dialog = page.getByRole("dialog");
    await expect(dialog.getByLabel("Ngày kết thúc tuyển mới")).toBeVisible();
    await page.screenshot({
      path: `.taste-skill/jobs-lifecycle/${width}-renew.png`,
      fullPage: true,
    });
    const box = await dialog.boundingBox();
    expect(box!.x).toBeGreaterThanOrEqual(0);
    expect(box!.x + box!.width).toBeLessThanOrEqual(width + 1);
    await dialog.getByRole("button", { name: "Hủy", exact: true }).click();
  }
});
