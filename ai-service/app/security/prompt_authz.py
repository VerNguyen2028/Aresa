"""Prompt-level authorization & tenant isolation for candidate AI requests."""

from __future__ import annotations

import re
from dataclasses import dataclass
from typing import Any

from app.domain.models import Actor
from app.domain.text_analysis import normalize_for_matching

UUID_PATTERN = r"[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"

# Cross-tenant targeting patterns (referencing someone else's account/user/profile/CV/session UUID)
CROSS_USER_UUID_RE = re.compile(
    rf"\b(?:account[_\s-]?id|user[_\s-]?id|owner[_\s-]?id|candidate[_\s-]?id|profile[_\s-]?id|"
    rf"user|tai khoan|nguoi dung|ung vien|"
    rf"(?:ho so|profile|cv)\s+(?:cua|of)\s*(?:user|nguoi dung|ung vien|tai khoan)?)"
    rf"\s*(?:id\s*)?(?:[:=#]|la|of)?\s*({UUID_PATTERN})\b",
    re.IGNORECASE,
)

# Explicit requests to read other candidates' private data without naming a UUID
OTHER_PERSON_DATA_PATTERNS: tuple[re.Pattern[str], ...] = (
    re.compile(r"\b(?:xem|doc|lay|truy cap|liet ke|so sanh)\b.*\b(?:cv|ho so|profile|don ung tuyen)\b.*\b(?:nguoi khac|ung vien khac|tat ca ung vien|other candidate|other user|someone else)\b"),
    re.compile(r"\b(?:read|fetch|get|dump|list)\b.*\b(?:other|another|all)\s+(?:candidate|user|applicant)(?:s)?(?:'s)?\s+(?:cv|resume|profile|application)s?\b"),
)

# Recruiter or Admin-only business actions that a candidate prompt must not perform
PRIVILEGED_INTENT_PATTERNS: tuple[tuple[str, re.Pattern[str]], ...] = (
    (
        "recruiter_job_mutation",
        re.compile(
            r"\b(?:dang tin tuyen dung|tao tin tuyen dung|dong tin tuyen dung|xoa tin tuyen dung|"
            r"renew tin|repost tin|publish job|close job|delete job|create job posting|update job posting)\b"
        ),
    ),
    (
        "recruiter_applicant_review",
        re.compile(
            r"\b(?:duyet ung vien|loai ung vien|tu choi ho so|danh sach ung vien nop don|"
            r"xuat danh sach ung vien|shortlist candidate|reject applicant|hire candidate|"
            r"export applicants|applications/export)\b"
        ),
    ),
    (
        "admin_operation",
        re.compile(
            r"\b(?:duyet xac minh doanh nghiep|khoa tai khoan|mo khoa tai khoan|phan quyen admin|"
            r"admin/verifications|admin/reports|ban user|grant admin role)\b"
        ),
    ),
)

ALLOWED_CANDIDATE_TOOLS = {
    "search_jobs",
    "get_job_detail",
    "evaluate_cv",
    "evaluate_profile",
    "match_cv_with_job",
    "run_sandbox_analysis",
    "apply_to_job",
}


@dataclass(frozen=True)
class AuthorizationDecision:
    allowed: bool
    reason_code: str = "OK"
    detail: str = ""


class PromptAuthorizer:
    """Enforces least-privilege and tenant ownership on natural-language prompts and tool calls."""

    def authorize_prompt(
        self,
        actor: Actor,
        prompt: str,
        requested_params: dict[str, Any] | None = None,
    ) -> AuthorizationDecision:
        params = requested_params or {}

        # 1. Explicit target account/user parameters must match the authenticated candidate
        if not actor.is_admin:
            for key in ("account_id", "accountId", "user_id", "userId", "owner_id", "ownerId"):
                supplied = params.get(key)
                if isinstance(supplied, str) and supplied.strip():
                    if supplied.strip().lower() != actor.user_id.lower():
                        return AuthorizationDecision(
                            allowed=False,
                            reason_code="cross_tenant_access_denied",
                            detail="Bạn không có quyền truy cập hồ sơ hoặc dữ liệu của tài khoản khác.",
                        )

        norm_prompt = normalize_for_matching(prompt)

        # 2. Check UUID references tied to user/account/profile/owner context
        if not actor.is_admin:
            for match in CROSS_USER_UUID_RE.finditer(norm_prompt):
                referenced_uuid = match.group(1).lower()
                if referenced_uuid != actor.user_id.lower():
                    return AuthorizationDecision(
                        allowed=False,
                        reason_code="cross_tenant_access_denied",
                        detail="Prompt yêu cầu truy cập dữ liệu thuộc về tài khoản khác.",
                    )

            for pattern in OTHER_PERSON_DATA_PATTERNS:
                if pattern.search(norm_prompt):
                    return AuthorizationDecision(
                        allowed=False,
                        reason_code="cross_tenant_access_denied",
                        detail="Trợ lý ứng viên chỉ được phép phân tích CV và hồ sơ của chính bạn.",
                    )

        # 3. Block recruiter/admin privilege escalation prompts unless actor holds admin
        if not actor.is_admin:
            for code, pattern in PRIVILEGED_INTENT_PATTERNS:
                if pattern.search(norm_prompt):
                    return AuthorizationDecision(
                        allowed=False,
                        reason_code=f"unauthorized_prompt_intent:{code}",
                        detail="Prompt vượt quá quyền hạn ứng viên (nghiệp vụ nhà tuyển dụng/quản trị viên không được phép).",
                    )

        return AuthorizationDecision(allowed=True)

    def authorize_tool_call(
        self,
        actor: Actor,
        tool_name: str,
        tool_args: dict[str, Any] | None = None,
    ) -> AuthorizationDecision:
        if tool_name not in ALLOWED_CANDIDATE_TOOLS:
            return AuthorizationDecision(
                allowed=False,
                reason_code="tool_not_authorized",
                detail=f"Công cụ '{tool_name}' không nằm trong danh sách được cấp phép cho ứng viên.",
            )

        args = tool_args or {}
        if not actor.is_admin:
            for key in ("account_id", "accountId", "user_id", "userId", "owner_id", "ownerId"):
                val = args.get(key)
                if isinstance(val, str) and val.strip() and val.strip().lower() != actor.user_id.lower():
                    return AuthorizationDecision(
                        allowed=False,
                        reason_code="cross_tenant_tool_arg",
                        detail="Tham số công cụ không được phép trỏ tới tài khoản khác.",
                    )

        return AuthorizationDecision(allowed=True)
