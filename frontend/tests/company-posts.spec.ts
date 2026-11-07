import { fillTestCredentials } from "./helpers/login";
import { expect, test, type Page } from "@playwright/test";
import path from "node:path";
import { initialData } from "../src/lib/seed";
import type { DemoData } from "../src/types";
import { approveCompanyFixture } from "./helpers/company";

const storageKey = "aresa.frontend.v1";
const companyName = initialData.company.name;
const photoPath = path.resolve("public/demo/feed/teamwork.jpg");

async function login(page: Page, role: "Doanh nghiệp" | "Thành viên") {
  await page.goto("/login");
  await fillTestCredentials(page, role);
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
  if (role === "Doanh nghiệp") await approveCompanyFixture(page);
}

async function savedData(page: Page): Promise<DemoData> {
  return page.evaluate(
    (key) => JSON.parse(localStorage.getItem(key)!),
    storageKey,
  );
}

test("an employer publishes a photo post, members interact, and edits and deletion reach the member feed", async ({
  page,
}) => {
  test.setTimeout(90000);
  const content =
    "Lumi chào đón đồng đội mới trong buổi chia sẻ sản phẩm tháng này.";
  const edited =
    "Lumi cập nhật lịch buổi chia sẻ sản phẩm: 15 giờ chiều thứ Sáu.";
  const comment = "Mình muốn tham gia buổi chia sẻ cùng đội ngũ.";

  await login(page, "Doanh nghiệp");
  await page.locator('a[href="/company/posts"]').first().click();
  await expect(
    page.getByRole("heading", { name: "Bài viết doanh nghiệp", exact: true }),
  ).toBeVisible();
  await expect(page.locator(".member-topbar, .sidebar-profile")).toHaveCount(0);
  await page.locator('a[href="/company/posts/new"]').first().click();
  await page.getByLabel("Nội dung bài viết").fill(content);
  await page.getByLabel(/^Thêm ảnh/).setInputFiles(photoPath);
  await expect(page.getByRole("button", { name: "Xóa ảnh 1" })).toBeVisible();
  await page
    .getByRole("button", { name: "Đăng bài viết", exact: true })
    .click();
  await expect(page).toHaveURL(/\/company\/posts$/);
  const companyPost = page.locator(".post-card").filter({ hasText: content });
  await expect(companyPost).toHaveCount(1);
  await expect(page.locator(".post-card").first()).toContainText(content);
  const created = (await savedData(page)).posts.find(
    (post) => post.content === content,
  )!;
  expect(created).toMatchObject({
    author: companyName,
    authorType: "company",
    audience: "Công khai",
    likes: 0,
    comments: [],
  });
  expect(created.own).not.toBe(true);

  await login(page, "Thành viên");
  await page.goto("/feed");
  const feedPost = page.locator(".post-card").filter({ hasText: content });
  await expect(page.locator(".post-card").first()).toContainText(content);
  await expect(feedPost).toHaveClass(/company-post/);
  await expect(feedPost.locator(".post-author > .avatar")).toHaveClass(
    /avatar-square/,
  );
  await expect(feedPost.locator(".post-author-kind")).toContainText(
    "Doanh nghiệp",
  );
  await expect
    .poll(() =>
      feedPost
        .locator(".post-media-item img")
        .first()
        .evaluate((image) => (image as HTMLImageElement).naturalWidth),
    )
    .toBeGreaterThan(0);
  await feedPost
    .getByRole("button", { name: `Tùy chọn bài viết của ${companyName}` })
    .click();
  await expect(
    feedPost.getByRole("link", { name: "Chỉnh sửa", exact: true }),
  ).toHaveCount(0);
  await expect(
    feedPost.getByRole("button", { name: "Xóa bài viết", exact: true }),
  ).toHaveCount(0);
  await feedPost.getByRole("button", { name: "Thích", exact: true }).click();
  await feedPost.getByRole("button", { name: "Lưu", exact: true }).click();
  await feedPost
    .getByRole("button", { name: "Bình luận", exact: true })
    .click();
  await feedPost.getByLabel("Viết bình luận").fill(comment);
  await feedPost
    .getByRole("button", { name: "Gửi bình luận", exact: true })
    .click();
  await page.reload();
  await expect(
    feedPost.getByRole("button", { name: "Đã thích", exact: true }),
  ).toHaveAttribute("aria-pressed", "true");
  await expect(
    feedPost.getByRole("button", { name: "Đã lưu", exact: true }),
  ).toHaveAttribute("aria-pressed", "true");
  const reacted = (await savedData(page)).posts.find(
    (post) => post.id === created.id,
  )!;
  expect(reacted.comments).toEqual([
    expect.objectContaining({
      author: (await savedData(page)).profile.name,
      content: comment,
    }),
  ]);
  await page.goto("/profile?tab=activity");
  await expect(page.locator(".candidate-profile")).toBeVisible();
  await expect(page.locator(".candidate-profile")).not.toContainText(content);
  await expect(
    page
      .locator(".candidate-activity-grid .post-card")
      .filter({ hasText: content }),
  ).toHaveCount(0);

  await login(page, "Doanh nghiệp");
  await page.goto("/company/posts");
  await companyPost
    .getByRole("button", { name: `Tùy chọn bài viết của ${companyName}` })
    .click();
  await companyPost
    .getByRole("link", { name: "Chỉnh sửa", exact: true })
    .click();
  await expect(page).toHaveURL(
    new RegExp(`/company/posts/new\\?id=${created.id}$`),
  );
  await expect(page.getByLabel("Nội dung bài viết")).toHaveValue(content);
  await expect(page.getByRole("button", { name: "Xóa ảnh 1" })).toBeVisible();
  await page.getByLabel("Nội dung bài viết").fill(edited);
  await page.getByRole("button", { name: "Lưu thay đổi", exact: true }).click();
  await expect(page).toHaveURL(/\/company\/posts$/);
  const updated = (await savedData(page)).posts.find(
    (post) => post.id === created.id,
  )!;
  expect(updated).toMatchObject({
    content: edited,
    likes: reacted.likes,
    liked: true,
    saved: true,
    comments: reacted.comments,
  });
  expect(updated.images).toEqual(reacted.images);

  await login(page, "Thành viên");
  await page.goto("/feed");
  const updatedPost = page.locator(".post-card").filter({ hasText: edited });
  await expect(updatedPost).toHaveCount(1);
  await expect(updatedPost).toContainText("1 bình luận");
  await expect(
    updatedPost.getByRole("button", { name: "Đã lưu", exact: true }),
  ).toHaveAttribute("aria-pressed", "true");
  await page.goto("/saved-posts");
  await expect(
    page.locator(".post-card").filter({ hasText: edited }),
  ).toHaveCount(1);

  await login(page, "Doanh nghiệp");
  await page.goto("/company/posts");
  const toDelete = page.locator(".post-card").filter({ hasText: edited });
  await toDelete
    .getByRole("button", { name: `Tùy chọn bài viết của ${companyName}` })
    .click();
  await toDelete
    .getByRole("button", { name: "Xóa bài viết", exact: true })
    .click();
  await page
    .getByRole("dialog", { name: "Xóa bài viết này?" })
    .getByRole("button", { name: "Xóa bài viết", exact: true })
    .click();
  await expect(toDelete).toHaveCount(0);
  await login(page, "Thành viên");
  await page.goto("/feed");
  await expect(
    page.locator(".post-card").filter({ hasText: edited }),
  ).toHaveCount(0);
  await page.reload();
  const afterDelete = await savedData(page);
  expect(afterDelete.posts.some((post) => post.id === created.id)).toBe(false);
  expect(afterDelete.posts.find((post) => post.id === "p1")).toEqual(
    initialData.posts.find((post) => post.id === "p1"),
  );
});

test("the employer editor handles photo removal and empty validation without mobile overflow", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await login(page, "Doanh nghiệp");
  await page.goto("/company/posts/new");
  const before = (await savedData(page)).posts;
  await expect(
    page.getByRole("button", { name: "Đăng bài viết", exact: true }),
  ).toBeDisabled();
  await expect(page).toHaveURL(/\/company\/posts\/new$/);
  expect((await savedData(page)).posts).toEqual(before);
  await page
    .getByLabel("Nội dung bài viết")
    .fill("Ảnh hậu trường trong một ngày làm việc ở Lumi.");
  await page.getByLabel(/^Thêm ảnh/).setInputFiles(photoPath);
  await expect(page.getByRole("button", { name: "Xóa ảnh 1" })).toBeVisible();
  await expect
    .poll(() =>
      page.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
    )
    .toBe(true);
  await page.getByRole("button", { name: "Xóa ảnh 1" }).click();
  await expect(page.getByRole("button", { name: "Xóa ảnh 1" })).toHaveCount(0);
  await page.getByLabel(/^Thêm ảnh/).setInputFiles(photoPath);
  await expect(page.getByRole("button", { name: "Xóa ảnh 1" })).toBeVisible();
  await page
    .getByRole("button", { name: "Đăng bài viết", exact: true })
    .click();
  await expect(page).toHaveURL(/\/company\/posts$/);
  const mobilePost = page.locator(".post-card").first();
  await expect(mobilePost).toContainText(
    "Ảnh hậu trường trong một ngày làm việc ở Lumi.",
  );
  await expect
    .poll(() =>
      mobilePost
        .locator(".post-media-item img")
        .first()
        .evaluate((image) => (image as HTMLImageElement).naturalWidth),
    )
    .toBeGreaterThan(0);
  await expect
    .poll(() =>
      page.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
    )
    .toBe(true);
});

test("employers cannot edit another company post and members cannot enter the employer editor", async ({
  page,
}) => {
  await login(page, "Doanh nghiệp");
  const before = (await savedData(page)).posts;
  await page.goto("/company/posts/new?id=feed-demo-3");
  await expect(page.getByLabel("Nội dung bài viết")).toHaveCount(0);
  await expect(
    page.getByRole("button", { name: "Lưu thay đổi", exact: true }),
  ).toHaveCount(0);
  await page.goto("/company/posts");
  await expect(
    page
      .locator(".post-card")
      .filter({ hasText: "Ở Mono, buổi chia sẻ thiết kế" }),
  ).toHaveCount(0);
  expect((await savedData(page)).posts).toEqual(before);

  await login(page, "Thành viên");
  await page.goto("/company/posts/new");
  await expect(
    page.getByRole("heading", {
      name: "Khu vực cần quyền truy cập",
      exact: true,
    }),
  ).toBeVisible();
  await expect(page.getByLabel("Nội dung bài viết")).toHaveCount(0);
  expect((await savedData(page)).posts).toEqual(before);
});

test("a failed browser save preserves the employer draft and a retry publishes only once", async ({
  page,
}) => {
  const content =
    "Lumi chia sẻ câu chuyện đội ngũ sau khi trình duyệt lưu dữ liệu trở lại.";
  await login(page, "Doanh nghiệp");
  await page.goto("/company/posts/new");
  const editor = page.getByLabel("Nội dung bài viết");
  await expect(editor).toBeVisible();
  const before = (await savedData(page)).posts;
  await editor.fill(content);
  await page.evaluate(() => {
    const testWindow = window as Window & {
      __companyPostsOriginalSetItem?: Storage["setItem"];
    };
    testWindow.__companyPostsOriginalSetItem = Storage.prototype.setItem;
    Storage.prototype.setItem = function () {
      throw new DOMException(
        "Simulated full browser storage",
        "QuotaExceededError",
      );
    };
  });
  await page
    .getByRole("button", { name: "Đăng bài viết", exact: true })
    .click();
  await expect(page.locator('.toast-error[role="alert"]')).toContainText(
    "Chưa thể lưu bài viết",
  );
  await expect(page).toHaveURL(/\/company\/posts\/new$/);
  await expect(editor).toHaveValue(content);
  expect((await savedData(page)).posts).toEqual(before);

  await page.evaluate(() => {
    const testWindow = window as Window & {
      __companyPostsOriginalSetItem?: Storage["setItem"];
    };
    Storage.prototype.setItem = testWindow.__companyPostsOriginalSetItem!;
    delete testWindow.__companyPostsOriginalSetItem;
  });
  await page
    .getByRole("button", { name: "Đăng bài viết", exact: true })
    .click();
  await expect(page).toHaveURL(/\/company\/posts$/);
  await expect(
    page.locator(".post-card").filter({ hasText: content }),
  ).toHaveCount(1);
  expect(
    (await savedData(page)).posts.filter((post) => post.content === content),
  ).toHaveLength(1);
  await login(page, "Thành viên");
  await page.goto("/feed");
  const published = page.locator(".post-card").filter({ hasText: content });
  await expect(published).toHaveCount(1);
  await expect(published).toHaveClass(/company-post/);
  await expect(published).toContainText(companyName);
});
