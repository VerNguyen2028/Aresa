import { fillTestCredentials } from "../helpers/login";
import { expect, test } from "@playwright/test";
import { fillVerificationInfo } from "../helpers/verification";

const check = expect.configure({ timeout: 5_000 });

// Valid blank one-page PDF used only as a synthetic upload fixture.
const registrationDocument = Buffer.from(
  "JVBERi0xLjQKMSAwIG9iago8PCAvVHlwZSAvQ2F0YWxvZyAvUGFnZXMgMiAwIFIgPj4KZW5kb2JqCjIgMCBvYmoKPDwgL1R5cGUgL1BhZ2VzIC9LaWRzIFszIDAgUl0gL0NvdW50IDEgPj4KZW5kb2JqCjMgMCBvYmoKPDwgL1R5cGUgL1BhZ2UgL1BhcmVudCAyIDAgUiAvTWVkaWFCb3ggWzAgMCA1OTUgODQyXSAvUmVzb3VyY2VzIDw8ID4+IC9Db250ZW50cyA0IDAgUiA+PgplbmRvYmoKNCAwIG9iago8PCAvTGVuZ3RoIDAgPj4Kc3RyZWFtCgplbmRzdHJlYW0KZW5kb2JqCnhyZWYKMCA1CjAwMDAwMDAwMDAgNjU1MzUgZiAKMDAwMDAwMDAwOSAwMDAwMCBuIAowMDAwMDAwMDU4IDAwMDAwIG4gCjAwMDAwMDAxMTUgMDAwMDAgbiAKMDAwMDAwMDIxOSAwMDAwMCBuIAp0cmFpbGVyCjw8IC9TaXplIDUgL1Jvb3QgMSAwIFIgPj4Kc3RhcnR4cmVmCjI2OAolJUVPRgo=",
  "base64",
);

test(
  "an independent admin session receives a newly submitted company verification request",
  { tag: "@production-acceptance" },
  async ({ browser, page: company, baseURL }, testInfo) => {
    test.setTimeout(60_000);
    const independentContext = await browser.newContext({ baseURL });
    try {
      const unique = `${Date.now()}-${testInfo.workerIndex}`;
      const companyName = `Công ty Kiểm thử Liên phiên ${unique}`;
      const email = `acceptance-org-${unique}@example.com`;
      const tax = `0${Date.now().toString().slice(-9)}`;
      const filename = `verification-${unique}.pdf`;
      await company.goto("/register");
      await company
        .getByRole("radio", { name: "Doanh nghiệp", exact: true })
        .check();
      await company.getByLabel("Tên doanh nghiệp").fill(companyName);
      await company.getByLabel("Họ và tên").fill("Nguyễn Minh Kiểm Thử");
      await company.getByRole("textbox", { name: /^Email/ }).fill(email);
      await company.getByLabel(/^Mật khẩu/).fill("AcceptanceOrg789!");
      await company.getByLabel("Nhập lại mật khẩu").fill("AcceptanceOrg789!");
      await company.getByRole("checkbox").check();
      await company
        .getByRole("button", {
          name: "Tạo tài khoản doanh nghiệp",
          exact: true,
        })
        .click();
      await check(company).toHaveURL(/\/company\/verification$/);

      await company.goto("/company/settings");
      await company.getByLabel("Lĩnh vực").fill("Phát triển phần mềm");
      await company.getByLabel("Quy mô").selectOption("11–50 nhân viên");
      await company.getByLabel(/^Địa chỉ/).fill("Hải Châu, Đà Nẵng");
      await company
        .getByLabel("Giới thiệu doanh nghiệp")
        .fill(
          "Doanh nghiệp thử nghiệm luồng gửi hồ sơ xác minh và tiếp nhận bởi quản trị viên ở phiên độc lập.",
        );
      await company
        .getByRole("button", { name: "Lưu thay đổi", exact: true })
        .click();
      await check(
        company
          .getByRole("status")
          .filter({ hasText: "Đã lưu thông tin doanh nghiệp" }),
      ).toBeVisible();
      await company.reload();
      await check(company.getByLabel("Tên doanh nghiệp")).toHaveValue(
        companyName,
      );
      await check(company.getByLabel("Lĩnh vực")).toHaveValue(
        "Phát triển phần mềm",
      );
      await check(company.getByLabel("Quy mô")).toHaveValue("11–50 nhân viên");
      await check(company.getByLabel(/^Địa chỉ/)).toHaveValue(
        "Hải Châu, Đà Nẵng",
      );

      await company.goto("/company/verification");
      await fillVerificationInfo(company, {
        legalName: companyName,
        taxId: tax,
        contactEmail: email,
      });
      await company.getByLabel("Giấy đăng ký doanh nghiệp").setInputFiles({
        name: filename,
        mimeType: "application/pdf",
        buffer: registrationDocument,
      });
      await company
        .getByRole("button", { name: "Gửi yêu cầu xác minh", exact: true })
        .click();
      await check(
        company.getByRole("heading", {
          name: "Hồ sơ đang được xét duyệt",
          exact: true,
        }),
      ).toBeVisible();
      const receipt = company.locator(".company-verification-pending");
      await check(receipt).toContainText(companyName);
      await check(receipt).toContainText(tax);
      await check(receipt).toContainText(filename);
      await testInfo.attach("submitted-verification", {
        body: Buffer.from(
          JSON.stringify({ companyName, email, tax, filename }),
        ),
        contentType: "application/json",
      });

      const admin = await independentContext.newPage();
      await admin.goto("/login");
      await fillTestCredentials(admin, "Quản trị viên");
      await admin
        .getByRole("button", { name: "Đăng nhập", exact: true })
        .click();
      await check(
        admin.getByRole("button", { name: "Mở menu tài khoản" }),
      ).toBeVisible();
      await admin.goto("/admin/requests");
      await admin.reload();
      await check(
        admin.getByRole("heading", {
          name: "Yêu cầu doanh nghiệp",
          exact: true,
        }),
      ).toBeVisible();
      await admin
        .getByRole("textbox", { name: "Tìm tên doanh nghiệp", exact: true })
        .fill(companyName);
      const request = admin
        .locator(".data-table tbody tr")
        .filter({ hasText: companyName });
      try {
        await check(
          request,
          "Quản trị viên ở phiên trình duyệt độc lập phải nhận được yêu cầu xác minh vừa gửi.",
        ).toHaveCount(1);
        await check(request).toContainText("Chờ xét duyệt");
        await request
          .getByRole("link", { name: "Xét duyệt", exact: true })
          .click();
        await check(admin.locator("main")).toContainText(companyName);
        await check(admin.locator("main")).toContainText(tax);
        await check(admin.locator("main")).toContainText(filename);
      } catch (error) {
        await testInfo.attach("independent-admin-requests", {
          body: await admin.screenshot(),
          contentType: "image/png",
        });
        throw error;
      }
    } finally {
      await independentContext.close();
    }
  },
);
