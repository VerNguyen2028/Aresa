"""Tests for Context & Memory compression, Session tenant isolation, and RAG retrieval."""

from __future__ import annotations

from pathlib import Path

from app.config import Settings
from app.harness.context_memory import (
    CandidateRagRetriever,
    ContextMemoryManager,
    SessionRepository,
    create_db_engine,
)
from tests.conftest import CANDIDATE_A_ID, CANDIDATE_B_ID, TEST_AUDIENCE, TEST_ISSUER, TEST_SECRET_B64, mint_jwt


def test_context_memory_compresses_long_history(tmp_path: Path):
    cfg = Settings(
        jwt_issuer_uri=TEST_ISSUER,
        jwt_audience=TEST_AUDIENCE,
        jwt_hmac_secret_base64=TEST_SECRET_B64,
        db_url=f"sqlite:///{(tmp_path / 'mem.db').as_posix()}",
        harness_max_context_tokens=600,
        harness_compress_threshold_tokens=300,
        harness_recent_turns=2,
        harness_rag_top_k=2,
    )
    repo = SessionRepository(create_db_engine(cfg))
    rag = CandidateRagRetriever()
    mem = ContextMemoryManager(cfg, repo, rag)

    sess, _ = repo.get_or_create_session(CANDIDATE_A_ID, title="Long Session")
    for i in range(8):
        repo.add_message(sess.id, "user", f"Lượt hỏi {i}: Tôi cần phân tích kinh nghiệm Python FastAPI Microservices " * 6)
        repo.add_message(sess.id, "assistant", f"Trả lời {i}: Bạn nên bổ sung số liệu p95 và Docker Kubernetes " * 6)

    messages, rag_hits, stats = mem.build_context(
        session=sess,
        user_query="Tối ưu CV Python FastAPI",
        extra_documents=[("cv", "Kinh nghiệm Python FastAPI 3 năm. " * 40)],
    )

    assert stats.compressed is True
    assert stats.estimated_prompt_tokens <= cfg.harness_max_context_tokens
    assert stats.rag_chunks_used <= cfg.harness_rag_top_k
    assert any("[Tóm tắt lịch sử phiên trước]" in m["content"] for m in messages)

    active_only = repo.list_messages(sess.id, include_compressed=False)
    all_msgs = repo.list_messages(sess.id, include_compressed=True)
    assert len(active_only) == 2
    assert len(all_msgs) == 16
    assert 1 <= len(rag_hits) <= cfg.harness_rag_top_k


def test_rag_retriever_selects_most_relevant_chunks():
    rag = CandidateRagRetriever(chunk_size=180, overlap=30)
    long_cv = (
        "Giới thiệu bản thân: Tốt nghiệp đại học công nghệ thông tin, tham gia câu lạc bộ thể thao và tình nguyện. "
        "Kinh nghiệm 1: Thiết kế giao diện CSS và Photoshop cho website tin tức nội bộ công ty thương mại. "
        "Kinh nghiệm 2: Xây dựng hệ thống microservice bằng Python FastAPI PostgreSQL Redis Docker và Kubernetes trên Azure AKS, giảm 40% độ trễ API. "
        "Sở thích cá nhân: Đọc sách lịch sử, chạy bộ buổi sáng và nhiếp ảnh phong cảnh."
    )
    hits = rag.retrieve(
        query="Python FastAPI Kubernetes",
        documents=[("candidate_cv", long_cv)],
        top_k=2,
    )
    assert len(hits) == 2
    assert any("FastAPI" in h["text"] and "Kubernetes" in h["text"] for h in hits)


def test_session_isolation_between_candidates(test_app_env):
    client, _, _ = test_app_env
    token_a = mint_jwt(sub=CANDIDATE_A_ID)
    token_b = mint_jwt(sub=CANDIDATE_B_ID, email="candidate.b@aresa.tech", name="Candidate B")

    create_resp = client.post(
        "/api/v1/ai/agent/chat",
        headers={"Authorization": f"Bearer {token_a}"},
        json={"prompt": "Hãy đánh giá hồ sơ cá nhân của tôi"},
    )
    assert create_resp.status_code == 200
    session_id = create_resp.json()["sessionId"]

    # Candidate A can read their session
    get_a = client.get(f"/api/v1/ai/sessions/{session_id}", headers={"Authorization": f"Bearer {token_a}"})
    assert get_a.status_code == 200

    # Candidate B gets 403 when attempting to read, chat into, or delete Candidate A's session
    get_b = client.get(f"/api/v1/ai/sessions/{session_id}", headers={"Authorization": f"Bearer {token_b}"})
    assert get_b.status_code == 403

    chat_b = client.post(
        "/api/v1/ai/agent/chat",
        headers={"Authorization": f"Bearer {token_b}"},
        json={"prompt": "Tiếp tục phiên này", "sessionId": session_id},
    )
    assert chat_b.status_code == 403

    del_b = client.delete(f"/api/v1/ai/sessions/{session_id}", headers={"Authorization": f"Bearer {token_b}"})
    assert del_b.status_code == 403
