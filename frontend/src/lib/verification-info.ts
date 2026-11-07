import type { CompanyVerificationInfo } from "@/types";

export const emptyVerificationInfo: CompanyVerificationInfo = {
  legalName: "",
  taxId: "",
  registeredAddress: "",
  province: "",
  industry: "",
  contactEmail: "",
  contactPhone: "",
  companySize: "",
  website: "",
  description: "",
  logoFileName: "",
  logoFileId: "",
};

const requiredFields = [
  ["legalName", "Tên pháp lý doanh nghiệp"],
  ["taxId", "Mã số thuế"],
  ["registeredAddress", "Địa chỉ trụ sở"],
  ["province", "Tỉnh/Thành phố"],
  ["industry", "Ngành nghề hoạt động"],
  ["contactEmail", "Email liên hệ"],
  ["contactPhone", "Số điện thoại liên hệ"],
] as const;
const limits: Record<keyof CompanyVerificationInfo, number> = {
  legalName: 200,
  taxId: 13,
  registeredAddress: 500,
  province: 120,
  industry: 160,
  contactEmail: 254,
  contactPhone: 24,
  companySize: 80,
  website: 2048,
  description: 5000,
  logoFileName: 255,
  logoFileId: 36,
};

export function getVerificationInfoError(value: unknown): string | null {
  if (!value || typeof value !== "object" || Array.isArray(value))
    return "Vui lòng điền thông tin xác minh doanh nghiệp.";
  const info = value as Record<string, unknown>;
  for (const [key, label] of requiredFields) {
    if (typeof info[key] !== "string" || !(info[key] as string).trim())
      return `Vui lòng điền ${label.toLowerCase()}.`;
  }
  for (const key of Object.keys(limits) as Array<
    keyof CompanyVerificationInfo
  >) {
    const text = info[key];
    if (text === undefined) continue;
    if (
      typeof text !== "string" ||
      text.length > limits[key] ||
      /[\u0000-\u0008\u000b\u000c\u000e-\u001f\u007f]/.test(text)
    )
      return "Thông tin xác minh không hợp lệ hoặc vượt độ dài cho phép.";
  }
  if (!/^\d{10,13}$/.test((info.taxId as string).trim()))
    return "Mã số thuế cần có từ 10 đến 13 chữ số.";
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test((info.contactEmail as string).trim()))
    return "Email liên hệ không hợp lệ.";
  const phone = (info.contactPhone as string).trim();
  if (
    !/^\+?[\d\s().-]+$/.test(phone) ||
    !/^\d{8,15}$/.test(phone.replace(/\D/g, ""))
  )
    return "Số điện thoại liên hệ không hợp lệ.";
  if (typeof info.website === "string" && info.website.trim()) {
    try {
      const url = new URL(info.website.trim());
      if (
        !["http:", "https:"].includes(url.protocol) ||
        url.username ||
        url.password
      )
        return "Website cần là địa chỉ http hoặc https hợp lệ.";
    } catch {
      return "Website cần là địa chỉ http hoặc https hợp lệ.";
    }
  }
  if (typeof info.logoFileName === "string" && /[\\/]/.test(info.logoFileName))
    return "Tên tệp logo không hợp lệ.";
  if (
    typeof info.logoFileId === "string" &&
    info.logoFileId &&
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(
      info.logoFileId,
    )
  )
    return "Mã tệp logo không hợp lệ.";
  return null;
}

export function normalizeVerificationInfo(
  info: CompanyVerificationInfo,
): CompanyVerificationInfo {
  const normalized = { ...emptyVerificationInfo };
  for (const key of Object.keys(emptyVerificationInfo) as Array<
    keyof CompanyVerificationInfo
  >) {
    normalized[key] = typeof info[key] === "string" ? info[key].trim() : "";
  }
  return normalized;
}
