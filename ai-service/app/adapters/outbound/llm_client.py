"""OpenAI-compatible LLM adapter and deterministic LocalFallbackReasoner."""

from __future__ import annotations

import json
import re
from dataclasses import dataclass, field
from typing import Any

import httpx

from app.config import Settings
from app.domain.text_analysis import extract_skills, normalize_for_matching

UUID_RE = re.compile(r"\b[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\b", re.IGNORECASE)
DEMO_JOB_ID_RE = re.compile(r"\b(j\d{1,4})\b", re.IGNORECASE)


@dataclass
class ReasonerDecision:
    thought: str
    tool_name: str | None = None
    tool_args: dict[str, Any] = field(default_factory=dict)
    final_answer: str | None = None


class OpenAiCompatibleLlmClient:
    """Async client supporting OpenAI, Gemini OpenAI-compat, Azure OpenAI, and Ollama endpoints."""

    def __init__(self, settings: Settings, client: httpx.AsyncClient | None = None):
        self.base_url = settings.llm_base_url
        self.api_key = settings.llm_api_key
        self.model = settings.llm_model
        self.timeout = settings.llm_timeout_seconds
        self.temperature = settings.llm_temperature
        self._external_client = client

    @property
    def is_configured(self) -> bool:
        return bool(self.base_url)

    async def chat_with_tools(
        self,
        *,
        messages: list[dict[str, Any]],
        tools: list[dict[str, Any]],
    ) -> ReasonerDecision:
        if not self.is_configured:
            raise RuntimeError("LLM_BASE_URL is not configured")

        endpoint = (
            self.base_url
            if self.base_url.endswith("/chat/completions")
            else f"{self.base_url}/chat/completions"
        )
        headers = {"Content-Type": "application/json"}
        if self.api_key:
            headers["Authorization"] = f"Bearer {self.api_key}"

        payload: dict[str, Any] = {
            "model": self.model,
            "messages": messages,
            "temperature": self.temperature,
        }
        if tools:
            payload["tools"] = tools
            payload["tool_choice"] = "auto"

        if self._external_client is not None:
            resp = await self._external_client.post(endpoint, headers=headers, json=payload, timeout=self.timeout)
        else:
            async with httpx.AsyncClient(timeout=self.timeout) as client:
                resp = await client.post(endpoint, headers=headers, json=payload)

        resp.raise_for_status()
        data = resp.json()
        choices = data.get("choices") or []
        if not choices:
            return ReasonerDecision(thought="LLM không trả về lựa chọn nào.", final_answer="Xin lỗi, tôi chưa thể tổng hợp phản hồi lúc này.")

        msg = choices[0].get("message") or {}
        tool_calls = msg.get("tool_calls") or []
        if tool_calls:
            call = tool_calls[0]
            fn = call.get("function") or {}
            name = str(fn.get("name") or "").strip()
            raw_args = fn.get("arguments") or "{}"
            try:
                args = json.loads(raw_args) if isinstance(raw_args, str) else dict(raw_args)
            except json.JSONDecodeError:
                args = {}
            thought = str(msg.get("content") or f"Cần gọi công cụ '{name}' để thu thập dữ liệu.")
            return ReasonerDecision(thought=thought, tool_name=name, tool_args=args)

        content = str(msg.get("content") or "").strip()
        return ReasonerDecision(
            thought="Đã có đủ thông tin để trả lời ứng viên.",
            final_answer=content or "Đã hoàn tất xử lý yêu cầu.",
        )


class LocalFallbackReasoner:
    """Offline deterministic Reason -> Act -> Observe planner when no external LLM endpoint is configured."""

    @staticmethod
    def _extract_job_id(prompt: str, extra_params: dict[str, Any], observations: list[dict[str, Any]]) -> str | None:
        if extra_params.get("job_id"):
            return str(extra_params["job_id"]).strip()
        uuid_match = UUID_RE.search(prompt)
        if uuid_match:
            return uuid_match.group(0)
        demo_match = DEMO_JOB_ID_RE.search(prompt)
        if demo_match:
            return demo_match.group(1).lower()
        for obs in reversed(observations):
            if obs["tool"] == "search_jobs" and isinstance(obs["result"], dict):
                items = obs["result"].get("items") or []
                if items:
                    return str(items[0].get("id") or "") or None
        return None

    @staticmethod
    def _extract_search_filters(prompt: str) -> dict[str, str]:
        norm = normalize_for_matching(prompt)
        mode = ""
        if "remote" in norm or "tu xa" in norm:
            mode = "Remote"
        elif "hybrid" in norm or "linh hoat" in norm:
            mode = "Hybrid"
        elif "onsite" in norm or "tai van phong" in norm:
            mode = "Onsite"

        location = ""
        city_map = {
            "da nang": "Da Nang",
            "danang": "Da Nang",
            "ho chi minh": "Ho Chi Minh",
            "hcm": "Ho Chi Minh",
            "sai gon": "Ho Chi Minh",
            "ha noi": "Ha Noi",
            "hanoi": "Ha Noi",
        }
        for key, canonical in city_map.items():
            if key in norm:
                location = canonical
                break

        skills = extract_skills(prompt)
        if skills:
            q = " ".join(skills[:4])
        else:
            # Strip generic helper verbs to build clean search query
            cleaned = re.sub(
                r"\b(tim|kiem|viec|lam|cong|job|search|find|phu|hop|cho|toi|giup|voi|o|tai|la|va|cac|danh|gia|cv|ho|so)\b",
                " ",
                norm,
            )
            tokens = [t for t in cleaned.split() if len(t) >= 2]
            q = " ".join(tokens[:4])
        return {"q": q.strip(), "location": location, "mode": mode}

    def decide_next_step(
        self,
        *,
        prompt: str,
        observations: list[dict[str, Any]],
        extra_params: dict[str, Any],
        facts: dict[str, Any],
    ) -> ReasonerDecision:
        norm = normalize_for_matching(prompt)
        executed = [obs["tool"] for obs in observations]
        cv_file_id = extra_params.get("cv_file_id") or facts.get("active_cv_file_id")
        cv_text = extra_params.get("cv_text") or ""
        job_id = self._extract_job_id(prompt, extra_params, observations)
        job_description = extra_params.get("job_description") or ""

        wants_apply = any(k in norm for k in ("ung tuyen", "nop don", "nop ho so", "apply"))
        wants_match = any(k in norm for k in ("tuong dong", "phu hop", "so sanh", "do khop", "match", "gap"))
        wants_cv_eval = any(k in norm for k in ("danh gia cv", "cham diem cv", "review cv", "nhan xet cv", "evaluate cv", "phan tich cv"))
        wants_profile = any(k in norm for k in ("ho so", "profile", "pro-service"))
        wants_search = any(k in norm for k in ("tim viec", "tim cong viec", "viec lam", "goi y viec", "search job", "find job", "job"))
        wants_sandbox = any(k in norm for k in ("sandbox", "thong ke", "tinh toan", "dinh luong"))

        if wants_apply and "apply_to_job" not in executed:
            if not job_id and "search_jobs" not in executed:
                filters = self._extract_search_filters(prompt)
                return ReasonerDecision(
                    thought="Ứng viên muốn ứng tuyển nhưng chưa rõ job_id, cần tìm kiếm công việc phù hợp trước.",
                    tool_name="search_jobs",
                    tool_args={**filters, "size": 5},
                )
            if job_id:
                return ReasonerDecision(
                    thought=f"Ứng viên yêu cầu nộp hồ sơ vào công việc {job_id}. Chuẩn bị action apply_to_job (sẽ kích hoạt Human-in-the-loop).",
                    tool_name="apply_to_job",
                    tool_args={
                        "job_id": job_id,
                        "cv_file_id": cv_file_id,
                        "cover_note": extra_params.get("cover_note") or "Ứng tuyển qua trợ lý ứng viên Aresa.",
                    },
                )

        if wants_cv_eval and "evaluate_cv" not in executed and (cv_text or cv_file_id or "cv" in norm):
            return ReasonerDecision(
                thought="Cần gọi evaluate_cv để chấm điểm và nhận xét chi tiết CV của ứng viên.",
                tool_name="evaluate_cv",
                tool_args={"cv_file_id": cv_file_id, "cv_text": cv_text},
            )

        if wants_profile and "evaluate_profile" not in executed:
            return ReasonerDecision(
                thought="Cần gọi evaluate_profile để đọc hồ sơ PRO của ứng viên và chấm độ hoàn thiện.",
                tool_name="evaluate_profile",
                tool_args={},
            )

        if wants_match and "match_cv_with_job" not in executed and (job_id or job_description):
            return ReasonerDecision(
                thought="Cần gọi match_cv_with_job để đo mức độ tương đồng giữa CV và mô tả công việc.",
                tool_name="match_cv_with_job",
                tool_args={
                    "job_id": job_id,
                    "job_description": job_description,
                    "cv_file_id": cv_file_id,
                    "cv_text": cv_text,
                },
            )

        if wants_search and "search_jobs" not in executed:
            filters = self._extract_search_filters(prompt)
            return ReasonerDecision(
                thought=f"Cần gọi search_jobs (kết hợp service SEARCH) với truy vấn '{filters['q']}', location='{filters['location']}', mode='{filters['mode']}'.",
                tool_name="search_jobs",
                tool_args={**filters, "size": 5},
            )

        if wants_match and "match_cv_with_job" not in executed and "search_jobs" in executed and job_id:
            return ReasonerDecision(
                thought=f"Đã tìm thấy job '{job_id}' từ SEARCH, tiếp tục đối chiếu CV với công việc này.",
                tool_name="match_cv_with_job",
                tool_args={
                    "job_id": job_id,
                    "cv_file_id": cv_file_id,
                    "cv_text": cv_text,
                },
            )

        if wants_sandbox and "run_sandbox_analysis" not in executed:
            return ReasonerDecision(
                thought="Thực hiện phân tích định lượng văn bản CV/Prompt trong Sandbox cô lập.",
                tool_name="run_sandbox_analysis",
                tool_args={
                    "code": (
                        "text = data.get('text', '')\n"
                        "words = [w for w in text.split() if w]\n"
                        "result = {'word_count': len(words), 'char_count': len(text), 'line_count': len(text.splitlines())}"
                    ),
                    "input_data": {"text": cv_text or prompt},
                },
            )

        # Synthesize final answer from gathered observations
        if not observations:
            return ReasonerDecision(
                thought="Câu hỏi tư vấn chung, không cần gọi công cụ bên ngoài.",
                final_answer=(
                    "Tôi là Trợ lý AI dành cho ứng viên Aresa. Tôi có thể giúp bạn: "
                    "(1) Đánh giá CV chi tiết, (2) Đánh giá độ hoàn thiện hồ sơ PRO, "
                    "(3) Đo mức độ tương đồng CV–JD, (4) Tìm kiếm việc làm qua service SEARCH, "
                    "và (5) Chuẩn bị hồ sơ ứng tuyển (luôn chờ bạn phê duyệt trước khi gửi)."
                ),
            )

        sections: list[str] = []
        for obs in observations:
            tool = obs["tool"]
            res = obs["result"]
            if isinstance(res, dict) and res.get("error"):
                sections.append(f"- **{tool}**: Không thể hoàn tất ({res['error']}).")
                continue
            if tool == "evaluate_cv" and isinstance(res, dict):
                sections.append(
                    f"- **Đánh giá CV**: {res.get('summary', '')} "
                    f"Kỹ năng nhận diện: {', '.join(res.get('detected_skills', [])[:8]) or 'Chưa rõ'}."
                )
            elif tool == "evaluate_profile" and isinstance(res, dict):
                sections.append(
                    f"- **Đánh giá Hồ sơ cá nhân**: {res.get('summary', '')} "
                    f"Mục thiếu: {', '.join(res.get('missing_fields', [])) or 'Không có'}."
                )
            elif tool == "match_cv_with_job" and isinstance(res, dict):
                sections.append(
                    f"- **Độ tương đồng CV–JD**: {res.get('summary', '')} "
                    f"Kỹ năng còn thiếu: {', '.join(res.get('missing_skills', [])) or 'Không có'}."
                )
            elif tool == "search_jobs" and isinstance(res, dict):
                items = res.get("items") or []
                top_titles = "; ".join(f"{it.get('title')} ({it.get('company')})" for it in items[:3])
                sections.append(
                    f"- **Tìm kiếm việc làm (SEARCH)**: Tìm thấy {len(items)}/{res.get('total', len(items))} vị trí phù hợp"
                    + (f": {top_titles}." if top_titles else ".")
                )
            elif tool == "run_sandbox_analysis" and isinstance(res, dict):
                sections.append(f"- **Phân tích Sandbox**: {json.dumps(res.get('result'), ensure_ascii=False)}")
            else:
                sections.append(f"- **{tool}**: Đã xử lý xong.")

        final = "Kết quả phân tích từ Trợ lý Ứng viên Aresa:\n" + "\n".join(sections)
        return ReasonerDecision(thought="Đã thu thập đủ quan sát từ công cụ và tổng hợp câu trả lời.", final_answer=final)
