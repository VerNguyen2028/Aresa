"""Tests for Execution Loop (Reason -> Act -> Observe), max_steps cap, and HITL Approval flow."""

from __future__ import annotations

from pathlib import Path

import httpx
from fastapi.testclient import TestClient

from app.config import Settings
from app.main import create_app
from tests.conftest import (
    CANDIDATE_A_ID,
    CANDIDATE_B_ID,
    SAMPLE_CV_ID,
    SAMPLE_JOB_ID,
    TEST_AUDIENCE,
    TEST_ISSUER,
    TEST_SECRET_B64,
    UpstreamRecorder,
    build_mock_transport,
    mint_jwt,
)


def test_execution_loop_records_reason_act_observe_traces(test_app_env):
    client, _, _ = test_app_env
    token = mint_jwt(sub=CANDIDATE_A_ID)

    resp = client.post(
        "/api/v1/ai/agent/chat",
        headers={"Authorization": f"Bearer {token}"},
        json={
            "prompt": "Đánh giá CV, hồ sơ cá nhân và tìm việc Python phù hợp giúp tôi",
            "cvText": "Nguyen Van A\nSkills: Python, FastAPI, PostgreSQL, Docker\nExperience: Built FastAPI APIs, reduced latency 30% (2022 - Present)",
        },
    )
    assert resp.status_code == 200
    body = resp.json()
    assert body["status"] == "COMPLETED"
    phases = [t["phase"] for t in body["traces"]]
    assert "REASON" in phases
    assert "ACT" in phases
    assert "OBSERVE" in phases
    assert phases[-1] == "TERMINATE"
    tools_used = {t["tool_name"] for t in body["traces"] if t["tool_name"]}
    assert {"evaluate_cv", "evaluate_profile", "search_jobs"}.issubset(tools_used)


def test_execution_loop_stops_at_max_steps_with_mock_llm(tmp_path: Path):
    recorder = UpstreamRecorder()
    # Queue more tool calls than max_steps=2 to prove hard loop bound enforcement
    for _ in range(4):
        recorder.custom_llm_responses.append(
            {
                "choices": [
                    {
                        "message": {
                            "role": "assistant",
                            "content": "Đang tìm thêm việc.",
                            "tool_calls": [
                                {
                                    "id": "call_1",
                                    "type": "function",
                                    "function": {"name": "search_jobs", "arguments": '{"q": "Python"}'},
                                }
                            ],
                        }
                    }
                ]
            }
        )
    cfg = Settings(
        jwt_issuer_uri=TEST_ISSUER,
        jwt_audience=TEST_AUDIENCE,
        jwt_hmac_secret_base64=TEST_SECRET_B64,
        job_search_api_url="http://search.local",
        pro_api_url="http://pro.local",
        rec_api_url="http://rec.local",
        llm_base_url="http://mock-llm.local/v1",
        llm_api_key="test-key",
        db_url=f"sqlite:///{(tmp_path / 'loop_cap.db').as_posix()}",
        harness_max_steps=2,
    )
    app = create_app(cfg, http_client=httpx.AsyncClient(transport=build_mock_transport(recorder)))
    with TestClient(app) as client:
        token = mint_jwt(sub=CANDIDATE_A_ID)
        resp = client.post(
            "/api/v1/ai/agent/chat",
            headers={"Authorization": f"Bearer {token}"},
            json={"prompt": "Tìm việc Python", "maxSteps": 2},
        )
    assert resp.status_code == 200
    data = resp.json()
    assert data["status"] == "MAX_STEPS_REACHED"
    assert len(recorder.llm_requests) == 2


def test_hitl_pauses_apply_to_job_and_executes_only_after_owner_approval(test_app_env):
    client, recorder, _ = test_app_env
    token_a = mint_jwt(sub=CANDIDATE_A_ID)
    token_b = mint_jwt(sub=CANDIDATE_B_ID, email="b@aresa.tech", name="Candidate B")

    # 1. Candidate asks agent to apply -> MUST pause and NOT post to REC yet
    chat_resp = client.post(
        "/api/v1/ai/agent/chat",
        headers={"Authorization": f"Bearer {token_a}"},
        json={
            "prompt": f"Hãy nộp hồ sơ ứng tuyển vào công việc {SAMPLE_JOB_ID} bằng CV đã lưu của tôi",
            "cvFileId": SAMPLE_CV_ID,
        },
    )
    assert chat_resp.status_code == 200
    body = chat_resp.json()
    assert body["status"] == "PENDING_APPROVAL"
    approval = body["pendingApproval"]
    assert approval is not None
    assert approval["tool_name"] == "apply_to_job"
    assert approval["status"] == "PENDING"
    assert len(recorder.rec_applications_posted) == 0

    approval_id = approval["approval_id"]

    # 2. Another candidate cannot approve or reject Candidate A's request -> 403
    forbidden_resp = client.post(
        f"/api/v1/ai/approvals/{approval_id}/decide",
        headers={"Authorization": f"Bearer {token_b}"},
        json={"decision": "APPROVE"},
    )
    assert forbidden_resp.status_code == 403
    assert len(recorder.rec_applications_posted) == 0

    # 3. Candidate A approves -> REC POST /jobs/{jobId}/applications is called with Idempotency-Key
    approve_resp = client.post(
        f"/api/v1/ai/approvals/{approval_id}/decide",
        headers={"Authorization": f"Bearer {token_a}"},
        json={"decision": "APPROVE", "note": "Xác nhận nộp đơn"},
    )
    assert approve_resp.status_code == 200
    approved = approve_resp.json()
    assert approved["status"] == "APPROVED"
    assert len(recorder.rec_applications_posted) == 1
    posted = recorder.rec_applications_posted[0]
    assert posted["idempotency_key"] == approval["idempotency_key"]
    assert posted["body"]["cvFileId"] == SAMPLE_CV_ID
    assert "applicationDetails" in posted["body"]["answers"]

    # Re-deciding an already approved item returns 409
    repeat_resp = client.post(
        f"/api/v1/ai/approvals/{approval_id}/decide",
        headers={"Authorization": f"Bearer {token_a}"},
        json={"decision": "APPROVE"},
    )
    assert repeat_resp.status_code == 409


def test_hitl_reject_never_calls_rec_service(test_app_env):
    client, recorder, _ = test_app_env
    token_a = mint_jwt(sub=CANDIDATE_A_ID)

    chat_resp = client.post(
        "/api/v1/ai/agent/chat",
        headers={"Authorization": f"Bearer {token_a}"},
        json={"prompt": f"Nộp đơn ứng tuyển job {SAMPLE_JOB_ID}"},
    )
    assert chat_resp.status_code == 200
    approval_id = chat_resp.json()["pendingApproval"]["approval_id"]

    reject_resp = client.post(
        f"/api/v1/ai/approvals/{approval_id}/decide",
        headers={"Authorization": f"Bearer {token_a}"},
        json={"decision": "REJECT", "note": "Để tôi sửa CV thêm đã"},
    )
    assert reject_resp.status_code == 200
    assert reject_resp.json()["status"] == "REJECTED"
    assert len(recorder.rec_applications_posted) == 0
