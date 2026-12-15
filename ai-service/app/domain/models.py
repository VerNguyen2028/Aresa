"""Core domain models for Aresa Candidate AI Service."""

from __future__ import annotations

from datetime import datetime
from typing import Any, Literal

from pydantic import BaseModel, Field


class Actor(BaseModel):
    """Authenticated user identity extracted from verified internal HS256 JWT."""

    user_id: str
    email: str = ""
    name: str = ""
    roles: set[str] = Field(default_factory=set)
    raw_token: str = ""

    @property
    def is_admin(self) -> bool:
        return "admin" in self.roles

    @property
    def is_candidate(self) -> bool:
        return bool(self.roles & {"member", "user", "candidate"})

    @property
    def is_company_only(self) -> bool:
        return "company" in self.roles and not self.is_candidate and not self.is_admin


class ExperienceItem(BaseModel):
    id: str | None = None
    title: str = ""
    company_text: str = Field("", alias="companyText")
    organization_id: str | None = Field(None, alias="organizationId")
    start_date: str | None = Field(None, alias="startDate")
    end_date: str | None = Field(None, alias="endDate")
    current: bool = False
    description: str = ""

    model_config = {"populate_by_name": True}


class EducationItem(BaseModel):
    id: str | None = None
    school_text: str = Field("", alias="schoolText")
    organization_id: str | None = Field(None, alias="organizationId")
    degree: str = ""
    major: str = ""
    start_year: int | None = Field(None, alias="startYear")
    end_year: int | None = Field(None, alias="endYear")
    description: str = ""

    model_config = {"populate_by_name": True}


class SkillItem(BaseModel):
    id: str | None = None
    name: str = ""
    name_norm: str = Field("", alias="nameNorm")
    sort_order: int = Field(0, alias="sortOrder")
    endorse_count: int = Field(0, alias="endorseCount")

    model_config = {"populate_by_name": True}


class CertificateItem(BaseModel):
    id: str | None = None
    name: str = ""
    issuer: str = ""
    issue_date: str | None = Field(None, alias="issueDate")
    expiry_date: str | None = Field(None, alias="expiryDate")
    no_expiry: bool = Field(False, alias="noExpiry")
    credential_id: str | None = Field(None, alias="credentialId")
    verify_url: str | None = Field(None, alias="verifyUrl")

    model_config = {"populate_by_name": True}


class ProfileSnapshot(BaseModel):
    """Normalized candidate profile combining PRO profile + catalog sub-resources."""

    account_id: str = Field("", alias="accountId")
    display_name: str = Field("", alias="displayName")
    headline: str = ""
    location: str = ""
    contact_email: str = Field("", alias="contactEmail")
    avatar_file_id: str | None = Field(None, alias="avatarFileId")
    cover_file_id: str | None = Field(None, alias="coverFileId")
    visibility: dict[str, str] = Field(default_factory=dict)
    experiences: list[ExperienceItem] = Field(default_factory=list)
    skills: list[SkillItem] = Field(default_factory=list)
    education: list[EducationItem] = Field(default_factory=list)
    certificates: list[CertificateItem] = Field(default_factory=list)
    featured: list[dict[str, Any]] = Field(default_factory=list)

    model_config = {"populate_by_name": True}


class JobItem(BaseModel):
    """Normalized job description from job-search-service or rec-service."""

    id: str
    title: str = ""
    company: str = ""
    location: str = ""
    salary: str = ""
    mode: str = ""
    level: str = ""
    skills: list[str] = Field(default_factory=list)
    description: str = ""
    requirements: str = ""
    screening_questions: Any = None
    status: str = ""
    demo: bool = False


class CvFileRef(BaseModel):
    cv_file_id: str = Field(..., alias="cvFileId")
    cv_file_version: str = Field("", alias="cvFileVersion")
    cv_file_name: str = Field("", alias="cvFileName")
    cv_mime_type: str = Field("", alias="cvMimeType")
    cv_size_bytes: int = Field(0, alias="cvSizeBytes")
    created_at: str | None = Field(None, alias="createdAt")

    model_config = {"populate_by_name": True}


class CvSectionScores(BaseModel):
    structure_clarity: int = Field(..., ge=0, le=100)
    impact_quantification: int = Field(..., ge=0, le=100)
    skills_coverage: int = Field(..., ge=0, le=100)
    experience_depth: int = Field(..., ge=0, le=100)
    ats_readability: int = Field(..., ge=0, le=100)


class CvEvaluation(BaseModel):
    overall_score: int = Field(..., ge=0, le=100)
    grade: str
    section_scores: CvSectionScores
    detected_skills: list[str] = Field(default_factory=list)
    estimated_years_experience: float = 0.0
    detected_sections: list[str] = Field(default_factory=list)
    missing_sections: list[str] = Field(default_factory=list)
    strengths: list[str] = Field(default_factory=list)
    weaknesses: list[str] = Field(default_factory=list)
    improvement_suggestions: list[str] = Field(default_factory=list)
    rewritten_bullets: list[str] = Field(default_factory=list)
    summary: str = ""
    scoring_mode: str = "deterministic"


class ProfileSectionBreakdown(BaseModel):
    basic_info: int = Field(..., ge=0, le=100)
    headline_branding: int = Field(..., ge=0, le=100)
    experience: int = Field(..., ge=0, le=100)
    skills: int = Field(..., ge=0, le=100)
    education_certificates: int = Field(..., ge=0, le=100)
    featured_and_visibility: int = Field(..., ge=0, le=100)


class ProfileEvaluation(BaseModel):
    completeness_score: int = Field(..., ge=0, le=100)
    tier: Literal["Starter", "Intermediate", "All-Star"]
    breakdown: ProfileSectionBreakdown
    missing_fields: list[str] = Field(default_factory=list)
    consistency_notes: list[str] = Field(default_factory=list)
    strengths: list[str] = Field(default_factory=list)
    recommendations: list[str] = Field(default_factory=list)
    summary: str = ""
    scoring_mode: str = "deterministic"


class CvJobMatch(BaseModel):
    job_id: str | None = None
    job_title: str = ""
    company: str = ""
    similarity_score: int = Field(..., ge=0, le=100)
    skill_match_score: int = Field(..., ge=0, le=100)
    semantic_similarity_score: int = Field(..., ge=0, le=100)
    experience_alignment_score: int = Field(..., ge=0, le=100)
    fit_level: Literal["HIGH", "MEDIUM", "LOW"]
    matched_skills: list[str] = Field(default_factory=list)
    missing_skills: list[str] = Field(default_factory=list)
    bonus_skills: list[str] = Field(default_factory=list)
    gap_analysis: list[str] = Field(default_factory=list)
    tailoring_tips: list[str] = Field(default_factory=list)
    summary: str = ""
    scoring_mode: str = "hybrid_deterministic"


class StepTrace(BaseModel):
    """Single Reason -> Act -> Observe step inside the Agent Harness Execution Loop."""

    step: int
    phase: Literal["REASON", "ACT", "OBSERVE", "GUARDRAIL", "HITL_PAUSE", "TERMINATE"]
    thought: str = ""
    tool_name: str | None = None
    tool_args: dict[str, Any] | None = None
    observation_preview: str = ""
    duration_ms: int = 0
    status: str = "OK"


class ContextStats(BaseModel):
    session_id: str
    estimated_prompt_tokens: int = 0
    total_session_tokens: int = 0
    max_context_tokens: int = 6000
    compressed: bool = False
    rag_chunks_used: int = 0


class PendingApprovalView(BaseModel):
    approval_id: str
    session_id: str
    tool_name: str
    action_summary: str
    payload: dict[str, Any]
    idempotency_key: str
    status: Literal["PENDING", "APPROVED", "REJECTED", "EXPIRED"]
    decision_note: str | None = None
    result: dict[str, Any] | None = None
    expires_at: datetime
    created_at: datetime
    decided_at: datetime | None = None
