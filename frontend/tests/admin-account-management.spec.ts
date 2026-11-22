import { expect, test, type Page } from "@playwright/test";
import { initialData } from "../src/lib/seed";
import {
  service,
  AuthenticationRequiredError,
} from "../src/services/aresa-service";
import type { DemoData } from "../src/types";

const key = "aresa.frontend.v1";
const admin = {
  name: "Quản trị Aresa",
  email: "admin@aresa.demo",
  role: "admin" as const,
};

async function openAccounts(page: Page) {
  const data = structuredClone(initialData);
  data.session = admin;
  await page.addInitScript(
    ({ key, data }) => {
      if (!localStorage.getItem(key))
        localStorage.setItem(key, JSON.stringify(data));
    },
    { key, data },
  );
  await page.goto("/admin/accounts");
  await expect(
    page.getByRole("heading", { name: "Quản lý tài khoản ứng viên" }),
  ).toBeVisible();
}

for (const group of [
  {
    tab: "Tài khoản ứng viên",
    email: "candidate1@aresa.demo",
    other: "company1@aresa.demo",
  },
  {
    tab: "Tài khoản doanh nghiệp",
    email: "company1@aresa.demo",
    other: "candidate1@aresa.demo",
  },
]) {
  test(`${group.tab}: separate list, lock, unlock and confirmed deletion survive reload`, async ({
    page,
  }) => {
    await openAccounts(page);
    await page.getByRole("tab", { name: group.tab, exact: true }).click();
    await expect(
      page.locator("tbody").getByText(group.other, { exact: true }),
    ).toHaveCount(0);
    await expect(
      page.locator("tbody").getByText("admin@aresa.demo", { exact: true }),
    ).toHaveCount(0);
    const row = page.getByRole("row").filter({ hasText: group.email });
    await expect(row).toBeVisible();
    await row.getByRole("button", { name: "Khóa", exact: true }).click();
    const dialog = page.getByRole("dialog");
    await expect(dialog.getByText(group.email, { exact: false })).toBeVisible();
    await expect(
      dialog.getByRole("button", { name: "Xác nhận", exact: true }),
    ).toBeDisabled();
    await dialog
      .getByLabel("Lý do xử lý")
      .fill("Tạm khóa để kiểm tra tài khoản.");
    await dialog.getByRole("button", { name: "Xác nhận", exact: true }).click();
    await expect(dialog).toHaveCount(0);
    await expect(row.getByText("Đã khóa", { exact: true })).toBeVisible();
    const before: DemoData = await page.evaluate(
      (key) => JSON.parse(localStorage.getItem(key)!),
      key,
    );
    await page
      .getByRole("tab", { name: "Đang hoạt động", exact: true })
      .click();
    await expect(row).toHaveCount(0);
    await page.getByRole("tab", { name: "Đã khóa", exact: true }).click();
    await row.getByRole("button", { name: "Mở khóa", exact: true }).click();
    await dialog
      .getByLabel("Lý do xử lý")
      .fill("Đã kiểm tra và cho phép truy cập lại.");
    await dialog.getByRole("button", { name: "Xác nhận", exact: true }).click();
    await expect(dialog).toHaveCount(0);
    await page.getByRole("tab", { name: "Tất cả", exact: true }).click();
    await expect(
      row.getByText("Đang hoạt động", { exact: true }),
    ).toBeVisible();
    await row.getByRole("button", { name: "Xóa", exact: true }).click();
    await dialog.getByRole("button", { name: "Hủy", exact: true }).click();
    await expect(row).toBeVisible();
    await row.getByRole("button", { name: "Xóa", exact: true }).click();
    await dialog.getByLabel("Lý do xử lý").fill("Xóa tài khoản theo yêu cầu.");
    await dialog.getByRole("button", { name: "Xác nhận", exact: true }).click();
    await expect(dialog).toHaveCount(0);
    await expect(row).toHaveCount(0);
    await page.reload();
    await page.getByRole("tab", { name: group.tab, exact: true }).click();
    await expect(row).toHaveCount(0);
    const saved: DemoData = await page.evaluate(
      (key) => JSON.parse(localStorage.getItem(key)!),
      key,
    );
    expect(
      saved.accounts.find((account) => account.email === group.email)?.status,
    ).toBe("Đã xóa");
    expect(saved.applications).toEqual(before.applications);
    expect(saved.requests.map(({ id, status }) => ({ id, status }))).toEqual(
      initialData.requests.map(({ id, status }) => ({ id, status })),
    );
    await page.screenshot({
      path: test.info().outputPath("account-management.png"),
      fullPage: true,
    });
    await page.setViewportSize({ width: 390, height: 844 });
    await expect(
      page.getByRole("tab", { name: group.tab, exact: true }),
    ).toBeVisible();
    expect(
      await page.evaluate(() => document.documentElement.scrollWidth),
    ).toBeLessThanOrEqual(390);
    await page.screenshot({
      path: test.info().outputPath("account-management-mobile.png"),
      fullPage: true,
    });
    await page.evaluate((key) => {
      const data = JSON.parse(localStorage.getItem(key)!);
      data.session = null;
      localStorage.setItem(key, JSON.stringify(data));
    }, key);
    await page.goto(
      group.tab === "Tài khoản doanh nghiệp" ? "/login?role=company" : "/login",
    );
    await page.getByRole("textbox", { name: /^Email/ }).fill(group.email);
    await page.getByLabel(/^Mật khẩu/).fill("Aresa123!");
    await page
      .getByRole("button", { name: /^Đăng nhập/ })
      .last()
      .click();
    await expect(
      page.getByRole("alert").filter({ hasText: "Tài khoản này đã bị xóa." }),
    ).toBeVisible();
  });
}

test("account moderation enforces admin permissions, revokes blocked sessions and preserves history", async () => {
  const descriptors = ["window", "localStorage", "fetch"].map(
    (name) =>
      [name, Object.getOwnPropertyDescriptor(globalThis, name)] as const,
  );
  let saved = structuredClone(initialData);
  saved.session = admin;
  const write = (data: DemoData) => {
    saved = structuredClone(data);
  };
  const read = () => structuredClone(saved);
  Object.defineProperty(globalThis, "window", {
    configurable: true,
    value: {},
  });
  Object.defineProperty(globalThis, "localStorage", {
    configurable: true,
    value: {
      getItem: () => JSON.stringify(saved),
      setItem: (_key: string, value: string) => {
        saved = JSON.parse(value);
      },
      removeItem: () => {},
    },
  });
  try {
    for (const email of ["candidate1@aresa.demo", "company1@aresa.demo"]) {
      await service.login(admin.email, "Aresa123!", "admin");
      const account = read().accounts.find(
        (account) => account.email === email,
      )!;
      await expect(
        service.moderate("account", account.id, "Đã khóa", ""),
      ).rejects.toThrow("lý do");
      await expect(
        service.moderate(
          "account",
          account.id,
          "Sai trạng thái",
          "Thử trạng thái không hợp lệ",
        ),
      ).rejects.toThrow("không hợp lệ");
      await service.moderate("account", account.id, "Đã khóa", "Tạm khóa");
      await expect(service.login(email, "Aresa123!")).rejects.toThrow(
        "đang bị khóa",
      );
      const blocked = read();
      blocked.session = {
        name: account.name,
        email,
        role: account.role === "Thành viên" ? "member" : "company",
      };
      write(blocked);
      expect(service.read().session).toBeNull();
      await expect(service.update(() => {})).rejects.toBeInstanceOf(
        AuthenticationRequiredError,
      );
      await service.login(admin.email, "Aresa123!", "admin");
      await service.moderate(
        "account",
        account.id,
        "Đang hoạt động",
        "Đã kiểm tra",
      );
      await service.login(email, "Aresa123!");
      await expect(
        service.moderate("account", account.id, "Đã xóa", "Không có quyền"),
      ).rejects.toThrow();
      await service.login(admin.email, "Aresa123!", "admin");
      const before = read();
      await service.moderate(
        "account",
        account.id,
        "Đã xóa",
        "Xóa theo yêu cầu",
      );
      expect(
        service.read().accounts.filter((item) => item.id === account.id),
      ).toHaveLength(1);
      await expect(service.login(email, "Aresa123!")).rejects.toThrow(
        "đã bị xóa",
      );
      await expect(
        service.register("Trùng email", email, "Aresa123!"),
      ).rejects.toThrow("đã có tài khoản");
      await expect(
        service.moderate(
          "account",
          account.id,
          "Đang hoạt động",
          "Không phục hồi tài khoản đã xóa",
        ),
      ).rejects.toThrow("Không tìm thấy");
      expect(read().applications).toEqual(before.applications);
      expect(read().companyProfiles).toEqual(before.companyProfiles);
      expect(read().requests).toEqual(before.requests);
      const deletedSession = read();
      deletedSession.session = blocked.session;
      write(deletedSession);
      expect(service.read().session).toBeNull();
    }
    await service.login(admin.email, "Aresa123!", "admin");
    const adminId = read().accounts.find(
      (account) => account.email === admin.email,
    )!.id;
    for (const decision of ["Đã khóa", "Đã xóa"]) {
      await expect(
        service.moderate(
          "account",
          adminId,
          decision,
          "Không được khóa quản trị",
        ),
      ).rejects.toThrow("quản trị hệ thống");
    }
    const deletedGoogle = read();
    deletedGoogle.accounts.find(
      (account) => account.email === "candidate1@aresa.demo",
    )!.googleSub = "deleted-google";
    write(deletedGoogle);
    Object.defineProperty(globalThis, "fetch", {
      configurable: true,
      value: async () => ({
        ok: true,
        json: async () => ({
          user: {
            sub: "deleted-google",
            email: "candidate1@aresa.demo",
            name: "Nam",
          },
        }),
      }),
    });
    await expect(
      service.loginWithGoogle("verified-test-credential"),
    ).rejects.toThrow("đã bị xóa");
    const before = read();
    Object.defineProperty(globalThis, "localStorage", {
      configurable: true,
      value: {
        getItem: () => JSON.stringify(saved),
        setItem: () => {
          throw new Error("QuotaExceededError");
        },
      },
    });
    await expect(
      service.moderate(
        "account",
        "demo-candidate-02",
        "Đã khóa",
        "Không lưu được",
      ),
    ).rejects.toThrow("Chưa thể lưu");
    expect(read()).toEqual(before);
  } finally {
    for (const [name, descriptor] of descriptors) {
      if (descriptor) Object.defineProperty(globalThis, name, descriptor);
      else Reflect.deleteProperty(globalThis, name);
    }
  }
});
