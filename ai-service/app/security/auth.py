"""Bearer HS256 JWT verification and candidate role enforcement."""

from __future__ import annotations

import base64
import re
import uuid

import jwt
from fastapi import HTTPException, Request

from app.config import Settings
from app.domain.models import Actor

UUID_RE = re.compile(r"^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")


class AuthError(HTTPException):
    """HTTP error raised when authentication or role authorization fails."""


def normalize_roles(raw_roles: list[str]) -> set[str]:
    normalized: set[str] = set()
    for role in raw_roles:
        cleaned = role.strip().upper().removeprefix("ROLE_")
        if cleaned in {"USER", "MEMBER", "CANDIDATE"}:
            normalized.add("member")
        elif cleaned in {"COMPANY", "EMPLOYER"}:
            normalized.add("company")
        elif cleaned == "ADMIN":
            normalized.add("admin")
        elif cleaned:
            normalized.add(cleaned.lower())
    return normalized


class JwtVerifier:
    """Verifies internal HS256 JWT tokens minted by iam-service."""

    def __init__(self, settings: Settings):
        self.issuer = settings.jwt_issuer_uri.strip()
        self.audience = settings.jwt_audience.strip()
        self.secret: bytes | None = None
        secret_b64 = settings.jwt_hmac_secret_base64.strip()
        if secret_b64:
            try:
                decoded = base64.b64decode(secret_b64, validate=True)
            except Exception as exc:
                raise ValueError("JWT_HMAC_SECRET_BASE64 must be valid Base64") from exc
            if len(decoded) < 32:
                raise ValueError("JWT_HMAC_SECRET_BASE64 must decode to at least 32 bytes")
            self.secret = decoded

    def verify_bearer(self, auth_header: str | None) -> Actor:
        if not auth_header:
            raise AuthError(status_code=401, detail="Yêu cầu xác thực Bearer JWT.")
        parts = auth_header.strip().split(" ", 1)
        if len(parts) != 2 or parts[0].lower() != "bearer" or not parts[1].strip():
            raise AuthError(status_code=401, detail="Header Authorization Bearer không hợp lệ.")
        return self.verify_token(parts[1].strip())

    def verify_token(self, token: str) -> Actor:
        if not self.secret:
            raise AuthError(status_code=401, detail="JWT_HMAC_SECRET_BASE64 chưa được cấu hình.")

        try:
            header = jwt.get_unverified_header(token)
        except jwt.PyJWTError as exc:
            raise AuthError(status_code=401, detail="Token không hợp lệ.") from exc

        if header.get("alg") != "HS256":
            raise AuthError(status_code=401, detail="Thuật toán ký token không được hỗ trợ.")

        try:
            claims = jwt.decode(
                token,
                self.secret,
                algorithms=["HS256"],
                audience=self.audience if self.audience else None,
                issuer=self.issuer if self.issuer else None,
                options={
                    "require": ["exp", "sub"],
                    "verify_exp": True,
                    "verify_aud": bool(self.audience),
                    "verify_iss": bool(self.issuer),
                },
                leeway=0,
            )
        except jwt.ExpiredSignatureError as exc:
            raise AuthError(status_code=401, detail="Token đã hết hạn.") from exc
        except jwt.PyJWTError as exc:
            raise AuthError(status_code=401, detail="Token không hợp lệ hoặc sai chữ ký.") from exc

        sub = str(claims.get("sub", "")).strip()
        if not UUID_RE.match(sub):
            raise AuthError(status_code=401, detail="Định danh tài khoản (sub) không hợp lệ.")
        # Canonicalize UUID
        user_id = str(uuid.UUID(sub))

        raw_roles = claims.get("roles")
        if not isinstance(raw_roles, list) or not all(isinstance(r, str) for r in raw_roles):
            raise AuthError(status_code=401, detail="Thiếu hoặc sai định dạng danh sách vai trò (roles).")

        roles = normalize_roles(raw_roles)
        if not roles:
            raise AuthError(status_code=403, detail="Tài khoản không có vai trò hợp lệ.")

        email = str(claims.get("email") or "").strip()
        name = str(claims.get("name") or "").strip()
        if not name and email:
            name = email.split("@", 1)[0]

        return Actor(
            user_id=user_id,
            email=email,
            name=name or "Ứng viên Aresa",
            roles=roles,
            raw_token=token,
        )


def verify_identity_headers(request: Request, actor: Actor) -> None:
    """Block spoofed X-Account-Id / X-User-Id headers that do not match jwt.sub."""
    for header_name in ("x-account-id", "x-user-id"):
        values = request.headers.getlist(header_name)
        for value in values:
            cleaned = value.strip()
            if not cleaned:
                continue
            if cleaned.lower() != actor.user_id.lower():
                raise AuthError(
                    status_code=403,
                    detail=f"Header {header_name} không khớp với tài khoản đã xác thực.",
                )


def require_candidate_actor(request: Request) -> Actor:
    """FastAPI dependency ensuring valid Bearer JWT, non-spoofed headers, and candidate/admin role."""
    verifier: JwtVerifier = request.app.state.jwt_verifier
    actor = verifier.verify_bearer(request.headers.get("authorization"))
    verify_identity_headers(request, actor)

    if not (actor.is_candidate or actor.is_admin):
        raise AuthError(
            status_code=403,
            detail="Dịch vụ trợ lý AI này chỉ dành cho ứng viên (role USER/MEMBER/CANDIDATE).",
        )
    return actor
