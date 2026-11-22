import { expect, test, type Page } from "@playwright/test";
import { readFile } from "node:fs/promises";
import { initialData } from "../src/lib/seed";

const key = "aresa.frontend.v1";
const subject = "Mời phỏng vấn Frontend tại Lumi";
const letterName = "Thu-moi-phong-van-Aresa.pdf";
function pdfLetter() {
  const stream = "BT /F1 12 Tf 50 720 Td (Aresa interview invitation) Tj ET\n";
  const objects = [
    "<< /Type /Catalog /Pages 2 0 R >>",
    "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
    "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>",
    "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
    `<< /Length ${Buffer.byteLength(stream)} >>\nstream\n${stream}endstream`,
  ];
  let result = "%PDF-1.4\n";
  const offsets = [0];
  objects.forEach((object, index) => {
    offsets.push(Buffer.byteLength(result));
    result += `${index + 1} 0 obj\n${object}\nendobj\n`;
  });
  const xref = Buffer.byteLength(result);
  result += `xref\n0 ${objects.length + 1}\n0000000000 65535 f \n`;
  result += offsets
    .slice(1)
    .map((offset) => `${String(offset).padStart(10, "0")} 00000 n \n`)
    .join("");
  result += `trailer\n<< /Size ${objects.length + 1} /Root 1 0 R >>\nstartxref\n${xref}\n%%EOF\n`;
  return Buffer.from(result);
}
const letter = pdfLetter();

async function employer(page: Page) {
  const data = structuredClone(initialData);
  data.session = {
    name: "Trần Mai",
    email: "company@aresa.demo",
    role: "company",
  };
  data.company.verified = true;
  data.notifications = [];
  Object.assign(
    data.requests.find((item) => item.id === "req1")!,
    {
      company: data.company.name,
      companySlug: data.company.slug,
      kind: "Xác minh",
      status: "Đã phê duyệt",
      reviewedAt: "2026-11-01T00:00:00Z",
      reviewedBy: "admin@aresa.demo",
    },
  );
  Object.assign(
    data.applications.find((application) => application.id === "a3")!,
    {
      email: "member@aresa.demo",
      name: "Nguyễn Minh Anh",
      stage: "Mới",
    },
  );
  data.accounts.push({
    ...data.accounts[0],
    id: "interview-other-member",
    email: "other@example.test",
    name: "Ứng viên khác",
  });
  await page.addInitScript(
    ({ key, data }) => {
      if (!localStorage.getItem(key))
        localStorage.setItem(key, JSON.stringify(data));
    },
    { key, data },
  );
  await page.goto("/company/candidates/detail?id=a3");
  await expect(
    page.getByRole("heading", { name: "Hồ sơ ứng viên", exact: true }),
  ).toBeVisible();
}

async function openInvitation(page: Page) {
  await page
    .getByRole("combobox", { name: "Trạng thái", exact: true })
    .selectOption("Phỏng vấn");
  await page
    .getByRole("button", { name: "Gửi thông báo cho ứng viên", exact: true })
    .click();
  const dialog = page.getByRole("dialog", {
    name: "Gửi thư mời phỏng vấn",
    exact: true,
  });
  await expect(dialog).toBeVisible();
  return dialog;
}

async function fillInvitation(page: Page, format = "onsite") {
  const dialog = page.getByRole("dialog", {
    name: "Gửi thư mời phỏng vấn",
    exact: true,
  });
  await dialog.getByLabel("Thư mời phỏng vấn", { exact: true }).setInputFiles({
    name: letterName,
    mimeType: "application/pdf",
    buffer: letter,
  });
  await expect(dialog.getByText(letterName, { exact: true })).toBeVisible();
  await dialog.getByLabel("Tiêu đề thư mời").fill(subject);
  await dialog.getByLabel("Thời gian phỏng vấn").fill("2028-03-15T09:30");
  await dialog.getByLabel("Hình thức phỏng vấn").selectOption(format);
  if (format === "onsite")
    await dialog
      .getByLabel("Địa điểm phỏng vấn")
      .fill("Tầng 3, 52 Nguyễn Văn Linh, Đà Nẵng");
  else
    await dialog
      .getByLabel("Liên kết phỏng vấn")
      .fill("https://meet.example.test/aresa-interview");
  await dialog
    .getByLabel("Thông tin liên hệ")
    .fill("hr@lumi.example.test · 0901234567");
  await dialog
    .getByLabel("Lời nhắn cho ứng viên")
    .fill(
      "Chào Minh Anh, mời bạn trao đổi cùng đội ngũ Frontend. Vui lòng xem thư mời đính kèm.",
    );
  return dialog;
}

async function switchAccount(page: Page, email: string) {
  await page
    .getByRole("button", { name: "Mở menu tài khoản", exact: true })
    .click();
  await page.getByRole("button", { name: "Đăng xuất", exact: true }).click();
  await page.goto("/login");
  await page.getByRole("textbox", { name: /^Email/ }).fill(email);
  await page.getByLabel(/^Mật khẩu/).fill("Aresa123!");
  await page
    .getByRole("button", { name: "Đăng nhập", exact: true })
    .last()
    .click();
  await expect(
    page.getByRole("button", { name: "Mở menu tài khoản", exact: true }),
  ).toBeVisible();
}

test("interview stage reveals invitation action and assignee control is removed", async ({
  page,
}) => {
  await employer(page);
  await page.goto("/company/candidates");
  await expect(page.getByRole("columnheader", { name: "Ứng viên", exact: true })).toBeVisible();
  await expect(page.getByRole("columnheader", { name: "Người phụ trách", exact: true })).toHaveCount(0);
  await expect(page.getByRole("columnheader")).toHaveCount(4);
  await expect(page.locator(".data-table").getByText("Chưa phân công", { exact: true })).toHaveCount(0);
  await page.goto("/company/candidates/detail?id=a3");
  await expect(
    page.getByRole("combobox", { name: "Người phụ trách", exact: true }),
  ).toHaveCount(0);
  await expect(
    page.getByRole("button", {
      name: "Gửi thông báo cho ứng viên",
      exact: true,
    }),
  ).toHaveCount(0);
  const status = page.getByRole("combobox", {
    name: "Trạng thái",
    exact: true,
  });
  await status.selectOption("Phỏng vấn");
  await expect(
    page.getByRole("button", {
      name: "Gửi thông báo cho ứng viên",
      exact: true,
    }),
  ).toBeVisible();
  await status.selectOption("Đang xem xét");
  await expect(
    page.getByRole("button", {
      name: "Gửi thông báo cho ứng viên",
      exact: true,
    }),
  ).toHaveCount(0);
  const dialog = await openInvitation(page);
  await dialog.getByRole("button", { name: "Hủy", exact: true }).click();
  const saved = await page.evaluate(
    (key) => JSON.parse(localStorage.getItem(key)!),
    key,
  );
  expect(
    saved.applications.find(
      (application: { id: string }) => application.id === "a3",
    ).stage,
  ).toBe("Mới");
  expect(saved.notifications).toEqual([]);
});

test("missing letter, renamed executable, past time and insecure online link are rejected", async ({
  page,
}) => {
  await employer(page);
  const dialog = await openInvitation(page);
  const file = dialog.getByLabel("Thư mời phỏng vấn", { exact: true });
  await expect(file).toHaveAttribute("required", "");
  await file.setInputFiles({
    name: "not-a-letter.pdf",
    mimeType: "application/pdf",
    buffer: Buffer.from("MZ executable content"),
  });
  await expect(dialog.getByRole("alert")).toContainText(
    "không phải PDF hợp lệ",
  );
  await fillInvitation(page);
  await dialog.getByLabel("Thời gian phỏng vấn").fill("2020-03-15T09:30");
  await dialog
    .getByRole("button", { name: "Gửi thư mời", exact: true })
    .click();
  await expect(dialog.getByRole("alert")).toHaveText(
    "Thời gian phỏng vấn phải ở tương lai.",
  );
  await dialog.getByLabel("Thời gian phỏng vấn").fill("2028-03-15T09:30");
  await dialog.getByLabel("Hình thức phỏng vấn").selectOption("online");
  await dialog
    .getByLabel("Liên kết phỏng vấn")
    .fill("http://meet.example.test/unsafe");
  await dialog
    .getByRole("button", { name: "Gửi thư mời", exact: true })
    .click();
  await expect(dialog.getByRole("alert")).toHaveText(
    "Vui lòng nhập liên kết họp HTTPS hợp lệ.",
  );
  const saved = await page.evaluate(
    (key) => JSON.parse(localStorage.getItem(key)!),
    key,
  );
  expect(
    saved.applications.find(
      (application: { id: string }) => application.id === "a3",
    ).stage,
  ).toBe("Mới");
  expect(saved.notifications).toEqual([]);
});

test("sending preserves uploaded bytes and only the correct candidate can read or download the invitation", async ({
  page,
}) => {
  await employer(page);
  await openInvitation(page);
  const dialog = await fillInvitation(page, "online");
  await dialog
    .getByRole("button", { name: "Gửi thư mời", exact: true })
    .click();
  await expect(dialog).toHaveCount(0);
  const saved = await page.evaluate(
    (key) => JSON.parse(localStorage.getItem(key)!),
    key,
  );
  const application = saved.applications.find(
    (application: { id: string }) => application.id === "a3",
  );
  expect(application.stage).toBe("Phỏng vấn");
  expect(application.history.join("\n")).toContain(
    "Đã gửi thư mời phỏng vấn tới member@aresa.demo",
  );
  expect(saved.notifications).toHaveLength(1);
  const notice = saved.notifications[0];
  expect(notice.recipientEmail).toBe("member@aresa.demo");
  expect(notice.interviewInvitation.attachment.dataUrl).toBe(
    `data:application/pdf;base64,${letter.toString("base64")}`,
  );
  await switchAccount(page, "other@example.test");
  await expect(
    page.locator('.member-navigation a[href="/notifications"] i'),
  ).toHaveCount(0);
  await page.goto(`/notifications?invitation=${notice.id}`);
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(page.getByText(subject, { exact: true })).toHaveCount(0);
  await expect(
    page.getByRole("link", { name: "Tải thư mời phỏng vấn" }),
  ).toHaveCount(0);
  await expect(
    page.getByText("Không tìm thấy thư mời phỏng vấn dành cho tài khoản này.", {
      exact: true,
    }),
  ).toBeVisible();
  await page.getByRole("button", { name: "Đọc tất cả", exact: true }).click();
  expect(
    await page.evaluate(
      (key) => JSON.parse(localStorage.getItem(key)!).notifications[0].read,
      key,
    ),
  ).toBe(false);
  await switchAccount(page, "member@aresa.demo");
  await expect(
    page.locator('.member-navigation a[href="/notifications"] i'),
  ).toHaveCount(1);
  await page.goto("/notifications");
  await page
    .locator(".notification")
    .getByRole("link", { name: new RegExp(subject) })
    .click();
  const invitation = page.getByRole("dialog", {
    name: "Thư mời phỏng vấn",
    exact: true,
  });
  await expect(invitation).toBeVisible();
  await expect(invitation).toContainText("Lumi Technology");
  await expect(invitation).toContainText("Frontend Developer");
  await expect(invitation).toContainText("Nguyễn Minh Anh");
  await expect(invitation).toContainText("giờ Việt Nam");
  await expect(invitation).toContainText("hr@lumi.example.test");
  await expect(
    invitation.getByRole("link", {
      name: "https://meet.example.test/aresa-interview",
    }),
  ).toHaveAttribute("rel", "noopener noreferrer");
  await expect
    .poll(() =>
      page.evaluate(
        (key) => JSON.parse(localStorage.getItem(key)!).notifications[0].read,
        key,
      ),
    )
    .toBe(true);
  await expect(
    page.locator('.member-navigation a[href="/notifications"] i'),
  ).toHaveCount(0);
  const [download] = await Promise.all([
    page.waitForEvent("download"),
    invitation
      .getByRole("link", { name: "Tải thư mời phỏng vấn", exact: true })
      .click(),
  ]);
  expect(download.suggestedFilename()).toBe(letterName);
  expect(await readFile((await download.path())!)).toEqual(letter);
  for (const width of [1440, 768, 390]) {
    await page.setViewportSize({ width, height: 1000 });
    await page.evaluate(() => window.scrollTo(0, 0));
    await invitation.evaluate((element) => {
      element.scrollTop = 0;
    });
    await page.screenshot({
      path: `.taste-skill/interview-invitation/${width}-candidate-invitation.png`,
    });
    const box = await invitation.boundingBox();
    expect(box!.x).toBeGreaterThanOrEqual(0);
    expect(box!.x + box!.width).toBeLessThanOrEqual(width + 1);
  }
});

test("employer invitation form fits desktop tablet and phone", async ({
  page,
}) => {
  await employer(page);
  await page
    .getByRole("combobox", { name: "Trạng thái", exact: true })
    .selectOption("Phỏng vấn");
  for (const width of [1440, 768, 390]) {
    await page.setViewportSize({ width, height: 1000 });
    await page.evaluate(() => window.scrollTo(0, 0));
    await page.screenshot({
      path: `.taste-skill/interview-invitation/${width}-employer.png`,
      fullPage: true,
    });
    expect(
      await page.evaluate(
        () => document.documentElement.scrollWidth <= innerWidth + 1,
      ),
    ).toBe(true);
    await page
      .getByRole("button", { name: "Gửi thông báo cho ứng viên", exact: true })
      .click();
    await fillInvitation(page);
    const dialog = page.getByRole("dialog", {
      name: "Gửi thư mời phỏng vấn",
      exact: true,
    });
    await page.evaluate(() => window.scrollTo(0, 0));
    await dialog.evaluate((element) => {
      element.scrollTop = 0;
    });
    await page.screenshot({
      path: `.taste-skill/interview-invitation/${width}-letter.png`,
    });
    const box = await dialog.boundingBox();
    expect(box!.x).toBeGreaterThanOrEqual(0);
    expect(box!.x + box!.width).toBeLessThanOrEqual(width + 1);
    await dialog.getByRole("button", { name: "Hủy", exact: true }).click();
  }
});
