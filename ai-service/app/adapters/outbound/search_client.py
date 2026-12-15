"""HTTP adapter for Aresa job-search-service (SEARCH)."""

from __future__ import annotations

from typing import Any

import httpx

from app.adapters.outbound.errors import UpstreamServiceError
from app.config import Settings
from app.domain.models import JobItem

MAX_RESPONSE_BYTES = 4 * 1024 * 1024


class SearchServiceClient:
    """Client integrating with Aresa's Python/FastAPI job-search-service."""

    def __init__(self, settings: Settings, client: httpx.AsyncClient | None = None):
        self.base_url = settings.job_search_api_url
        self.timeout = settings.upstream_http_timeout
        self._external_client = client

    async def _get(self, path: str, params: dict[str, Any] | None = None) -> httpx.Response:
        url = f"{self.base_url}{path}"
        try:
            if self._external_client is not None:
                resp = await self._external_client.get(
                    url,
                    params=params,
                    headers={"Accept": "application/json"},
                    timeout=self.timeout,
                    follow_redirects=False,
                )
            else:
                async with httpx.AsyncClient(timeout=self.timeout, follow_redirects=False) as client:
                    resp = await client.get(url, params=params, headers={"Accept": "application/json"})
        except httpx.HTTPError as exc:
            raise UpstreamServiceError(503, "Không thể kết nối tới dịch vụ tìm kiếm việc làm (SEARCH).", "search") from exc

        if len(resp.content) > MAX_RESPONSE_BYTES:
            raise UpstreamServiceError(502, "Phản hồi từ dịch vụ SEARCH vượt quá giới hạn cho phép.", "search")
        return resp

    async def search_jobs(
        self,
        *,
        q: str = "",
        location: str = "",
        mode: str = "",
        page: int = 0,
        size: int = 10,
        cursor: str = "",
    ) -> dict[str, Any]:
        params: dict[str, Any] = {
            "q": q[:120],
            "location": location[:80],
            "mode": mode,
            "page": max(0, page),
            "size": min(50, max(1, size)),
        }
        if cursor:
            params["cursor"] = cursor[:1024]

        resp = await self._get("/api/v1/jobs", params=params)
        if resp.status_code == 400:
            detail = self._extract_detail(resp, "Tham số tìm kiếm không hợp lệ.")
            raise UpstreamServiceError(400, detail, "search")
        if resp.status_code >= 500:
            raise UpstreamServiceError(503, "Dịch vụ tìm kiếm việc làm (SEARCH) tạm thời gặp sự cố.", "search")
        if resp.status_code != 200:
            raise UpstreamServiceError(resp.status_code, self._extract_detail(resp, "Lỗi gọi dịch vụ SEARCH."), "search")

        data = resp.json()
        items = [self._to_job_item(raw) for raw in data.get("items", [])]
        return {
            "query": data.get("query", q),
            "items": items,
            "total": int(data.get("total", len(items))),
            "page": int(data.get("page", page)),
            "size": int(data.get("size", size)),
            "totalPages": int(data.get("totalPages", 0)),
            "nextCursor": data.get("nextCursor"),
            "searchMode": data.get("searchMode", "hybrid"),
            "totalRelation": data.get("totalRelation", "candidate_window"),
        }

    async def suggest_jobs(self, q: str, limit: int = 6) -> list[dict[str, Any]]:
        resp = await self._get(
            "/api/v1/jobs/suggestions",
            params={"q": q[:120], "limit": min(20, max(1, limit))},
        )
        if resp.status_code != 200:
            return []
        return list(resp.json().get("suggestions", []))

    async def get_job(self, job_id: str) -> JobItem | None:
        resp = await self._get(f"/api/v1/jobs/{job_id}")
        if resp.status_code == 404:
            return None
        if resp.status_code >= 500:
            raise UpstreamServiceError(503, "Dịch vụ SEARCH tạm thời không khả dụng.", "search")
        if resp.status_code != 200:
            raise UpstreamServiceError(resp.status_code, self._extract_detail(resp, "Không thể tải thông tin việc làm."), "search")
        return self._to_job_item(resp.json())

    async def health_ready(self) -> bool:
        try:
            resp = await self._get("/api/v1/health/ready")
            return resp.status_code == 200
        except UpstreamServiceError:
            return False

    @staticmethod
    def _to_job_item(raw: dict[str, Any]) -> JobItem:
        return JobItem(
            id=str(raw.get("id") or raw.get("jobId") or ""),
            title=str(raw.get("title") or ""),
            company=str(raw.get("company") or ""),
            location=str(raw.get("location") or ""),
            salary=str(raw.get("salary") or ""),
            mode=str(raw.get("mode") or raw.get("workMode") or ""),
            level=str(raw.get("level") or ""),
            skills=[str(s) for s in (raw.get("skills") or []) if s],
            description=str(raw.get("description") or ""),
            requirements=str(raw.get("requirements") or ""),
            status=str(raw.get("status") or "PUBLISHED"),
            demo=bool(raw.get("demo", False)),
        )

    @staticmethod
    def _extract_detail(resp: httpx.Response, fallback: str) -> str:
        try:
            body = resp.json()
            if isinstance(body, dict):
                return str(body.get("detail") or body.get("message") or fallback)
        except Exception:
            pass
        return fallback
