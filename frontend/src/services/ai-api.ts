import { apiRequest } from "./backend-api";

export type CvEvaluation = {
  overall_score: number;
  grade: string;
  section_scores: Record<string, number>;
  detected_skills: string[];
  estimated_years_experience: number;
  missing_sections: string[];
  strengths: string[];
  weaknesses: string[];
  improvement_suggestions: string[];
  rewritten_bullets: string[];
  summary: string;
};

export type CvJobMatch = {
  job_id: string | null;
  job_title: string;
  similarity_score: number;
  skill_match_score: number;
  semantic_similarity_score: number;
  experience_alignment_score: number;
  fit_level: "HIGH" | "MEDIUM" | "LOW";
  matched_skills: string[];
  missing_skills: string[];
  bonus_skills: string[];
  gap_analysis: string[];
  tailoring_tips: string[];
  summary: string;
};

export type ProfileEvaluation = {
  completeness_score: number;
  tier: string;
  missing_fields: string[];
  strengths: string[];
  recommendations: string[];
  summary: string;
};

export type PendingApproval = {
  approval_id: string;
  session_id: string;
  tool_name: string;
  action_summary: string;
  status: "PENDING" | "APPROVED" | "REJECTED" | "EXPIRED";
  decision_note: string | null;
  expires_at: string;
  created_at: string;
};

export type StepTrace = {
  step: number;
  phase: string;
  thought: string;
  tool_name: string | null;
  status: string;
};

export type AgentChatResponse = {
  sessionId: string;
  status: "COMPLETED" | "PENDING_APPROVAL" | "MAX_STEPS_REACHED";
  answer: string;
  traces: StepTrace[];
  pendingApproval: PendingApproval | null;
};

export type AiSessionSummary = {
  sessionId: string;
  title: string;
  updatedAt: string;
};

export type AiSessionDetail = AiSessionSummary & {
  messages: { id: number; role: string; content: string; createdAt: string }[];
};

const LONG = () => AbortSignal.timeout(60000);
const post = (body: unknown): RequestInit => ({
  method: "POST",
  body: JSON.stringify(body),
  signal: LONG(),
});

export const aiApi = {
  evaluateCv: (cvFileId: string, targetRole = "") =>
    apiRequest<{ evaluation: CvEvaluation }>("ai", "/ai/cv/evaluate", post({ cvFileId, targetRole })),
  matchCv: (cvFileId: string, jobId: string) =>
    apiRequest<{ match: CvJobMatch }>("ai", "/ai/cv/match", post({ cvFileId, jobId })),
  evaluateProfile: (targetRole = "") =>
    apiRequest<{ evaluation: ProfileEvaluation }>("ai", "/ai/profile/evaluate", post({ targetRole })),
  chat: (prompt: string, sessionId?: string, cvFileId?: string) =>
    apiRequest<AgentChatResponse>(
      "ai",
      "/ai/agent/chat",
      post({ prompt, ...(sessionId && { sessionId }), ...(cvFileId && { cvFileId }) }),
    ),
  sessions: (signal?: AbortSignal) =>
    apiRequest<AiSessionSummary[]>("ai", "/ai/sessions", { signal }),
  session: (id: string, signal?: AbortSignal) =>
    apiRequest<AiSessionDetail>("ai", `/ai/sessions/${encodeURIComponent(id)}`, { signal }),
  deleteSession: (id: string) =>
    apiRequest<void>("ai", `/ai/sessions/${encodeURIComponent(id)}`, { method: "DELETE" }),
  approvals: (signal?: AbortSignal) =>
    apiRequest<PendingApproval[]>("ai", "/ai/approvals", { signal }),
  decide: (id: string, decision: "APPROVE" | "REJECT") =>
    apiRequest<PendingApproval>(
      "ai",
      `/ai/approvals/${encodeURIComponent(id)}/decide`,
      post({ decision }),
    ),
};
