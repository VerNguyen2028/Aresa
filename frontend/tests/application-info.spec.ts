import { fillTestCredentials } from "./helpers/login";
import { test, expect, type Page } from "@playwright/test";
import { fillApplicationInfo } from "./helpers/application";

const next = (page: Page) =>
  page.getByRole("button", { name: "Tiếp tục", exact: true });
const noLanguages = (page: Page) =>
  page.getByRole("checkbox", { name: "Không có ngoại ngữ nào", exact: true });

async function answerEmployerQuestions(page: Page) {
  await page
    .getByLabel("Bạn có bao nhiêu năm kinh nghiệm với React?")
    .fill("3 năm");
  await page
    .getByLabel("Bạn có thể làm việc hybrid tại Đà Nẵng không?")
    .fill("Có, tôi có thể làm việc hybrid.");
}

test.beforeEach(async ({ page }) => {
  await page.goto("/login");
  await fillTestCredentials(page, "Thành viên");
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
  await page.goto("/jobs/apply?id=j1");
  await next(page).click();
  await expect(
    page.getByRole("heading", { name: "Thông tin cơ bản", exact: true }),
  ).toBeVisible();
});

test("preferred work locations allow three unique choices and can be replaced", async ({
  page,
}) => {
  const locations = page.getByLabel("Địa điểm làm việc ưa thích");
  await expect(page.getByText("0/3 địa điểm", { exact: true })).toBeVisible();
  await locations.selectOption("Hà Nội");
  await expect(locations.locator('option[value="Hà Nội"]')).toHaveJSProperty(
    "disabled",
    true,
  );
  await locations.selectOption("Đà Nẵng");
  await locations.selectOption("TP. Hồ Chí Minh");
  await expect(locations).toBeDisabled();
  await expect(page.getByText("3/3 địa điểm", { exact: true })).toBeVisible();

  await page
    .getByRole("button", { name: "Bỏ địa điểm Hà Nội", exact: true })
    .click();
  await expect(locations).toBeEnabled();
  await expect(page.getByText("2/3 địa điểm", { exact: true })).toBeVisible();
  await expect(locations.locator('option[value="Hà Nội"]')).toHaveJSProperty(
    "disabled",
    false,
  );
  await locations.selectOption("Hải Phòng");
  await expect(page.getByRole("button", { name: /^Bỏ địa điểm / })).toHaveCount(
    3,
  );
  await expect(
    page.getByRole("button", { name: "Bỏ địa điểm Hà Nội", exact: true }),
  ).toHaveCount(0);
  await expect(
    page.getByRole("button", { name: "Bỏ địa điểm Hải Phòng", exact: true }),
  ).toBeVisible();
});

test("foreign languages keep their draft when toggled and require complete rows", async ({
  page,
}) => {
  await fillApplicationInfo(page);
  await answerEmployerQuestions(page);
  await expect(
    page.getByRole("combobox", { name: "Ngoại ngữ 1", exact: true }),
  ).toHaveCount(0);
  await noLanguages(page).uncheck();
  await page
    .getByRole("combobox", { name: "Ngoại ngữ 1", exact: true })
    .selectOption("Tiếng Anh");
  await page
    .getByRole("combobox", { name: "Trình độ 1", exact: true })
    .selectOption("Thành thạo");
  await page
    .getByRole("button", { name: "Thêm ngôn ngữ khác", exact: true })
    .click();
  await page
    .getByRole("combobox", { name: "Ngoại ngữ 2", exact: true })
    .selectOption("Tiếng Nhật");
  await expect(
    page
      .getByRole("combobox", { name: "Ngoại ngữ 2", exact: true })
      .locator('option[value="Tiếng Anh"]'),
  ).toHaveJSProperty("disabled", true);
  await next(page).click();
  await expect(
    page.getByRole("heading", { name: "Thông tin cơ bản", exact: true }),
  ).toBeVisible();
  expect(
    await page
      .getByRole("combobox", { name: "Trình độ 2", exact: true })
      .evaluate((select: HTMLSelectElement) => select.validity.valueMissing),
  ).toBe(true);

  await page
    .getByRole("combobox", { name: "Trình độ 2", exact: true })
    .selectOption("Khá");
  await noLanguages(page).check();
  await expect(
    page.getByRole("combobox", { name: "Ngoại ngữ 1", exact: true }),
  ).toHaveCount(0);
  await noLanguages(page).uncheck();
  await expect(
    page.getByRole("combobox", { name: "Ngoại ngữ 1", exact: true }),
  ).toHaveValue("Tiếng Anh");
  await expect(
    page.getByRole("combobox", { name: "Ngoại ngữ 2", exact: true }),
  ).toHaveValue("Tiếng Nhật");
  await page
    .getByRole("button", { name: "Xóa ngoại ngữ 1", exact: true })
    .click();
  await expect(
    page.getByRole("combobox", { name: "Ngoại ngữ 1", exact: true }),
  ).toHaveValue("Tiếng Nhật");
  await expect(
    page.getByRole("combobox", { name: "Trình độ 1", exact: true }),
  ).toHaveValue("Khá");
  await next(page).click();
  await expect(
    page.getByRole("heading", { name: "Kiểm tra hồ sơ", exact: true }),
  ).toBeVisible();
  await expect(page.locator(".application-layout form")).toContainText(
    "Tiếng Nhật",
  );
  await expect(page.locator(".application-layout form")).not.toContainText(
    "Tiếng Anh",
  );
});

test("phone validation and the cover letter limit prevent invalid information", async ({
  page,
}) => {
  await fillApplicationInfo(page);
  await answerEmployerQuestions(page);
  await page.getByLabel("Số điện thoại").fill("123");
  await next(page).click();
  await expect(
    page.getByRole("alert").filter({ hasText: /điện thoại/ }),
  ).toBeVisible();
  await expect(
    page.getByRole("heading", { name: "Thông tin cơ bản", exact: true }),
  ).toBeVisible();

  await page.getByLabel("Số điện thoại").fill("+84 901 234 567");
  const letter = page.getByLabel("Thư xin việc");
  await letter.fill("   ");
  await next(page).click();
  await expect(
    page.getByRole("alert").filter({ hasText: /thư xin việc/i }),
  ).toBeVisible();
  await expect(letter).toHaveAttribute("maxlength", "500");
  await letter.fill("a".repeat(501));
  await expect(letter).toHaveValue("a".repeat(500));
  await expect(
    page.getByText("Còn 0/500 ký tự", { exact: true }),
  ).toBeVisible();
  await next(page).click();
  await expect(
    page.getByRole("heading", { name: "Kiểm tra hồ sơ", exact: true }),
  ).toBeVisible();
});

test("review preserves edits and consent is required before saving the complete application", async ({
  page,
}) => {
  const originalName = await page.evaluate(
    () =>
      JSON.parse(localStorage.getItem("aresa.frontend.v1")!).profile
        .name as string,
  );
  await expect(page.getByLabel("Họ và tên đầy đủ")).toHaveValue(originalName);
  await fillApplicationInfo(page);
  await answerEmployerQuestions(page);
  await page.getByLabel("Họ và tên đầy đủ").fill("Phạm Minh Khoa");
  await page.getByLabel("Số điện thoại").fill("+84 901 234 567");
  await page.getByLabel("Địa điểm làm việc ưa thích").selectOption("Hà Nội");
  await noLanguages(page).uncheck();
  await page
    .getByRole("combobox", { name: "Ngoại ngữ 1", exact: true })
    .selectOption("Tiếng Anh");
  await page
    .getByRole("combobox", { name: "Trình độ 1", exact: true })
    .selectOption("Khá");
  const coverLetter =
    "Tôi có 3 năm phát triển sản phẩm React và mong muốn đóng góp cho đội ngũ.";
  await page.getByLabel("Thư xin việc").fill(coverLetter);
  await next(page).click();
  const review = page.locator(".application-layout form");
  await expect(
    page.getByRole("heading", { name: "Kiểm tra hồ sơ", exact: true }),
  ).toBeVisible();
  for (const text of [
    "Phạm Minh Khoa",
    "+84 901 234 567",
    "Đà Nẵng",
    "Hà Nội",
    "3–5 năm",
    "Tiếng Anh",
    "Khá",
    coverLetter,
  ]) {
    await expect(review).toContainText(text);
  }
  await page.getByRole("button", { name: "Quay lại", exact: true }).click();
  await expect(page.getByLabel("Họ và tên đầy đủ")).toHaveValue(
    "Phạm Minh Khoa",
  );
  await expect(page.getByLabel("Thư xin việc")).toHaveValue(coverLetter);
  await expect(
    page.getByRole("combobox", { name: "Ngoại ngữ 1", exact: true }),
  ).toHaveValue("Tiếng Anh");
  await expect(page.getByText("2/3 địa điểm", { exact: true })).toBeVisible();
  await next(page).click();
  const consent = page.getByRole("checkbox");
  await expect(consent).toHaveCount(1);
  await expect(consent).not.toBeChecked();
  await page.getByRole("button", { name: "Gửi hồ sơ", exact: true }).click();
  await expect(
    page.getByRole("heading", { name: "Kiểm tra hồ sơ", exact: true }),
  ).toBeVisible();
  expect(
    await consent.evaluate(
      (input: HTMLInputElement) => input.validity.valueMissing,
    ),
  ).toBe(true);
  await consent.check();
  await page.getByRole("button", { name: "Gửi hồ sơ", exact: true }).click();
  await expect(
    page.getByRole("heading", { name: "Hồ sơ đã sẵn sàng!", exact: true }),
  ).toBeVisible();

  const saved = await page.evaluate(() => {
    const data = JSON.parse(localStorage.getItem("aresa.frontend.v1")!);
    return {
      application: data.applications.find(
        (item: { jobId: string; mine: boolean }) =>
          item.jobId === "j1" && item.mine,
      ),
      profileName: data.profile.name,
    };
  });
  expect(saved.profileName).toBe(originalName);
  expect(saved.application.name).toBe("Phạm Minh Khoa");
  expect(saved.application.answers).toEqual([
    "3 năm",
    "Có, tôi có thể làm việc hybrid.",
  ]);
  expect(saved.application.details).toEqual({
    fullName: "Phạm Minh Khoa",
    phone: "+84 901 234 567",
    preferredLocations: ["Đà Nẵng", "Hà Nội"],
    experience: "3–5 năm",
    noForeignLanguages: false,
    languages: [{ language: "Tiếng Anh", level: "Khá" }],
    coverLetter,
    consent: true,
  });
  await page.getByRole("link", { name: "Theo dõi hồ sơ", exact: true }).click();
  await page
    .locator(".card")
    .filter({ hasText: "Frontend Developer" })
    .getByRole("button", { name: "Xem hồ sơ", exact: true })
    .click();
  await expect(page.getByRole("dialog")).toContainText("Phạm Minh Khoa");
  await expect(page.getByRole("dialog")).toContainText(coverLetter);
});
