"use client";

import { useEffect, useRef, useState, type FormEvent } from "react";
import { useSearchParams } from "next/navigation";
import { ArrowLeft, MessageSquarePlus, Send } from "lucide-react";
import { Avatar, Button, Modal, SearchInput } from "@/components/ui";
import { apiRequest, envoyUrl, getCurrentAccountId } from "@/services/backend-api";
import { messagingApi, type ChatMessage, type RecruitmentConversation } from "@/services/messaging-api";
import { useRecruitmentSocket, type RecruitmentSocket } from "./use-recruitment-socket";
import "./recruitment-inbox.css";

const time = new Intl.DateTimeFormat("vi-VN", { dateStyle: "short", timeStyle: "short" });

type DirectoryMember = {
  accountId: string;
  name: string;
  headline: string | null;
  company: string | null;
  location: string | null;
};

function errorMessage(error: unknown, fallback: string) {
  return error instanceof Error && error.message ? error.message : fallback;
}

function mergeMessages(current: ChatMessage[], next: ChatMessage[]) {
  const byId = new Map(current.map((message) => [message.id, message]));
  next.forEach((message) => byId.set(message.id, message));
  return [...byId.values()].sort((a, b) => a.sequence - b.sequence);
}

function Conversation({
  thread,
  name,
  back,
  socket,
}: {
  thread: RecruitmentConversation;
  name: string;
  back: () => void;
  socket: RecruitmentSocket;
}) {
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [historyReady, setHistoryReady] = useState(false);
  const [historyError, setHistoryError] = useState("");
  const [writeError, setWriteError] = useState("");
  const [draft, setDraft] = useState("");
  const [sending, setSending] = useState(false);
  const [hasOlder, setHasOlder] = useState(false);
  const [loadingOlder, setLoadingOlder] = useState(false);
  const attempt = useRef<{ body: string; id: string } | null>(null);
  const sendingRef = useRef(false);
  const sendTimeout = useRef<ReturnType<typeof setTimeout> | undefined>(undefined);
  const { connected, connectionError, send: sendOverSocket, subscribe } = socket;
  const scroll = useRef<HTMLDivElement>(null);
  const flush = useRef<() => void>(() => {});
  const latestId = messages.at(-1)?.id;

  useEffect(() => {
    const controller = new AbortController();
    let cursor: number | undefined;
    let pending = false;
    let refreshAgain = false;
    const received = new Set<number>();

    function advanceCursor() {
      if (cursor === undefined) return;
      for (const seq of received) if (seq <= cursor) received.delete(seq);
      while (received.delete(cursor + 1)) cursor += 1;
    }

    async function refresh() {
      if (controller.signal.aborted) return;
      if (pending) {
        refreshAgain = true;
        return;
      }
      pending = true;
      try {
        let page: ChatMessage[];
        do {
          const afterSeq = cursor;
          page = await messagingApi.history(thread.id, { afterSeq, signal: controller.signal });
          if (controller.signal.aborted) return;
          if (afterSeq === undefined) setHasOlder((page[0]?.sequence ?? 1) > 1);
          cursor = Math.max(page.at(-1)?.sequence ?? 0, cursor ?? 0);
          advanceCursor();
          if (page.length) {
            const batch = page;
            setMessages((current) => mergeMessages(current, batch));
          }
          if (afterSeq === undefined) {
            if (received.size) refreshAgain = true;
            break;
          }
        } while (page.length === 50);
        setHistoryReady(true);
        setHistoryError("");
      } catch (error) {
        if (!controller.signal.aborted) setHistoryError(errorMessage(error, "Không tải được tin nhắn."));
      } finally {
        pending = false;
        if (refreshAgain && !controller.signal.aborted) {
          refreshAgain = false;
          void refresh();
        }
      }
    }

    const finishSend = () => {
      clearTimeout(sendTimeout.current);
      sendingRef.current = false;
      setSending(false);
    };
    const unsubscribe = subscribe((event) => {
      if (event.type === "ready") {
        void refresh();
      } else if (event.type === "disconnected") {
        if (sendingRef.current) {
          finishSend();
          setWriteError("Kết nối bị gián đoạn. Bạn có thể gửi lại tin này.");
        }
      } else if (event.type === "message" && event.conversationId === thread.id) {
        const message = event.message;
        if (cursor === undefined || message.sequence > cursor) {
          received.add(message.sequence);
          advanceCursor();
          if (cursor !== undefined && received.size) void refresh();
        }
        setMessages((current) => mergeMessages(current, [message]));
        const matched = attempt.current;
        if (message.own && matched && matched.id === event.clientMessageId) {
          attempt.current = null;
          finishSend();
          setWriteError("");
          setDraft((current) => current.trim() === matched.body ? "" : current);
        }
      } else if (event.type === "error" && event.conversationId === thread.id
        && event.clientMessageId === attempt.current?.id) {
        finishSend();
        setWriteError(event.detail);
      }
    });

    flush.current = refresh;
    void refresh();
    const poll = window.setInterval(() => {
      if (!document.hidden && !connected) void refresh();
    }, 5000);
    return () => {
      controller.abort();
      window.clearInterval(poll);
      unsubscribe();
      clearTimeout(sendTimeout.current);
      flush.current = () => {};
    };
  }, [thread.id, subscribe, connected]);

  useEffect(() => {
    if (scroll.current) scroll.current.scrollTop = scroll.current.scrollHeight;
  }, [latestId]);

  async function loadOlder() {
    if (loadingOlder || !messages.length) return;
    setLoadingOlder(true);
    setWriteError("");
    try {
      const previous = await messagingApi.history(thread.id, { beforeSeq: messages[0].sequence });
      setMessages((current) => mergeMessages(current, previous));
      setHasOlder((previous[0]?.sequence ?? 1) > 1);
    } catch (error) {
      setWriteError(errorMessage(error, "Không tải được tin nhắn cũ."));
    } finally {
      setLoadingOlder(false);
    }
  }

  async function sendViaHttp(body: string, clientMessageId: string) {
    try {
      const saved = await messagingApi.sendHttp(thread.id, body, clientMessageId);
      setMessages((current) => mergeMessages(current, [saved]));
      attempt.current = null;
      setWriteError("");
      setDraft((current) => (current.trim() === body ? "" : current));
    } catch (error) {
      setWriteError(errorMessage(error, "Không gửi được tin nhắn. Hãy thử lại."));
    } finally {
      clearTimeout(sendTimeout.current);
      sendingRef.current = false;
      setSending(false);
    }
  }

  function send(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const body = draft.trim();
    if (!body || sendingRef.current) return;
    if (attempt.current?.body !== body) attempt.current = { body, id: crypto.randomUUID() };
    const clientMessageId = attempt.current.id;
    sendingRef.current = true;
    setSending(true);
    setWriteError("");
    if (connected) {
      try {
        sendOverSocket(thread.id, body, clientMessageId);
        sendTimeout.current = setTimeout(() => {
          void sendViaHttp(body, clientMessageId);
        }, 4000);
        return;
      } catch {
        // Fall through to REST fallback below when socket drops mid-send.
      }
    }
    void sendViaHttp(body, clientMessageId);
  }

  return (
    <section className="chat recruitment-chat-thread" aria-label={"Trò chuyện với " + name}>
      <div className="chat-header">
        <button type="button" className="recruitment-chat-back" aria-label="Quay lại hộp thư" onClick={back}>
          <ArrowLeft size={20} />
        </button>
        <Avatar name={name} />
        <div>
          <strong>{name}</strong>
          <p>{thread.jobTitle || "Trò chuyện trực tiếp"}</p>
        </div>
      </div>
      <div className="chat-messages" ref={scroll}>
        {historyError && (
          <div className="recruitment-chat-status" role="alert">
            {historyError} <button type="button" onClick={() => flush.current()}>Thử lại</button>
          </div>
        )}
        {hasOlder && <button type="button" className="recruitment-chat-older" disabled={loadingOlder} onClick={loadOlder}>
          {loadingOlder ? "Đang tải…" : "Xem tin nhắn cũ"}
        </button>}
        {!historyReady && !historyError && <p className="recruitment-chat-status" role="status">Đang tải tin nhắn…</p>}
        {historyReady && !messages.length && (
          <p className="recruitment-chat-status">Hãy gửi tin nhắn đầu tiên để bắt đầu cuộc trò chuyện.</p>
        )}
        {messages.map((message) => (
          <div className={message.own ? "bubble-wrap own" : "bubble-wrap"} key={message.id}>
            <div className="bubble">{message.body}</div>
            <small><time dateTime={message.createdAt}>{time.format(new Date(message.createdAt))}</time></small>
          </div>
        ))}
      </div>
      {writeError && <p className="recruitment-chat-status" role="alert">{writeError}</p>}
      {!connected && <p className="recruitment-chat-status" role="status">{connectionError || "Đang kết nối WebSocket (vẫn hỗ trợ gửi qua HTTP)…"}</p>}
      <form className="chat-composer" onSubmit={send}>
        <textarea aria-label="Nội dung tin nhắn" placeholder="Viết tin nhắn…" rows={1}
          maxLength={4000} disabled={sending} value={draft} onChange={(event) => setDraft(event.target.value)} />
        <Button type="submit" disabled={sending || !draft.trim()}>
          <Send size={16} aria-hidden="true" /> {sending ? "Đang gửi" : "Gửi"}
        </Button>
      </form>
    </section>
  );
}

export default function RecruitmentInbox({ mode }: { mode?: string }) {
  const employer = mode === "business";
  const params = useSearchParams();
  const [selected, setSelected] = useState(params.get("id") ?? "");
  const [conversations, setConversations] = useState<RecruitmentConversation[] | null>(null);
  const [error, setError] = useState("");
  const [retry, setRetry] = useState(0);
  const [pickerOpen, setPickerOpen] = useState(false);
  const [directory, setDirectory] = useState<DirectoryMember[] | null>(null);
  const [directoryError, setDirectoryError] = useState("");
  const [search, setSearch] = useState("");
  const [openingId, setOpeningId] = useState("");
  const socket = useRecruitmentSocket();
  const { subscribe } = socket;

  useEffect(() => {
    let active: AbortController | undefined;
    async function reload() {
      active?.abort();
      const request = new AbortController();
      active = request;
      try {
        const next = await messagingApi.inbox(request.signal);
        if (request.signal.aborted) return;
        setConversations(next);
        setError("");
      } catch (failure) {
        if (!request.signal.aborted) setError(errorMessage(failure, "Không tải được hộp thư."));
      }
    }
    const unsubscribe = subscribe((event) => {
      if (event.type === "ready" || event.type === "inbox") void reload();
    });
    void reload();
    return () => {
      unsubscribe();
      active?.abort();
    };
  }, [retry, subscribe]);

  useEffect(() => {
    if (!pickerOpen) return;
    const controller = new AbortController();
    setDirectoryError("");
    apiRequest<{ data: DirectoryMember[] }>("pro", "/candidate-directory", { signal: controller.signal })
      .then((res) => {
        if (controller.signal.aborted) return;
        const me = getCurrentAccountId();
        setDirectory((res.data ?? []).filter((person) => person.accountId !== me));
      })
      .catch((cause) => {
        if (!controller.signal.aborted) {
          setDirectoryError(errorMessage(cause, "Không tải được danh sách thành viên."));
        }
      });
    return () => controller.abort();
  }, [pickerOpen]);

  async function startDirectChat(person: DirectoryMember) {
    setOpeningId(person.accountId);
    setDirectoryError("");
    try {
      const created = await messagingApi.openDirect(person.accountId);
      setPickerOpen(false);
      setRetry((value) => value + 1);
      setSelected(created.id);
    } catch (cause) {
      setDirectoryError(errorMessage(cause, "Không thể mở cuộc trò chuyện với thành viên này."));
    } finally {
      setOpeningId("");
    }
  }

  const displayName = (conversation: RecruitmentConversation) =>
    conversation.contactName || (employer ? conversation.candidateName : conversation.companyName) || "Thành viên Aresa";
  const thread = conversations?.find((conversation) => conversation.id === selected);
  const query = search.trim().toLocaleLowerCase("vi");
  const filteredMembers = directory?.filter((person) =>
    [person.name, person.headline, person.company, person.location]
      .filter(Boolean)
      .join(" ")
      .toLocaleLowerCase("vi")
      .includes(query),
  );

  return (
    <>
      <div className="recruitment-chat" data-open={Boolean(thread)}>
        <aside className="recruitment-chat-list">
          <div className="between wrap" style={{ padding: "14px 16px", borderBottom: "1px solid var(--border)", gap: "8px" }}>
            <h1 style={{ padding: 0, borderBottom: 0 }}>{employer ? "Hộp thư doanh nghiệp" : "Tin nhắn"}</h1>
            <Button type="button" variant="secondary" onClick={() => setPickerOpen(true)}>
              <MessageSquarePlus size={16} aria-hidden="true" /> Trò chuyện mới
            </Button>
          </div>
          {!thread && socket.connectionError && (
            <p className="recruitment-chat-status" role="status">{socket.connectionError}</p>
          )}
          {error && (
            <p className="recruitment-chat-status" role="alert">
              {error} <button type="button" onClick={() => setRetry((value) => value + 1)}>Tải lại</button>
            </p>
          )}
          {!conversations && !error && <p className="recruitment-chat-status" role="status">Đang tải cuộc trò chuyện…</p>}
          {conversations?.length === 0 && (
            <p className="recruitment-chat-status">
              {employer
                ? "Mở hồ sơ ứng viên hoặc chọn Trò chuyện mới để bắt đầu."
                : "Chọn Trò chuyện mới hoặc mở Mạng lưới để nhắn tin trực tiếp với thành viên và doanh nghiệp."}
            </p>
          )}
          {conversations?.map((conversation) => (
            <button key={conversation.id} type="button" aria-current={conversation.id === selected || undefined}
              className="thread-item" onClick={() => setSelected(conversation.id)}>
              <Avatar name={displayName(conversation)} />
              <span>
                <strong>{displayName(conversation)}</strong>
                <small>{conversation.jobTitle || "Tin nhắn trực tiếp"}</small>
              </span>
            </button>
          ))}
        </aside>
        {thread ? <Conversation key={thread.id} thread={thread} name={displayName(thread)} socket={socket} back={() => setSelected("")} /> : (
          <div className="recruitment-chat-placeholder">
            {selected && conversations ? "Không tìm thấy cuộc trò chuyện." : "Chọn một cuộc trò chuyện hoặc bắt đầu tin nhắn mới."}
            {selected && <button type="button" onClick={() => setSelected("")}>Về hộp thư</button>}
          </div>
        )}
      </div>
      {pickerOpen && (
        <Modal title="Bắt đầu cuộc trò chuyện mới" onClose={() => !openingId && setPickerOpen(false)}>
          <div className="stack">
            <SearchInput
              label="Tìm thành viên"
              placeholder="Nhập tên, vị trí hoặc công ty…"
              value={search}
              onChange={setSearch}
            />
            {directoryError && <p role="alert">{directoryError}</p>}
            {!directory && !directoryError && <p role="status">Đang tải thành viên…</p>}
            {filteredMembers && filteredMembers.length === 0 && (
              <p className="muted small">Không tìm thấy thành viên phù hợp.</p>
            )}
            <div className="stack-sm" style={{ maxHeight: "360px", overflowY: "auto" }}>
              {filteredMembers?.map((person) => (
                <div key={person.accountId} className="between wrap" style={{ padding: "8px 0", borderBottom: "1px solid var(--border)" }}>
                  <div className="row gap-sm">
                    <Avatar
                      name={person.name}
                      src={envoyUrl(`/svc/pro/api/v1/candidate-directory/${encodeURIComponent(person.accountId)}/portrait`)}
                    />
                    <div>
                      <strong>{person.name}</strong>
                      <p className="small muted">{[person.headline, person.company].filter(Boolean).join(" · ") || "Thành viên Aresa"}</p>
                    </div>
                  </div>
                  <Button
                    type="button"
                    disabled={!!openingId}
                    onClick={() => void startDirectChat(person)}
                  >
                    {openingId === person.accountId ? "Đang mở…" : "Nhắn tin"}
                  </Button>
                </div>
              ))}
            </div>
          </div>
        </Modal>
      )}
    </>
  );
}
