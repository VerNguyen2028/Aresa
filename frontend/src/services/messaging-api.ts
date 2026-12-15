import { apiRequest } from "./backend-api";

export type RecruitmentConversation = {
  id: string;
  applicationId?: string | null;
  candidateName?: string | null;
  companyName?: string | null;
  jobTitle?: string | null;
  contactName?: string | null;
  type?: string | null;
};

export type ChatMessage = {
  id: string;
  sequence: number;
  body: string;
  createdAt: string;
  own: boolean;
};

const inboxPath = "/recruitment/conversations";
const messagesPath = (id: string) => "/conversations/" + encodeURIComponent(id) + "/messages";

export const messagingApi = {
  inbox: (signal?: AbortSignal) => apiRequest<RecruitmentConversation[]>("msg", inboxPath, { signal }),
  open: (applicationId: string) => apiRequest<RecruitmentConversation>("msg", inboxPath, {
    method: "POST",
    body: JSON.stringify({ applicationId }),
  }),
  openDirectory: (targetId: string) => apiRequest<RecruitmentConversation>("msg", "/recruitment/directory-conversations", {
    method: "POST",
    body: JSON.stringify({ targetId }),
  }),
  openDirect: (targetId: string) => apiRequest<RecruitmentConversation>("msg", "/conversations/direct", {
    method: "POST",
    body: JSON.stringify({ targetId }),
  }),
  history: (id: string, options: { afterSeq?: number; beforeSeq?: number; signal?: AbortSignal }) => {
    const query = new URLSearchParams();
    if (options.afterSeq !== undefined) query.set("afterSeq", String(options.afterSeq));
    if (options.beforeSeq !== undefined) query.set("beforeSeq", String(options.beforeSeq));
    return apiRequest<ChatMessage[]>("msg", messagesPath(id) + (query.size ? "?" + query : ""), { signal: options.signal });
  },
  sendHttp: (id: string, body: string, clientMessageId: string) =>
    apiRequest<ChatMessage>("msg", messagesPath(id), {
      method: "POST",
      body: JSON.stringify({ body, clientMessageId }),
    }),
  socketTicket: (signal?: AbortSignal) =>
    apiRequest<{ url: string; ticket: string }>("msg", "/recruitment/socket-ticket", {
      method: "POST",
      body: "{}",
      signal,
    }),
};
