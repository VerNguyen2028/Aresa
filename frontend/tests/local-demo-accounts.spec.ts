import { expect, test, type Page } from "@playwright/test";
import { initialData } from "../src/lib/seed";
import { addLocalDemoAccounts } from "../src/lib/local-demo-accounts";
import { candidateOwnsApplication } from "../src/lib/application-ownership";
import { fillApplicationInfo } from "./helpers/application";

const key = "aresa.frontend.v1";
test("application ownership follows the candidate email instead of the shared mine flag", () => {
  const session = {
    role: "member" as const,
    name: "Nam",
    email: "candidate1@aresa.demo",
  };
  expect(
    candidateOwnsApplication(session, { email: " CANDIDATE1@aresa.demo " }),
  ).toBe(true);
  expect(
    candidateOwnsApplication(session, { email: "member@aresa.demo" }),
  ).toBe(false);
  expect(
    candidateOwnsApplication(
      { ...session, role: "company" },
      { email: session.email },
    ),
  ).toBe(false);
  expect(candidateOwnsApplication(null, { email: session.email })).toBe(false);
});

test("new candidates start empty and applications remain isolated after switching accounts", async ({
  page,
}) => {
  await login(page, "candidate1");
  await page.goto("/applications");
  await expect(
    page.getByRole("heading", { name: "Chưa có hồ sơ trong mục này" }),
  ).toBeVisible();
  await page.goto("/jobs/detail?id=j3");
  await expect(
    page.getByRole("link", { name: "Ứng tuyển ngay" }),
  ).toBeVisible();
  await page.goto("/jobs/apply?id=j3");
  await page.getByRole("button", { name: "Tiếp tục", exact: true }).click();
  await fillApplicationInfo(page);
  for (const question of initialData.jobs.find((job) => job.id === "j3")!
    .questions) {
    await page
      .getByLabel(question, { exact: true })
      .fill("Kinh nghiệm xây dựng ứng dụng web với Next.js.");
  }
  await page.getByRole("button", { name: "Tiếp tục", exact: true }).click();
  await page
    .getByRole("checkbox", { name: /Tôi đã kiểm tra thông tin/ })
    .check();
  await page
    .getByRole("button", { name: "Gửi hồ sơ", exact: true })
    .click();
  await expect(
    page.getByRole("heading", { name: "Hồ sơ đã sẵn sàng!" }),
  ).toBeVisible();
  await page.goto("/jobs/apply?id=j3");
  await expect(
    page.getByRole("heading", { name: "Bạn đã ứng tuyển công việc này" }),
  ).toBeVisible();
  const snapshot = await page.evaluate(
    (key) => JSON.parse(localStorage.getItem(key)!),
    key,
  );
  expect(
    snapshot.applications.filter(
      (application: { email: string }) =>
        application.email === "candidate1@aresa.demo",
    ),
  ).toHaveLength(1);
  expect(
    snapshot.applications.some(
      (application: { id: string }) => application.id === "a1",
    ),
  ).toBe(true);
  expect(
    snapshot.notifications.find(
      (notice: { title: string }) => notice.title === "Đã lưu hồ sơ ứng tuyển",
    ).recipientEmail,
  ).toBe("candidate1@aresa.demo");
  for (const account of ["candidate2", "member", "candidate1"]) {
    await page.evaluate((key) => {
      const data = JSON.parse(localStorage.getItem(key)!);
      data.session = null;
      localStorage.setItem(key, JSON.stringify(data));
    }, key);
    await login(page, account);
    await page.goto("/applications");
    if (account === "candidate2") {
      await expect(
        page.getByRole("heading", { name: "Chưa có hồ sơ trong mục này" }),
      ).toBeVisible();
    } else {
      await expect(
        page.getByRole("heading", { name: "Fullstack Developer", exact: true }),
      ).toHaveCount(1);
    }
  }
});
test("account fixtures migrate once and preserve existing identities and verification decisions", () => {
  const data = structuredClone(initialData);
  data.accounts = data.accounts.filter(
    (account) => !account.id.startsWith("demo-"),
  );
  data.companyProfiles = data.companyProfiles?.filter(
    (company) => !company.slug.startsWith("demo-"),
  );
  data.requests = data.requests.filter(
    (request) => !request.id.startsWith("demo-"),
  );
  const existingAccount = { ...data.accounts[0], name: "Tên đã chỉnh sửa" };
  data.accounts[0] = existingAccount;
  expect(addLocalDemoAccounts(data)).toBe(true);
  expect(
    data.accounts.filter((account) => account.id.startsWith("demo-")),
  ).toHaveLength(4);
  const company = data.companyProfiles!.find(
    (company) => company.slug === "demo-hai-dang",
  )!;
  company.verified = true;
  const request = data.requests.find(
    (request) => request.id === "demo-employer-01-verification",
  )!;
  request.status = "Đã phê duyệt";
  expect(addLocalDemoAccounts(data)).toBe(false);
  expect(company.verified).toBe(true);
  expect(request.status).toBe("Đã phê duyệt");
  expect(data.accounts[0]).toEqual(existingAccount);
});

async function login(page: Page, account: string) {
  await page.goto(account === "admin" ? "/admin" : "/login");
  await page
    .getByRole("textbox", { name: /^Email/ })
    .fill(`${account}@aresa.demo`);
  await page.getByLabel(/^Mật khẩu/).fill("Aresa123!");
  await page
    .getByRole("button", { name: /^Đăng nhập/ })
    .last()
    .click();
  await expect
    .poll(() =>
      page.evaluate(
        (key) => JSON.parse(localStorage.getItem(key)!).session?.email,
        key,
      ),
    )
    .toBe(`${account}@aresa.demo`);
}

test("four new accounts log in and both companies remain pending until independently approved", async ({
  page,
}) => {
  // Start with an older saved browser dataset to exercise the real read migration.
  const old = structuredClone(initialData);
  old.accounts = old.accounts.filter(
    (account) => !account.id.startsWith("demo-"),
  );
  old.companyProfiles = old.companyProfiles?.filter(
    (company) => !company.slug.startsWith("demo-"),
  );
  old.requests = old.requests.filter(
    (request) => !request.id.startsWith("demo-"),
  );
  await page.addInitScript(
    ({ key, old }) => {
      if (!localStorage.getItem(key))
        localStorage.setItem(key, JSON.stringify(old));
    },
    { key, old },
  );
  for (const account of ["candidate1", "candidate2", "company1", "company2"]) {
    // Clear the session only; leave migrated accounts and user data in storage.
    if (new URL(page.url()).protocol !== "about:")
      await page.evaluate((key) => {
        const data = JSON.parse(localStorage.getItem(key)!);
        data.session = null;
        localStorage.setItem(key, JSON.stringify(data));
      }, key);
    await login(page, account);
    const saved = await page.evaluate(
      (key) => JSON.parse(localStorage.getItem(key)!),
      key,
    );
    expect(saved.session.role).toBe(
      account.startsWith("company") ? "company" : "member",
    );
    if (account.startsWith("company")) {
      expect(saved.company.verified).toBe(false);
      expect(
        saved.requests.find(
          (request: { companySlug: string }) =>
            request.companySlug === saved.company.slug,
        ).status,
      ).toBe("Chờ xét duyệt");
      await page.goto("/company/verification");
      await expect(
        page.getByText("Chờ xét duyệt", { exact: true }).first(),
      ).toBeVisible();
    }
  }
  await page.evaluate((key) => {
    const data = JSON.parse(localStorage.getItem(key)!);
    data.session = null;
    localStorage.setItem(key, JSON.stringify(data));
  }, key);
  await login(page, "admin");
  await page.goto("/admin/requests/detail?id=demo-employer-01-verification");
  await expect(
    page.getByText("Công ty Demo Hải Đăng", { exact: true }).first(),
  ).toBeVisible();
  await page
    .getByRole("button", { name: "Phê duyệt yêu cầu", exact: true })
    .click();
  await page
    .getByLabel("Lý do xử lý")
    .fill("Duyệt hồ sơ doanh nghiệp demo để kiểm thử.");
  await page.getByRole("button", { name: "Xác nhận", exact: true }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await page.reload();
  const data = await page.evaluate(
    (key) => JSON.parse(localStorage.getItem(key)!),
    key,
  );
  expect(
    data.requests.find(
      (request: { id: string }) =>
        request.id === "demo-employer-01-verification",
    ).status,
  ).toBe("Đã phê duyệt");
  expect(
    data.requests.find(
      (request: { id: string }) =>
        request.id === "demo-employer-02-verification",
    ).status,
  ).toBe("Chờ xét duyệt");
});
