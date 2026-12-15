"use client";

import { useEffect, useRef, useState } from "react";
import { Sparkles, Send, Trash2, Plus } from "lucide-react";
import { Badge, Button, Card, PageHeading } from "@/components/ui";
import {
  aiApi,
  type CvEvaluation,
  type CvJobMatch,
  type PendingApproval,
  type AiSessionSummary,
} from "@/services/ai-api";
import { cvApi, type SavedCv } from "@/services/cv-api";
import "./ai-assistant.css";

const errText = (e: unknown) =>
  e instanceof Error ? e.message : "Trợ lý AI tạm thời không phản hồi.";

type Msg = { role: "user" | "assistant"; content: string };

export default function AiAssistant() {
  const [sessions, setSessions] = useState<AiSessionSummary[]>([]);
  const [sessionId, setSessionId] = useState<string>();
  const [messages, setMessages] = useState<Msg[]>([]);
  const [approvals, setApprovals] = useState<PendingApproval[]>([]);
  const [cvs, setCvs] = useState<SavedCv[]>([]);
  const [cvId, setCvId] = useState("");
  const [draft, setDraft] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const endRef = useRef<HTMLDivElement>(null);

  const refreshSide = () => {
    aiApi.sessions().then(setSessions).catch(() => undefined);
    aiApi
      .approvals()
      .then((list) => setApprovals(list.filter((a) => a.status === "PENDING")))
      .catch(() => undefined);
  };

  useEffect(() => {
    refreshSide();
    cvApi.list(new AbortController().signal).then(setCvs).catch(() => undefined);
  }, []);

  useEffect(() => {
    endRef.current?.scrollIntoView({ block: "end" });
  }, [messages, busy]);

  const openSession = async (id: string) => {
    setError("");
    try {
      const detail = await aiApi.session(id);
      setSessionId(id);
      setMessages(
        detail.messages
          .filter((m) => m.role === "user" || m.role === "assistant")
          .map((m) => ({ role: m.role as Msg["role"], content: m.content })),
      );
    } catch (e) {
      setError(errText(e));
    }
  };

  const send = async (text: string) => {
    const prompt = text.trim();
    if (!prompt || busy) return;
    setDraft("");
    setError("");
    setMessages((m) => [...m, { role: "user", content: prompt }]);
    setBusy(true);
    try {
      const res = await aiApi.chat(prompt, sessionId, cvId || undefined);
      setSessionId(res.sessionId);
      setMessages((m) => [...m, { role: "assistant", content: res.answer }]);
      refreshSide();
    } catch (e) {
      setError(errText(e));
    } finally {
      setBusy(false);
    }
  };

  const decide = async (id: string, decision: "APPROVE" | "REJECT") => {
    setError("");
    try {
      const res = await aiApi.decide(id, decision);
      setMessages((m) => [
        ...m,
        {
          role: "assistant",
          content:
            res.status === "APPROVED"
              ? `Đã nộp hồ sơ: ${res.action_summary}`
              : `Đã hủy yêu cầu: ${res.action_summary}`,
        },
      ]);
      refreshSide();
    } catch (e) {
      setError(errText(e));
    }
  };

  const remove = async (id: string) => {
    try {
      await aiApi.deleteSession(id);
      if (id === sessionId) {
        setSessionId(undefined);
        setMessages([]);
      }
      refreshSide();
    } catch (e) {
      setError(errText(e));
    }
  };

  const suggestions = [
    "Đánh giá CV của tôi",
    "Đánh giá độ hoàn thiện hồ sơ cá nhân",
    "Tìm việc Python Remote phù hợp với tôi",
  ];

  return (
    <>
      <PageHeading
        title="Trợ lý AI"
        description="Đánh giá CV, hồ sơ, so khớp công việc và tìm việc phù hợp."
      />
      <div className="ai-layout">
        <aside className="ai-side card">
          <Button
            variant="secondary"
            onClick={() => {
              setSessionId(undefined);
              setMessages([]);
            }}
          >
            <Plus size={16} /> Cuộc trò chuyện mới
          </Button>
          <h3>Lịch sử</h3>
          {sessions.length === 0 && <p className="muted small">Chưa có phiên nào.</p>}
          <ul className="ai-session-list">
            {sessions.map((s) => (
              <li key={s.sessionId} aria-current={s.sessionId === sessionId || undefined}>
                <button type="button" onClick={() => void openSession(s.sessionId)}>
                  {s.title}
                </button>
                <button
                  type="button"
                  aria-label="Xóa phiên"
                  onClick={() => void remove(s.sessionId)}
                >
                  <Trash2 size={15} />
                </button>
              </li>
            ))}
          </ul>
        </aside>
        <section className="ai-chat card">
          {approvals.map((a) => (
            <div key={a.approval_id} className="ai-approval" role="status">
              <strong>Cần bạn xác nhận</strong>
              <p>{a.action_summary}</p>
              <div className="row">
                <Button onClick={() => void decide(a.approval_id, "APPROVE")}>
                  Xác nhận nộp
                </Button>
                <Button variant="secondary" onClick={() => void decide(a.approval_id, "REJECT")}>
                  Hủy
                </Button>
              </div>
            </div>
          ))}
          <div className="ai-messages">
            {messages.length === 0 && (
              <div className="ai-empty">
                <Sparkles size={32} />
                <p>Bạn muốn trợ lý giúp gì hôm nay?</p>
                <div className="ai-suggest">
                  {suggestions.map((s) => (
                    <button key={s} type="button" onClick={() => void send(s)}>
                      {s}
                    </button>
                  ))}
                </div>
              </div>
            )}
            {messages.map((m, i) => (
              <div key={i} className={`ai-msg ai-msg-${m.role}`}>
                {m.content}
              </div>
            ))}
            {busy && <div className="ai-msg ai-msg-assistant muted">Đang suy nghĩ…</div>}
            <div ref={endRef} />
          </div>
          {error && <p role="alert" className="ai-error">{error}</p>}
          <form
            className="ai-composer"
            onSubmit={(e) => {
              e.preventDefault();
              void send(draft);
            }}
          >
            <select
              aria-label="CV dùng cho trợ lý"
              value={cvId}
              onChange={(e) => setCvId(e.target.value)}
            >
              <option value="">Không dùng CV</option>
              {cvs.map((c) => (
                <option key={c.cvFileId} value={c.cvFileId}>
                  {c.cvFileName}
                </option>
              ))}
            </select>
            <textarea
              aria-label="Nhập câu hỏi"
              placeholder="Hỏi trợ lý về CV, hồ sơ hoặc việc làm…"
              value={draft}
              maxLength={4000}
              rows={2}
              onChange={(e) => setDraft(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === "Enter" && !e.shiftKey) {
                  e.preventDefault();
                  void send(draft);
                }
              }}
            />
            <Button type="submit" disabled={busy || !draft.trim()} aria-label="Gửi">
              <Send size={18} />
            </Button>
          </form>
        </section>
      </div>
    </>
  );
}

function List({ title, items }: { title: string; items: string[] }) {
  if (!items.length) return null;
  return (
    <div>
      <h4>{title}</h4>
      <ul className="cv-match-suggestions">
        {items.map((t, i) => (
          <li key={i}>{t}</li>
        ))}
      </ul>
    </div>
  );
}

export function CvEvaluateButton({ cv }: { cv: SavedCv }) {
  const [result, setResult] = useState<CvEvaluation>();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const run = async () => {
    setBusy(true);
    setError("");
    try {
      setResult((await aiApi.evaluateCv(cv.cvFileId)).evaluation);
    } catch (e) {
      setError(errText(e));
    } finally {
      setBusy(false);
    }
  };
  return (
    <div className="ai-cv-eval">
      <Button variant="secondary" disabled={busy} onClick={() => void run()}>
        <Sparkles size={16} /> {busy ? "Đang chấm điểm…" : "Đánh giá CV bằng AI"}
      </Button>
      {error && <p role="alert">{error}</p>}
      {result && (
        <Card className="stack-sm">
          <div className="between">
            <strong>Điểm CV: {result.overall_score}/100</strong>
            <Badge>{result.grade}</Badge>
          </div>
          <p>{result.summary}</p>
          {!!result.detected_skills.length && (
            <p className="small muted">Kỹ năng: {result.detected_skills.join(", ")}</p>
          )}
          <List title="Điểm mạnh" items={result.strengths} />
          <List title="Cần cải thiện" items={result.weaknesses} />
          <List title="Gợi ý" items={result.improvement_suggestions} />
        </Card>
      )}
    </div>
  );
}

export function AiMatchPanel({ jobId, cv }: { jobId: string; cv: SavedCv | null }) {
  const [result, setResult] = useState<CvJobMatch>();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  useEffect(() => {
    setResult(undefined);
    setError("");
  }, [cv?.cvFileId, jobId]);
  const run = async () => {
    if (!cv) return;
    setBusy(true);
    setError("");
    try {
      setResult((await aiApi.matchCv(cv.cvFileId, jobId)).match);
    } catch (e) {
      setError(errText(e));
    } finally {
      setBusy(false);
    }
  };
  const fit = { HIGH: "Phù hợp cao", MEDIUM: "Phù hợp trung bình", LOW: "Phù hợp thấp" };
  return (
    <Card className="stack-sm">
      <h2>Mức độ phù hợp CV (AI)</h2>
      {!cv && <p className="muted">Chọn hoặc tải lên CV để phân tích.</p>}
      <Button type="button" variant="secondary" disabled={!cv || busy} onClick={() => void run()}>
        <Sparkles size={16} /> {busy ? "Đang phân tích…" : "Phân tích CV"}
      </Button>
      {error && <p role="alert">{error}</p>}
      {result && (
        <>
          <div className="between">
            <strong>{result.similarity_score}/100</strong>
            <Badge>{fit[result.fit_level]}</Badge>
          </div>
          <p>{result.summary}</p>
          {!!result.matched_skills.length && (
            <p className="small">Khớp: {result.matched_skills.join(", ")}</p>
          )}
          {!!result.missing_skills.length && (
            <p className="small muted">Còn thiếu: {result.missing_skills.join(", ")}</p>
          )}
          <List title="Gợi ý điều chỉnh CV" items={result.tailoring_tips} />
        </>
      )}
    </Card>
  );
}
