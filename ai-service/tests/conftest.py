"""Shared pytest fixtures, JWT minters, in-memory PDF/DOCX builders, and mock Aresa upstream transport."""

from __future__ import annotations

import base64
import io
import json
import time
import zipfile
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any

import httpx
import jwt
import pytest
from fastapi.testclient import TestClient

from app.config import Settings
from app.main import create_app

TEST_SECRET_RAW = b"aresa-test-hmac-secret-key-32bytes!!"
TEST_SECRET_B64 = base64.b64encode(TEST_SECRET_RAW).decode("ascii")
TEST_ISSUER = "https://aresa.tech/iam"
TEST_AUDIENCE = "aresa-api"

CANDIDATE_A_ID = "11111111-1111-1111-1111-111111111111"
CANDIDATE_B_ID = "22222222-2222-2222-2222-222222222222"
COMPANY_USER_ID = "33333333-3333-3333-3333-333333333333"
ADMIN_USER_ID = "44444444-4444-4444-4444-444444444444"
SAMPLE_JOB_ID = "99999999-9999-9999-9999-999999999999"
SAMPLE_CV_ID = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"


def mint_jwt(
    *,
    sub: str = CANDIDATE_A_ID,
    roles: list[str] | None = None,
    email: str = "candidate.a@aresa.tech",
    name: str = "Nguyen Van A",
    exp_offset: int = 300,
    iss: str = TEST_ISSUER,
    aud: str = TEST_AUDIENCE,
    secret: bytes = TEST_SECRET_RAW,
) -> str:
    now = int(time.time())
    payload = {
        "iss": iss,
        "aud": aud,
        "sub": sub,
        "roles": roles if roles is not None else ["USER"],
        "email": email,
        "name": name,
        "iat": now,
        "exp": now + exp_offset,
    }
    return jwt.encode(payload, secret, algorithm="HS256")


def make_sample_pdf(text: str) -> bytes:
    """Build a minimal valid single-page PDF 1.4 document with extractable ASCII text."""
    escaped = text.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
    lines = [line.strip() for line in escaped.splitlines() if line.strip()] or ["Sample CV"]
    stream_cmds = ["BT", "/F1 11 Tf", "50 760 Td", "14 TL"]
    for idx, line in enumerate(lines[:35]):
        if idx == 0:
            stream_cmds.append(f"({line}) Tj")
        else:
            stream_cmds.append(f"T* ({line}) Tj")
    stream_cmds.append("ET")
    stream_bytes = "\n".join(stream_cmds).encode("latin-1", errors="replace")

    objects = [
        b"1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
        b"2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
        b"3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
        (
            f"4 0 obj\n<< /Length {len(stream_bytes)} >>\nstream\n".encode("ascii")
            + stream_bytes
            + b"\nendstream\nendobj\n"
        ),
        b"5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n",
    ]

    buf = io.BytesIO()
    buf.write(b"%PDF-1.4\n")
    offsets = [0]
    for obj in objects:
        offsets.append(buf.tell())
        buf.write(obj)
    xref_pos = buf.tell()
    buf.write(f"xref\n0 {len(objects) + 1}\n".encode("ascii"))
    buf.write(b"0000000000 65535 f \n")
    for off in offsets[1:]:
        buf.write(f"{off:010d} 00000 n \n".encode("ascii"))
    buf.write(
        f"trailer\n<< /Size {len(objects) + 1} /Root 1 0 R >>\nstartxref\n{xref_pos}\n%%EOF\n".encode("ascii")
    )
    return buf.getvalue()


def make_sample_docx(paragraphs: list[str]) -> bytes:
    """Build a minimal valid DOCX zip package containing word/document.xml."""
    p_xml = "".join(
        f"<w:p><w:r><w:t>{p.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')}</w:t></w:r></w:p>"
        for p in paragraphs
    )
    doc_xml = (
        '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
        '<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">'
        f"<w:body>{p_xml}</w:body></w:document>"
    ).encode("utf-8")

    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w", compression=zipfile.ZIP_DEFLATED) as zf:
        zf.writestr("[Content_Types].xml", "<Types/>")
        zf.writestr("word/document.xml", doc_xml)
    return buf.getvalue()


@dataclass
class UpstreamRecorder:
    search_requests: list[str] = field(default_factory=list)
    pro_requests: list[dict[str, str]] = field(default_factory=list)
    rec_applications_posted: list[dict[str, Any]] = field(default_factory=list)
    llm_requests: list[dict[str, Any]] = field(default_factory=list)
    custom_llm_responses: list[dict[str, Any]] = field(default_factory=list)


def build_mock_transport(recorder: UpstreamRecorder) -> httpx.MockTransport:
    sample_cv_bytes = make_sample_pdf(
        "Nguyen Van A\n"
        "Email: candidate.a@aresa.tech\n"
        "Summary: Backend Engineer with 3 years experience in Python FastAPI PostgreSQL Docker\n"
        "Skills: Python, FastAPI, PostgreSQL, Docker, Redis, Git, REST API\n"
        "Experience:\n"
        "- Built REST API microservices with Python FastAPI and PostgreSQL, reduced latency by 35% for 50k users (2022 - Present)\n"
        "Education:\n"
        "BSc Computer Science, University of Technology (2018 - 2022)"
    )

    jobs_catalog = [
        {
            "id": SAMPLE_JOB_ID,
            "title": "Senior Python Backend Engineer",
            "company": "Aresa Labs",
            "location": "Ha Noi",
            "salary": "30M - 45M",
            "mode": "Hybrid",
            "level": "Senior",
            "skills": ["Python", "FastAPI", "PostgreSQL", "Docker", "Kubernetes"],
            "description": "Design scalable microservices in Python FastAPI and PostgreSQL deployed on Kubernetes.",
            "demo": False,
        },
        {
            "id": "j2",
            "title": "Frontend React Developer",
            "company": "Pixel Studio",
            "location": "Da Nang",
            "salary": "20M - 30M",
            "mode": "Remote",
            "level": "Middle",
            "skills": ["React", "TypeScript", "Next.js", "CSS"],
            "description": "Build modern web UI with React, TypeScript, and Next.js.",
            "demo": True,
        },
    ]

    def handler(request: httpx.Request) -> httpx.Response:
        url = str(request.url)
        path = request.url.path
        host = request.url.host

        # Mock OpenAI-compatible LLM endpoint when tests configure LLM_BASE_URL
        if host == "mock-llm.local" and path.endswith("/chat/completions"):
            body = json.loads(request.content.decode("utf-8"))
            recorder.llm_requests.append(body)
            if recorder.custom_llm_responses:
                return httpx.Response(200, json=recorder.custom_llm_responses.pop(0))
            return httpx.Response(
                200,
                json={"choices": [{"message": {"role": "assistant", "content": "Phản hồi từ LLM."}}]},
            )

        # Mock job-search-service (SEARCH)
        if host == "search.local":
            if path == "/api/v1/health/ready":
                return httpx.Response(200, json={"status": "UP", "service": "job-search-service"})
            if path == "/api/v1/jobs":
                recorder.search_requests.append(url)
                q = (request.url.params.get("q") or "").lower()
                loc = (request.url.params.get("location") or "").lower()
                mode = (request.url.params.get("mode") or "").lower()
                filtered = []
                for job in jobs_catalog:
                    haystack = f"{job['title']} {' '.join(job['skills'])} {job['description']}".lower()
                    if q and not any(term in haystack for term in q.split()):
                        continue
                    if loc and loc not in job["location"].lower():
                        continue
                    if mode and mode != job["mode"].lower():
                        continue
                    filtered.append(job)
                return httpx.Response(
                    200,
                    json={
                        "query": request.url.params.get("q") or "",
                        "items": filtered,
                        "total": len(filtered),
                        "page": 0,
                        "size": 10,
                        "totalPages": 1 if filtered else 0,
                        "nextCursor": None,
                        "searchMode": "hybrid",
                        "totalRelation": "candidate_window",
                    },
                )
            if path.startswith("/api/v1/jobs/"):
                jid = path.rsplit("/", 1)[-1]
                for job in jobs_catalog:
                    if job["id"] == jid:
                        return httpx.Response(200, json=job)
                return httpx.Response(404, json={"detail": "Not found"})

        # Mock pro-service (PRO)
        if host == "pro.local":
            x_account = request.headers.get("X-Account-Id", "")
            recorder.pro_requests.append({"path": path, "x_account_id": x_account})
            auth = request.headers.get("Authorization", "")
            if not auth.startswith("Bearer "):
                return httpx.Response(401, json={"message": "Unauthorized"})
            claims = jwt.decode(auth.split(" ", 1)[1], TEST_SECRET_RAW, algorithms=["HS256"], options={"verify_aud": False})
            if x_account and x_account.lower() != claims["sub"].lower():
                return httpx.Response(403, json={"message": "X-Account-Id mismatch"})

            if path == "/api/v1/me/profile":
                return httpx.Response(
                    200,
                    json={
                        "code": "SUCCESS",
                        "message": "OK",
                        "data": {
                            "accountId": claims["sub"],
                            "displayName": claims.get("name", "Nguyen Van A"),
                            "headline": "Backend Engineer | Python, FastAPI, PostgreSQL",
                            "location": "Ha Noi",
                            "contactEmail": claims.get("email", ""),
                            "avatarFileId": "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb",
                            "visibility": {"contactEmail": "CONNECTIONS"},
                        },
                    },
                )
            if path == "/api/v1/me/experiences":
                return httpx.Response(
                    200,
                    json={
                        "code": "SUCCESS",
                        "data": [
                            {
                                "id": "e1",
                                "title": "Python Backend Developer",
                                "companyText": "TechCorp VN",
                                "startDate": "2022-03-01",
                                "current": True,
                                "description": "Developed FastAPI microservices and PostgreSQL databases with Docker.",
                            }
                        ],
                    },
                )
            if path == "/api/v1/me/skills":
                return httpx.Response(
                    200,
                    json={
                        "code": "SUCCESS",
                        "data": [
                            {"id": "s1", "name": "Python"},
                            {"id": "s2", "name": "FastAPI"},
                            {"id": "s3", "name": "PostgreSQL"},
                            {"id": "s4", "name": "Docker"},
                            {"id": "s5", "name": "GraphQL"},
                        ],
                    },
                )
            if path == "/api/v1/me/education":
                return httpx.Response(
                    200,
                    json={
                        "code": "SUCCESS",
                        "data": [
                            {
                                "id": "ed1",
                                "schoolText": "Hanoi University of Science and Technology",
                                "degree": "Bachelor",
                                "major": "Computer Science",
                                "startYear": 2018,
                                "endYear": 2022,
                            }
                        ],
                    },
                )
            if path in ("/api/v1/me/certificates", "/api/v1/me/featured"):
                return httpx.Response(200, json={"code": "SUCCESS", "data": []})

        # Mock rec-service (REC)
        if host == "rec.local":
            if path == "/api/v1/me/cvs":
                return httpx.Response(
                    200,
                    json=[
                        {
                            "cvFileId": SAMPLE_CV_ID,
                            "cvFileVersion": "v1",
                            "cvFileName": "NguyenVanA_Python_CV.pdf",
                            "cvMimeType": "application/pdf",
                            "cvSizeBytes": len(sample_cv_bytes),
                            "createdAt": "2026-12-01T10:00:00Z",
                        }
                    ],
                )
            if path == f"/api/v1/me/cvs/{SAMPLE_CV_ID}/content":
                return httpx.Response(
                    200,
                    content=sample_cv_bytes,
                    headers={
                        "Content-Type": "application/octet-stream",
                        "Content-Disposition": 'attachment; filename="NguyenVanA_Python_CV.pdf"',
                    },
                )
            if path == f"/api/v1/jobs/{SAMPLE_JOB_ID}":
                return httpx.Response(
                    200,
                    json={
                        "jobId": SAMPLE_JOB_ID,
                        "companyId": "cccccccc-cccc-cccc-cccc-cccccccccccc",
                        "companyName": "Aresa Labs",
                        "title": "Senior Python Backend Engineer",
                        "description": "Design scalable microservices in Python FastAPI and PostgreSQL.",
                        "requirements": "3+ years Python, FastAPI, PostgreSQL, Docker, Kubernetes, CI/CD.",
                        "location": "Ha Noi",
                        "employmentType": "FULL_TIME",
                        "workMode": "Hybrid",
                        "skills": ["Python", "FastAPI", "PostgreSQL", "Docker", "Kubernetes"],
                        "status": "PUBLISHED",
                    },
                )
            if path == f"/api/v1/jobs/{SAMPLE_JOB_ID}/applications" and request.method == "POST":
                body = json.loads(request.content.decode("utf-8"))
                recorder.rec_applications_posted.append(
                    {
                        "url": url,
                        "idempotency_key": request.headers.get("Idempotency-Key"),
                        "authorization": request.headers.get("Authorization"),
                        "body": body,
                    }
                )
                return httpx.Response(
                    200,
                    json={
                        "id": "dddddddd-dddd-dddd-dddd-dddddddddddd",
                        "jobId": SAMPLE_JOB_ID,
                        "status": "SUBMITTED",
                        "cvFileId": body.get("cvFileId"),
                    },
                )
            if path.startswith("/api/v1/jobs/"):
                return httpx.Response(404, json={"detail": "Not found"})

        return httpx.Response(404, json={"detail": f"Mock route not found: {url}"})

    return httpx.MockTransport(handler)


@pytest.fixture
def test_settings(tmp_path: Path) -> Settings:
    db_path = (tmp_path / "ai_test.db").as_posix()
    return Settings(
        jwt_issuer_uri=TEST_ISSUER,
        jwt_audience=TEST_AUDIENCE,
        jwt_hmac_secret_base64=TEST_SECRET_B64,
        job_search_api_url="http://search.local",
        pro_api_url="http://pro.local",
        rec_api_url="http://rec.local",
        db_url=f"sqlite:///{db_path}",
        harness_max_steps=6,
        harness_max_context_tokens=6000,
        harness_compress_threshold_tokens=4000,
        harness_recent_turns=4,
    )


@pytest.fixture
def test_app_env(test_settings: Settings):
    recorder = UpstreamRecorder()
    transport = build_mock_transport(recorder)
    async_client = httpx.AsyncClient(transport=transport)
    app = create_app(test_settings, http_client=async_client)
    with TestClient(app) as client:
        yield client, recorder, test_settings
