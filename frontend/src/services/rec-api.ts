import { ApiError, apiRequest, envoyUrl } from "./backend-api";

export type PageResult<T> = {
  items: T[];
  total: number;
  page: number;
  size: number;
  totalPages: number;
};

export type RecJob = {
  jobId: string;
  companyId: string;
  createdByUserId: string;
  title: string;
  description: string | null;
  requirements: string | null;
  location: string | null;
  employmentType: string | null;
  workMode: string | null;
  skills: string[];
  applicationDeadline: string | null;
  status: "DRAFT" | "PUBLISHED" | "PAUSED" | "CLOSED" | "DELETED";
  reapplyPolicy: "NEVER" | "AFTER_WITHDRAWAL";
  screeningQuestions: unknown[];
  publishedAt: string | null;
  closedAt: string | null;
  version: number;
  createdAt: string;
  updatedAt: string;
};

export type JobContent = Pick<
  RecJob,
  | "title"
  | "description"
  | "requirements"
  | "location"
  | "employmentType"
  | "workMode"
  | "skills"
  | "applicationDeadline"
  | "reapplyPolicy"
  | "screeningQuestions"
> & { version?: number };

export type ApplicationStatus =
  | "SUBMITTED"
  | "REVIEWING"
  | "INTERVIEW"
  | "APPROVED"
  | "ACCEPTED"
  | "HIRED"
  | "REJECTED"
  | "WITHDRAWN";
export type RecApplication = {
  id: string;
  jobId: string;
  companyId: string;
  applicantId: string;
  candidateUserId: string;
  status: ApplicationStatus;
  jobSnapshot: Partial<RecJob> & { companyName?: string };
  answers: Record<string, unknown> | unknown[];
  cvFileId: string | null;
  cvFileVersion: string | null;
  cvFileName: string | null;
  cvMimeType: string | null;
  cvSizeBytes: number | null;
  shortlisted: boolean;
  shortlistedByUserId: string | null;
  shortlistedAt: string | null;
  submittedAt: string;
  withdrawnAt: string | null;
  withdrawReason: string | null;
  version: number;
  updatedAt: string;
};

export type ApplyPayload = {
  answers: Record<string, unknown> | unknown[];
  cvFileId?: string;
  cvFileVersion?: string;
  cvFileName?: string;
  cvMimeType?: string;
  cvSizeBytes?: number;
};

export type ManagedCompany = {
  company: { companyId: string; name: string; canRecruit: boolean };
  version: number;
};

const id = encodeURIComponent;
const json = (method: string, body: unknown): RequestInit => ({
  method,
  body: JSON.stringify(body),
  headers: { "Content-Type": "application/json" },
});

export const applicationLabels: Record<ApplicationStatus, string> = {
  SUBMITTED: "Đã nộp",
  REVIEWING: "Đang xem xét",
  INTERVIEW: "Phỏng vấn",
  APPROVED: "Đã phê duyệt (chờ ứng viên xác nhận)",
  ACCEPTED: "Ứng viên đã nhận việc",
  HIRED: "Đã tuyển",
  REJECTED: "Từ chối",
  WITHDRAWN: "Đã rút",
};

export const nextApplicationStatuses: Record<
  ApplicationStatus,
  ApplicationStatus[]
> = {
  SUBMITTED: ["REVIEWING", "INTERVIEW", "APPROVED", "REJECTED"],
  REVIEWING: ["INTERVIEW", "APPROVED", "HIRED", "REJECTED"],
  INTERVIEW: ["APPROVED", "HIRED", "REJECTED"],
  APPROVED: [],
  ACCEPTED: [],
  HIRED: [],
  REJECTED: [],
  WITHDRAWN: [],
};

export function screeningQuestion(value: unknown, index: number): string {
  if (typeof value === "string") return value;
  if (value && typeof value === "object") {
    const row = value as Record<string, unknown>;
    for (const key of ["question", "text", "label", "title"])
      if (typeof row[key] === "string") return row[key];
  }
  return `Câu hỏi ${index + 1}`;
}

export const recApi = {
  managedCompanies: (signal?: AbortSignal) =>
    apiRequest<PageResult<ManagedCompany>>(
      "org",
      "/companies/managed/list?size=50",
      { signal },
    ),
  managedCompany: (companyId: string, signal?: AbortSignal) =>
    apiRequest<ManagedCompany>("org", `/companies/${id(companyId)}/manage`, {
      signal,
    }),
  publishedJob: (jobId: string, signal?: AbortSignal) =>
    apiRequest<RecJob>("rec", `/jobs/${id(jobId)}`, { signal }),
  applicationStatus: (jobId: string, signal?: AbortSignal) =>
    apiRequest<{ alreadyApplied: boolean }>("rec", `/jobs/${id(jobId)}/application-status`, { signal }),
  companyJobs: (companyId: string, page = 0, signal?: AbortSignal, listing: "ALL" | "ACTIVE" | "HISTORY" = "ALL") =>
    apiRequest<PageResult<RecJob>>(
      "rec",
      `/companies/${id(companyId)}/jobs?page=${page}&size=50&listing=${listing}`,
      { signal },
    ),
  companyJob: (companyId: string, jobId: string, signal?: AbortSignal) =>
    apiRequest<RecJob>("rec", `/companies/${id(companyId)}/jobs/${id(jobId)}`, { signal }),
  createJob: (companyId: string, content: JobContent) =>
    apiRequest<RecJob>(
      "rec",
      `/companies/${id(companyId)}/jobs`,
      json("POST", content),
    ),
  updateJob: (jobId: string, content: JobContent) =>
    apiRequest<RecJob>("rec", `/jobs/${id(jobId)}`, json("PUT", content)),
  publishJob: (jobId: string, version: number) =>
    apiRequest<RecJob>(
      "rec",
      `/jobs/${id(jobId)}/publish`,
      json("POST", { version }),
    ),
  closeJob: (jobId: string, version: number) =>
    apiRequest<RecJob>(
      "rec",
      `/jobs/${id(jobId)}/close`,
      json("POST", { version }),
    ),
  pauseJob: (jobId: string, version: number) =>
    apiRequest<RecJob>("rec", `/jobs/${id(jobId)}/pause`, json("POST", { version })),
  reopenJob: (jobId: string, version: number, applicationDeadline?: string) =>
    apiRequest<RecJob>("rec", `/jobs/${id(jobId)}/reopen`, json("POST", { version, applicationDeadline })),
  renewJob: (jobId: string, version: number, applicationDeadline: string) =>
    apiRequest<RecJob>(
      "rec",
      `/jobs/${id(jobId)}/renew`,
      json("POST", { version, applicationDeadline }),
    ),
  repostJob: (jobId: string, version: number, applicationDeadline: string) =>
    apiRequest<RecJob>(
      "rec",
      `/jobs/${id(jobId)}/repost`,
      json("POST", { version, applicationDeadline }),
    ),
  deleteJob: (jobId: string, version: number) =>
    apiRequest<void>("rec", `/jobs/${id(jobId)}`, json("DELETE", { version })),
  apply: (jobId: string, payload: ApplyPayload, key: string) =>
    apiRequest<RecApplication>("rec", `/jobs/${id(jobId)}/applications`, {
      ...json("POST", payload),
      headers: { "Content-Type": "application/json", "Idempotency-Key": key },
    }),
  mine: (page = 0, signal?: AbortSignal) =>
    apiRequest<PageResult<RecApplication>>(
      "rec",
      `/applications/mine?page=${page}&size=20`,
      { signal },
    ),
  application: (applicationId: string, signal?: AbortSignal) =>
    apiRequest<RecApplication>("rec", `/applications/${id(applicationId)}`, {
      signal,
    }),
  jobApplications: (jobId: string, page = 0, signal?: AbortSignal) =>
    apiRequest<PageResult<RecApplication>>(
      "rec",
      `/jobs/${id(jobId)}/applications?page=${page}&size=20`,
      { signal },
    ),
  exportApplications: async (jobId: string, hiredOnly: boolean) => {
    const response = await fetch(
      envoyUrl(`/svc/rec/api/v1/jobs/${id(jobId)}/applications/export?hiredOnly=${hiredOnly}`),
      { credentials: "include", cache: "no-store", signal: AbortSignal.timeout(25000) },
    );
    if (!response.ok) {
      const problem = await response.json().catch(() => null);
      throw new ApiError(response.status, problem?.detail || "Không thể xuất danh sách ứng viên.");
    }
    if (response.headers.get("Content-Type")?.split(";")[0] !== "text/csv")
      throw new ApiError(502, "Dịch vụ trả tệp danh sách ứng viên không hợp lệ.");
    return response.blob();
  },
  respondDecision: (
    applicationId: string,
    version: number,
    accepted: boolean,
    reason?: string,
  ) =>
    apiRequest<RecApplication>(
      "rec",
      `/applications/${id(applicationId)}/decision`,
      json("POST", { version, accepted, ...(reason ? { reason } : {}) }),
    ),
  downloadAcceptedCandidates: async (companyId: string, jobId?: string) => {
    const params = jobId ? `?jobId=${id(jobId)}` : "";
    const response = await fetch(
      envoyUrl(
        `/svc/export/api/v1/companies/${id(companyId)}/accepted-candidates/export${params}`,
      ),
      { credentials: "include", cache: "no-store", signal: AbortSignal.timeout(30000) },
    );
    if (!response.ok) {
      const problem = await response.json().catch(() => null);
      throw new ApiError(
        response.status,
        problem?.detail || "Không thể xuất danh sách ứng viên đã chấp nhận.",
      );
    }
    return response.blob();
  },
  withdraw: (applicationId: string, version: number, reason: string) =>
    apiRequest<RecApplication>(
      "rec",
      `/applications/${id(applicationId)}/withdraw`,
      json("POST", { version, reason }),
    ),
  shortlist: (applicationId: string, version: number, shortlisted: boolean) =>
    apiRequest<RecApplication>(
      "rec",
      `/applications/${id(applicationId)}/shortlist`,
      json("PATCH", { version, shortlisted }),
    ),
  status: (applicationId: string, version: number, status: ApplicationStatus) =>
    apiRequest<RecApplication>(
      "rec",
      `/applications/${id(applicationId)}/status`,
      json("PATCH", { version, status }),
    ),
};
