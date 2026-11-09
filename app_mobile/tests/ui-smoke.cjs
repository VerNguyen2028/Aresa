const assert = require("node:assert/strict");
const fs = require("node:fs/promises");
const path = require("node:path");
const {
  chromium,
  expect,
} = require("../../frontend/node_modules/@playwright/test");

const output = path.join(__dirname, "../.taste-skill/mobile-review/qa");
const baseURL = process.env.MOBILE_URL || "http://localhost:8081";
const findings = [];

async function checkFrame(page, name, width) {
  const toast = page.getByRole("button", {
    name: "Đóng thông báo",
    exact: true,
  });
  if (await toast.isVisible()) await toast.click();
  await page.evaluate(async () => {
    await document.fonts.ready;
    await Promise.all(
      document
        .getAnimations()
        .filter(
          (animation) => animation.effect?.getTiming().iterations !== Infinity,
        )
        .map((animation) => animation.finished.catch(() => {})),
    );
  });
  const layout = await page.evaluate(() => {
    const width = innerWidth;
    const overflow = [...document.querySelectorAll("body *")].filter(
      (element) => {
        const rect = element.getBoundingClientRect();
        const style = getComputedStyle(element);
        return (
          rect.width > 0 &&
          rect.height > 0 &&
          style.visibility !== "hidden" &&
          rect.right > width + 1 &&
          rect.left < width &&
          !element.closest('[aria-hidden="true"]') &&
          !["hidden", "scroll", "auto"].includes(style.overflowX) &&
          ["BUTTON", "INPUT", "TEXTAREA"].includes(element.tagName)
        );
      },
    );
    return {
      pageOverflow: document.documentElement.scrollWidth > width + 1,
      clippedTabLabels: [...document.querySelectorAll('[role="tab"]')]
        .filter((tab) => {
          const tabRect = tab.getBoundingClientRect();
          if (
            !tabRect.width ||
            !tabRect.height ||
            tab.closest('[aria-hidden="true"]')
          )
            return false;
          const label = tab.lastElementChild;
          const rect = label.getBoundingClientRect();
          return (
            rect.height < parseFloat(getComputedStyle(label).lineHeight) - 1 ||
            label.scrollWidth > label.clientWidth + 1 ||
            rect.bottom > innerHeight
          );
        })
        .map((tab) => tab.textContent),
      controlsOverflow: overflow.map(
        (element) => element.getAttribute("aria-label") || element.textContent,
      ),
    };
  });
  assert.equal(layout.pageOverflow, false, `${name}: page overflow`);
  assert.deepEqual(layout.controlsOverflow, [], `${name}: controls overflow`);
  assert.deepEqual(
    layout.clippedTabLabels,
    [],
    `${name}: clipped bottom tab labels`,
  );
  await page.screenshot({ path: path.join(output, `${width}-${name}.png`) });
  findings.push({ width, screen: name, ...layout });
}

(async () => {
  await fs.mkdir(output, { recursive: true });
  const browser = await chromium.launch({ channel: "chrome", headless: true });
  try {
    for (const width of [320, 390, 768]) {
      const context = await browser.newContext({
        viewport: { width, height: 844 },
        reducedMotion: "reduce",
      });
      const page = await context.newPage();
      const errors = [];
      page.on("pageerror", (error) => errors.push(error.message));
      await page.goto(baseURL, { waitUntil: "networkidle" });
      await expect(page).toHaveURL(/\/auth$/);
      await expect(page.getByRole("tab", { name: /Bảng tin/ })).toHaveCount(0);
      await checkFrame(page, "initial-auth", width);
      for (const route of ["/profile", "/jobs/j1", "/conversation/t1", "/compose"]) {
        await page.goto(`${baseURL}${route}`, { waitUntil: "networkidle" });
        await expect(page).toHaveURL(/\/auth$/);
        await expect(page.getByRole("tab")).toHaveCount(0);
      }
      const loginButton = page.getByRole("button", { name: "Đăng nhập", exact: true }).last();
      await loginButton.click();
      await expect(page).toHaveURL(/\/auth$/);
      await page.getByRole("textbox", { name: "Email", exact: true }).fill("invalid-email");
      await loginButton.click();
      await expect(page).toHaveURL(/\/auth$/);
      await page.getByRole("textbox", { name: "Email", exact: true }).fill("candidate@example.test");
      await loginButton.click();
      await expect(page).toHaveURL(/\/auth$/);
      await page.getByRole("textbox", { name: "Mật khẩu", exact: true }).fill("short");
      await loginButton.click();
      await expect(page).toHaveURL(/\/auth$/);
      await page.getByRole("textbox", { name: "Mật khẩu", exact: true }).fill("Aresa123!");
      await page.getByRole("button", { name: "Đăng nhập", exact: true }).last().click();
      await expect(
        page.getByRole("heading", { name: "Aresa", exact: true }),
      ).toBeVisible();
      await expect(page.getByRole("tab", { name: /Bảng tin/ })).toBeVisible();
      await checkFrame(page, "feed", width);
      await page
        .getByRole("button", { name: "Thông báo", exact: true })
        .click();
      await page
        .getByRole("button", { name: "Đánh dấu tất cả đã đọc", exact: true })
        .click();
      await page.getByRole("button", { name: "Chưa đọc", exact: true }).click();
      await expect(
        page.getByText("Bạn đã cập nhật hết rồi", { exact: true }),
      ).toBeVisible();
      await checkFrame(page, "notifications-empty", width);
      await page.getByRole("button", { name: "Quay lại", exact: true }).click();
      await page
        .getByRole("button", { name: "Tạo bài viết mới", exact: true })
        .click();
      await page
        .getByRole("textbox", { name: "Nội dung bài viết", exact: true })
        .fill("Chia sẻ kinh nghiệm xây dựng giao diện Aresa.");
      await checkFrame(page, "compose", width);
      await page.getByRole("button", { name: "Đăng", exact: true }).click();
      await expect(
        page
          .getByText("Chia sẻ kinh nghiệm xây dựng giao diện Aresa.", {
            exact: true,
          })
          .filter({ visible: true }),
      ).toHaveCount(1);

      await page
        .getByRole("button", { name: "Đang theo dõi", exact: true })
        .click();
      await expect(
        page.getByRole("button", {
          name: "Xem hồ sơ Trần Hà Linh",
          exact: true,
        }),
      ).toBeVisible();
      await expect(
        page
          .getByText("Lumi Technology", { exact: true })
          .filter({ visible: true }),
      ).toHaveCount(0);
      await page.getByRole("tab", { name: /Mạng lưới/ }).click();
      await expect(
        page.getByRole("heading", { name: "Mạng lưới", exact: true }),
      ).toBeVisible();
      await checkFrame(page, "network", width);
      await page
        .getByLabel("Tìm kiếm người trong mạng lưới")
        .fill("không-tìm-thấy-000");
      await expect(
        page.getByText("Chưa tìm thấy người phù hợp", { exact: true }),
      ).toBeVisible();
      await page
        .getByRole("button", { name: "Xóa tìm kiếm", exact: true })
        .click();
      await page
        .getByRole("button", { name: "Đã kết nối", exact: true })
        .first()
        .click();
      await page
        .getByRole("button", { name: "Xem hồ sơ Lê Thảo Vy", exact: true })
        .click();
      await page.getByRole("button", { name: "Nhắn tin", exact: true }).click();
      await expect(page).toHaveURL(/\/conversation\/t1$/);
      await expect(
        page.getByText(/Rất vui được trao đổi với bạn!/),
      ).toBeAttached();
      await checkFrame(page, "conversation", width);
      await page
        .getByRole("textbox", { name: "Nội dung tin nhắn", exact: true })
        .fill("Mình muốn trao đổi thêm về công việc.");
      await page
        .getByRole("button", { name: "Gửi tin nhắn mẫu", exact: true })
        .click();
      await expect(
        page.getByText("Mình muốn trao đổi thêm về công việc.", {
          exact: true,
        }),
      ).toBeVisible();
      await page.getByRole("button", { name: "Quay lại", exact: true }).click();
      await page.getByRole("button", { name: "Quay lại", exact: true }).click();
      await page.getByRole("tab", { name: /Tin nhắn/ }).click();
      await expect(
        page.getByRole("button", {
          name: "Nhắn tin với Lê Thảo Vy",
          exact: true,
        }),
      ).toHaveCount(1);
      await expect(
        page.getByRole("button", { name: "Chưa đọc (1)", exact: true }),
      ).toBeVisible();
      await checkFrame(page, "messages", width);
      await page.getByRole("tab", { name: /Cá nhân/ }).click();
      await expect(
        page.getByRole("heading", { name: "Hồ sơ", exact: true }),
      ).toBeVisible();
      await expect(page.getByText("156", { exact: true })).toHaveCount(0);
      await expect(
        page.getByRole("button", { name: /Dành cho doanh nghiệp/ }),
      ).toHaveCount(0);
      await checkFrame(page, "profile", width);
      await page
        .getByRole("button", { name: "Chỉnh sửa hồ sơ", exact: true })
        .click();
      await expect(
        page.getByRole("textbox", { name: "Họ và tên", exact: true }),
      ).toBeVisible();
      await checkFrame(page, "profile-editor", width);
      await page.getByRole("button", { name: "Đóng", exact: true }).click();
      await page.getByRole("button", { name: "Đăng xuất", exact: true }).click();
      await expect(page).toHaveURL(/\/auth$/);
      await expect(page.getByRole("tab")).toHaveCount(0);
      await page.goBack();
      await expect(page.getByRole("tab")).toHaveCount(0);

      for (const route of [
        "/company",
        "/company/verification",
        "/company/jobs",
        "/admin",
        "/admin/users",
      ]) {
        await page.goto(`${baseURL}${route}`, { waitUntil: "networkidle" });
        await expect(page).toHaveURL(/\/auth$/);
        await expect(page.getByRole("radio")).toHaveCount(0);
        await expect(
          page.getByRole("textbox", { name: "Tên doanh nghiệp", exact: true }),
        ).toHaveCount(0);
        await expect(
          page.getByRole("button", {
            name: "Xem giao diện doanh nghiệp",
            exact: true,
          }),
        ).toHaveCount(0);
        await expect(
          page.getByRole("button", {
            name: "Đăng nhập",
            exact: true,
          }).last(),
        ).toBeVisible();
      }

      await page.goto(`${baseURL}/auth?role=company`, {
        waitUntil: "networkidle",
      });
      await expect(page.getByRole("radio")).toHaveCount(0);
      await expect(
        page.getByRole("textbox", { name: "Tên doanh nghiệp", exact: true }),
      ).toHaveCount(0);
      await expect(
        page.getByRole("button", {
          name: "Xem giao diện doanh nghiệp",
          exact: true,
        }),
      ).toHaveCount(0);
      await checkFrame(page, "candidate-login", width);
      await page
        .getByRole("textbox", { name: "Email", exact: true })
        .fill("ungvien@aresa.vn");
      await page
        .getByRole("textbox", { name: "Mật khẩu", exact: true })
        .fill("Aresa123!");
      await page
        .getByRole("button", { name: "Đăng nhập", exact: true }).last()
        .click();
      await page.getByRole("tab", { name: /Cá nhân/ }).click();
      await expect(
        page.getByRole("heading", { name: "Hồ sơ", exact: true }),
      ).toBeVisible();

      await page.goto(`${baseURL}/auth?role=admin`, {
        waitUntil: "networkidle",
      });
      await expect(page.getByRole("radio")).toHaveCount(0);
      await expect(
        page.getByRole("button", {
          name: "Xem giao diện doanh nghiệp",
          exact: true,
        }),
      ).toHaveCount(0);
      await page.getByRole("button", { name: "Đăng ký", exact: true }).click();
      await page.getByRole("button", { name: "Tạo tài khoản", exact: true }).click();
      await expect(page).toHaveURL(/\/auth\?role=admin$/);
      await expect(
        page.getByRole("textbox", { name: "Tên doanh nghiệp", exact: true }),
      ).toHaveCount(0);
      await page
        .getByRole("textbox", { name: "Họ và tên", exact: true })
        .fill("Ứng viên kiểm thử");
      await page
        .getByRole("textbox", { name: "Email", exact: true })
        .fill("ungvien@aresa.vn");
      await page
        .getByRole("textbox", { name: "Mật khẩu", exact: true })
        .fill("Aresa123!");
      await checkFrame(page, "candidate-register", width);
      await page
        .getByRole("button", { name: "Tạo tài khoản", exact: true })
        .click();
      await page.getByRole("tab", { name: /Cá nhân/ }).click();
      await expect(
        page.getByRole("heading", { name: "Hồ sơ", exact: true }),
      ).toBeVisible();
      await expect(
        page.getByRole("img", {
          name: "Ảnh đại diện Ứng viên kiểm thử",
          exact: true,
        }),
      ).toBeVisible();
      await expect(
        page.getByRole("button", { name: /Dành cho doanh nghiệp/ }),
      ).toHaveCount(0);
      await checkFrame(page, "candidate-profile", width);
      assert.deepEqual(errors, [], `${width}: JavaScript errors`);
      await context.close();
    }
    await fs.writeFile(
      path.join(output, "results.json"),
      JSON.stringify(
        { passed: true, checkedAt: new Date().toISOString(), findings },
        null,
        2,
      ),
    );
    console.log(
      `PASS: ${findings.length} screen checks; following feed, conversation history/unread, candidate-only auth and blocked business/admin deep links.`,
    );
  } catch (error) {
    for (const context of browser.contexts()) {
      for (const page of context.pages()) {
        await page.screenshot({ path: path.join(output, "failure.png") });
      }
    }
    throw error;
  } finally {
    await browser.close();
  }
})().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
