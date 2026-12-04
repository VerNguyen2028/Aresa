import { apiRequest } from "./backend-api";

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
  status: "DRAFT" | "PUBLISHED" | "CLOSED";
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
  "SUBMITTED" | "REVIEWING" | "INTERVIEW" | "HIRED" | "REJECTED" | "WITHDRAWN";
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
  HIRED: "Đã tuyển",
  REJECTED: "Từ chối",
  WITHDRAWN: "Đã rút",
};

export const nextApplicationStatuses: Record<
  ApplicationStatus,
  ApplicationStatus[]
> = {
  SUBMITTED: ["REVIEWING", "INTERVIEW", "REJECTED"],
  REVIEWING: ["INTERVIEW", "HIRED", "REJECTED"],
  INTERVIEW: ["HIRED", "REJECTED"],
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
  companyJobs: (companyId: string, page = 0, signal?: AbortSignal) =>
    apiRequest<PageResult<RecJob>>(
      "rec",
      `/companies/${id(companyId)}/jobs?page=${page}&size=50`,
      { signal },
    ),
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
