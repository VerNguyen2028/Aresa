import { apiRequest } from "./backend-api";

export type ReportStatus = "PENDING" | "IN_REVIEW" | "RESOLVED" | "DISMISSED";
export type ModerationAction = "KEEP" | "REMOVE" | "REMOVE_NOW";
export type Report = {
  id: string;
  caseId: string | null;
  caseVersion: number | null;
  description: string | null;
  enforcementState: "PENDING" | "APPLIED" | "FAILED" | null;
  decisionAction?: ModerationAction | null;
  targetType: "POST" | "COMPANY";
  targetId: string;
  reasonCode: string;
  status: ReportStatus;
  createdAt: string;
};

const json = (body: object) => ({ method: "POST", body: JSON.stringify(body) });

async function gov<T>(path: string, options?: RequestInit) {
  return (await apiRequest<{ data: T }>("gov", path, options)).data;
}

export const govApi = {
  summary: (signal: AbortSignal) => gov<Record<ReportStatus, number>>("/admin/reports/summary", { signal }),
  list: (status: ReportStatus | "", page: number, signal: AbortSignal) =>
    gov<{ items: Report[]; totalPages: number }>(`/admin/reports?page=${page}&status=${status}`, { signal }),
  detail: (id: string, signal: AbortSignal) => gov<Report>(`/admin/reports/${id}`, { signal }),
  submit: (targetType: Report["targetType"], targetId: string, reasonCode: string, description: string) =>
    gov<Report>("/reports", json({ targetType, targetId, reasonCode, description })),
  decide: (caseId: string, version: number, action: ModerationAction, reason: string, operationId: string) =>
    gov<{ enforcementState: Report["enforcementState"] }>(
      `/gov/moderation-cases/${caseId}/decisions`,
      json({
        expectedVersion: String(version), action, reason,
        commandContext: { operationId, idempotencyKey: operationId, payloadHash: operationId },
      }),
    ),
};
