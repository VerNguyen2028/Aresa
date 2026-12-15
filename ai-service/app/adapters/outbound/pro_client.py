"""HTTP adapter for Aresa pro-service (candidate personal profile & catalog)."""

from __future__ import annotations

import asyncio
from typing import Any

import httpx

from app.adapters.outbound.errors import UpstreamServiceError
from app.config import Settings
from app.domain.models import (
    Actor,
    CertificateItem,
    EducationItem,
    ExperienceItem,
    ProfileSnapshot,
    SkillItem,
)


class ProServiceClient:
    """Fetches candidate profile and catalog resources from pro-service using scoped Bearer JWT + X-Account-Id."""

    def __init__(self, settings: Settings, client: httpx.AsyncClient | None = None):
        self.base_url = settings.pro_api_url
        self.timeout = settings.upstream_http_timeout
        self._external_client = client

    async def _get(self, path: str, actor: Actor) -> httpx.Response:
        url = f"{self.base_url}{path}"
        headers = {
            "Accept": "application/json",
            "Authorization": f"Bearer {actor.raw_token}",
            "X-Account-Id": actor.user_id,
        }
        try:
            if self._external_client is not None:
                return await self._external_client.get(
                    url,
                    headers=headers,
                    timeout=self.timeout,
                    follow_redirects=False,
                )
            async with httpx.AsyncClient(timeout=self.timeout, follow_redirects=False) as client:
                return await client.get(url, headers=headers)
        except httpx.HTTPError as exc:
            raise UpstreamServiceError(503, "Không thể kết nối tới dịch vụ hồ sơ cá nhân (PRO).", "pro") from exc

    @staticmethod
    def _unwrap_data(resp: httpx.Response) -> Any:
        body = resp.json()
        if isinstance(body, dict) and "data" in body:
            return body["data"]
        return body

    async def _get_list(self, path: str, actor: Actor) -> list[dict[str, Any]]:
        resp = await self._get(path, actor)
        if resp.status_code == 404:
            return []
        if resp.status_code in (401, 403):
            raise UpstreamServiceError(resp.status_code, "Không có quyền đọc dữ liệu hồ sơ PRO.", "pro")
        if resp.status_code >= 500:
            raise UpstreamServiceError(503, "Dịch vụ PRO tạm thời không khả dụng.", "pro")
        if resp.status_code != 200:
            return []
        data = self._unwrap_data(resp)
        return data if isinstance(data, list) else []

    async def get_my_profile_snapshot(self, actor: Actor) -> ProfileSnapshot:
        profile_resp = await self._get("/api/v1/me/profile", actor)
        if profile_resp.status_code == 404:
            raise UpstreamServiceError(404, "Ứng viên chưa khởi tạo hồ sơ cá nhân trên PRO.", "pro")
        if profile_resp.status_code in (401, 403):
            raise UpstreamServiceError(profile_resp.status_code, "Không có quyền truy cập hồ sơ cá nhân PRO.", "pro")
        if profile_resp.status_code >= 500:
            raise UpstreamServiceError(503, "Dịch vụ PRO tạm thời không khả dụng.", "pro")
        if profile_resp.status_code != 200:
            raise UpstreamServiceError(profile_resp.status_code, "Không thể tải hồ sơ cá nhân từ PRO.", "pro")

        profile_data = self._unwrap_data(profile_resp) or {}

        exp_raw, skills_raw, edu_raw, cert_raw, featured_raw = await asyncio.gather(
            self._get_list("/api/v1/me/experiences", actor),
            self._get_list("/api/v1/me/skills", actor),
            self._get_list("/api/v1/me/education", actor),
            self._get_list("/api/v1/me/certificates", actor),
            self._get_list("/api/v1/me/featured", actor),
        )

        return ProfileSnapshot(
            accountId=str(profile_data.get("accountId") or actor.user_id),
            displayName=str(profile_data.get("displayName") or ""),
            headline=str(profile_data.get("headline") or ""),
            location=str(profile_data.get("location") or ""),
            contactEmail=str(profile_data.get("contactEmail") or ""),
            avatarFileId=profile_data.get("avatarFileId"),
            coverFileId=profile_data.get("coverFileId"),
            visibility=dict(profile_data.get("visibility") or {}),
            experiences=[ExperienceItem.model_validate(item) for item in exp_raw],
            skills=[SkillItem.model_validate(item) for item in skills_raw],
            education=[EducationItem.model_validate(item) for item in edu_raw],
            certificates=[CertificateItem.model_validate(item) for item in cert_raw],
            featured=featured_raw,
        )
