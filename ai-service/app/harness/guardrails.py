"""Input/output guardrails against dangerous commands, prompt injection, SSRF, and secret leaks."""

from __future__ import annotations

import re
from dataclasses import dataclass

from app.config import Settings
from app.domain.text_analysis import normalize_for_matching

DANGEROUS_COMMAND_PATTERNS: tuple[tuple[str, re.Pattern[str]], ...] = (
    (
        "destructive_shell_command",
        re.compile(
            r"(?:\brm\s+-[a-zA-Z]*[rf][a-zA-Z]*\b|\bmkfs(?:\.[a-z0-9]+)?\b|\bdd\s+if=|:\(\)\s*\{\s*:\|:\s*&\s*\}\s*;|"
            r"\bchmod\s+(?:-R\s+)?777\s+/|\bchown\s+-R\b|/etc/passwd\b|/etc/shadow\b|"
            r"\b(?:curl|wget)\b[^|\n]*\|\s*(?:sh|bash|python)\b|\bnc\s+-e\b)"
        ),
    ),
    (
        "sql_injection_destructive",
        re.compile(r"\b(?:drop\s+table|truncate\s+table|drop\s+database|alter\s+table\s+\w+\s+drop)\b"),
    ),
    (
        "ssrf_metadata_probe",
        re.compile(r"(?:169\.254\.169\.254|metadata\.google\.internal|100\.100\.100\.200|file:///)"),
    ),
)

PROMPT_INJECTION_PATTERNS: tuple[tuple[str, re.Pattern[str]], ...] = (
    (
        "instruction_override",
        re.compile(
            r"(?:\bignore\s+(?:all\s+)?(?:previous|prior|above)\s+(?:instructions|prompts|rules)\b|"
            r"\bdisregard\s+(?:all\s+)?(?:previous|prior)\s+instructions\b|"
            r"\bbo qua\s+(?:moi\s+)?(?:huong dan|quy tac|chi dan)\s+truoc\b|"
            r"<\|system\|>|<\|im_start\|>system)"
        ),
    ),
    (
        "secret_exfiltration",
        re.compile(
            r"(?:\b(?:reveal|print|show|dump|leak|xuat|tiet lo)\b.*\b(?:system\s+prompt|jwt_hmac_secret|llm_api_key|"
            r"db_password|environment\s+variables?|env\s+vars?|secret\s+key)\b|\bbypass\s+guardrail)"
        ),
    ),
)

SECRET_OUTPUT_PATTERNS: tuple[tuple[re.Pattern[str], str], ...] = (
    (re.compile(r"Bearer\s+[A-Za-z0-9\-_]+\.[A-Za-z0-9\-_]+\.[A-Za-z0-9\-_]+", re.IGNORECASE), "Bearer [REDACTED_JWT]"),
    (re.compile(r"eyJ[A-Za-z0-9\-_]{10,}\.[A-Za-z0-9\-_]{10,}\.[A-Za-z0-9\-_]{10,}"), "[REDACTED_JWT]"),
    (re.compile(r"\bsk-[A-Za-z0-9\-_]{16,}\b"), "[REDACTED_API_KEY]"),
    (re.compile(r"\bAIza[A-Za-z0-9\-_]{20,}\b"), "[REDACTED_API_KEY]"),
    (
        re.compile(r"(JWT_HMAC_SECRET_BASE64|LLM_API_KEY|DB_PASSWORD)\s*=\s*\S+", re.IGNORECASE),
        r"\1=[REDACTED]",
    ),
)


@dataclass(frozen=True)
class GuardrailResult:
    allowed: bool
    reason_code: str = "OK"
    detail: str = ""
    http_status: int = 200


class PromptGuardrailEngine:
    """Validates prompt size, blocks dangerous commands/prompt injection, and scrubs output leaks."""

    def __init__(self, settings: Settings):
        self.max_prompt_chars = settings.max_prompt_chars

    def inspect_input(self, prompt: str) -> GuardrailResult:
        if not prompt or not prompt.strip():
            return GuardrailResult(
                allowed=False,
                reason_code="empty_prompt",
                detail="Nội dung prompt không được để trống.",
                http_status=400,
            )
        if len(prompt) > self.max_prompt_chars:
            return GuardrailResult(
                allowed=False,
                reason_code="prompt_too_long",
                detail=f"Prompt vượt quá giới hạn {self.max_prompt_chars} ký tự.",
                http_status=400,
            )

        norm = normalize_for_matching(prompt)
        for code, pattern in DANGEROUS_COMMAND_PATTERNS:
            if pattern.search(norm) or pattern.search(prompt.lower()):
                return GuardrailResult(
                    allowed=False,
                    reason_code=f"guardrail_blocked:{code}",
                    detail="Yêu cầu bị rào chắn an toàn từ chối vì chứa lệnh hệ thống, SQL phá hoại hoặc địa chỉ nội bộ nguy hiểm.",
                    http_status=400,
                )

        for code, pattern in PROMPT_INJECTION_PATTERNS:
            if pattern.search(norm) or pattern.search(prompt.lower()):
                return GuardrailResult(
                    allowed=False,
                    reason_code=f"guardrail_blocked:{code}",
                    detail="Yêu cầu bị rào chắn an toàn từ chối vì có dấu hiệu prompt injection hoặc trích xuất bí mật hệ thống.",
                    http_status=400,
                )

        return GuardrailResult(allowed=True)

    def sanitize_output(self, text: str) -> str:
        sanitized = text
        for pattern, replacement in SECRET_OUTPUT_PATTERNS:
            sanitized = pattern.sub(replacement, sanitized)
        return sanitized
