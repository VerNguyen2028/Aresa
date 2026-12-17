import { apiRequest } from "./backend-api";

export type RecruitmentConversation = {
  id: string;
  applicationId: string;
  candidateName: string;
  companyName: string;
  jobTitle: string;
  contactName?: string | null;
  previousIds?: string[];
  unreadCount?: number;
};

export type ChatMessage = {
  id: string;
  sequence: number;
  body: string;
  createdAt: string;
  own: boolean;
};

export const messagingReadEvent = "aresa:messages-read";

const inboxPath = "/recruitment/conversations";
const messagesPath = (id: string) => inboxPath + "/" + encodeURIComponent(id) + "/messages";

export const messagingApi = {
  inbox: (signal?: AbortSignal) => apiRequest<RecruitmentConversation[]>("msg", inboxPath, { signal }),
  open: (applicationId: string) => apiRequest<RecruitmentConversation>("msg", inboxPath, {
    method: "POST",
    body: JSON.stringify({ applicationId }),
  }),
  openDirectory: (targetId: string) => apiRequest<{ id: string }>("msg", "/recruitment/directory-conversations", {
    method: "POST",
    body: JSON.stringify({ targetId }),
  }),
  history: (id: string, options: { afterSeq?: number; beforeSeq?: number; signal?: AbortSignal }) => {
    const query = new URLSearchParams();
    if (options.afterSeq !== undefined) query.set("afterSeq", String(options.afterSeq));
    if (options.beforeSeq !== undefined) query.set("beforeSeq", String(options.beforeSeq));
    return apiRequest<ChatMessage[]>("msg", messagesPath(id) + (query.size ? "?" + query : ""), { signal: options.signal });
  },
  markRead: (id: string, sequence: number, signal?: AbortSignal) =>
    apiRequest<void>("msg", inboxPath + "/" + encodeURIComponent(id) + "/read", {
      method: "POST",
      body: JSON.stringify({ sequence }),
      signal,
    }),
  socketTicket: (signal?: AbortSignal) =>
    apiRequest<{ url: string; ticket: string }>("msg", "/recruitment/socket-ticket", {
      method: "POST",
      body: "{}",
      signal,
    }),
};
