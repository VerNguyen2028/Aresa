"""FastAPI routes for Aresa Candidate AI Service."""

from __future__ import annotations

from typing import Annotated

from fastapi import APIRouter, Depends, File, Form, HTTPException, Path, Request, Response, UploadFile

from app.application.candidate_ai_service import CandidateAiService
from app.application.dto import (
    AgentChatRequest,
    AgentChatResponse,
    ApprovalDecisionRequest,
    CvEvaluateRequest,
    CvEvaluateResponse,
    CvMatchRequest,
    CvMatchResponse,
    ProfileEvaluateRequest,
    ProfileEvaluateResponse,
    SessionDetailDto,
    SessionSummaryDto,
    SmartJobSearchRequest,
    SmartJobSearchResponse,
)
from app.domain.models import Actor, PendingApprovalView
from app.security.auth import require_candidate_actor

router = APIRouter(prefix="/api/v1")


def get_ai_service(request: Request) -> CandidateAiService:
    return request.app.state.ai_service


ServiceDep = Annotated[CandidateAiService, Depends(get_ai_service)]
ActorDep = Annotated[Actor, Depends(require_candidate_actor)]


@router.get("/health")
async def health(service: ServiceDep) -> dict[str, object]:
    return {
        "status": "UP",
        "service": "ai-service",
        "llmConfigured": service.llm_client.is_configured,
    }


@router.get("/health/ready")
async def readiness(service: ServiceDep, response: Response) -> dict[str, object]:
    db_ok = service.repo.db_ping()
    search_ok = await service.search_client.health_ready()
    if not db_ok:
        response.status_code = 503
    return {
        "status": "UP" if db_ok else "DOWN",
        "service": "ai-service",
        "database": "UP" if db_ok else "DOWN",
        "searchServiceReachable": search_ok,
        "llmConfigured": service.llm_client.is_configured,
    }


@router.post("/ai/cv/evaluate", response_model=CvEvaluateResponse)
async def evaluate_cv(
    req: CvEvaluateRequest,
    actor: ActorDep,
    service: ServiceDep,
) -> CvEvaluateResponse:
    return await service.evaluate_cv(actor, req)


@router.post("/ai/cv/evaluate-upload", response_model=CvEvaluateResponse)
async def evaluate_uploaded_cv(
    actor: ActorDep,
    service: ServiceDep,
    file: UploadFile = File(...),
    target_role: str = Form("", alias="targetRole"),
) -> CvEvaluateResponse:
    max_bytes = service.settings.max_cv_bytes
    chunks: list[bytes] = []
    total = 0
    while True:
        chunk = await file.read(65536)
        if not chunk:
            break
        total += len(chunk)
        if total > max_bytes:
            raise HTTPException(status_code=413, detail="Tệp CV vượt quá dung lượng tối đa 5 MB.")
        chunks.append(chunk)
    file_bytes = b"".join(chunks)
    if not file_bytes:
        raise HTTPException(status_code=400, detail="Tệp CV tải lên bị rỗng.")
    return await service.evaluate_uploaded_cv(
        actor,
        file_bytes=file_bytes,
        filename=file.filename or "cv.pdf",
        target_role=target_role,
    )


@router.post("/ai/profile/evaluate", response_model=ProfileEvaluateResponse)
async def evaluate_profile(
    req: ProfileEvaluateRequest,
    actor: ActorDep,
    service: ServiceDep,
) -> ProfileEvaluateResponse:
    return await service.evaluate_profile(actor, req)


@router.post("/ai/cv/match", response_model=CvMatchResponse)
async def match_cv(
    req: CvMatchRequest,
    actor: ActorDep,
    service: ServiceDep,
) -> CvMatchResponse:
    return await service.match_cv_with_job(actor, req)


@router.post("/ai/jobs/search", response_model=SmartJobSearchResponse)
async def smart_job_search(
    req: SmartJobSearchRequest,
    actor: ActorDep,
    service: ServiceDep,
) -> SmartJobSearchResponse:
    return await service.smart_job_search(actor, req)


@router.post("/ai/agent/chat", response_model=AgentChatResponse)
async def agent_chat(
    req: AgentChatRequest,
    actor: ActorDep,
    service: ServiceDep,
) -> AgentChatResponse:
    return await service.chat(actor, req)


@router.get("/ai/sessions", response_model=list[SessionSummaryDto])
async def list_sessions(actor: ActorDep, service: ServiceDep) -> list[SessionSummaryDto]:
    return service.list_sessions(actor)


@router.get("/ai/sessions/{session_id}", response_model=SessionDetailDto)
async def get_session(
    session_id: Annotated[str, Path(min_length=1, max_length=64)],
    actor: ActorDep,
    service: ServiceDep,
) -> SessionDetailDto:
    return service.get_session_detail(actor, session_id)


@router.delete("/ai/sessions/{session_id}", status_code=204)
async def delete_session(
    session_id: Annotated[str, Path(min_length=1, max_length=64)],
    actor: ActorDep,
    service: ServiceDep,
) -> Response:
    service.delete_session(actor, session_id)
    return Response(status_code=204)


@router.get("/ai/approvals", response_model=list[PendingApprovalView])
async def list_approvals(actor: ActorDep, service: ServiceDep) -> list[PendingApprovalView]:
    return service.list_approvals(actor)


@router.post("/ai/approvals/{approval_id}/decide", response_model=PendingApprovalView)
async def decide_approval(
    approval_id: Annotated[str, Path(min_length=1, max_length=64)],
    req: ApprovalDecisionRequest,
    actor: ActorDep,
    service: ServiceDep,
) -> PendingApprovalView:
    return await service.decide_approval(
        actor,
        approval_id=approval_id,
        decision=req.decision,
        note=req.note,
    )
