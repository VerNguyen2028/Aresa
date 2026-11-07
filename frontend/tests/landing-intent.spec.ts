import { fillTestCredentials } from "./helpers/login";
import { test, expect } from "@playwright/test";
import { initialData } from "../src/lib/seed";
import { approveCompanyFixture } from "./helpers/company";

const storageKey = "aresa.frontend.v1";

test("hero intents preserve form drafts and carry a recruitment draft through company login", async ({
  page,
}) => {
  await page.goto("/");
  const intents = page.getByRole("group", { name: "Bạn muốn làm gì?" });
  const work = intents.getByRole("button", {
    name: "Tôi muốn tìm việc",
    exact: true,
  });
  const hire = intents.getByRole("button", {
    name: "Tôi muốn tuyển dụng",
    exact: true,
  });
  await expect(work).toHaveAttribute("aria-pressed", "true");
  await expect(hire).toHaveAttribute("aria-pressed", "false");
  const demoSearch = page.getByRole("form", { name: "Tìm việc làm" });
  await demoSearch
    .getByRole("textbox", { name: "Từ khóa công việc" })
    .fill("React");
  await demoSearch
    .getByRole("combobox", { name: "Địa điểm làm việc" })
    .selectOption("Hà Nội");
  // Switching intent preserves the local search draft without guest writes.
  await hire.focus();
  await page.keyboard.press("Enter");
  await expect(hire).toHaveAttribute("aria-pressed", "true");
  await expect(work).toHaveAttribute("aria-pressed", "false");
  await expect(
    page.getByRole("form", { name: "Chuẩn bị tin tuyển dụng" }),
  ).toBeVisible();
  await work.focus();
  await page.keyboard.press("Space");
  await expect(work).toHaveAttribute("aria-pressed", "true");
  await expect(demoSearch).toBeVisible();
  await expect(
    demoSearch.getByRole("textbox", { name: "Từ khóa công việc" }),
  ).toHaveValue("React");
  expect(
    await page.evaluate((key) => localStorage.getItem(key), storageKey),
  ).toBeNull();

  await hire.click();
  const recruitment = page.getByRole("form", {
    name: "Chuẩn bị tin tuyển dụng",
  });
  const title = "Senior React Developer";
  const location = "Đà Nẵng";
  await recruitment
    .getByRole("textbox", { name: "Vị trí muốn tuyển dụng" })
    .fill(title);
  await recruitment
    .getByRole("combobox", { name: "Địa điểm làm việc" })
    .selectOption(location);
  await recruitment
    .getByRole("button", { name: "Đăng tuyển", exact: true })
    .click();
  await expect.poll(() => new URL(page.url()).pathname).toBe("/login");
  const destination = new URL(
    new URL(page.url()).searchParams.get("next")!,
    "http://127.0.0.1:3000",
  );
  expect(destination.pathname).toBe("/company/jobs/new");
  expect(destination.searchParams.get("title")).toBe(title);
  expect(destination.searchParams.get("location")).toBe(location);
  expect(
    await page.evaluate((key) => localStorage.getItem(key), storageKey),
  ).toBeNull();

  await fillTestCredentials(page, "Doanh nghiệp");
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect
    .poll(() => new URL(page.url()).pathname)
    .toBe("/company/jobs/new");
  await expect(
    page.getByRole("heading", {
      name: "Doanh nghiệp đang chờ duyệt",
      exact: true,
    }),
  ).toBeVisible();
  await expect(page.getByLabel("Chức danh tuyển dụng")).toHaveCount(0);
  await approveCompanyFixture(page);
  await expect(
    page.getByRole("textbox", { name: "Chức danh tuyển dụng *", exact: true }),
  ).toHaveValue(title);
  await expect(
    page.getByRole("textbox", { name: "Địa điểm *", exact: true }),
  ).toHaveValue(location);

  // Prefilling is only a local editor draft: it must not create a job merely
  // because a visitor submitted the hero form or completed authentication.
  const stored = await page.evaluate(
    (key) => JSON.parse(localStorage.getItem(key)!),
    storageKey,
  );
  expect(stored.jobs).toEqual(
    initialData.jobs.map((job) => expect.objectContaining(job)),
  );

  const existing = initialData.jobs.find((job) => job.owned)!;
  const editParams = new URLSearchParams({
    id: existing.id,
    title,
    location: "Hà Nội",
  });
  await page.goto(`/company/jobs/new?${editParams}`);
  await expect(
    page.getByRole("textbox", { name: "Chức danh tuyển dụng *", exact: true }),
  ).toHaveValue(existing.title);
  await expect(
    page.getByRole("textbox", { name: "Địa điểm *", exact: true }),
  ).toHaveValue(existing.location);
});
