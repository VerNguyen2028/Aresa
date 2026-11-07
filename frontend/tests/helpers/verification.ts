import { expect, type Locator, type Page } from "@playwright/test";
import type { CompanyVerificationInfo } from "../../src/types";

export const verificationInfo: CompanyVerificationInfo = {
  legalName: "Lumi Technology",
  taxId: "0401234567",
  registeredAddress: "52 Nguyễn Văn Linh, Hải Châu",
  province: "Đà Nẵng",
  industry: "Phát triển phần mềm",
  contactEmail: "xacthuc@lumi.example",
  contactPhone: "0901234567",
  companySize: "11–50 nhân viên",
  website: "https://lumi.example",
  description: "Đội ngũ xây dựng sản phẩm kết nối nghề nghiệp tại Việt Nam.",
};

export const verificationLabels = {
  legalName: "Tên pháp lý doanh nghiệp",
  taxId: "Mã số thuế",
  registeredAddress: "Địa chỉ trụ sở",
  province: "Tỉnh/Thành phố",
  industry: "Ngành nghề hoạt động",
  contactEmail: "Email liên hệ",
  contactPhone: "Số điện thoại liên hệ",
  companySize: "Quy mô doanh nghiệp",
  website: "Website",
  description: "Giới thiệu doanh nghiệp",
} as const;

export async function fillVerificationInfo(
  page: Page,
  values: Partial<CompanyVerificationInfo> = {},
) {
  const info = { ...verificationInfo, ...values };
  for (const [key, label] of Object.entries(verificationLabels)) {
    await page
      .getByLabel(label, { exact: true })
      .fill(info[key as keyof typeof verificationLabels]);
  }
  return info;
}

export async function expectVerificationDetails(
  details: Locator,
  info: Partial<CompanyVerificationInfo>,
) {
  for (const [key, label] of Object.entries(verificationLabels)) {
    const value =
      info[key as keyof typeof verificationLabels]?.trim() || "Chưa cung cấp";
    await expect(
      details.getByText(label, { exact: true }).locator("..").locator("dd"),
    ).toHaveText(value);
  }
}
