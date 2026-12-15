"""Request and response DTOs for Candidate AI Service."""

from __future__ import annotations

from datetime import datetime
from typing import Any, Literal

from pydantic import BaseModel, Field

from app.domain.models import (
    ContextStats,
    CvEvaluation,
    CvJobMatch,
    JobItem,
    PendingApprovalView,
    ProfileEvaluation,
    ProfileSnapshot,
    StepTrace,
)


class CvEvaluateRequest(BaseModel):
    cv_file_id: str | None = Field(None, alias="cvFileId")
    cv_text: str | None = Field(None, alias="cvText", max_length=50000)
    target_role: str = Field("", alias="targetRole", max_length=200)

    model_config = {"populate_by_name": True}


class CvEvaluateResponse(BaseModel):
    evaluation: CvEvaluation
    source: Literal["rec_cv", "uploaded_file", "inline_text"]
    cv_file_id: str | None = Field(None, alias="cvFileId")
    extracted_chars: int = Field(0, alias="extractedChars")

    model_config = {"populate_by_name": True}


class ProfileEvaluateRequest(BaseModel):
    target_role: str = Field("", alias="targetRole", max_length=200)
    profile_override: ProfileSnapshot | None = Field(None, alias="profileOverride")

    model_config = {"populate_by_name": True}


class ProfileEvaluateResponse(BaseModel):
    evaluation: ProfileEvaluation
    profile_account_id: str = Field(..., alias="profileAccountId")
    source: Literal["pro_service", "inline_override"]

    model_config = {"populate_by_name": True}


class CvMatchRequest(BaseModel):
    cv_file_id: str | None = Field(None, alias="cvFileId")
    cv_text: str | None = Field(None, alias="cvText", max_length=50000)
    job_id: str | None = Field(None, alias="jobId", max_length=128)
    job_description: str | None = Field(None, alias="jobDescription", max_length=30000)
    job_title: str = Field("", alias="jobTitle", max_length=200)
    required_skills: list[str] = Field(default_factory=list, alias="requiredSkills")

    model_config = {"populate_by_name": True}


class CvMatchResponse(BaseModel):
    match: CvJobMatch
    cv_file_id: str | None = Field(None, alias="cvFileId")

    model_config = {"populate_by_name": True}


class SmartJobSearchRequest(BaseModel):
    q: str = Field("", max_length=120)
    prompt: str = Field("", max_length=2000)
    location: str = Field("", max_length=80)
    mode: Literal["", "Hybrid", "Onsite", "Remote"] = ""
    page: int = Field(0, ge=0, le=10000)
    size: int = Field(10, ge=1, le=50)
    cv_file_id: str | None = Field(None, alias="cvFileId")
    cv_text: str | None = Field(None, alias="cvText", max_length=50000)
    rank_by_profile: bool = Field(True, alias="rankByProfile")

    model_config = {"populate_by_name": True}


class RankedJobItem(BaseModel):
    job: JobItem
    match_score: int | None = Field(None, alias="matchScore")
    fit_level: str | None = Field(None, alias="fitLevel")
    matched_skills: list[str] = Field(default_factory=list, alias="matchedSkills")
    missing_skills: list[str] = Field(default_factory=list, alias="missingSkills")
    match_reasons: list[str] = Field(default_factory=list, alias="matchReasons")

    model_config = {"populate_by_name": True}


class SmartJobSearchResponse(BaseModel):
    query: str
    applied_filters: dict[str, str] = Field(default_factory=dict, alias="appliedFilters")
    items: list[RankedJobItem]
    total: int
    page: int
    size: int
    total_pages: int = Field(0, alias="totalPages")
    next_cursor: str | None = Field(None, alias="nextCursor")
    search_mode: str = Field("hybrid", alias="searchMode")
    personalized: bool = False

    model_config = {"populate_by_name": True}


class AgentChatRequest(BaseModel):
    prompt: str = Field(..., min_length=1, max_length=10000)
    session_id: str | None = Field(None, alias="sessionId", max_length=64)
    cv_file_id: str | None = Field(None, alias="cvFileId", max_length=64)
    cv_text: str | None = Field(None, alias="cvText", max_length=50000)
    job_id: str | None = Field(None, alias="jobId", max_length=128)
    job_description: str | None = Field(None, alias="jobDescription", max_length=30000)
    max_steps: int | None = Field(None, alias="maxSteps", ge=1, le=15)

    model_config = {"populate_by_name": True}


class AgentChatResponse(BaseModel):
    session_id: str = Field(..., alias="sessionId")
    status: Literal["COMPLETED", "PENDING_APPROVAL", "MAX_STEPS_REACHED"]
    answer: str
    traces: list[StepTrace]
    context_stats: ContextStats = Field(..., alias="contextStats")
    pending_approval: PendingApprovalView | None = Field(None, alias="pendingApproval")

    model_config = {"populate_by_name": True}


class SessionSummaryDto(BaseModel):
    session_id: str = Field(..., alias="sessionId")
    title: str
    compressed_summary: str = Field("", alias="compressedSummary")
    created_at: datetime = Field(..., alias="createdAt")
    updated_at: datetime = Field(..., alias="updatedAt")

    model_config = {"populate_by_name": True}


class MessageDto(BaseModel):
    id: int
    role: str
    content: str
    is_compressed: bool = Field(False, alias="isCompressed")
    created_at: datetime = Field(..., alias="createdAt")

    model_config = {"populate_by_name": True}


class SessionDetailDto(SessionSummaryDto):
    facts: dict[str, Any] = Field(default_factory=dict)
    messages: list[MessageDto] = Field(default_factory=list)


class ApprovalDecisionRequest(BaseModel):
    decision: Literal["APPROVE", "REJECT"]
    note: str | None = Field(None, max_length=500)
