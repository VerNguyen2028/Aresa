import { ApiError, apiRequest } from "./backend-api";

export type OrgPage<T> = {
  items: T[];
  total: number;
  page: number;
  size: number;
  totalPages: number;
};

export type OrgCompany = {
  companyId: string;
  slug: string;
  name: string;
  description: string | null;
  industry: string | null;
  location: string | null;
  logoFileId: string | null;
  coverFileId: string | null;
  website: string | null;
  followEnabled: boolean;
  messagingEnabled: boolean;
  status: "UNVERIFIED" | "PENDING" | "VERIFIED" | "REJECTED" | "DEACTIVATED";
  verified: boolean;
  canRecruit: boolean;
  createdAt: string;
  updatedAt: string;
};

export type ManagedOrgCompany = {
  company: OrgCompany;
  accountId: string;
  contactEmail: string | null;
  contactPhone: string | null;
  createdByUserId: string;
  version: number;
  verifiedAt: string | null;
  deactivatedAt: string | null;
  deactivationReason: string | null;
};

export type OrgProfile = {
  slug: string;
  name: string;
  description: string | null;
  industry: string | null;
  location: string | null;
  logoFileId: string | null;
  coverFileId: string | null;
  contactEmail: string | null;
  contactPhone: string | null;
  website: string | null;
  followEnabled: boolean;
  messagingEnabled: boolean;
};

export type OrgVerification = {
  companyId: string;
  requestedByUserId: string;
  idempotencyKey: string;
  businessInfo: Record<string, unknown>;
  evidence: Record<string, unknown> | unknown[];
  status: "PENDING" | "APPROVED" | "REJECTED";
  reviewedByUserId: string | null;
  reviewedAt: string | null;
  decisionReason: string | null;
  version: number;
  submittedAt: string;
};

export const isOrgId = (value: string) =>
  /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(value);

function orgId(id: string) {
  if (!isOrgId(id)) throw new Error("Mã doanh nghiệp không hợp lệ.");
  return encodeURIComponent(id);
}

const companyPath = (id: string) => `/companies/${orgId(id)}`;

const json = (method: string, body: unknown): RequestInit => ({
  method,
  headers: { "Content-Type": "application/json" },
  body: JSON.stringify(body),
});

export const orgApi = {
  list: (page = 0, signal?: AbortSignal) =>
    apiRequest<OrgPage<OrgCompany>>("org", `/companies?page=${page}&size=20`, {
      signal,
    }),
  get: (id: string, signal?: AbortSignal) =>
    apiRequest<OrgCompany>("org", companyPath(id), { signal }),
  managed: (page = 0, signal?: AbortSignal) =>
    apiRequest<OrgPage<ManagedOrgCompany>>(
      "org",
      `/companies/managed/list?page=${page}&size=20`,
      { signal },
    ),
  manage: (id: string, signal?: AbortSignal) =>
    apiRequest<ManagedOrgCompany>("org", `${companyPath(id)}/manage`, {
      signal,
    }),
  create: (profile: OrgProfile) =>
    apiRequest<ManagedOrgCompany>("org", "/companies", json("POST", profile)),
  update: (id: string, version: number, profile: OrgProfile) =>
    apiRequest<ManagedOrgCompany>(
      "org",
      `${companyPath(id)}/manage`,
      json("PUT", { version, profile }),
    ),
  recruitmentAccess: (id: string, signal?: AbortSignal) =>
    apiRequest<{
      companyId: string;
      name: string;
      verified: boolean;
      canRecruit: boolean;
    }>("org", `${companyPath(id)}/recruitment-access`, { signal }),
  async verification(
    id: string,
    signal?: AbortSignal,
  ): Promise<OrgVerification | null> {
    try {
      return await apiRequest<OrgVerification>(
        "org",
        `${companyPath(id)}/verification`,
        { signal },
      );
    } catch (error) {
      if (error instanceof ApiError && error.status === 404) return null;
      throw error;
    }
  },
  submitVerification: (
    id: string,
    request: {
      companyVersion: number;
      idempotencyKey: string;
      businessInfo: Record<string, unknown>;
    },
    document: File,
  ) => {
    const body = new FormData();
    body.set("request", new Blob([JSON.stringify(request)], { type: "application/json" }));
    body.set("document", document);
    return apiRequest<OrgVerification>("org", `${companyPath(id)}/verification`, { method: "POST", body });
  },
  verifications: (
    status: OrgVerification["status"] = "PENDING",
    page = 0,
    signal?: AbortSignal,
    size = 20,
  ) =>
    apiRequest<OrgPage<OrgVerification>>(
      "org",
      `/admin/verifications?status=${status}&page=${page}&size=${size}`,
      { signal },
    ),
  decide: (
    id: string,
    request: {
      companyVersion: number;
      verificationVersion: number;
      approved: boolean;
      reason: string;
      reviewedDocumentId?: string;
    },
  ) =>
    apiRequest<OrgVerification>(
      "org",
      `/admin/verifications/${orgId(id)}/decision`,
      json("POST", request),
    ),
  deactivate: (id: string, version: number, reason: string) =>
    apiRequest<ManagedOrgCompany>(
      "org",
      `${companyPath(id)}/deactivate`,
      json("POST", { version, reason }),
    ),
};
