import type { ApplicationDetails } from "@/types";

export const EXPERIENCE_OPTIONS = [
  "Chưa có kinh nghiệm",
  "Dưới 1 năm",
  "1–2 năm",
  "3–5 năm",
  "6–10 năm",
  "Trên 10 năm",
];
export const LANGUAGE_OPTIONS = [
  "Tiếng Anh",
  "Tiếng Nhật",
  "Tiếng Hàn",
  "Tiếng Trung",
  "Tiếng Pháp",
  "Tiếng Đức",
  "Khác",
];
export const LANGUAGE_LEVELS = [
  "Cơ bản",
  "Trung cấp",
  "Khá",
  "Thành thạo",
  "Bản ngữ",
];
export const WORK_LOCATIONS = [
  "Hà Nội",
  "Đà Nẵng",
  "TP. Hồ Chí Minh",
  "Hải Phòng",
  "Cần Thơ",
  "Địa điểm khác",
];

export function getApplicationDetailsError(
  details: ApplicationDetails,
  { requireConsent = true }: { requireConsent?: boolean } = {},
): string | null {
  if (
    !details ||
    typeof details.fullName !== "string" ||
    details.fullName.trim().length < 2 ||
    details.fullName.trim().length > 120
  )
    return "Nhập họ và tên đầy đủ từ 2 đến 120 ký tự.";
  if (
    typeof details.phone !== "string" ||
    !/^\+?\d{8,15}$/.test(details.phone.replace(/[\s().-]/g, ""))
  )
    return "Nhập số điện thoại hợp lệ gồm 8–15 chữ số.";
  if (
    !Array.isArray(details.preferredLocations) ||
    details.preferredLocations.length < 1 ||
    details.preferredLocations.length > 3 ||
    details.preferredLocations.some(
      (location) =>
        typeof location !== "string" ||
        !location.trim() ||
        location.trim().length > 100,
    ) ||
    new Set(
      details.preferredLocations.map((location) =>
        location.trim().toLocaleLowerCase("vi"),
      ),
    ).size !== details.preferredLocations.length
  )
    return "Chọn từ 1 đến 3 địa điểm làm việc khác nhau.";
  if (
    typeof details.experience !== "string" ||
    !EXPERIENCE_OPTIONS.includes(details.experience.trim())
  )
    return "Vui lòng chọn kinh nghiệm chuyên môn.";
  if (typeof details.noForeignLanguages !== "boolean")
    return "Chọn ngoại ngữ hoặc đánh dấu không có ngoại ngữ.";
  if (!details.noForeignLanguages) {
    if (
      !Array.isArray(details.languages) ||
      details.languages.length < 1 ||
      details.languages.length > LANGUAGE_OPTIONS.length ||
      details.languages.some(
        (entry) =>
          !entry ||
          typeof entry.language !== "string" ||
          typeof entry.level !== "string" ||
          !LANGUAGE_OPTIONS.includes(entry.language.trim()) ||
          !LANGUAGE_LEVELS.includes(entry.level.trim()),
      )
    )
      return "Chọn ngoại ngữ và trình độ, hoặc đánh dấu không có ngoại ngữ.";
    if (
      new Set(details.languages.map((entry) => entry.language.trim())).size !==
      details.languages.length
    )
      return "Mỗi ngoại ngữ chỉ được chọn một lần.";
  }
  if (typeof details.coverLetter !== "string" || !details.coverLetter.trim())
    return "Vui lòng viết thư xin việc.";
  if (details.coverLetter.length > 500) return "Thư xin việc tối đa 500 ký tự.";
  if (requireConsent && details.consent !== true)
    return "Bạn cần đồng ý sử dụng dữ liệu cá nhân trước khi gửi hồ sơ.";
  return null;
}
