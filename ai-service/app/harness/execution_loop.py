"""Agent Harness Execution Loop: Reason -> Act -> Observe -> Repeat / Terminate / HITL Pause."""

from __future__ import annotations

import asyncio
import json
import time
from dataclasses import dataclass
from typing import Any, Literal

from app.adapters.outbound.errors import UpstreamServiceError
from app.adapters.outbound.llm_client import LocalFallbackReasoner, OpenAiCompatibleLlmClient, ReasonerDecision
from app.config import Settings
from app.domain.models import Actor, ContextStats, PendingApprovalView, StepTrace
from app.harness.context_memory import ContextMemoryManager, SessionRepository
from app.harness.guardrails import PromptGuardrailEngine
from app.harness.hitl import HitlApprovalManager
from app.harness.tooling import ScopedToolContext, ToolRegistry
from app.security.prompt_authz import PromptAuthorizer

SYSTEM_INSTRUCTIONS = (
    "Bạn là Trợ lý AI dành cho ứng viên trên nền tảng nghề nghiệp Aresa. "
    "Bạn giúp đánh giá CV, đánh giá hồ sơ cá nhân PRO, so sánh mức độ tương đồng CV với mô tả công việc, "
    "tìm kiếm việc làm qua SEARCH service và chuẩn bị hồ sơ ứng tuyển. "
    "Luôn trả lời trung thực bằng tiếng Việt, chỉ sử dụng dữ liệu từ công cụ và tuyệt đối không vượt quyền ứng viên."
)


@dataclass
class AgentExecutionResult:
    session_id: str
    status: Literal["COMPLETED", "PENDING_APPROVAL", "MAX_STEPS_REACHED"]
    answer: str
    traces: list[StepTrace]
    context_stats: ContextStats
    pending_approval: PendingApprovalView | None = None
    data: dict[str, Any] | None = None


class AgentExecutionLoop:
    """Orchestrates the bounded Reason -> Act -> Observe loop with Guardrails, Context/RAG, Sandbox, and HITL."""

    def __init__(
        self,
        *,
        settings: Settings,
        repo: SessionRepository,
        context_memory: ContextMemoryManager,
        guardrails: PromptGuardrailEngine,
        authorizer: PromptAuthorizer,
        tools: ToolRegistry,
        hitl: HitlApprovalManager,
        llm_client: OpenAiCompatibleLlmClient,
        fallback_reasoner: LocalFallbackReasoner | None = None,
    ):
        self.settings = settings
        self.repo = repo
        self.context_memory = context_memory
        self.guardrails = guardrails
        self.authorizer = authorizer
        self.tools = tools
        self.hitl = hitl
        self.llm_client = llm_client
        self.fallback_reasoner = fallback_reasoner or LocalFallbackReasoner()

    async def run(
        self,
        *,
        actor: Actor,
        prompt: str,
        session_id: str | None = None,
        max_steps: int | None = None,
        extra_params: dict[str, Any] | None = None,
    ) -> AgentExecutionResult:
        params = extra_params or {}
        session, _ = self.repo.get_or_create_session(actor.user_id, session_id=session_id, title=prompt[:80])
        self.repo.add_message(session.id, "user", prompt)

        try:
            facts = json.loads(session.facts_json or "{}")
        except json.JSONDecodeError:
            facts = {}
        if params.get("cv_file_id"):
            facts["active_cv_file_id"] = str(params["cv_file_id"])

        extra_docs: list[tuple[str, str]] = []
        if params.get("cv_text"):
            extra_docs.append(("candidate_cv", str(params["cv_text"])))
        if params.get("job_description"):
            extra_docs.append(("target_jd", str(params["job_description"])))

        context_messages, _, stats = self.context_memory.build_context(
            session=session,
            user_query=prompt,
            extra_documents=extra_docs,
        )

        ctx = ScopedToolContext(
            actor=actor,
            session_id=session.id,
            default_cv_text=str(params.get("cv_text") or ""),
            default_cv_file_id=params.get("cv_file_id"),
            default_job_id=params.get("job_id"),
            default_job_description=str(params.get("job_description") or ""),
            facts=facts,
        )

        step_limit = min(self.settings.harness_max_steps, max(1, max_steps or self.settings.harness_max_steps))
        traces: list[StepTrace] = []
        observations: list[dict[str, Any]] = []
        scratchpad: list[dict[str, Any]] = [{"role": "system", "content": SYSTEM_INSTRUCTIONS}, *context_messages]
        deadline = time.monotonic() + self.settings.harness_loop_timeout_seconds

        for step in range(1, step_limit + 1):
            if time.monotonic() > deadline:
                traces.append(
                    StepTrace(
                        step=step,
                        phase="TERMINATE",
                        thought="Hết thời gian thực thi tối đa của vòng lặp.",
                        status="TIMEOUT",
                    )
                )
                break

            t_reason = time.monotonic()
            decision = await self._reason_step(
                scratchpad=scratchpad,
                prompt=prompt,
                observations=observations,
                extra_params=params,
                facts=facts,
            )
            traces.append(
                StepTrace(
                    step=step,
                    phase="REASON",
                    thought=decision.thought,
                    tool_name=decision.tool_name,
                    tool_args=decision.tool_args if decision.tool_name else None,
                    duration_ms=int((time.monotonic() - t_reason) * 1000),
                )
            )

            if decision.final_answer is not None and not decision.tool_name:
                clean_answer = self.guardrails.sanitize_output(decision.final_answer)
                traces.append(StepTrace(step=step, phase="TERMINATE", thought="Hoàn tất chu trình suy luận.", status="OK"))
                self.repo.update_facts(session.id, ctx.facts)
                self.repo.add_message(session.id, "assistant", clean_answer, [t.model_dump() for t in traces])
                return AgentExecutionResult(
                    session_id=session.id,
                    status="COMPLETED",
                    answer=clean_answer,
                    traces=traces,
                    context_stats=stats,
                    data={"observations": observations},
                )

            tool_name = decision.tool_name or ""
            tool_args = decision.tool_args or {}

            authz = self.authorizer.authorize_tool_call(actor, tool_name, tool_args)
            if not authz.allowed:
                traces.append(
                    StepTrace(
                        step=step,
                        phase="GUARDRAIL",
                        thought=authz.detail,
                        tool_name=tool_name,
                        status="BLOCKED",
                    )
                )
                scratchpad.append(
                    {
                        "role": "assistant",
                        "content": f"Công cụ {tool_name} bị từ chối: {authz.detail}",
                    }
                )
                continue

            # Human-in-the-loop gate for high-impact write tools
            if tool_name in self.settings.hitl_tool_set:
                try:
                    job, answers, cv_ref = await self.tools.resolve_apply_payload(ctx, tool_args)
                except (UpstreamServiceError, ValueError) as exc:
                    err_obs = {"error": str(exc)}
                    observations.append({"tool": tool_name, "result": err_obs})
                    traces.append(
                        StepTrace(
                            step=step,
                            phase="OBSERVE",
                            tool_name=tool_name,
                            observation_preview=str(exc),
                            status="ERROR",
                        )
                    )
                    continue

                pending = self.hitl.create_apply_approval(
                    actor=actor,
                    session_id=session.id,
                    job_id=job.id,
                    job_title=job.title,
                    company=job.company,
                    answers=answers,
                    cv_ref=cv_ref,
                )
                pause_msg = (
                    f"Đã chuẩn bị hồ sơ ứng tuyển cho vị trí **{job.title or job.id}**"
                    + (f" tại **{job.company}**" if job.company else "")
                    + ". Theo chính sách Human-in-the-loop, tôi đã tạm dừng và chờ bạn phê duyệt "
                    f"(mã phê duyệt: `{pending.approval_id}`) trước khi gửi sang REC service."
                )
                traces.append(
                    StepTrace(
                        step=step,
                        phase="HITL_PAUSE",
                        thought="Tạm dừng vòng lặp để ứng viên xác nhận hành động nộp đơn.",
                        tool_name=tool_name,
                        tool_args={"job_id": job.id, "approval_id": pending.approval_id},
                        observation_preview=pending.action_summary,
                        status="PENDING_APPROVAL",
                    )
                )
                self.repo.update_facts(session.id, ctx.facts)
                self.repo.add_message(session.id, "assistant", pause_msg, [t.model_dump() for t in traces])
                return AgentExecutionResult(
                    session_id=session.id,
                    status="PENDING_APPROVAL",
                    answer=pause_msg,
                    traces=traces,
                    context_stats=stats,
                    pending_approval=pending,
                    data={"observations": observations},
                )

            # ACT
            t_act = time.monotonic()
            traces.append(
                StepTrace(
                    step=step,
                    phase="ACT",
                    thought=f"Thực thi công cụ '{tool_name}'.",
                    tool_name=tool_name,
                    tool_args=tool_args,
                )
            )
            try:
                tool_result = await asyncio.wait_for(
                    self.tools.execute(tool_name, tool_args, ctx),
                    timeout=self.settings.upstream_http_timeout + 5.0,
                )
            except asyncio.TimeoutError:
                tool_result = {"error": f"Công cụ '{tool_name}' vượt quá thời gian chờ."}

            act_ms = int((time.monotonic() - t_act) * 1000)
            observations.append({"tool": tool_name, "result": tool_result})

            serialized_obs = json.dumps(tool_result, ensure_ascii=False, default=str)
            preview = serialized_obs[:320] + ("..." if len(serialized_obs) > 320 else "")
            obs_status = "ERROR" if isinstance(tool_result, dict) and tool_result.get("error") else "OK"

            # OBSERVE
            traces.append(
                StepTrace(
                    step=step,
                    phase="OBSERVE",
                    tool_name=tool_name,
                    observation_preview=preview,
                    duration_ms=act_ms,
                    status=obs_status,
                )
            )
            # Keep scratchpad bounded per observation
            bounded_obs = serialized_obs[:2500]
            scratchpad.append({"role": "assistant", "content": f"Đã gọi {tool_name}({json.dumps(tool_args, ensure_ascii=False)})"})
            scratchpad.append({"role": "user", "content": f"[OBSERVE {tool_name}]: {bounded_obs}"})

        # Fallback synthesis if max_steps reached
        fallback_final = self.fallback_reasoner.decide_next_step(
            prompt=prompt,
            observations=observations,
            extra_params=params,
            facts=ctx.facts,
        ).final_answer or "Đã đạt giới hạn bước lặp cho phép. Dưới đây là dữ liệu đã thu thập."
        clean_answer = self.guardrails.sanitize_output(fallback_final)
        traces.append(
            StepTrace(
                step=step_limit,
                phase="TERMINATE",
                thought=f"Chạm giới hạn tối đa {step_limit} bước lặp.",
                status="MAX_STEPS_REACHED",
            )
        )
        self.repo.update_facts(session.id, ctx.facts)
        self.repo.add_message(session.id, "assistant", clean_answer, [t.model_dump() for t in traces])
        return AgentExecutionResult(
            session_id=session.id,
            status="MAX_STEPS_REACHED",
            answer=clean_answer,
            traces=traces,
            context_stats=stats,
            data={"observations": observations},
        )

    async def _reason_step(
        self,
        *,
        scratchpad: list[dict[str, Any]],
        prompt: str,
        observations: list[dict[str, Any]],
        extra_params: dict[str, Any],
        facts: dict[str, Any],
    ) -> ReasonerDecision:
        if self.llm_client.is_configured:
            try:
                return await self.llm_client.chat_with_tools(
                    messages=scratchpad,
                    tools=self.tools.openai_tools(),
                )
            except Exception:
                # Fall back cleanly to deterministic reasoner if external LLM fails
                pass

        return self.fallback_reasoner.decide_next_step(
            prompt=prompt,
            observations=observations,
            extra_params=extra_params,
            facts=facts,
        )
