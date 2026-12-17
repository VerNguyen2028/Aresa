import { apiRequest } from "./backend-api";
import type { InterviewInvitationInput } from "@/types";

export type InterviewDetails = Omit<InterviewInvitationInput, "attachment">;
export type SentInvitation = {
  sentAt: string;
  invitation: {
    details: InterviewDetails;
    attachment: Pick<InterviewInvitationInput["attachment"], "name" | "size" | "mimeType"> | null;
  };
};
export type CandidateInvitation = {
  applicationId: string;
  jobTitle: string | null;
  companyName: string | null;
  metadata: SentInvitation;
};
export type InterviewRoster = {
  jobTitle: string;
  counts: { total: number; ready: number; missingName: number; queued: number; delivered: number };
  items: { applicationId: string; name: string | null; invited: boolean; deliveredAt: string | null }[];
  page: number;
  totalPages: number;
};
export type InboxNotice = {
  id: string;
  resourceId: string | null;
  type: string;
  title: string;
  reason?: string | null;
  createdAt: string;
  readAt: string | null;
};

type Envelope<T> = { data: T };
const invitationPath = (applicationId: string) =>
  `/applications/${encodeURIComponent(applicationId)}/interview-invitations`;
const letterPath = (id: string) => `/me/interview-invitations/${encodeURIComponent(id)}`;
const inboxPath = "/me/notifications";

export const inboxChangedEvent = "aresa:inbox-changed";

const jobInterviewPath = (jobId: string) =>
  `/jobs/${encodeURIComponent(jobId)}/interview-invitations`;

export const interviewApi = {
  roster: (jobId: string, page: number, signal?: AbortSignal) =>
    apiRequest<InterviewRoster>("rec", `${jobInterviewPath(jobId)}?page=${page}`, { signal }),
  sendBatch: (jobId: string, details: InterviewDetails, expectedRecipients: number, key: string) =>
    apiRequest<{ queued: number }>("rec", jobInterviewPath(jobId), {
      method: "POST",
      headers: { "Idempotency-Key": key },
      body: JSON.stringify({ details, expectedRecipients }),
    }),
  latest: (id: string, signal?: AbortSignal) =>
    apiRequest<SentInvitation | undefined>("rec", `${invitationPath(id)}/latest`, { signal }),
  send(id: string, details: InterviewDetails, file: File, key: string) {
    const body = new FormData();
    body.set("details", new Blob([JSON.stringify(details)], { type: "application/json" }));
    body.set("file", file);
    return apiRequest<SentInvitation>("rec", invitationPath(id), {
      method: "POST",
      headers: { "Idempotency-Key": key },
      body,
    });
  },
  candidate: (id: string, signal?: AbortSignal) =>
    apiRequest<CandidateInvitation>("rec", letterPath(id), { signal }),
  attachment: (id: string) => `/api/services/rec${letterPath(id)}/attachment`,
};

export const notificationsApi = {
  async list(signal?: AbortSignal) {
    return (await apiRequest<Envelope<InboxNotice[]>>("not", inboxPath, { signal })).data;
  },
  async unread(signal?: AbortSignal) {
    return (await apiRequest<Envelope<{ hasUnread: boolean }>>("not", `${inboxPath}/unread`, { signal })).data.hasUnread;
  },
  read: (id: string) =>
    apiRequest<Envelope<InboxNotice>>("not", `${inboxPath}/${encodeURIComponent(id)}/read`, {
      method: "PATCH",
      body: "{}",
    }),
  readAll: () =>
    apiRequest<void>("not", `${inboxPath}/read-all`, { method: "PATCH", body: "{}" }),
  dismiss: (id: string) =>
    apiRequest<void>("not", `${inboxPath}/${encodeURIComponent(id)}`, { method: "DELETE", body: "{}" }),
};
