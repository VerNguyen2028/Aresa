"""FastAPI application factory wiring Hexagonal ports, adapters, and Agent Harness."""

from __future__ import annotations

import httpx
from fastapi import FastAPI, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse

from app.adapters.inbound.http import router
from app.adapters.outbound.errors import UpstreamServiceError
from app.adapters.outbound.llm_client import LocalFallbackReasoner, OpenAiCompatibleLlmClient
from app.adapters.outbound.pro_client import ProServiceClient
from app.adapters.outbound.rec_client import RecServiceClient
from app.adapters.outbound.search_client import SearchServiceClient
from app.application.candidate_ai_service import CandidateAiService, DomainInputError
from app.config import Settings
from app.harness.context_memory import CandidateRagRetriever, ContextMemoryManager, SessionRepository, create_db_engine
from app.harness.execution_loop import AgentExecutionLoop
from app.harness.guardrails import PromptGuardrailEngine
from app.harness.hitl import ApprovalError, HitlApprovalManager
from app.harness.sandbox import IsolatedSandboxRunner
from app.harness.tooling import ToolRegistry
from app.security.auth import JwtVerifier
from app.security.prompt_authz import PromptAuthorizer


def create_app(
    settings: Settings | None = None,
    *,
    http_client: httpx.AsyncClient | None = None,
) -> FastAPI:
    cfg = settings or Settings()
    app = FastAPI(
        title="Aresa Candidate AI Service",
        version="1.0.0",
        description="Dịch vụ AI dành cho ứng viên Aresa: Đánh giá CV, Hồ sơ cá nhân, Tương đồng CV-JD, Tìm việc kết hợp SEARCH và Agent Harness.",
    )

    app.add_middleware(
        CORSMiddleware,
        allow_origins=cfg.cors_origins_list,
        allow_credentials=True,
        allow_methods=["GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"],
        allow_headers=[
            "Authorization",
            "Content-Type",
            "X-XSRF-TOKEN",
            "X-Account-Id",
            "X-User-Id",
            "Idempotency-Key",
            "Accept",
        ],
        max_age=3600,
    )

    engine = create_db_engine(cfg)
    repo = SessionRepository(engine)
    rag = CandidateRagRetriever()
    context_memory = ContextMemoryManager(cfg, repo, rag)
    guardrails = PromptGuardrailEngine(cfg)
    authorizer = PromptAuthorizer()
    sandbox = IsolatedSandboxRunner(cfg)

    search_client = SearchServiceClient(cfg, client=http_client)
    pro_client = ProServiceClient(cfg, client=http_client)
    rec_client = RecServiceClient(cfg, client=http_client)
    llm_client = OpenAiCompatibleLlmClient(cfg, client=http_client)

    tools = ToolRegistry(
        search_client=search_client,
        pro_client=pro_client,
        rec_client=rec_client,
        sandbox=sandbox,
    )
    hitl = HitlApprovalManager(cfg, repo, rec_client)
    execution_loop = AgentExecutionLoop(
        settings=cfg,
        repo=repo,
        context_memory=context_memory,
        guardrails=guardrails,
        authorizer=authorizer,
        tools=tools,
        hitl=hitl,
        llm_client=llm_client,
        fallback_reasoner=LocalFallbackReasoner(),
    )

    ai_service = CandidateAiService(
        settings=cfg,
        repo=repo,
        context_memory=context_memory,
        guardrails=guardrails,
        authorizer=authorizer,
        sandbox=sandbox,
        search_client=search_client,
        pro_client=pro_client,
        rec_client=rec_client,
        llm_client=llm_client,
        tools=tools,
        hitl=hitl,
        execution_loop=execution_loop,
    )

    app.state.settings = cfg
    app.state.jwt_verifier = JwtVerifier(cfg)
    app.state.ai_service = ai_service

    @app.exception_handler(DomainInputError)
    async def handle_domain_error(_: Request, exc: DomainInputError) -> JSONResponse:
        return JSONResponse(
            status_code=exc.status_code,
            content={"status": exc.status_code, "error": exc.code, "detail": exc.detail},
        )

    @app.exception_handler(ApprovalError)
    async def handle_approval_error(_: Request, exc: ApprovalError) -> JSONResponse:
        return JSONResponse(
            status_code=exc.status_code,
            content={"status": exc.status_code, "error": "approval_error", "detail": exc.message},
        )

    @app.exception_handler(UpstreamServiceError)
    async def handle_upstream_error(_: Request, exc: UpstreamServiceError) -> JSONResponse:
        return JSONResponse(
            status_code=exc.status_code,
            content={"status": exc.status_code, "error": f"{exc.service}_error", "detail": exc.message},
        )

    app.include_router(router)
    return app
