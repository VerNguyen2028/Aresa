"""Core application service coordinating candidate CV, Profile, Job Match, Search, and Agent Harness."""

from __future__ import annotations

import json
from typing import Any

from app.adapters.outbound.errors import UpstreamServiceError
from app.adapters.outbound.llm_client import LocalFallbackReasoner, OpenAiCompatibleLlmClient
from app.adapters.outbound.pro_client import ProServiceClient
from app.adapters.outbound.rec_client import RecServiceClient
from app.adapters.outbound.search_client import SearchServiceClient
from app.application.dto import (
    AgentChatRequest,
    AgentChatResponse,
    CvEvaluateRequest,
    CvEvaluateResponse,
    CvMatchRequest,
    CvMatchResponse,
    MessageDto,
    ProfileEvaluateRequest,
    ProfileEvaluateResponse,
    RankedJobItem,
    SessionDetailDto,
    SessionSummaryDto,
    SmartJobSearchRequest,
    SmartJobSearchResponse,
)
from app.config import Settings
from app.domain.models import Actor, PendingApprovalView, ProfileSnapshot
from app.domain.text_analysis import (
    analyze_cv_heuristics,
    analyze_profile_heuristics,
    compute_cv_job_similarity,
)
from app.harness.context_memory import ContextMemoryManager, SessionRepository, ensure_aware, utc_now
from app.harness.execution_loop import AgentExecutionLoop
from app.harness.guardrails import PromptGuardrailEngine
from app.harness.hitl import HitlApprovalManager
from app.harness.sandbox import IsolatedSandboxRunner, SandboxError
from app.harness.tooling import ScopedToolContext, ToolRegistry
from app.security.prompt_authz import PromptAuthorizer


class DomainInputError(ValueError):
    """HTTP 400/403 domain validation, guardrail, or prompt authorization error."""

    def __init__(self, status_code: int, detail: str, code: str = "bad_request"):
        super().__init__(detail)
        self.status_code = status_code
        self.detail = detail
        self.code = code


class CandidateAiService:
    """Application facade used by HTTP inbound routes."""

    def __init__(
        self,
        *,
        settings: Settings,
        repo: SessionRepository,
        context_memory: ContextMemoryManager,
        guardrails: PromptGuardrailEngine,
        authorizer: PromptAuthorizer,
        sandbox: IsolatedSandboxRunner,
        search_client: SearchServiceClient,
        pro_client: ProServiceClient,
        rec_client: RecServiceClient,
        llm_client: OpenAiCompatibleLlmClient,
        tools: ToolRegistry,
        hitl: HitlApprovalManager,
        execution_loop: AgentExecutionLoop,
    ):
        self.settings = settings
        self.repo = repo
        self.context_memory = context_memory
        self.guardrails = guardrails
        self.authorizer = authorizer
        self.sandbox = sandbox
        self.search_client = search_client
        self.pro_client = pro_client
        self.rec_client = rec_client
        self.llm_client = llm_client
        self.tools = tools
        self.hitl = hitl
        self.execution_loop = execution_loop

    def _validate_user_text(self, actor: Actor, text: str, params: dict[str, Any] | None = None) -> None:
        if text.strip():
            guard = self.guardrails.inspect_input(text)
            if not guard.allowed:
                raise DomainInputError(guard.http_status, guard.detail, guard.reason_code)
        authz = self.authorizer.authorize_prompt(actor, text, params)
        if not authz.allowed:
            raise DomainInputError(403, authz.detail, authz.reason_code)

    async def evaluate_cv(self, actor: Actor, req: CvEvaluateRequest) -> CvEvaluateResponse:
        if req.target_role:
            self._validate_user_text(actor, req.target_role)
        if not req.cv_text and not req.cv_file_id:
            raise DomainInputError(400, "Cần cung cấp cvFileId hoặc cvText để đánh giá CV.")

        ctx = ScopedToolContext(actor=actor, session_id="direct-cv-eval")
        cv_text, used_id = await self.tools.resolve_cv_text(
            ctx,
            cv_file_id=req.cv_file_id,
            cv_text=req.cv_text,
        )
        evaluation = analyze_cv_heuristics(cv_text, target_role=req.target_role)
        return CvEvaluateResponse(
            evaluation=evaluation,
            source="inline_text" if (req.cv_text and req.cv_text.strip()) else "rec_cv",
            cvFileId=used_id,
            extractedChars=len(cv_text),
        )

    async def evaluate_uploaded_cv(
        self,
        actor: Actor,
        *,
        file_bytes: bytes,
        filename: str,
        target_role: str = "",
    ) -> CvEvaluateResponse:
        if target_role:
            self._validate_user_text(actor, target_role)
        try:
            extracted_text = self.sandbox.extract_cv_text_sandboxed(file_bytes, filename)
        except SandboxError as exc:
            raise DomainInputError(400, str(exc), "sandbox_cv_parse_error") from exc
        evaluation = analyze_cv_heuristics(extracted_text, target_role=target_role)
        return CvEvaluateResponse(
            evaluation=evaluation,
            source="uploaded_file",
            cvFileId=None,
            extractedChars=len(extracted_text),
        )

    async def evaluate_profile(self, actor: Actor, req: ProfileEvaluateRequest) -> ProfileEvaluateResponse:
        if req.target_role:
            self._validate_user_text(actor, req.target_role)
        if req.profile_override is not None:
            if (
                req.profile_override.account_id
                and not actor.is_admin
                and req.profile_override.account_id.lower() != actor.user_id.lower()
            ):
                raise DomainInputError(
                    403,
                    "Bạn không được phép đánh giá hồ sơ của tài khoản khác.",
                    "cross_tenant_access_denied",
                )
            snapshot = req.profile_override
            source: Any = "inline_override"
        else:
            snapshot = await self.pro_client.get_my_profile_snapshot(actor)
            source = "pro_service"

        evaluation = analyze_profile_heuristics(snapshot, target_role=req.target_role)
        return ProfileEvaluateResponse(
            evaluation=evaluation,
            profileAccountId=snapshot.account_id or actor.user_id,
            source=source,
        )

    async def match_cv_with_job(self, actor: Actor, req: CvMatchRequest) -> CvMatchResponse:
        if req.job_description:
            self._validate_user_text(actor, req.job_description)
        if not req.cv_text and not req.cv_file_id:
            raise DomainInputError(400, "Cần cung cấp cvFileId hoặc cvText để so sánh độ tương đồng.")
        if not req.job_id and not req.job_description:
            raise DomainInputError(400, "Cần cung cấp jobId hoặc jobDescription.")

        ctx = ScopedToolContext(actor=actor, session_id="direct-cv-match")
        cv_text, used_id = await self.tools.resolve_cv_text(
            ctx,
            cv_file_id=req.cv_file_id,
            cv_text=req.cv_text,
        )
        job = await self.tools.resolve_job(
            job_id=req.job_id,
            job_description=req.job_description,
            job_title=req.job_title,
            required_skills=req.required_skills,
        )
        profile_skills: list[str] = []
        try:
            snap = await self.pro_client.get_my_profile_snapshot(actor)
            profile_skills = [s.name for s in snap.skills if s.name]
        except UpstreamServiceError:
            pass

        match = compute_cv_job_similarity(cv_text, job, profile_skills=profile_skills)
        return CvMatchResponse(match=match, cvFileId=used_id)

    async def smart_job_search(self, actor: Actor, req: SmartJobSearchRequest) -> SmartJobSearchResponse:
        combined_input = f"{req.prompt} {req.q}".strip()
        if combined_input:
            self._validate_user_text(actor, combined_input)

        extracted = LocalFallbackReasoner._extract_search_filters(req.prompt) if req.prompt.strip() else {"q": "", "location": "", "mode": ""}
        effective_q = req.q.strip() or extracted["q"]
        effective_location = req.location.strip() or extracted["location"]
        effective_mode = req.mode or extracted["mode"]

        search_res = await self.search_client.search_jobs(
            q=effective_q,
            location=effective_location,
            mode=effective_mode,
            page=req.page,
            size=req.size,
        )

        candidate_text = ""
        profile_skills: list[str] = []
        if req.cv_text or req.cv_file_id:
            ctx = ScopedToolContext(actor=actor, session_id="smart-search")
            candidate_text, _ = await self.tools.resolve_cv_text(
                ctx,
                cv_file_id=req.cv_file_id,
                cv_text=req.cv_text,
            )
        elif req.rank_by_profile:
            try:
                snap = await self.pro_client.get_my_profile_snapshot(actor)
                candidate_text, profile_skills = self._profile_to_matching_text(snap)
            except UpstreamServiceError:
                pass

        personalized = bool(candidate_text.strip() or profile_skills)
        ranked_items: list[RankedJobItem] = []
        for idx, job in enumerate(search_res["items"]):
            if personalized:
                match = compute_cv_job_similarity(candidate_text, job, profile_skills=profile_skills)
                reasons: list[str] = []
                if match.matched_skills:
                    reasons.append(f"Khớp kỹ năng: {', '.join(match.matched_skills[:4])}")
                if match.missing_skills:
                    reasons.append(f"Cần bổ sung: {', '.join(match.missing_skills[:3])}")
                ranked_items.append(
                    RankedJobItem(
                        job=job,
                        matchScore=match.similarity_score,
                        fitLevel=match.fit_level,
                        matchedSkills=match.matched_skills,
                        missingSkills=match.missing_skills,
                        matchReasons=reasons,
                    )
                )
            else:
                ranked_items.append(RankedJobItem(job=job))

        if personalized:
            # Stable sort descending by matchScore while preserving SEARCH RRF order on ties
            ranked_items.sort(key=lambda r: r.match_score if r.match_score is not None else -1, reverse=True)

        return SmartJobSearchResponse(
            query=search_res["query"],
            appliedFilters={
                "q": effective_q,
                "location": effective_location,
                "mode": effective_mode,
            },
            items=ranked_items,
            total=search_res["total"],
            page=search_res["page"],
            size=search_res["size"],
            totalPages=search_res["totalPages"],
            nextCursor=search_res["nextCursor"],
            searchMode=search_res["searchMode"],
            personalized=personalized,
        )

    @staticmethod
    def _profile_to_matching_text(snap: ProfileSnapshot) -> tuple[str, list[str]]:
        skills = [s.name for s in snap.skills if s.name]
        exp_parts = [f"{e.title} {e.company_text} {e.description}" for e in snap.experiences]
        edu_parts = [f"{ed.degree} {ed.major} {ed.school_text}" for ed in snap.education]
        text = "\n".join([snap.headline, snap.location, *exp_parts, *edu_parts]).strip()
        return text, skills

    async def chat(self, actor: Actor, req: AgentChatRequest) -> AgentChatResponse:
        self._validate_user_text(actor, req.prompt, req.model_dump())
        if req.job_description:
            self._validate_user_text(actor, req.job_description)

        try:
            result = await self.execution_loop.run(
                actor=actor,
                prompt=req.prompt,
                session_id=req.session_id,
                max_steps=req.max_steps,
                extra_params={
                    "cv_file_id": req.cv_file_id,
                    "cv_text": req.cv_text,
                    "job_id": req.job_id,
                    "job_description": req.job_description,
                },
            )
        except PermissionError as exc:
            raise DomainInputError(403, str(exc), "session_forbidden") from exc

        return AgentChatResponse(
            sessionId=result.session_id,
            status=result.status,
            answer=result.answer,
            traces=result.traces,
            contextStats=result.context_stats,
            pendingApproval=result.pending_approval,
        )

    def list_sessions(self, actor: Actor) -> list[SessionSummaryDto]:
        rows = self.repo.list_sessions(actor.user_id)
        return [
            SessionSummaryDto(
                sessionId=row.id,
                title=row.title,
                compressedSummary=row.compressed_summary,
                createdAt=ensure_aware(row.created_at) or utc_now(),
                updatedAt=ensure_aware(row.updated_at) or utc_now(),
            )
            for row in rows
        ]

    def get_session_detail(self, actor: Actor, session_id: str) -> SessionDetailDto:
        try:
            row = self.repo.get_session(actor.user_id, session_id, is_admin=actor.is_admin)
        except PermissionError as exc:
            raise DomainInputError(403, str(exc), "session_forbidden") from exc
        if row is None:
            raise DomainInputError(404, "Không tìm thấy phiên hội thoại.", "session_not_found")
        msgs = self.repo.list_messages(row.id, include_compressed=True)
        try:
            facts = json.loads(row.facts_json or "{}")
        except json.JSONDecodeError:
            facts = {}
        return SessionDetailDto(
            sessionId=row.id,
            title=row.title,
            compressedSummary=row.compressed_summary,
            createdAt=ensure_aware(row.created_at) or utc_now(),
            updatedAt=ensure_aware(row.updated_at) or utc_now(),
            facts=facts,
            messages=[
                MessageDto(
                    id=m.id,
                    role=m.role,
                    content=m.content,
                    isCompressed=m.is_compressed,
                    createdAt=ensure_aware(m.created_at) or utc_now(),
                )
                for m in msgs
            ],
        )

    def delete_session(self, actor: Actor, session_id: str) -> None:
        try:
            deleted = self.repo.delete_session(actor.user_id, session_id, is_admin=actor.is_admin)
        except PermissionError as exc:
            raise DomainInputError(403, str(exc), "session_forbidden") from exc
        if not deleted:
            raise DomainInputError(404, "Không tìm thấy phiên hội thoại.", "session_not_found")

    def list_approvals(self, actor: Actor) -> list[PendingApprovalView]:
        return self.hitl.list_for_actor(actor)

    async def decide_approval(
        self,
        actor: Actor,
        *,
        approval_id: str,
        decision: str,
        note: str | None = None,
    ) -> PendingApprovalView:
        return await self.hitl.decide(actor=actor, approval_id=approval_id, decision=decision, note=note)
