import type { Company, CompanyRequest, DemoData } from "@/types";
import type { Screen } from "@/lib/routes";

export type CompanyVerificationStatus =
  "unsubmitted" | "pending" | "approved" | "rejected";

export function isCompanyRequest(
  request: CompanyRequest,
  company: Company,
): boolean {
  if (request.companySlug) return request.companySlug === company.slug;
  // The original demo request predates stable company identifiers. Keep it
  // attached to Lumi even after the editable display name changes.
  if (request.id === "req1" && request.kind === "Xác minh")
    return company.slug === "lumi";
  return (
    request.company.trim().toLowerCase() === company.name.trim().toLowerCase()
  );
}

export function getCompanyVerification(
  data: Pick<DemoData, "company" | "requests">,
): { status: CompanyVerificationStatus; request?: CompanyRequest } {
  // New submissions are prepended. An older approval must never override a
  // newer pending or rejected submission.
  const request = data.requests.find(
    (item) => item.kind === "Xác minh" && isCompanyRequest(item, data.company),
  );
  if (!request)
    return { status: data.company.verified ? "approved" : "unsubmitted" };
  const status =
    request.status === "Đã phê duyệt"
      ? "approved"
      : request.status === "Đã từ chối"
        ? "rejected"
        : "pending";
  return { status, request };
}

export function isCompanyApproved(
  data: Pick<DemoData, "company" | "requests">,
): boolean {
  return getCompanyVerification(data).status === "approved";
}

export function getCompanyVerificationLabel(
  status: CompanyVerificationStatus,
): string {
  return {
    unsubmitted: "Chưa gửi xác minh",
    pending: "Chờ xét duyệt",
    approved: "Đã duyệt xác minh",
    rejected: "Chưa được duyệt",
  }[status];
}

export function companyScreenNeedsApproval(screen: Screen): boolean {
  return (
    screen.area === "company" &&
    ![
      "/company/settings",
      "/company/verification",
      "/company/preview",
      "/company/notifications",
    ].includes(screen.path)
  );
}
