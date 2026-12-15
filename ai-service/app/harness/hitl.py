"""Human-in-the-loop (HITL) approval lifecycle for high-impact candidate actions."""

from __future__ import annotations

import json
import uuid
from datetime import timedelta
from typing import Any

from app.adapters.outbound.rec_client import RecServiceClient
from app.config import Settings
from app.domain.models import Actor, CvFileRef, PendingApprovalView
from app.harness.context_memory import AiPendingApprovalRow, SessionRepository, ensure_aware, utc_now


class ApprovalError(RuntimeError):
    """Error raised when approving or rejecting an HITL action."""

    def __init__(self, status_code: int, message: str):
        super().__init__(message)
        self.status_code = status_code
        self.message = message


class HitlApprovalManager:
    """Stores, validates ownership, expires, and executes HITL-gated external writes."""

    def __init__(self, settings: Settings, repo: SessionRepository, rec_client: RecServiceClient):
        self.ttl_seconds = settings.hitl_approval_ttl_seconds
        self.repo = repo
        self.rec_client = rec_client

    @staticmethod
    def to_view(row: AiPendingApprovalRow) -> PendingApprovalView:
        payload = json.loads(row.payload_json or "{}")
        result = json.loads(row.result_json) if row.result_json else None
        status = row.status
        expires_at = ensure_aware(row.expires_at) or utc_now()
        if status == "PENDING" and expires_at < utc_now():
            status = "EXPIRED"
        return PendingApprovalView(
            approval_id=row.id,
            session_id=row.session_id,
            tool_name=row.tool_name,
            action_summary=row.action_summary,
            payload=payload,
            idempotency_key=row.idempotency_key,
            status=status,  # type: ignore[arg-type]
            decision_note=row.decision_note,
            result=result,
            expires_at=expires_at,
            created_at=ensure_aware(row.created_at) or utc_now(),
            decided_at=ensure_aware(row.decided_at),
        )

    def create_apply_approval(
        self,
        *,
        actor: Actor,
        session_id: str,
        job_id: str,
        job_title: str,
        company: str,
        answers: dict[str, Any],
        cv_ref: CvFileRef | None,
    ) -> PendingApprovalView:
        expires_at = utc_now() + timedelta(seconds=self.ttl_seconds)
        idempotency_key = str(uuid.uuid4())
        payload: dict[str, Any] = {
            "jobId": job_id,
            "jobTitle": job_title,
            "company": company,
            "answers": answers,
            "cvRef": cv_ref.model_dump(by_alias=True) if cv_ref else None,
        }
        cv_label = cv_ref.cv_file_name if cv_ref and cv_ref.cv_file_name else "Không đính kèm CV"
        summary = (
            f"Nộp hồ sơ ứng tuyển vào vị trí '{job_title or job_id}'"
            + (f" tại {company}" if company else "")
            + f" (CV: {cv_label})"
        )
        row = self.repo.create_approval(
            session_id=session_id,
            owner_user_id=actor.user_id,
            tool_name="apply_to_job",
            action_summary=summary,
            payload=payload,
            idempotency_key=idempotency_key,
            expires_at=expires_at,
        )
        return self.to_view(row)

    def list_for_actor(self, actor: Actor) -> list[PendingApprovalView]:
        return [self.to_view(row) for row in self.repo.list_approvals(actor.user_id)]

    async def decide(
        self,
        *,
        actor: Actor,
        approval_id: str,
        decision: str,
        note: str | None = None,
    ) -> PendingApprovalView:
        row = self.repo.get_approval(approval_id)
        if row is None:
            raise ApprovalError(404, "Không tìm thấy yêu cầu phê duyệt.")

        if not actor.is_admin and row.owner_user_id.lower() != actor.user_id.lower():
            raise ApprovalError(403, "Bạn không có quyền phê duyệt hoặc từ chối yêu cầu của ứng viên khác.")

        if row.status != "PENDING":
            raise ApprovalError(409, f"Yêu cầu phê duyệt đã ở trạng thái '{row.status}'.")

        expires_at = ensure_aware(row.expires_at) or utc_now()
        if expires_at < utc_now():
            self.repo.update_approval(approval_id, status="EXPIRED", decision_note="Quá hạn phê duyệt.")
            raise ApprovalError(409, "Yêu cầu phê duyệt đã hết hạn. Vui lòng tạo yêu cầu mới.")

        normalized_decision = decision.strip().upper()
        if normalized_decision == "REJECT":
            updated = self.repo.update_approval(
                approval_id,
                status="REJECTED",
                decision_note=note or "Ứng viên đã từ chối thực hiện hành động.",
                result={"executed": False, "reason": "rejected_by_candidate"},
            )
            return self.to_view(updated)

        if normalized_decision != "APPROVE":
            raise ApprovalError(400, "Giá trị decision phải là APPROVE hoặc REJECT.")

        payload = json.loads(row.payload_json or "{}")
        if row.tool_name != "apply_to_job":
            raise ApprovalError(400, f"Công cụ '{row.tool_name}' chưa được hỗ trợ phê duyệt.")

        cv_raw = payload.get("cvRef")
        cv_ref = CvFileRef.model_validate(cv_raw) if isinstance(cv_raw, dict) else None
        result = await self.rec_client.apply_to_job(
            actor=actor,
            job_id=str(payload["jobId"]),
            idempotency_key=row.idempotency_key,
            answers=dict(payload.get("answers") or {"applicationDetails": {}, "screeningAnswers": []}),
            cv_ref=cv_ref,
        )
        updated = self.repo.update_approval(
            approval_id,
            status="APPROVED",
            decision_note=note or "Ứng viên đã xác nhận nộp đơn.",
            result=result,
        )
        return self.to_view(updated)
