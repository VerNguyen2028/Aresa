"""HTTP adapter for Aresa rec-service (candidate CVs, jobs, and HITL-approved applications)."""

from __future__ import annotations

import re
from typing import Any
from urllib.parse import unquote

import httpx

from app.adapters.outbound.errors import UpstreamServiceError
from app.config import Settings
from app.domain.models import Actor, CvFileRef, JobItem


class RecServiceClient:
    """Interacts with rec-service strictly using the authenticated candidate's Bearer JWT."""

    def __init__(self, settings: Settings, client: httpx.AsyncClient | None = None):
        self.base_url = settings.rec_api_url
        self.timeout = settings.upstream_http_timeout
        self.max_cv_bytes = settings.max_cv_bytes
        self._external_client = client

    async def _request(
        self,
        method: str,
        path: str,
        *,
        actor: Actor | None = None,
        headers: dict[str, str] | None = None,
        json_body: dict[str, Any] | None = None,
    ) -> httpx.Response:
        url = f"{self.base_url}{path}"
        req_headers = {"Accept": "application/json"}
        if actor is not None and actor.raw_token:
            req_headers["Authorization"] = f"Bearer {actor.raw_token}"
        if headers:
            req_headers.update(headers)
        try:
            if self._external_client is not None:
                return await self._external_client.request(
                    method,
                    url,
                    headers=req_headers,
                    json=json_body,
                    timeout=self.timeout,
                    follow_redirects=False,
                )
            async with httpx.AsyncClient(timeout=self.timeout, follow_redirects=False) as client:
                return await client.request(method, url, headers=req_headers, json=json_body)
        except httpx.HTTPError as exc:
            raise UpstreamServiceError(503, "Không thể kết nối tới dịch vụ tuyển dụng (REC).", "rec") from exc

    async def list_my_cvs(self, actor: Actor) -> list[CvFileRef]:
        resp = await self._request("GET", "/api/v1/me/cvs", actor=actor)
        if resp.status_code in (401, 403):
            raise UpstreamServiceError(resp.status_code, "Không có quyền xem danh sách CV trên REC.", "rec")
        if resp.status_code >= 500:
            raise UpstreamServiceError(503, "Dịch vụ REC tạm thời không khả dụng.", "rec")
        if resp.status_code != 200:
            raise UpstreamServiceError(resp.status_code, "Không thể tải danh sách CV từ REC.", "rec")
        rows = resp.json()
        if not isinstance(rows, list):
            return []
        return [CvFileRef.model_validate(item) for item in rows]

    async def download_my_cv(self, actor: Actor, cv_file_id: str) -> tuple[bytes, str]:
        resp = await self._request(
            "GET",
            f"/api/v1/me/cvs/{cv_file_id}/content",
            actor=actor,
            headers={"Accept": "application/octet-stream"},
        )
        if resp.status_code == 404:
            raise UpstreamServiceError(404, "Không tìm thấy tệp CV trong tài khoản của bạn trên REC.", "rec")
        if resp.status_code in (401, 403):
            raise UpstreamServiceError(resp.status_code, "Không có quyền tải tệp CV này.", "rec")
        if resp.status_code >= 500:
            raise UpstreamServiceError(503, "Dịch vụ REC tạm thời không khả dụng.", "rec")
        if resp.status_code != 200:
            raise UpstreamServiceError(resp.status_code, "Không thể tải tệp CV từ REC.", "rec")

        if len(resp.content) > self.max_cv_bytes:
            raise UpstreamServiceError(413, "Tệp CV vượt quá kích thước tối đa 5 MB.", "rec")

        filename = self._parse_filename(resp.headers.get("content-disposition"), cv_file_id)
        return resp.content, filename

    async def get_job(self, job_id: str) -> JobItem | None:
        resp = await self._request("GET", f"/api/v1/jobs/{job_id}")
        if resp.status_code == 404:
            return None
        if resp.status_code >= 500:
            raise UpstreamServiceError(503, "Dịch vụ REC tạm thời không khả dụng.", "rec")
        if resp.status_code != 200:
            return None
        raw = resp.json()
        return JobItem(
            id=str(raw.get("jobId") or raw.get("id") or job_id),
            title=str(raw.get("title") or ""),
            company=str(raw.get("companyName") or raw.get("company") or ""),
            location=str(raw.get("location") or ""),
            mode=str(raw.get("workMode") or raw.get("mode") or ""),
            level=str(raw.get("employmentType") or raw.get("level") or ""),
            skills=[str(s) for s in (raw.get("skills") or []) if s],
            description=str(raw.get("description") or ""),
            requirements=str(raw.get("requirements") or ""),
            screening_questions=raw.get("screeningQuestions"),
            status=str(raw.get("status") or ""),
        )

    async def get_application_status(self, actor: Actor, job_id: str) -> bool:
        resp = await self._request("GET", f"/api/v1/jobs/{job_id}/application-status", actor=actor)
        if resp.status_code != 200:
            return False
        return bool(resp.json().get("alreadyApplied", False))

    async def apply_to_job(
        self,
        *,
        actor: Actor,
        job_id: str,
        idempotency_key: str,
        answers: dict[str, Any],
        cv_ref: CvFileRef | None = None,
    ) -> dict[str, Any]:
        body: dict[str, Any] = {"answers": answers}
        if cv_ref is not None:
            body["cvFileId"] = cv_ref.cv_file_id
            if cv_ref.cv_file_version:
                body["cvFileVersion"] = cv_ref.cv_file_version
            if cv_ref.cv_file_name:
                body["cvFileName"] = cv_ref.cv_file_name
            if cv_ref.cv_mime_type:
                body["cvMimeType"] = cv_ref.cv_mime_type
            if cv_ref.cv_size_bytes > 0:
                body["cvSizeBytes"] = cv_ref.cv_size_bytes

        resp = await self._request(
            "POST",
            f"/api/v1/jobs/{job_id}/applications",
            actor=actor,
            headers={
                "Idempotency-Key": idempotency_key,
                "Content-Type": "application/json",
            },
            json_body=body,
        )
        if resp.status_code in (200, 201):
            return dict(resp.json())
        detail = "Không thể nộp hồ sơ ứng tuyển."
        try:
            err = resp.json()
            if isinstance(err, dict):
                detail = str(err.get("detail") or err.get("message") or detail)
        except Exception:
            pass
        raise UpstreamServiceError(resp.status_code, detail, "rec")

    @staticmethod
    def _parse_filename(content_disposition: str | None, fallback_id: str) -> str:
        if content_disposition:
            utf8_match = re.search(r"filename\*=UTF-8''([^;\r\n]+)", content_disposition, re.IGNORECASE)
            if utf8_match:
                return unquote(utf8_match.group(1).strip().strip('"'))
            plain_match = re.search(r'filename="?([^";\r\n]+)"?', content_disposition, re.IGNORECASE)
            if plain_match:
                return plain_match.group(1).strip()
        return f"cv-{fallback_id}.pdf"
