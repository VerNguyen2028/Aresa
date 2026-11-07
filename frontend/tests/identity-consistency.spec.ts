import { fillTestCredentials } from "./helpers/login";
import { expect, test, type Page } from "@playwright/test";
import { initialData } from "../src/lib/seed";

const storageKey = "aresa.frontend.v1";

async function signIn(page: Page, label = "Thành viên") {
  await page.goto("/login");
  await fillTestCredentials(page, label);
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
}

async function expectMemberIdentity(page: Page, name: string) {
  await page.goto("/feed");
  await expect(page.locator(".sidebar-profile strong")).toHaveText(name);
  await page.getByRole("button", { name: "Mở menu tài khoản" }).click();
  await expect(
    page.locator("#account-menu .account-summary strong"),
  ).toHaveText(name);
  await page.keyboard.press("Escape");
}

async function saveName(page: Page, name: string) {
  await page.goto("/profile/edit");
  await page.getByRole("textbox", { name: /^Họ và tên/ }).fill(name);
  await page.getByRole("button", { name: "Lưu thay đổi", exact: true }).click();
  await expect(page).toHaveURL(/\/profile$/);
}

function legacyMember() {
  const data = structuredClone(initialData);
  data.session = {
    name: "Nguyễn Minh Anh",
    email: "member@aresa.demo",
    role: "member",
  };
  data.profile.name = "Đồng Vinh";
  data.profile.about = "Lời giới thiệu đã tự chỉnh sửa và cần giữ nguyên.";
  data.profile.skills = ["React", "Kỹ năng đã lưu"];
  data.posts[0].likes = 123;
  return data;
}

test("legacy member names repair on reload without replacing saved profile or activity", async ({
  page,
}) => {
  const data = legacyMember();
  await page.goto("/");
  await page.evaluate(
    ({ key, saved }) => localStorage.setItem(key, JSON.stringify(saved)),
    { key: storageKey, saved: data },
  );
  await expectMemberIdentity(page, "Đồng Vinh");
  const saved = await page.evaluate(
    (key) => JSON.parse(localStorage.getItem(key)!),
    storageKey,
  );
  expect(saved.profile).toEqual(data.profile);
  expect(saved.session.name).toBe("Đồng Vinh");
  expect(
    saved.accounts.find((account: { id: string }) => account.id === "acc1")
      .name,
  ).toBe("Đồng Vinh");
  expect(
    saved.accounts.find((account: { id: string }) => account.id === "acc2")
      .name,
  ).toBe("Trần Mai");
  expect(saved.posts[0].likes).toBe(123);
  await page.reload();
  await page.getByRole("button", { name: "Mở menu tài khoản" }).click();
  for (const selector of [
    ".account-summary .avatar img",
    ".sidebar-profile > .avatar img",
    ".composer .avatar img",
  ]) {
    const avatar = page.locator(selector);
    await expect(avatar).toHaveAttribute("src", "/demo/people/minh-anh.jpg");
    await expect
      .poll(() =>
        avatar.evaluate((image) => (image as HTMLImageElement).naturalWidth),
      )
      .toBe(512);
  }
});

test("edited member name survives logout, password login and business role switches", async ({
  page,
}) => {
  await signIn(page);
  await saveName(page, "Đồng Vinh");
  await expectMemberIdentity(page, "Đồng Vinh");
  await page.getByRole("button", { name: "Mở menu tài khoản" }).click();
  await page.getByRole("button", { name: "Đăng xuất", exact: true }).click();
  await expect(page).toHaveURL(/\/$/);
  await signIn(page);
  await expectMemberIdentity(page, "Đồng Vinh");
  for (const [role, name] of [
    ["Doanh nghiệp", "Trần Mai"],
    ["Quản trị viên", "Quản trị Aresa"],
  ]) {
    await signIn(page, role);
    await page.reload();
    await page.getByRole("button", { name: "Mở menu tài khoản" }).click();
    await expect(page.locator(".account-summary strong")).toHaveText(name);
    await page.keyboard.press("Escape");
    expect(
      await page.evaluate(
        (key) => JSON.parse(localStorage.getItem(key)!).profile.name,
        storageKey,
      ),
    ).toBe("Đồng Vinh");
  }
  await signIn(page);
  await expectMemberIdentity(page, "Đồng Vinh");
});

test("switching members uses the selected account name rather than another member name", async ({
  page,
}) => {
  await signIn(page);
  await saveName(page, "Đồng Vinh");
  await page.goto("/register");
  await page.getByLabel("Họ và tên").fill("Phạm Minh Khoa");
  await page
    .getByRole("textbox", { name: /^Email/ })
    .fill("identity-khoa@example.com");
  await page.getByLabel(/^Mật khẩu/).fill("KhoaPassword456!");
  await page.getByLabel("Nhập lại mật khẩu").fill("KhoaPassword456!");
  await page.getByRole("checkbox").check();
  await page
    .getByRole("button", { name: "Tạo tài khoản", exact: true })
    .click();
  await expect(
    page.getByRole("heading", { name: "Xác minh email", exact: true }),
  ).toBeVisible();
  await expectMemberIdentity(page, "Phạm Minh Khoa");
  await signIn(page);
  await expectMemberIdentity(page, "Đồng Vinh");
  await page.goto("/login");
  await page
    .getByRole("textbox", { name: /^Email/ })
    .fill("identity-khoa@example.com");
  await page.getByLabel(/^Mật khẩu/).fill("KhoaPassword456!");
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
  await expectMemberIdentity(page, "Phạm Minh Khoa");
});

test("legacy name repair remains usable when browser storage cannot be written", async ({
  page,
}) => {
  await page.goto("/");
  await page.evaluate(
    ({ key, saved }) => localStorage.setItem(key, JSON.stringify(saved)),
    { key: storageKey, saved: legacyMember() },
  );
  await page.addInitScript(() => {
    Storage.prototype.setItem = () => {
      throw new DOMException("Storage unavailable", "QuotaExceededError");
    };
  });
  await expectMemberIdentity(page, "Đồng Vinh");
  await page.reload();
  await expect(page.locator(".sidebar-profile strong")).toHaveText("Đồng Vinh");
});
