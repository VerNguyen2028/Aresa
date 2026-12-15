# Aresa Candidate AI Service (`ai-service`) — Python / FastAPI

Dịch vụ trợ lý AI dành riêng cho **ứng viên** trên nền tảng Aresa (cổng mặc định **8089**), xây dựng theo kiến trúc **Hexagonal (Ports & Adapters)** và tuân thủ đầy đủ 4 trụ cột **Agent Harness**.

## Tính năng chính

1. **Đánh giá CV (`POST /api/v1/ai/cv/evaluate`, `POST /api/v1/ai/cv/evaluate-upload`)**:
   - Đọc CV từ `rec-service` (`cvFileId`), tệp `.pdf`/`.docx` tải lên (tối đa 5 MB, giải mã trong tiến trình Sandbox cô lập) hoặc văn bản thô.
   - Chấm điểm đa tiêu chí (`structure_clarity`, `impact_quantification`, `skills_coverage`, `experience_depth`, `ats_readability`), phát hiện kỹ năng, năm kinh nghiệm và gợi ý viết lại bullet.
2. **Đánh giá Hồ sơ cá nhân (`POST /api/v1/ai/profile/evaluate`)**:
   - Kết nối `pro-service` (`/api/v1/me/profile`, `/experiences`, `/skills`, `/education`, `/certificates`, `/featured`) với xác thực `Bearer JWT` + `X-Account-Id`.
   - Chấm điểm hoàn thiện (`Starter` / `Intermediate` / `All-Star`) và đối chiếu tính nhất quán giữa kỹ năng và kinh nghiệm.
3. **Đánh giá mức độ tương đồng CV – Mô tả công việc (`POST /api/v1/ai/cv/match`)**:
   - Lấy mô tả công việc từ `rec-service` hoặc `job-search-service` (`jobId`) hoặc văn bản JD trực tiếp.
   - Kết hợp đối chiếu kỹ năng chuẩn hóa, độ tương đồng TF-IDF + BM25 n-gram và phân tích khoảng trống kỹ năng (`matched_skills`, `missing_skills`, `bonus_skills`).
4. **Tìm kiếm công việc thông minh (`POST /api/v1/ai/jobs/search`)**:
   - Kết hợp trực tiếp với `job-search-service` (`SEARCH`), bóc tách tham số tìm kiếm từ prompt tự nhiên và xếp hạng cá nhân hóa (`matchScore`, `fitLevel`) dựa trên CV hoặc hồ sơ cá nhân ứng viên.
5. **Trợ lý hội thoại Agent Harness (`POST /api/v1/ai/agent/chat`)**:
   - **Execution Loop**: Chu trình `REASON -> ACT -> OBSERVE -> REPEAT` giới hạn bước lặp (`HARNESS_MAX_STEPS`) và timeout. Hỗ trợ OpenAI-compatible LLM (`LLM_BASE_URL` / `LLM_API_KEY` cho Gemini, OpenAI, Azure, Ollama) và chế độ `LocalFallbackReasoner` chạy offline.
   - **Context & Memory + RAG**: Lưu phiên làm việc theo `owner_user_id`, tự động nén lịch sử khi vượt `HARNESS_COMPRESS_THRESHOLD_TOKENS` và truy xuất `CandidateRagRetriever` (chunking + BM25/TF-IDF) tránh tràn context window.
   - **Tooling & Sandbox**: Bóc tách CV và chạy mã phân tích định lượng (`run_sandbox_analysis`) trong tiến trình con tách biệt (`resource.setrlimit`, xóa biến môi trường nhạy cảm, kiểm duyệt AST, chống Zip Bomb / XXE).
   - **Guardrails, Prompt AuthN/AuthZ & Human-in-the-loop (HITL)**:
     - Xác thực Bearer HS256 JWT (`iam-service`), chặn giả mạo `X-Account-Id`/`X-User-Id`, chỉ cho phép ứng viên (`USER`/`MEMBER`/`CANDIDATE`) hoặc `ADMIN`.
     - Chặn prompt truy cập chéo tài khoản khác hoặc leo thang quyền sang nghiệp vụ Recruiter/Admin (`403`).
     - Chặn lệnh nguy hiểm (`rm -rf`, `DROP TABLE`, SSRF `169.254.169.254`, prompt injection).
     - Công cụ `apply_to_job` bắt buộc tạm dừng (`PENDING_APPROVAL`) chờ ứng viên xác nhận qua `POST /api/v1/ai/approvals/{approval_id}/decide` trước khi gửi sang `rec-service`.

## Chạy và kiểm thử cục bộ

```bash
cd /home/vupfiev/Aresa_XXX/ai-service
/usr/bin/python3 -m venv .venv
.venv/bin/python -m pip install -r requirements-dev.txt

# Chạy bộ kiểm thử tự động
.venv/bin/python -m pytest -v

# Khởi động service cục bộ (cổng 8089)
.venv/bin/python -m app
```

- Health check: `GET http://127.0.0.1:8089/api/v1/health`
- OpenAPI Docs: `http://127.0.0.1:8089/docs`
