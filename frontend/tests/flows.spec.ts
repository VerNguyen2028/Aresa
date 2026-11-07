import { fillTestCredentials } from "./helpers/login";
import { test, expect, type Page } from "@playwright/test";
import { screens } from "../src/lib/routes";
import { approveCompanyFixture } from "./helpers/company";
import { fillApplicationInfo } from "./helpers/application";
test("demo portraits load, MB logo appears and old saved data is preserved", async ({
  page,
}) => {
  await page.goto("/feed");
  const photo = page
    .getByRole("button", { name: "Mở menu tài khoản" })
    .locator("img");
  await expect(photo).toHaveAttribute("src", "/demo/people/minh-anh.jpg");
  await expect
    .poll(() => photo.evaluate((img: HTMLImageElement) => img.naturalWidth))
    .toBeGreaterThan(0);
  await page
    .locator(".post-card")
    .first()
    .getByRole("button", { name: "Thích", exact: true })
    .click();
  await page.evaluate(() => {
    const saved = JSON.parse(localStorage.getItem("aresa.frontend.v1")!);
    saved.jobs = saved.jobs.filter(
      (job: { id: string }) => job.id !== "j-mb-demo",
    );
    saved.posts[0].likes = 123;
    localStorage.setItem("aresa.frontend.v1", JSON.stringify(saved));
  });
  await page.reload();
  await expect(page.locator(".post-card").first()).toContainText(
    "123 lượt thích",
  );
  await page.goto("/jobs");
  const mb = page.locator(".job-card").filter({ hasText: "MB Bank" });
  await expect(mb).toHaveCount(1);
  await expect(mb).toContainText("Frontend Developer (React)");
  await expect
    .poll(() =>
      mb.locator("img").evaluate((img: HTMLImageElement) => img.naturalWidth),
    )
    .toBeGreaterThan(0);
  await page.route("**/demo/people/minh-anh.jpg", (route) => route.abort());
  await page.goto("/feed");
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }).locator(".avatar"),
  ).toHaveText("MA");
});
async function login(
  page: Page,
  role: "Thành viên" | "Doanh nghiệp" | "Quản trị viên",
) {
  await page.goto("/login");
  await fillTestCredentials(page, role);
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
}
test.beforeEach(async ({ page }) => {
  await login(page, "Thành viên");
});
test("member can post, comment, save and persist", async ({ page }) => {
  await page.goto("/feed");
  await page
    .getByRole("button", { name: "Hôm nay bạn muốn chia sẻ điều gì?" })
    .click();
  await page
    .getByLabel("Nội dung bài viết")
    .fill("Hôm nay mình hoàn thành dự án Next.js đầu tiên.");
  await page
    .getByRole("button", { name: "Đăng bài viết", exact: true })
    .click();
  const post = page.locator(".post-card").first();
  await expect(post).toContainText("Hôm nay mình hoàn thành");
  await post.getByRole("button", { name: "Thích", exact: true }).click();
  await expect(
    post.getByRole("button", { name: "Đã thích", exact: true }),
  ).toHaveAttribute("aria-pressed", "true");
  await post.getByRole("button", { name: "Bình luận", exact: true }).click();
  await post.getByLabel("Viết bình luận").fill("Cảm ơn mọi người đã hỗ trợ!");
  await post.getByRole("button", { name: "Gửi bình luận" }).click();
  await expect(post).toContainText("Cảm ơn mọi người");
  await post.getByRole("button", { name: "Lưu", exact: true }).click();
  await page.reload();
  await expect(page.locator(".post-card").first()).toContainText(
    "Hôm nay mình hoàn thành",
  );
  await page.goto("/saved-posts");
  await expect(
    page.getByText("Hôm nay mình hoàn thành dự án Next.js đầu tiên.", {
      exact: true,
    }),
  ).toBeVisible();
});
test("application wizard validates and prevents duplicate applications", async ({
  page,
}) => {
  await page.goto("/jobs/detail?id=j1");
  await page.getByRole("link", { name: "Ứng tuyển ngay" }).click();
  await page.getByRole("button", { name: "Tiếp tục", exact: true }).click();
  await fillApplicationInfo(page);
  await page
    .getByLabel("Bạn có bao nhiêu năm kinh nghiệm với React?")
    .fill("3 năm");
  await page
    .getByLabel("Bạn có thể làm việc hybrid tại Đà Nẵng không?")
    .fill("Có");
  await page.getByRole("button", { name: "Tiếp tục", exact: true }).click();
  await page.getByRole("checkbox").check();
  await page.getByRole("button", { name: "Gửi hồ sơ" }).click();
  await expect(
    page.getByRole("heading", { name: "Hồ sơ đã sẵn sàng!" }),
  ).toBeVisible();
  await page.goto("/jobs/apply?id=j1");
  await expect(
    page.getByRole("heading", { name: "Bạn đã ứng tuyển công việc này" }),
  ).toBeVisible();
});
test("avatar keyboard, role guard and admin moderation", async ({ page }) => {
  await page.goto("/feed");
  const trigger = page.getByRole("button", { name: "Mở menu tài khoản" });
  await trigger.click();
  await expect(page.locator("#account-menu")).toBeVisible();
  await page.keyboard.press("Escape");
  await expect(page.locator("#account-menu")).not.toBeVisible();
  await expect(trigger).toBeFocused();
  await page.goto("/admin");
  await expect(
    page.getByRole("heading", { name: "Khu vực cần quyền truy cập" }),
  ).toBeVisible();
  await login(page, "Quản trị viên");
  await page.goto("/admin/reports/detail?id=r1");
  await page.getByRole("button", { name: "Gỡ nội dung vi phạm" }).click();
  await expect(
    page.getByRole("button", { name: "Xác nhận", exact: true }),
  ).toBeDisabled();
  await page
    .getByLabel("Lý do xử lý")
    .fill("Tin tuyển dụng yêu cầu chuyển khoản trước phỏng vấn.");
  await page.getByRole("button", { name: "Xác nhận", exact: true }).click();
  await expect(
    page.getByText("Báo cáo này đã được xử lý.", { exact: true }),
  ).toBeVisible();
  await page.goto("/admin/requests/detail?id=req1");
  await page.getByRole("button", { name: "Phê duyệt yêu cầu" }).click();
  await page.getByLabel("Lý do xử lý").fill("Xét duyệt dữ liệu minh họa.");
  await page.getByRole("button", { name: "Xác nhận", exact: true }).click();
  await login(page, "Thành viên");
  await page.goto("/companies/lumi");
  await expect(page.locator(".profile-info h1 svg")).toBeVisible();
});
test("company can publish a job and update a candidate", async ({ page }) => {
  await login(page, "Doanh nghiệp");
  await approveCompanyFixture(page);
  await page.goto("/company/jobs/new");
  await page.getByLabel("Chức danh tuyển dụng").fill("QA Engineer");
  await page.getByLabel("Mức lương").fill("15–25 triệu");
  await page
    .getByLabel("Mô tả công việc")
    .fill("Kiểm thử ứng dụng web của đội ngũ.");
  await page
    .getByLabel("Yêu cầu ứng viên")
    .fill("Có kinh nghiệm kiểm thử phần mềm.");
  await page.getByLabel("Hạn nhận hồ sơ").fill("2027-12-31");
  await page
    .getByRole("button", { name: "Đăng tin tuyển dụng", exact: true })
    .click();
  await expect(page.getByRole("link", { name: "QA Engineer" })).toBeVisible();
  await page.goto("/company/candidates/detail?id=a3");
  await page
    .getByRole("combobox", { name: "Trạng thái", exact: true })
    .selectOption("Phỏng vấn");
  await page.getByRole("button", { name: "Lưu trạng thái" }).click();
  await page.reload();
  await expect(
    page.getByRole("combobox", { name: "Trạng thái", exact: true }),
  ).toHaveValue("Phỏng vấn");
});
test("connections and messages work on mobile without page overflow", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/network/invitations");
  await page
    .getByRole("button", { name: "Chấp nhận", exact: true })
    .first()
    .click();
  await page.goto("/network");
  await page.getByRole("tab", { name: "Đã kết nối" }).click();
  await expect(
    page.getByRole("heading", { name: "Đỗ Thảo Vy", exact: true }),
  ).toBeVisible();
  await page.goto("/messages");
  await page.getByRole("button", { name: /Trần Mai/ }).click();
  await page
    .getByLabel("Nội dung tin nhắn")
    .fill("Mình có thể trao đổi vào chiều thứ Năm.");
  await page.getByRole("button", { name: "Gửi tin nhắn", exact: true }).click();
  await expect(page.locator(".bubble").last()).toHaveText(
    "Mình có thể trao đổi vào chiều thứ Năm.",
  );
  await expect
    .poll(() =>
      page.evaluate(
        () => document.documentElement.scrollWidth <= window.innerWidth,
      ),
    )
    .toBe(true);
});
test("network cards open the right profile and keep connection actions", async ({
  page,
}) => {
  await page.goto("/network");
  await page.getByRole("link", { name: "Xem hồ sơ Trần Hà Linh" }).click();
  await expect(page).toHaveURL(/\/network\/profile\?id=u1/);
  await expect(
    page.locator(".person-profile-hero").getByRole("heading", {
      name: "Trần Hà Linh",
    }),
  ).toBeVisible();
  await expect(page.locator(".person-profile-hero")).toContainText(
    "Mono Studio",
  );
  await page.getByRole("tab", { name: "Hoạt động" }).click();
  await expect(page.locator(".post-card").first()).toContainText(
    "Trần Hà Linh",
  );
  await page
    .locator(".person-profile-hero")
    .getByRole("button", { name: "+ Kết nối" })
    .click();
  await expect(page.locator(".person-profile-hero")).toContainText(
    "Đã gửi lời mời",
  );
  await page.goto("/network");
  await page.getByRole("tab", { name: "Đã kết nối" }).click();
  await page.getByRole("link", { name: "Xem hồ sơ Lê Quốc Bảo" }).click();
  await expect(page.locator(".person-profile-hero")).toContainText(
    "Đã kết nối",
  );
  await page
    .locator(".person-profile-hero")
    .getByRole("button", { name: "Nhắn tin" })
    .click();
  await expect(page).toHaveURL(/\/messages\?id=/);
  await expect(page.locator(".chat")).toContainText("Lê Quốc Bảo");
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/network/invitations");
  await page.getByRole("link", { name: "Xem hồ sơ Đỗ Thảo Vy" }).click();
  await expect(page.locator(".person-profile-hero")).toContainText(
    "Đỗ Thảo Vy",
  );
  await expect
    .poll(() =>
      page.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
    )
    .toBe(true);
});
test("all 44 screens render for the appropriate role without runtime errors", async ({
  page,
}) => {
  test.setTimeout(180000);
  const errors: string[] = [];
  page.on("pageerror", (e) => errors.push(e.message));
  for (const area of ["auth", "member", "company", "admin"] as const) {
    if (area === "company") {
      await login(page, "Doanh nghiệp");
      await approveCompanyFixture(page);
    }
    if (area === "admin") await login(page, "Quản trị viên");
    for (const screen of screens.filter((s) => s.area === area)) {
      await page.goto(screen.path);
      await expect(page.locator("h1").first()).toBeVisible();
      await expect(
        page.getByText("Chưa thể hiển thị nội dung", { exact: true }),
      ).toHaveCount(0);
      await page.setViewportSize({ width: 390, height: 844 });
      await expect
        .poll(
          () =>
            page.evaluate(
              () => document.documentElement.scrollWidth <= innerWidth,
            ),
          { message: `Mobile overflow on ${screen.path}` },
        )
        .toBe(true);
      await page.setViewportSize({ width: 1280, height: 900 });
    }
  }
  expect(errors).toEqual([]);
});
test("new demo member can sign in again with their chosen password", async ({
  page,
}) => {
  await page.goto("/register");
  await page.getByLabel("Họ và tên").fill("Phạm Minh Khoa");
  await page.getByRole("textbox", { name: /^Email/ }).fill("khoa@example.com");
  await page.getByLabel(/^Mật khẩu/).fill("DemoPassword456!");
  await page.getByLabel("Nhập lại mật khẩu").fill("DemoPassword456!");
  await page.getByRole("checkbox").check();
  await page
    .getByRole("button", { name: "Tạo tài khoản", exact: true })
    .click();
  await expect(
    page.getByRole("heading", { name: "Xác minh email" }),
  ).toBeVisible();
  await page.goto("/login");
  await page.getByRole("textbox", { name: /^Email/ }).fill("khoa@example.com");
  await page.getByLabel(/^Mật khẩu/).fill("WrongPassword!");
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page
      .getByRole("alert")
      .filter({ hasText: "Email hoặc mật khẩu chưa đúng" }),
  ).toBeVisible();
  await page.getByLabel(/^Mật khẩu/).fill("DemoPassword456!");
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(page).toHaveURL(/\/feed$/);
  await page.getByRole("button", { name: "Mở menu tài khoản" }).click();
  await expect(
    page.locator("#account-menu").getByText("Phạm Minh Khoa", { exact: true }),
  ).toBeVisible();
});
