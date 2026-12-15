"""Tooling registry, OpenAI tool schemas, and scoped execution handlers."""

from __future__ import annotations

from dataclasses import dataclass, field
from typing import Any, Literal

from app.adapters.outbound.errors import UpstreamServiceError
from app.adapters.outbound.pro_client import ProServiceClient
from app.adapters.outbound.rec_client import RecServiceClient
from app.adapters.outbound.search_client import SearchServiceClient
from app.domain.models import Actor, CvFileRef, JobItem
from app.domain.text_analysis import (
    analyze_cv_heuristics,
    analyze_profile_heuristics,
    compute_cv_job_similarity,
)
from app.harness.sandbox import IsolatedSandboxRunner, SandboxError


@dataclass
class ScopedToolContext:
    """Binds every tool invocation strictly to the authenticated candidate and request session."""

    actor: Actor
    session_id: str
    default_cv_text: str = ""
    default_cv_file_id: str | None = None
    default_job_id: str | None = None
    default_job_description: str = ""
    facts: dict[str, Any] = field(default_factory=dict)


@dataclass(frozen=True)
class ToolSpec:
    name: str
    description: str
    impact: Literal["READ_ONLY", "SANDBOX_COMPUTE", "EXTERNAL_WRITE_HITL"]
    parameters: dict[str, Any]

    def to_openai_schema(self) -> dict[str, Any]:
        return {
            "type": "function",
            "function": {
                "name": self.name,
                "description": self.description,
                "parameters": self.parameters,
            },
        }


class ToolRegistry:
    """Executes vetted candidate tools with least privilege and sandbox isolation."""

    def __init__(
        self,
        *,
        search_client: SearchServiceClient,
        pro_client: ProServiceClient,
        rec_client: RecServiceClient,
        sandbox: IsolatedSandboxRunner,
    ):
        self.search_client = search_client
        self.pro_client = pro_client
        self.rec_client = rec_client
        self.sandbox = sandbox
        self.specs: dict[str, ToolSpec] = {
            "search_jobs": ToolSpec(
                name="search_jobs",
                description="Tìm kiếm việc làm đang tuyển trên Aresa SEARCH service.",
                impact="READ_ONLY",
                parameters={
                    "type": "object",
                    "properties": {
                        "q": {"type": "string", "description": "Từ khóa kỹ năng hoặc chức danh."},
                        "location": {"type": "string", "description": "Địa điểm làm việc (vd: Ha Noi, Da Nang)."},
                        "mode": {"type": "string", "enum": ["", "Hybrid", "Onsite", "Remote"]},
                        "page": {"type": "integer", "minimum": 0},
                        "size": {"type": "integer", "minimum": 1, "maximum": 20},
                    },
                },
            ),
            "get_job_detail": ToolSpec(
                name="get_job_detail",
                description="Lấy chi tiết tin tuyển dụng từ REC hoặc SEARCH theo job_id.",
                impact="READ_ONLY",
                parameters={
                    "type": "object",
                    "properties": {"job_id": {"type": "string"}},
                    "required": ["job_id"],
                },
            ),
            "evaluate_cv": ToolSpec(
                name="evaluate_cv",
                description="Đánh giá chất lượng CV của chính ứng viên (từ cv_file_id trên REC hoặc văn bản cv_text).",
                impact="READ_ONLY",
                parameters={
                    "type": "object",
                    "properties": {
                        "cv_file_id": {"type": "string"},
                        "cv_text": {"type": "string"},
                        "target_role": {"type": "string"},
                    },
                },
            ),
            "evaluate_profile": ToolSpec(
                name="evaluate_profile",
                description="Đánh giá mức độ hoàn thiện và tính nhất quán của hồ sơ cá nhân ứng viên trên PRO.",
                impact="READ_ONLY",
                parameters={
                    "type": "object",
                    "properties": {"target_role": {"type": "string"}},
                },
            ),
            "match_cv_with_job": ToolSpec(
                name="match_cv_with_job",
                description="So sánh mức độ tương đồng giữa CV ứng viên và tin tuyển dụng (job_id hoặc job_description).",
                impact="READ_ONLY",
                parameters={
                    "type": "object",
                    "properties": {
                        "job_id": {"type": "string"},
                        "job_description": {"type": "string"},
                        "cv_file_id": {"type": "string"},
                        "cv_text": {"type": "string"},
                    },
                },
            ),
            "run_sandbox_analysis": ToolSpec(
                name="run_sandbox_analysis",
                description="Chạy đoạn mã Python định lượng trong tiến trình Sandbox cô lập để thống kê văn bản CV/JD.",
                impact="SANDBOX_COMPUTE",
                parameters={
                    "type": "object",
                    "properties": {
                        "code": {"type": "string"},
                        "input_data": {"type": "object"},
                    },
                    "required": ["code"],
                },
            ),
            "apply_to_job": ToolSpec(
                name="apply_to_job",
                description="Chuẩn bị nộp đơn ứng tuyển vào tin tuyển dụng (bắt buộc tạm dừng chờ ứng viên phê duyệt HITL).",
                impact="EXTERNAL_WRITE_HITL",
                parameters={
                    "type": "object",
                    "properties": {
                        "job_id": {"type": "string"},
                        "cv_file_id": {"type": "string"},
                        "cover_note": {"type": "string"},
                    },
                    "required": ["job_id"],
                },
            ),
        }

    def openai_tools(self) -> list[dict[str, Any]]:
        return [spec.to_openai_schema() for spec in self.specs.values()]

    async def resolve_cv_text(
        self,
        ctx: ScopedToolContext,
        *,
        cv_file_id: str | None = None,
        cv_text: str | None = None,
    ) -> tuple[str, str | None]:
        inline = (cv_text or ctx.default_cv_text or "").strip()
        if inline:
            return inline, cv_file_id or ctx.default_cv_file_id

        chosen_id = (cv_file_id or ctx.default_cv_file_id or ctx.facts.get("active_cv_file_id") or "").strip()
        if not chosen_id:
            cvs = await self.rec_client.list_my_cvs(ctx.actor)
            if cvs:
                chosen_id = cvs[0].cv_file_id
        if not chosen_id:
            raise ValueError("Chưa có văn bản CV hoặc tệp CV đã lưu trên REC để phân tích.")

        raw_bytes, filename = await self.rec_client.download_my_cv(ctx.actor, chosen_id)
        extracted = self.sandbox.extract_cv_text_sandboxed(raw_bytes, filename)
        ctx.facts["active_cv_file_id"] = chosen_id
        return extracted, chosen_id

    async def resolve_job(
        self,
        *,
        job_id: str | None = None,
        job_description: str | None = None,
        job_title: str = "",
        required_skills: list[str] | None = None,
    ) -> JobItem:
        cleaned_id = (job_id or "").strip()
        if cleaned_id:
            job = await self.rec_client.get_job(cleaned_id)
            if job is not None:
                return job
            job = await self.search_client.get_job(cleaned_id)
            if job is not None:
                return job
            raise UpstreamServiceError(404, f"Không tìm thấy công việc '{cleaned_id}'.", "rec")

        jd_text = (job_description or "").strip()
        if not jd_text:
            raise ValueError("Cần cung cấp job_id hoặc job_description để đối chiếu.")
        return JobItem(
            id="inline-jd",
            title=job_title or "Vị trí mục tiêu",
            skills=required_skills or [],
            description=jd_text,
            requirements=jd_text,
        )

    async def resolve_apply_payload(
        self,
        ctx: ScopedToolContext,
        args: dict[str, Any],
    ) -> tuple[JobItem, dict[str, Any], CvFileRef | None]:
        job_id = str(args.get("job_id") or ctx.default_job_id or "").strip()
        if not job_id:
            raise ValueError("Cần có job_id để chuẩn bị hồ sơ ứng tuyển.")
        job = await self.resolve_job(job_id=job_id)

        requested_cv_id = str(args.get("cv_file_id") or ctx.default_cv_file_id or ctx.facts.get("active_cv_file_id") or "").strip()
        cv_ref: CvFileRef | None = None
        cvs = await self.rec_client.list_my_cvs(ctx.actor)
        if requested_cv_id:
            cv_ref = next((item for item in cvs if item.cv_file_id == requested_cv_id), None)
            if cv_ref is None:
                raise UpstreamServiceError(404, "Không tìm thấy tệp CV được chọn trong tài khoản của bạn.", "rec")
        elif cvs:
            cv_ref = cvs[0]

        cover_note = str(args.get("cover_note") or "Ứng tuyển qua Trợ lý Ứng viên Aresa.").strip()
        answers: dict[str, Any] = {
            "applicationDetails": {
                "fullName": ctx.actor.name,
                "email": ctx.actor.email,
                "coverNote": cover_note,
                "submittedVia": "ai-service-hitl",
            },
            "screeningAnswers": [],
        }
        return job, answers, cv_ref

    async def execute(self, name: str, args: dict[str, Any], ctx: ScopedToolContext) -> dict[str, Any]:
        try:
            if name == "search_jobs":
                res = await self.search_client.search_jobs(
                    q=str(args.get("q") or ""),
                    location=str(args.get("location") or ""),
                    mode=str(args.get("mode") or ""),
                    page=int(args.get("page") or 0),
                    size=min(20, max(1, int(args.get("size") or 5))),
                )
                return {
                    **res,
                    "items": [item.model_dump() for item in res["items"]],
                }

            if name == "get_job_detail":
                job = await self.resolve_job(job_id=str(args.get("job_id") or ""))
                return job.model_dump()

            if name == "evaluate_cv":
                cv_text, used_id = await self.resolve_cv_text(
                    ctx,
                    cv_file_id=args.get("cv_file_id"),
                    cv_text=args.get("cv_text"),
                )
                target_role = str(args.get("target_role") or "")
                evaluation = analyze_cv_heuristics(cv_text, target_role=target_role)
                return {
                    **evaluation.model_dump(),
                    "cv_file_id": used_id,
                    "extracted_chars": len(cv_text),
                }

            if name == "evaluate_profile":
                snapshot = await self.pro_client.get_my_profile_snapshot(ctx.actor)
                evaluation = analyze_profile_heuristics(snapshot, target_role=str(args.get("target_role") or ""))
                return evaluation.model_dump()

            if name == "match_cv_with_job":
                cv_text, used_id = await self.resolve_cv_text(
                    ctx,
                    cv_file_id=args.get("cv_file_id"),
                    cv_text=args.get("cv_text"),
                )
                job = await self.resolve_job(
                    job_id=args.get("job_id") or ctx.default_job_id,
                    job_description=args.get("job_description") or ctx.default_job_description,
                )
                profile_skills: list[str] = []
                try:
                    snap = await self.pro_client.get_my_profile_snapshot(ctx.actor)
                    profile_skills = [s.name for s in snap.skills if s.name]
                except UpstreamServiceError:
                    pass
                match = compute_cv_job_similarity(cv_text, job, profile_skills=profile_skills)
                return {**match.model_dump(), "cv_file_id": used_id}

            if name == "run_sandbox_analysis":
                return self.sandbox.run_python_analysis_sandboxed(
                    code=str(args.get("code") or ""),
                    input_data=dict(args.get("input_data") or {}),
                )

            return {"error": f"Công cụ '{name}' không được hỗ trợ."}
        except (UpstreamServiceError, SandboxError, ValueError) as exc:
            return {"error": str(exc)}
