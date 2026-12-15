"""End-to-end API tests for health, CV evaluation, profile evaluation, CV-JD match, and SEARCH integration."""

from __future__ import annotations

from tests.conftest import (
    CANDIDATE_A_ID,
    SAMPLE_CV_ID,
    SAMPLE_JOB_ID,
    make_sample_docx,
    make_sample_pdf,
    mint_jwt,
)


def test_health_endpoints_are_public(test_app_env):
    client, _, _ = test_app_env

    h = client.get("/api/v1/health")
    assert h.status_code == 200
    assert h.json()["status"] == "UP"

    r = client.get("/api/v1/health/ready")
    assert r.status_code == 200
    assert r.json()["status"] == "UP"
    assert r.json()["searchServiceReachable"] is True


def test_evaluate_cv_from_rec_and_upload(test_app_env):
    client, _, _ = test_app_env
    token = mint_jwt(sub=CANDIDATE_A_ID)

    # Evaluate saved CV from rec-service (PDF extracted inside sandbox)
    rec_eval = client.post(
        "/api/v1/ai/cv/evaluate",
        headers={"Authorization": f"Bearer {token}"},
        json={"cvFileId": SAMPLE_CV_ID, "targetRole": "Python Backend Engineer"},
    )
    assert rec_eval.status_code == 200
    data = rec_eval.json()
    assert data["source"] == "rec_cv"
    assert data["cvFileId"] == SAMPLE_CV_ID
    assert data["evaluation"]["overall_score"] >= 60
    assert "Python" in data["evaluation"]["detected_skills"]
    assert "FastAPI" in data["evaluation"]["detected_skills"]

    # Upload DOCX CV directly
    docx_bytes = make_sample_docx(
        [
            "Pham Thi D",
            "Email: d@aresa.tech",
            "Summary: Senior Python Backend Developer",
            "Skills: Python, FastAPI, PostgreSQL, Docker, Kubernetes, Redis",
            "Experience: Built API serving 100000 users, reduced latency by 45% (2020 - Present)",
            "Education: BSc Software Engineering",
        ]
    )
    up_resp = client.post(
        "/api/v1/ai/cv/evaluate-upload",
        headers={"Authorization": f"Bearer {token}"},
        files={"file": ("my_cv.docx", docx_bytes, "application/vnd.openxmlformats-officedocument.wordprocessingml.document")},
        data={"targetRole": "Backend Engineer"},
    )
    assert up_resp.status_code == 200
    assert up_resp.json()["source"] == "uploaded_file"
    assert "Kubernetes" in up_resp.json()["evaluation"]["detected_skills"]

    # Reject non-PDF/DOCX upload
    bad_up = client.post(
        "/api/v1/ai/cv/evaluate-upload",
        headers={"Authorization": f"Bearer {token}"},
        files={"file": ("script.sh", b"#!/bin/bash\nrm -rf /", "text/plain")},
    )
    assert bad_up.status_code == 400


def test_evaluate_profile_integrates_pro_service(test_app_env):
    client, recorder, _ = test_app_env
    token = mint_jwt(sub=CANDIDATE_A_ID)

    resp = client.post(
        "/api/v1/ai/profile/evaluate",
        headers={"Authorization": f"Bearer {token}"},
        json={"targetRole": "Python Backend Engineer"},
    )
    assert resp.status_code == 200
    body = resp.json()
    assert body["source"] == "pro_service"
    assert body["profileAccountId"] == CANDIDATE_A_ID
    assert body["evaluation"]["completeness_score"] >= 50
    # Verify X-Account-Id sent to pro-service matches authenticated user
    assert recorder.pro_requests
    assert all(req["x_account_id"] == CANDIDATE_A_ID for req in recorder.pro_requests)


def test_cv_job_match_computes_similarity_and_skill_gaps(test_app_env):
    client, _, _ = test_app_env
    token = mint_jwt(sub=CANDIDATE_A_ID)

    resp = client.post(
        "/api/v1/ai/cv/match",
        headers={"Authorization": f"Bearer {token}"},
        json={
            "cvText": "Backend Developer with 3 years experience in Python, FastAPI, PostgreSQL, Docker, REST API.",
            "jobId": SAMPLE_JOB_ID,
        },
    )
    assert resp.status_code == 200
    match = resp.json()["match"]
    assert match["job_id"] == SAMPLE_JOB_ID
    assert match["similarity_score"] >= 60
    assert {"Python", "FastAPI", "PostgreSQL", "Docker"}.issubset(set(match["matched_skills"]))
    assert "Kubernetes" in match["missing_skills"]


def test_smart_job_search_combines_search_service_and_personalization(test_app_env):
    client, recorder, _ = test_app_env
    token = mint_jwt(sub=CANDIDATE_A_ID)

    resp = client.post(
        "/api/v1/ai/jobs/search",
        headers={"Authorization": f"Bearer {token}"},
        json={
            "prompt": "Tìm việc Python Hybrid ở Hà Nội",
            "cvText": "Senior Python Backend Engineer with 4 years experience building scalable microservices using FastAPI, PostgreSQL, Docker, Kubernetes",
            "size": 10,
        },
    )
    assert resp.status_code == 200
    body = resp.json()
    assert len(recorder.search_requests) == 1
    assert body["personalized"] is True
    assert body["appliedFilters"]["location"] == "Ha Noi"
    assert body["appliedFilters"]["mode"] == "Hybrid"
    assert len(body["items"]) == 1
    top_item = body["items"][0]
    assert top_item["job"]["id"] == SAMPLE_JOB_ID
    assert top_item["matchScore"] >= 75
    assert top_item["fitLevel"] == "HIGH"
