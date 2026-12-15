"""Context window management, conversation compression, session persistence, and candidate RAG retrieval."""

from __future__ import annotations

import json
import uuid
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

from sqlalchemy import Boolean, DateTime, ForeignKey, Integer, String, Text, create_engine, select
from sqlalchemy.engine import Engine
from sqlalchemy.orm import DeclarativeBase, Mapped, Session, mapped_column, sessionmaker

from app.config import Settings
from app.domain.models import ContextStats
from app.domain.text_analysis import compute_bm25_overlap, compute_tfidf_cosine

ARESA_CAREER_GUIDE_CHUNKS: tuple[tuple[str, str], ...] = (
    (
        "aresa_cv_rubric",
        "Tiêu chuẩn đánh giá CV trên Aresa: (1) Cấu trúc 5 phần rõ ràng (Thông tin liên hệ, Tóm tắt mục tiêu, Kinh nghiệm, Kỹ năng, Học vấn); "
        "(2) Lượng hóa tác động bằng số liệu (%, thời gian p95, quy mô người dùng, KPI); "
        "(3) Từ khóa kỹ thuật chuẩn hóa theo chuẩn ATS, đặt kỹ năng cốt lõi trước phần mô tả chi tiết.",
    ),
    (
        "aresa_profile_rubric",
        "Tiêu chuẩn Hồ sơ PRO đạt mức All-Star: có displayName, headline rõ vị trí mục tiêu, location, contactEmail, "
        "ít nhất 1-2 kinh nghiệm có mô tả >= 40 ký tự, 5-12 kỹ năng khớp với kinh nghiệm thực tế, học vấn và mục Featured.",
    ),
    (
        "aresa_apply_policy",
        "Chính sách ứng tuyển Aresa REC: ứng tuyển công việc cần Idempotency-Key UUID và xác nhận rõ ràng của ứng viên. "
        "Trợ lý AI bắt buộc tạm dừng chờ phê duyệt Human-in-the-loop trước khi gửi hồ sơ ứng tuyển.",
    ),
)


def utc_now() -> datetime:
    return datetime.now(timezone.utc)


def ensure_aware(dt: datetime | None) -> datetime | None:
    if dt is None:
        return None
    if dt.tzinfo is None:
        return dt.replace(tzinfo=timezone.utc)
    return dt


def estimate_tokens(text: str) -> int:
    if not text:
        return 0
    return max(1, len(text) // 4)


class Base(DeclarativeBase):
    pass


class AiSessionRow(Base):
    __tablename__ = "ai_sessions"

    id: Mapped[str] = mapped_column(String(36), primary_key=True)
    owner_user_id: Mapped[str] = mapped_column(String(36), index=True, nullable=False)
    title: Mapped[str] = mapped_column(String(200), default="Phiên trợ lý ứng viên")
    compressed_summary: Mapped[str] = mapped_column(Text, default="")
    facts_json: Mapped[str] = mapped_column(Text, default="{}")
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=utc_now)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=utc_now)


class AiMessageRow(Base):
    __tablename__ = "ai_messages"

    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=True)
    session_id: Mapped[str] = mapped_column(
        String(36),
        ForeignKey("ai_sessions.id", ondelete="CASCADE"),
        index=True,
        nullable=False,
    )
    role: Mapped[str] = mapped_column(String(24), nullable=False)
    content: Mapped[str] = mapped_column(Text, nullable=False)
    step_traces_json: Mapped[str] = mapped_column(Text, default="[]")
    token_estimate: Mapped[int] = mapped_column(Integer, default=0)
    is_compressed: Mapped[bool] = mapped_column(Boolean, default=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=utc_now)


class AiPendingApprovalRow(Base):
    __tablename__ = "ai_pending_approvals"

    id: Mapped[str] = mapped_column(String(36), primary_key=True)
    session_id: Mapped[str] = mapped_column(
        String(36),
        ForeignKey("ai_sessions.id", ondelete="CASCADE"),
        index=True,
        nullable=False,
    )
    owner_user_id: Mapped[str] = mapped_column(String(36), index=True, nullable=False)
    tool_name: Mapped[str] = mapped_column(String(64), nullable=False)
    action_summary: Mapped[str] = mapped_column(Text, nullable=False)
    payload_json: Mapped[str] = mapped_column(Text, nullable=False)
    idempotency_key: Mapped[str] = mapped_column(String(36), nullable=False)
    status: Mapped[str] = mapped_column(String(24), default="PENDING", index=True)
    decision_note: Mapped[str | None] = mapped_column(Text, nullable=True)
    result_json: Mapped[str | None] = mapped_column(Text, nullable=True)
    expires_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=utc_now)
    decided_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)


def create_db_engine(settings: Settings) -> Engine:
    url = settings.sqlalchemy_database_url
    connect_args: dict[str, Any] = {}
    if url.startswith("sqlite:///"):
        db_file = url.removeprefix("sqlite:///")
        if db_file and db_file != ":memory:":
            Path(db_file).parent.mkdir(parents=True, exist_ok=True)
        connect_args["check_same_thread"] = False
    engine = create_engine(url, connect_args=connect_args, pool_pre_ping=True)
    Base.metadata.create_all(engine)
    return engine


class CandidateRagRetriever:
    """Chunking + BM25/TF-IDF retriever preventing long CVs/JDs from overflowing LLM context windows."""

    def __init__(self, chunk_size: int = 600, overlap: int = 100):
        self.chunk_size = chunk_size
        self.overlap = overlap

    def chunk_text(self, source: str, text: str) -> list[dict[str, str]]:
        cleaned = " ".join(text.split())
        if not cleaned:
            return []
        if len(cleaned) <= self.chunk_size:
            return [{"source": source, "text": cleaned}]

        chunks: list[dict[str, str]] = []
        step = max(100, self.chunk_size - self.overlap)
        start = 0
        idx = 1
        while start < len(cleaned):
            segment = cleaned[start : start + self.chunk_size].strip()
            if segment:
                chunks.append({"source": f"{source}#chunk{idx}", "text": segment})
                idx += 1
            if start + self.chunk_size >= len(cleaned):
                break
            start += step
        return chunks

    def retrieve(
        self,
        query: str,
        documents: list[tuple[str, str]] | None = None,
        top_k: int = 4,
    ) -> list[dict[str, Any]]:
        pool: list[dict[str, str]] = []
        for src, content in ARESA_CAREER_GUIDE_CHUNKS:
            pool.extend(self.chunk_text(src, content))
        for src, content in documents or []:
            if content and content.strip():
                pool.extend(self.chunk_text(src, content))

        scored: list[dict[str, Any]] = []
        for item in pool:
            bm25 = compute_bm25_overlap(query, item["text"])
            tfidf = compute_tfidf_cosine(query, item["text"])
            score = round(bm25 * 0.65 + tfidf * 0.35, 4)
            scored.append({**item, "score": score})

        scored.sort(key=lambda row: row["score"], reverse=True)
        return scored[: max(1, top_k)]


class SessionRepository:
    """Persistence layer for candidate sessions, messages, and HITL approvals with strict owner isolation."""

    def __init__(self, engine: Engine):
        self.engine = engine
        self.SessionLocal = sessionmaker(bind=engine, expire_on_commit=False)

    def db_ping(self) -> bool:
        try:
            with self.engine.connect() as conn:
                conn.exec_driver_sql("SELECT 1")
            return True
        except Exception:
            return False

    def get_or_create_session(self, owner_user_id: str, session_id: str | None = None, title: str = "") -> tuple[AiSessionRow, bool]:
        """Return (session_row, owned). Raises PermissionError if session belongs to another user."""
        with self.SessionLocal() as db:
            if session_id:
                row = db.get(AiSessionRow, session_id)
                if row is not None:
                    if row.owner_user_id.lower() != owner_user_id.lower():
                        raise PermissionError("Bạn không có quyền truy cập phiên hội thoại của người dùng khác.")
                    return row, False
                new_id = session_id
            else:
                new_id = str(uuid.uuid4())

            row = AiSessionRow(
                id=new_id,
                owner_user_id=owner_user_id.lower(),
                title=(title[:180] if title else "Phiên trợ lý ứng viên"),
                compressed_summary="",
                facts_json="{}",
            )
            db.add(row)
            db.commit()
            db.refresh(row)
            return row, True

    def get_session(self, owner_user_id: str, session_id: str, *, is_admin: bool = False) -> AiSessionRow | None:
        with self.SessionLocal() as db:
            row = db.get(AiSessionRow, session_id)
            if row is None:
                return None
            if not is_admin and row.owner_user_id.lower() != owner_user_id.lower():
                raise PermissionError("Bạn không có quyền truy cập phiên hội thoại của người dùng khác.")
            return row

    def list_sessions(self, owner_user_id: str) -> list[AiSessionRow]:
        with self.SessionLocal() as db:
            stmt = (
                select(AiSessionRow)
                .where(AiSessionRow.owner_user_id == owner_user_id.lower())
                .order_by(AiSessionRow.updated_at.desc())
                .limit(50)
            )
            return list(db.scalars(stmt).all())

    def delete_session(self, owner_user_id: str, session_id: str, *, is_admin: bool = False) -> bool:
        with self.SessionLocal() as db:
            row = db.get(AiSessionRow, session_id)
            if row is None:
                return False
            if not is_admin and row.owner_user_id.lower() != owner_user_id.lower():
                raise PermissionError("Bạn không có quyền xóa phiên hội thoại của người dùng khác.")
            db.delete(row)
            db.commit()
            return True

    def add_message(
        self,
        session_id: str,
        role: str,
        content: str,
        step_traces: list[dict[str, Any]] | None = None,
    ) -> AiMessageRow:
        with self.SessionLocal() as db:
            msg = AiMessageRow(
                session_id=session_id,
                role=role,
                content=content,
                step_traces_json=json.dumps(step_traces or [], ensure_ascii=False),
                token_estimate=estimate_tokens(content),
                is_compressed=False,
            )
            db.add(msg)
            sess = db.get(AiSessionRow, session_id)
            if sess is not None:
                sess.updated_at = utc_now()
            db.commit()
            db.refresh(msg)
            return msg

    def list_messages(self, session_id: str, *, include_compressed: bool = True) -> list[AiMessageRow]:
        with self.SessionLocal() as db:
            stmt = select(AiMessageRow).where(AiMessageRow.session_id == session_id)
            if not include_compressed:
                stmt = stmt.where(AiMessageRow.is_compressed.is_(False))
            stmt = stmt.order_by(AiMessageRow.id.asc())
            return list(db.scalars(stmt).all())

    def update_facts(self, session_id: str, updates: dict[str, Any]) -> dict[str, Any]:
        with self.SessionLocal() as db:
            sess = db.get(AiSessionRow, session_id)
            if sess is None:
                return {}
            try:
                facts = json.loads(sess.facts_json or "{}")
            except json.JSONDecodeError:
                facts = {}
            for k, v in updates.items():
                if v is not None:
                    facts[k] = v
            sess.facts_json = json.dumps(facts, ensure_ascii=False)
            sess.updated_at = utc_now()
            db.commit()
            return facts

    def compress_messages(self, session_id: str, keep_recent: int, summary_appender: Any) -> bool:
        with self.SessionLocal() as db:
            sess = db.get(AiSessionRow, session_id)
            if sess is None:
                return False
            stmt = (
                select(AiMessageRow)
                .where(AiMessageRow.session_id == session_id, AiMessageRow.is_compressed.is_(False))
                .order_by(AiMessageRow.id.asc())
            )
            active_msgs = list(db.scalars(stmt).all())
            if len(active_msgs) <= keep_recent:
                return False
            to_compress = active_msgs[:-keep_recent]
            summary_text = summary_appender(sess.compressed_summary, to_compress)
            sess.compressed_summary = summary_text
            sess.updated_at = utc_now()
            for msg in to_compress:
                msg.is_compressed = True
            db.commit()
            return True

    def create_approval(
        self,
        *,
        session_id: str,
        owner_user_id: str,
        tool_name: str,
        action_summary: str,
        payload: dict[str, Any],
        idempotency_key: str,
        expires_at: datetime,
    ) -> AiPendingApprovalRow:
        with self.SessionLocal() as db:
            row = AiPendingApprovalRow(
                id=str(uuid.uuid4()),
                session_id=session_id,
                owner_user_id=owner_user_id.lower(),
                tool_name=tool_name,
                action_summary=action_summary,
                payload_json=json.dumps(payload, ensure_ascii=False),
                idempotency_key=idempotency_key,
                status="PENDING",
                expires_at=expires_at,
            )
            db.add(row)
            db.commit()
            db.refresh(row)
            return row

    def get_approval(self, approval_id: str) -> AiPendingApprovalRow | None:
        with self.SessionLocal() as db:
            return db.get(AiPendingApprovalRow, approval_id)

    def list_approvals(self, owner_user_id: str) -> list[AiPendingApprovalRow]:
        with self.SessionLocal() as db:
            stmt = (
                select(AiPendingApprovalRow)
                .where(AiPendingApprovalRow.owner_user_id == owner_user_id.lower())
                .order_by(AiPendingApprovalRow.created_at.desc())
                .limit(50)
            )
            return list(db.scalars(stmt).all())

    def update_approval(
        self,
        approval_id: str,
        *,
        status: str,
        decision_note: str | None = None,
        result: dict[str, Any] | None = None,
    ) -> AiPendingApprovalRow:
        with self.SessionLocal() as db:
            row = db.get(AiPendingApprovalRow, approval_id)
            if row is None:
                raise KeyError(approval_id)
            row.status = status
            row.decision_note = decision_note
            if result is not None:
                row.result_json = json.dumps(result, ensure_ascii=False)
            row.decided_at = utc_now()
            db.commit()
            db.refresh(row)
            return row


class ContextMemoryManager:
    """Manages context budget, automatic history compression, working facts, and RAG injection."""

    def __init__(self, settings: Settings, repo: SessionRepository, rag: CandidateRagRetriever):
        self.settings = settings
        self.repo = repo
        self.rag = rag

    @staticmethod
    def _merge_summary(existing_summary: str, older_messages: list[AiMessageRow], max_chars: int = 1600) -> str:
        snippets: list[str] = []
        if existing_summary.strip():
            snippets.append(existing_summary.strip())
        for msg in older_messages:
            compact = " ".join(msg.content.split())[:160]
            snippets.append(f"[{msg.role}] {compact}")
        merged = " | ".join(snippets)
        if len(merged) > max_chars:
            merged = "... " + merged[-(max_chars - 4) :]
        return merged

    def compress_if_needed(self, session_id: str) -> bool:
        active_msgs = self.repo.list_messages(session_id, include_compressed=False)
        sess_tokens = sum(m.token_estimate for m in active_msgs)
        if sess_tokens <= self.settings.harness_compress_threshold_tokens:
            return False
        if len(active_msgs) <= 2:
            return False
        keep = min(self.settings.harness_recent_turns, max(1, len(active_msgs) // 2))
        max_summary_chars = max(320, min(1600, self.settings.harness_max_context_tokens))
        return self.repo.compress_messages(
            session_id,
            keep_recent=keep,
            summary_appender=lambda prev, msgs: self._merge_summary(prev, msgs, max_chars=max_summary_chars),
        )

    def build_context(
        self,
        *,
        session: AiSessionRow,
        user_query: str,
        extra_documents: list[tuple[str, str]] | None = None,
    ) -> tuple[list[dict[str, str]], list[dict[str, Any]], ContextStats]:
        compressed_now = self.compress_if_needed(session.id)
        refreshed = self.repo.get_session(session.owner_user_id, session.id, is_admin=True) or session
        active_msgs = self.repo.list_messages(session.id, include_compressed=False)

        budget = self.settings.harness_max_context_tokens
        rag_hits = self.rag.retrieve(
            query=user_query,
            documents=extra_documents,
            top_k=self.settings.harness_rag_top_k,
        )

        messages: list[dict[str, str]] = []
        used = 0

        if refreshed.compressed_summary.strip():
            summary_budget_chars = max(240, budget)
            summary_text = refreshed.compressed_summary.strip()
            if len(summary_text) > summary_budget_chars:
                summary_text = "... " + summary_text[-(summary_budget_chars - 4) :]
            summary_msg = f"[Tóm tắt lịch sử phiên trước]: {summary_text}"
            messages.append({"role": "system", "content": summary_msg})
            used += estimate_tokens(summary_msg)

        try:
            facts = json.loads(refreshed.facts_json or "{}")
        except json.JSONDecodeError:
            facts = {}
        if facts:
            facts_msg = f"[Trạng thái làm việc ứng viên]: {json.dumps(facts, ensure_ascii=False)}"
            facts_tokens = estimate_tokens(facts_msg)
            if used + facts_tokens <= budget:
                messages.append({"role": "system", "content": facts_msg})
                used += facts_tokens

        used_rag: list[dict[str, Any]] = []
        if rag_hits and used < budget:
            rag_budget = max(80, min(budget // 3, budget - used))
            rag_lines: list[str] = []
            rag_tokens = 0
            for hit in rag_hits:
                line = f"- ({hit['source']}) {hit['text']}"
                t = estimate_tokens(line)
                if rag_tokens + t > rag_budget and rag_lines:
                    break
                if rag_tokens + t > rag_budget:
                    max_chars = max(80, (rag_budget - rag_tokens) * 4)
                    line = line[:max_chars]
                    t = estimate_tokens(line)
                rag_lines.append(line)
                used_rag.append(hit)
                rag_tokens += t
            if rag_lines:
                rag_block = "[Ngữ cảnh RAG liên quan]:\n" + "\n".join(rag_lines)
                messages.append({"role": "system", "content": rag_block})
                used += estimate_tokens(rag_block)

        selected_history: list[dict[str, str]] = []
        for msg in reversed(active_msgs):
            content = msg.content
            t = msg.token_estimate or estimate_tokens(content)
            if used + t > budget:
                if not selected_history and budget - used >= 32:
                    max_chars = (budget - used) * 4
                    content = content[:max_chars]
                    t = estimate_tokens(content)
                    selected_history.append({"role": msg.role, "content": content})
                    used += t
                break
            selected_history.append({"role": msg.role, "content": content})
            used += t
        selected_history.reverse()
        messages.extend(selected_history)

        stats = ContextStats(
            session_id=session.id,
            estimated_prompt_tokens=used,
            total_session_tokens=sum(m.token_estimate for m in active_msgs) + estimate_tokens(refreshed.compressed_summary),
            max_context_tokens=budget,
            compressed=compressed_now or bool(refreshed.compressed_summary.strip()),
            rag_chunks_used=len(used_rag),
        )
        return messages, used_rag, stats
