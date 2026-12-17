"use client";

import { useEffect, useRef, useState, type FormEvent } from "react";
import { useSearchParams } from "next/navigation";
import { ArrowLeft, Send } from "lucide-react";
import { Avatar, Button } from "@/components/ui";
import { messagingApi, messagingReadEvent, type ChatMessage, type RecruitmentConversation } from "@/services/messaging-api";
import { useRecruitmentSocket, type RecruitmentSocket } from "./use-recruitment-socket";
import "./recruitment-inbox.css";

const time = new Intl.DateTimeFormat("vi-VN", { dateStyle: "short", timeStyle: "short" });

function errorMessage(error: unknown, fallback: string) {
  return error instanceof Error && error.message ? error.message : fallback;
}

function conversationSubtitle(thread: RecruitmentConversation) {
  return thread.contactName ? thread.jobTitle : "Trao đổi tuyển dụng";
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
  const [readThrough, setReadThrough] = useState(0);
  const acknowledged = useRef(0);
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
      setReadThrough(cursor);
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
    return () => {
      controller.abort();
      unsubscribe();
      clearTimeout(sendTimeout.current);
      flush.current = () => {};
    };
  }, [thread.id, subscribe]);

  useEffect(() => {
    if (scroll.current) scroll.current.scrollTop = scroll.current.scrollHeight;
  }, [latestId]);

  useEffect(() => {
    const request = new AbortController();
    let pending = false;
    function markVisibleMessages() {
      if (document.hidden || pending || readThrough <= acknowledged.current) return;
      pending = true;
      void messagingApi.markRead(thread.id, readThrough, request.signal).then(() => {
        if (request.signal.aborted) return;
        acknowledged.current = Math.max(acknowledged.current, readThrough);
        window.dispatchEvent(new Event(messagingReadEvent));
      }).catch(() => {
        // The next visible refresh can retry without affecting the open chat.
      }).finally(() => { pending = false; });
    }
    markVisibleMessages();
    const timer = window.setInterval(markVisibleMessages, 5000);
    document.addEventListener("visibilitychange", markVisibleMessages);
    return () => {
      request.abort();
      window.clearInterval(timer);
      document.removeEventListener("visibilitychange", markVisibleMessages);
    };
  }, [thread.id, readThrough]);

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

  function send(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const body = draft.trim();
    if (!body || sendingRef.current) return;
    if (attempt.current?.body !== body) attempt.current = { body, id: crypto.randomUUID() };
    sendingRef.current = true;
    setSending(true);
    setWriteError("");
    try {
      sendOverSocket(thread.id, body, attempt.current.id);
      sendTimeout.current = setTimeout(() => {
        sendingRef.current = false;
        setSending(false);
        setWriteError("Chưa nhận được xác nhận. Bạn có thể gửi lại tin này.");
      }, 12000);
    } catch (error) {
      sendingRef.current = false;
      setSending(false);
      setWriteError(errorMessage(error, "Không gửi được tin nhắn. Hãy thử lại."));
    }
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
          <p>{conversationSubtitle(thread)}</p>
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
        {historyReady && !messages.length && <p className="recruitment-chat-status">Hãy gửi tin nhắn đầu tiên để bắt đầu trò chuyện.</p>}
        {messages.map((message) => (
          <div className={message.own ? "bubble-wrap own" : "bubble-wrap"} key={message.id}>
            <div className="bubble">{message.body}</div>
            <small><time dateTime={message.createdAt}>{time.format(new Date(message.createdAt))}</time></small>
          </div>
        ))}
      </div>
      {writeError && <p className="recruitment-chat-status" role="alert">{writeError}</p>}
      {!connected && <p className="recruitment-chat-status" role="status">{connectionError || "Đang kết nối tin nhắn…"}</p>}
      <form className="chat-composer" onSubmit={send}>
        <textarea aria-label="Nội dung tin nhắn" placeholder="Viết tin nhắn…" rows={1}
          maxLength={4000} disabled={sending} value={draft} onChange={(event) => setDraft(event.target.value)} />
        <Button type="submit" disabled={sending || !connected || !draft.trim()}>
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
      if (event.type === "ready" || event.type === "inbox" || event.type === "message") void reload();
    });
    window.addEventListener(messagingReadEvent, reload);
    const timer = window.setInterval(() => { if (!document.hidden) void reload(); }, 5000);
    void reload();
    return () => {
      unsubscribe();
      window.removeEventListener(messagingReadEvent, reload);
      window.clearInterval(timer);
      active?.abort();
    };
  }, [retry, subscribe]);

  const displayName = (conversation: RecruitmentConversation) =>
    conversation.contactName ?? (employer ? conversation.candidateName : conversation.companyName);
  const thread = conversations?.find((conversation) =>
    conversation.id === selected || conversation.previousIds?.includes(selected));

  return (
    <div className="recruitment-chat" data-open={Boolean(thread)}>
      <aside className="recruitment-chat-list">
        <h1>{employer ? "Hộp thư doanh nghiệp" : "Tin nhắn"}</h1>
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
            {employer ? "Mở hồ sơ ứng viên và chọn Nhắn tin để bắt đầu." : "Tin nhắn từ doanh nghiệp sẽ xuất hiện tại đây."}
          </p>
        )}
        {conversations?.map((conversation) => (
          <button key={conversation.id} type="button" aria-current={conversation.id === thread?.id || undefined}
            className="thread-item" onClick={() => setSelected(conversation.id)}>
            <Avatar name={displayName(conversation)} />
            <span>
              <strong>{displayName(conversation)}</strong>
              <small>{conversationSubtitle(conversation)}</small>
            </span>
            {!!conversation.unreadCount && (
              <b className="message-unread-badge" aria-label={conversation.unreadCount + " tin nhắn chưa đọc"}>
                {conversation.unreadCount}
              </b>
            )}
          </button>
        ))}
      </aside>
      {thread ? <Conversation key={thread.id} thread={thread} name={displayName(thread)} socket={socket} back={() => setSelected("")} /> : (
        <div className="recruitment-chat-placeholder">
          {selected && conversations ? "Không tìm thấy cuộc trò chuyện." : "Chọn một cuộc trò chuyện."}
          {selected && <button type="button" onClick={() => setSelected("")}>Về hộp thư</button>}
        </div>
      )}
    </div>
  );
}
