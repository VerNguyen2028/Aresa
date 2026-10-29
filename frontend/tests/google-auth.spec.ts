import { expect, test, type Page } from "@playwright/test";

// Stub Google only in the browser test. Production always verifies tokens on the server.
async function mockGoogle(
  page: Page,
  options: { email?: string; reject?: boolean; configured?: boolean } = {},
) {
  await page.route("**/api/auth/google", async (route) => {
    if (route.request().method() === "GET") {
      await route.fulfill({
        json:
          options.configured === false
            ? { clientId: null }
            : {
                clientId: "test.apps.googleusercontent.com",
                nonce: "test-nonce",
              },
      });
    } else {
      expect(route.request().postDataJSON()).toEqual({
        credential: "test-credential",
      });
      await route.fulfill({
        status: options.reject ? 401 : 200,
        json: options.reject
          ? { error: "Không thể xác minh tài khoản Google. Vui lòng thử lại." }
          : {
              user: {
                sub: "google-test-123",
                name: "Lê Minh Google",
                email: options.email || "google.test@gmail.com",
              },
            },
      });
    }
  });
  await page.route("https://accounts.google.com/gsi/client**", (route) =>
    route.fulfill({
      contentType: "application/javascript",
      body: `window.google = { accounts: { id: {
      initialize(options) { window.testGoogleCallback = options.callback; },
      renderButton(element) { const button = document.createElement('button'); button.textContent = 'Tiếp tục với Google'; button.onclick = () => window.testGoogleCallback({ credential: 'test-credential' }); element.appendChild(button); }
    } } };`,
    }),
  );
}

test("Google has a truthful unavailable state without configuration", async ({
  page,
}) => {
  await mockGoogle(page, { configured: false });
  await page.goto("/login");
  await expect(
    page.getByRole("button", { name: "Tiếp tục với Google" }),
  ).toBeDisabled();
  await expect(
    page.getByText("Đăng nhập Google sẽ khả dụng sau khi kết nối ứng dụng."),
  ).toBeVisible();
  await expect(
    page.getByRole("button", { name: "Đăng nhập", exact: true }),
  ).toBeEnabled();
});

test("verified Google identity enters member demo, persists, and rejects default password", async ({
  page,
}) => {
  await mockGoogle(page);
  await page.goto("/login");
  await page.getByRole("button", { name: "Tiếp tục với Google" }).click();
  await expect(page).toHaveURL(/\/feed$/);
  await expect
    .poll(() =>
      page.evaluate(
        () => JSON.parse(localStorage.getItem("aresa.frontend.v1")!).session,
      ),
    )
    .toEqual({
      name: "Lê Minh Google",
      email: "google.test@gmail.com",
      role: "member",
    });
  await page.reload();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
  expect(
    await page.evaluate(() => localStorage.getItem("aresa.frontend.v1")),
  ).not.toContain("test-credential");
  await page.goto("/profile/edit");
  await page
    .getByRole("textbox", { name: /^Họ và tên/ })
    .fill("Đồng Vinh Google");
  await page.getByRole("button", { name: "Lưu thay đổi", exact: true }).click();
  await expect(page).toHaveURL(/\/profile$/);
  await page.goto("/login");
  await page.getByLabel(/^Email/).fill("google.test@gmail.com");
  await page.getByLabel(/^Mật khẩu/).fill("Aresa123!");
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(page.locator(".toast[role=alert]")).toContainText(
    "Email hoặc mật khẩu chưa đúng",
  );
  await page.getByRole("button", { name: "Tiếp tục với Google" }).click();
  await expect(page).toHaveURL(/\/feed$/);
  await expect(page.locator(".sidebar-profile strong")).toHaveText(
    "Đồng Vinh Google",
  );
  await page.getByRole("button", { name: "Mở menu tài khoản" }).click();
  await expect(page.locator(".account-summary strong")).toHaveText(
    "Đồng Vinh Google",
  );
  expect(
    await page.evaluate(
      () =>
        JSON.parse(localStorage.getItem("aresa.frontend.v1")!).accounts.filter(
          (a: { googleSub?: string }) => a.googleSub,
        ).length,
    ),
  ).toBe(1);
});

test("Google failures and duplicate admin email cannot create an elevated session", async ({
  page,
}) => {
  await mockGoogle(page, { reject: true });
  await page.goto("/login");
  await page.getByRole("button", { name: "Tiếp tục với Google" }).click();
  await expect(page.locator(".toast[role=alert]")).toContainText(
    "Không thể xác minh",
  );
  await expect(page).toHaveURL(/\/login$/);
  await mockGoogle(page, { email: "admin@aresa.demo" });
  await page.reload();
  await page.getByRole("button", { name: "Tiếp tục với Google" }).click();
  await expect(page.locator(".toast[role=alert]")).toContainText(
    "Email này đã có tài khoản",
  );
  expect(
    await page.evaluate(() => localStorage.getItem("aresa.frontend.v1")),
  ).toBeNull();
});

test("Google registration requires acceptance and handles script failure", async ({
  page,
}) => {
  await mockGoogle(page);
  await page.goto("/register");
  await expect(page.locator(".google-button-host")).toHaveAttribute(
    "inert",
    "",
  );
  await page.getByRole("checkbox").check();
  await expect(page.locator(".google-button-host")).not.toHaveAttribute(
    "inert",
    "",
  );
  await page.getByRole("button", { name: "Tiếp tục với Google" }).click();
  await expect(page).toHaveURL(/\/feed$/);
  await page.route("https://accounts.google.com/gsi/client**", (route) =>
    route.abort(),
  );
  await page.goto("/login");
  await expect(page.locator(".google-note[role=alert]")).toContainText(
    "Không tải được Google",
  );
});

test("Google sign-in returns to the requested job application", async ({
  page,
}) => {
  await mockGoogle(page);
  await page.goto("/login?next=%2Fjobs%2Fapply%3Fid%3Dj1");
  await page.getByRole("button", { name: "Tiếp tục với Google" }).click();
  await expect(page).toHaveURL(/\/jobs\/apply\?id=j1$/);
  await expect(page.getByRole("heading", { name: /^Ứng tuyển/ })).toBeVisible();
});

test("real Google endpoint rejects cross-origin and unverified requests", async ({
  request,
}) => {
  const crossOrigin = await request.post("/api/auth/google", {
    headers: { Origin: "https://untrusted.example" },
    data: { credential: "fake" },
  });
  expect(crossOrigin.status()).toBe(403);
  const rejected = await request.post("/api/auth/google", {
    headers: { Origin: "http://127.0.0.1:3000" },
    data: { credential: "fake" },
  });
  expect([401, 503]).toContain(rejected.status());
  expect((await rejected.json()).user).toBeUndefined();
  const localhost = await request.post(
    "http://localhost:3000/api/auth/google",
    {
      headers: { Origin: "http://localhost:3000" },
      data: { credential: "fake" },
    },
  );
  expect([401, 503]).toContain(localhost.status());
});
