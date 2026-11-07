import { fillTestCredentials } from "./helpers/login";
import { expect, test } from "@playwright/test";
import { initialData } from "../src/lib/seed";
import { extraNetworkDemoPeople } from "../src/lib/network-demo-people";

const storageKey = "aresa.frontend.v1";

test("older networks gain the new people once without replacing saved activity", async ({
  page,
}) => {
  const legacy = structuredClone(initialData);
  legacy.session = {
    name: legacy.profile.name,
    email: "member@aresa.demo",
    role: "member",
  };
  legacy.people = legacy.people.filter(
    (person) => Number(person.id.slice(1)) <= 6,
  );
  legacy.people[0].relation = "connected";
  legacy.people[0].followed = true;
  legacy.people[1].relation = "sent";
  legacy.people.push({
    ...legacy.people[0],
    id: "custom-person",
    name: "Hồ sơ đã tự thêm",
  });
  legacy.profile.about = "Giới thiệu đã lưu trước khi thêm người demo.";
  legacy.posts[0].likes = 77;
  legacy.jobs[0].title = "Vị trí đã tự chỉnh sửa";

  await page.goto("/");
  await page.evaluate(
    ({ key, data }) => localStorage.setItem(key, JSON.stringify(data)),
    { key: storageKey, data: legacy },
  );
  await page.goto("/network");
  await expect(page.locator(".network-person-card")).toHaveCount(18);
  const saved = await page.evaluate(
    (key) => JSON.parse(localStorage.getItem(key)!),
    storageKey,
  );
  expect(saved).toEqual({
    ...legacy,
    people: [...legacy.people, ...extraNetworkDemoPeople],
  });
  await page.reload();
  await expect(page.locator(".network-person-card")).toHaveCount(18);
  expect(
    await page.evaluate(
      (key) => JSON.parse(localStorage.getItem(key)!),
      storageKey,
    ),
  ).toEqual(saved);

  const kiet = page
    .locator(".network-person-card")
    .filter({ hasText: "Nguyễn Tuấn Kiệt" });
  await kiet.getByRole("button", { name: "Theo dõi", exact: true }).click();
  await kiet.getByRole("button", { name: "+ Kết nối", exact: true }).click();
  await page.goto("/network/invitations?tab=sent");
  await expect(
    kiet.getByRole("button", { name: "Thu hồi lời mời" }),
  ).toBeVisible();
  await page.reload();
  const people = await page.evaluate(
    (key) => JSON.parse(localStorage.getItem(key)!).people,
    storageKey,
  );
  expect(people).toHaveLength(25);
  expect(
    people.find((person: { id: string }) => person.id === "u7"),
  ).toMatchObject({ relation: "sent", followed: true });
  expect(people.slice(0, legacy.people.length)).toEqual(legacy.people);
});

test("new demo people appear after login with photos, searchable roles and individual profiles", async ({
  page,
}) => {
  const legacy = structuredClone(initialData);
  legacy.people = legacy.people.slice(0, 6);
  await page.goto("/login");
  await page.evaluate(
    ({ key, data }) => localStorage.setItem(key, JSON.stringify(data)),
    { key: storageKey, data: legacy },
  );
  await page.reload();
  await fillTestCredentials(page, "Thành viên");
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
  await page.goto("/network");
  await expect(page.locator(".network-person-card")).toHaveCount(20);
  await expect(page.locator(".network-person-profile .avatar img")).toHaveCount(
    20,
  );
  await expect
    .poll(() =>
      page
        .locator(".network-person-profile .avatar img")
        .evaluateAll((images) =>
          images.every(
            (image) =>
              (image as HTMLImageElement).complete &&
              (image as HTMLImageElement).naturalWidth === 512,
          ),
        ),
    )
    .toBe(true);
  await page
    .getByRole("textbox", { name: "Tìm người trong mạng lưới" })
    .fill("QA");
  await expect(page.locator(".network-person-card")).toHaveCount(2);
  await page.getByRole("link", { name: "Xem hồ sơ Phạm Hoài An" }).click();
  await expect(page).toHaveURL(/\/network\/profile\?id=u22$/);
  await expect(
    page.getByRole("heading", { name: "Phạm Hoài An", exact: true }),
  ).toBeVisible();
  await expect(page.locator(".candidate-about")).toContainText(
    "kiểm thử tự động",
  );
  await expect(page.locator(".candidate-skills")).toContainText("Playwright");
  await expect(
    page.locator(".candidate-avatar-row .avatar img"),
  ).toHaveAttribute("src", "/demo/people/hoai-an.jpg");

  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/network");
  await expect(page.locator(".network-person-card")).toHaveCount(20);
  await expect
    .poll(() =>
      page.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
    )
    .toBe(true);
});
