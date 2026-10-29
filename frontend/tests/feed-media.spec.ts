import { expect, test } from "@playwright/test";
import { initialData } from "../src/lib/seed";
import { feedDemoPosts } from "../src/lib/feed-demo-posts";

const key = "aresa.frontend.v1";

test("mixed company and member posts show real photos and an accessible gallery on desktop and mobile", async ({
  page,
}) => {
  await page.goto("/login");
  await page.getByRole("button", { name: "Thành viên", exact: true }).click();
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
  await page.goto("/feed");
  await expect(page.locator(".post-card")).toHaveCount(11);
  await expect(page.locator(".company-post")).toHaveCount(5);
  await expect(page.locator(".person-post")).toHaveCount(6);
  const first = page.locator(".post-card").first();
  await expect(first).toContainText("Lumi Technology");
  await expect(first.locator(".post-author > .avatar")).toHaveClass(
    /avatar-square/,
  );
  await expect(first.locator(".post-media-count")).toHaveText("1 / 2 ảnh");
  await expect(
    first.locator(".post-media-item").first().locator("img"),
  ).toHaveAttribute("src", "/demo/feed/teamwork.jpg");
  await expect
    .poll(() =>
      first
        .locator(".post-media-item")
        .first()
        .locator("img")
        .evaluate((img) => (img as HTMLImageElement).naturalWidth),
    )
    .toBe(1200);
  await first
    .getByRole("button", { name: "Ảnh tiếp theo", exact: true })
    .click();
  await expect(first.locator(".post-media-count")).toHaveText("2 / 2 ảnh");
  await expect(
    first.getByRole("button", { name: "Ảnh tiếp theo", exact: true }),
  ).toBeDisabled();
  await first.getByRole("button", { name: "Ảnh trước", exact: true }).click();
  await expect(first.locator(".post-media-count")).toHaveText("1 / 2 ảnh");
  const openPhoto = first.locator(".post-media-item").first();
  await openPhoto.click();
  const dialog = page.getByRole("dialog", {
    name: "Ảnh trong bài viết của Lumi Technology",
  });
  await expect(dialog).toBeVisible();
  await expect(dialog.locator(".post-photo-preview img")).toHaveAttribute(
    "src",
    "/demo/feed/teamwork.jpg",
  );
  await page.keyboard.press("Escape");
  await expect(dialog).toHaveCount(0);
  await expect(openPhoto).toBeFocused();
  await first.getByRole("button", { name: "Xem thêm", exact: true }).click();
  await expect(
    first.getByRole("button", { name: "Thu gọn", exact: true }),
  ).toHaveAttribute("aria-expanded", "true");
  await expect(first.locator(".post-tag")).toHaveText("#ĐồngĐộiMới");
  await first.getByRole("button", { name: "Thích", exact: true }).click();
  await first.getByRole("button", { name: "Lưu", exact: true }).click();
  await first.getByRole("button", { name: "Bình luận", exact: true }).click();
  await first
    .getByRole("textbox", { name: "Viết bình luận" })
    .fill("Mình muốn tìm hiểu về đội ngũ.");
  await first
    .getByRole("button", { name: "Gửi bình luận", exact: true })
    .click();
  await page.reload();
  await expect(
    first.getByRole("button", { name: "Đã thích", exact: true }),
  ).toHaveAttribute("aria-pressed", "true");
  await expect(
    first.getByRole("button", { name: "Đã lưu", exact: true }),
  ).toHaveAttribute("aria-pressed", "true");
  await expect(first).toContainText("4 bình luận");

  for (const photo of new Set(
    feedDemoPosts.flatMap(
      (post) => post.images?.map((image) => image.src) ?? [post.image!],
    ),
  )) {
    const response = await page.request.get(photo);
    expect(response.ok()).toBe(true);
    expect(response.headers()["content-type"]).toMatch(/^image\//);
  }
  await page.setViewportSize({ width: 390, height: 844 });
  await page.reload();
  await expect
    .poll(() =>
      page.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
    )
    .toBe(true);
  await first
    .getByRole("button", { name: "Ảnh tiếp theo", exact: true })
    .click();
  await expect(first.locator(".post-media-count")).toHaveText("2 / 2 ảnh");
  const personal = page.locator(".post-card").nth(1);
  await expect(personal.locator(".post-author > .avatar")).not.toHaveClass(
    /avatar-square/,
  );
  await personal
    .getByRole("link", { name: "Trần Hà Linh", exact: true })
    .click();
  await expect(page).toHaveURL(/\/network\/profile\?id=u1$/);
});

test("older feeds gain demo photos once while custom posts and all saved interactions survive", async ({
  page,
}) => {
  const legacy = structuredClone(initialData);
  delete legacy.demoFeedVersion;
  legacy.session = {
    name: legacy.profile.name,
    email: "member@aresa.demo",
    role: "member",
  };
  legacy.posts = legacy.posts.filter((post) =>
    ["p1", "p2", "p3"].includes(post.id),
  );
  for (const post of legacy.posts) {
    delete post.image;
    delete post.imageAlt;
    delete post.authorType;
  }
  legacy.posts[0].likes = 125;
  legacy.posts[0].liked = true;
  legacy.posts[0].saved = true;
  legacy.posts[0].comments.push({
    id: "old-comment",
    author: legacy.profile.name,
    content: "Bình luận đã lưu từ trước",
  });
  legacy.posts[1].content = "Nội dung bài cũ đã tự chỉnh sửa.";
  legacy.posts[1].image = "/demo/feed/city.jpg";
  const own = {
    ...legacy.posts[2],
    id: "own-existing-post",
    own: true,
    author: legacy.profile.name,
    content: "Bài của tôi cần giữ đầu bảng tin.",
    image: "/demo/feed/learning.jpg",
  };
  legacy.posts.unshift(own);
  await page.goto("/");
  await page.evaluate(
    ({ storageKey, data }) =>
      localStorage.setItem(storageKey, JSON.stringify(data)),
    { storageKey: key, data: legacy },
  );
  await page.goto("/feed");
  await expect(page.locator(".post-card")).toHaveCount(12);
  await expect(page.locator(".post-card").first()).toContainText(own.content);
  const saved = await page.evaluate(
    (storageKey) => JSON.parse(localStorage.getItem(storageKey)!),
    key,
  );
  expect(saved.demoFeedVersion).toBe(1);
  expect(saved.profile).toEqual(legacy.profile);
  expect(saved.people).toEqual(legacy.people);
  expect(saved.posts[0]).toEqual(own);
  expect(
    saved.posts.find((post: { id: string }) => post.id === "p1"),
  ).toMatchObject({
    ...legacy.posts[1],
    image: "/demo/feed/design-session.jpg",
  });
  expect(saved.posts.find((post: { id: string }) => post.id === "p2")).toEqual(
    legacy.posts[2],
  );
  await page.reload();
  await expect(page.locator(".post-card")).toHaveCount(12);
  expect(
    await page.evaluate(
      (storageKey) => JSON.parse(localStorage.getItem(storageKey)!),
      key,
    ),
  ).toEqual(saved);
  await page.evaluate((storageKey) => {
    const data = JSON.parse(localStorage.getItem(storageKey)!);
    data.posts = data.posts.filter(
      (post: { id: string }) => post.id !== "feed-demo-1",
    );
    localStorage.setItem(storageKey, JSON.stringify(data));
  }, key);
  await page.reload();
  await expect(page.locator(".post-card")).toHaveCount(11);
  expect(
    await page.evaluate(
      (storageKey) =>
        JSON.parse(localStorage.getItem(storageKey)!).posts.some(
          (post: { id: string }) => post.id === "feed-demo-1",
        ),
      key,
    ),
  ).toBe(false);
});

test("guest storage stays unchanged until login upgrades the older feed", async ({
  page,
}) => {
  const legacy = structuredClone(initialData);
  delete legacy.demoFeedVersion;
  legacy.posts = legacy.posts.filter((post) =>
    ["p1", "p2", "p3"].includes(post.id),
  );
  await page.goto("/");
  await page.evaluate(
    ({ storageKey, data }) =>
      localStorage.setItem(storageKey, JSON.stringify(data)),
    { storageKey: key, data: legacy },
  );
  await page.reload();
  expect(
    await page.evaluate((storageKey) => localStorage.getItem(storageKey), key),
  ).toBe(JSON.stringify(legacy));
  await page.goto("/login");
  await page.getByRole("button", { name: "Thành viên", exact: true }).click();
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
  await page.goto("/feed");
  await expect(page.locator(".post-card")).toHaveCount(11);
});
