"use client";

import { useEffect, useRef, useState } from "react";
import { FileText, RefreshCw, Sparkles } from "lucide-react";
import { Button, Card } from "@/components/ui";
import type { Job } from "@/types";

export default function CvMatchPanel({
  job,
  cvName,
}: {
  job: Job;
  cvName: string;
}) {
  const [stage, setStage] = useState<"idle" | "loading" | "complete">("idle");
  const timer = useRef<number | null>(null);
  useEffect(
    () => () => {
      if (timer.current !== null) window.clearTimeout(timer.current);
    },
    [],
  );

  const analyze = () => {
    if (!cvName || stage === "loading") return;
    setStage("loading");
    timer.current = window.setTimeout(() => setStage("complete"), 650);
  };
  // This fixture previews the UI; it neither reads the CV nor supplies a hiring score.
  const score = 82;
  const matched = job.skills.slice(0, 2);
  const missing = job.skills.slice(2);

  return (
    <Card className="cv-match-panel">
      <div className="cv-match-heading">
        <h2>Mức độ phù hợp CV</h2>
        <span className="cv-match-demo">Minh hoạ</span>
      </div>
      <p className="cv-match-copy">
        Xem trước điểm phù hợp và gợi ý cải thiện CV cho công việc này.
      </p>
      {cvName && (
        <p className="cv-match-file" title={cvName}>
          <FileText size={18} aria-hidden="true" />
          <span>{cvName}</span>
        </p>
      )}

      {stage === "complete" ? (
        <div
          className="cv-match-result"
          role="region"
          aria-label="Kết quả phù hợp CV"
          aria-live="polite"
        >
          <div className="cv-match-score-ring">
            <svg viewBox="0 0 120 120" aria-hidden="true">
              <circle
                cx="60"
                cy="60"
                r="52"
                fill="none"
                stroke="var(--border)"
                strokeWidth="8"
              />
              <circle
                cx="60"
                cy="60"
                r="52"
                fill="none"
                stroke="var(--accent)"
                strokeWidth="8"
                strokeLinecap="round"
                pathLength="100"
                strokeDasharray="100"
                strokeDashoffset={100 - score}
                transform="rotate(-90 60 60)"
              />
            </svg>
            <output
              className="cv-match-score"
              aria-label={`Điểm minh hoạ ${score} trên 100`}
            >
              <strong>{score}</strong>
              <span>/100</span>
            </output>
          </div>
          <p className="cv-match-rating">Mức phù hợp tốt · điểm minh hoạ</p>

          <div className="cv-match-skills">
            <h3>Kỹ năng phù hợp</h3>
            {matched.length ? (
              <ul className="cv-match-skill-list">
                {matched.map((skill, index) => (
                  <li className="cv-match-skill" key={`${skill}-${index}`}>
                    {skill}
                  </li>
                ))}
              </ul>
            ) : (
              <p>Tin tuyển dụng chưa liệt kê kỹ năng cụ thể.</p>
            )}
          </div>
          <div className="cv-match-skills">
            <h3>Cần bổ sung</h3>
            {missing.length ? (
              <ul className="cv-match-skill-list">
                {missing.map((skill, index) => (
                  <li
                    className="cv-match-skill is-missing"
                    key={`${skill}-${index}`}
                  >
                    {skill}
                  </li>
                ))}
              </ul>
            ) : (
              <p>Chưa có gợi ý kỹ năng bổ sung trong bản minh hoạ.</p>
            )}
          </div>
          <div className="cv-match-skills">
            <h3>Gợi ý cải thiện CV</h3>
            <ul className="cv-match-suggestions">
              {missing.length > 0 && (
                <li>
                  Thêm ví dụ dự án hoặc kinh nghiệm với {missing.join(", ")}.
                </li>
              )}
              <li>
                Nêu rõ vai trò, đóng góp và kết quả đạt được trong các dự án
                liên quan.
              </li>
            </ul>
          </div>
        </div>
      ) : (
        <div className="cv-match-empty" role="status">
          {stage === "loading" ? (
            <p className="cv-match-progress">
              <RefreshCw
                className="cv-match-spinner"
                size={21}
                aria-hidden="true"
              />
              Đang tạo kết quả minh hoạ…
            </p>
          ) : (
            <p>
              {cvName
                ? "CV đã được chọn. Nhấn phân tích để xem kết quả minh hoạ."
                : "Chọn hoặc tải lên một CV để bắt đầu."}
            </p>
          )}
        </div>
      )}

      <Button
        type="button"
        className="cv-match-action"
        disabled={!cvName || stage === "loading"}
        aria-busy={stage === "loading"}
        onClick={analyze}
      >
        <Sparkles size={18} aria-hidden="true" />
        {stage === "loading"
          ? "Đang phân tích…"
          : stage === "complete"
            ? "Phân tích lại"
            : "Phân tích CV"}
      </Button>
      <p className="cv-match-note">
        Điểm và nhận xét chỉ để xem trước giao diện, chưa đánh giá nội dung CV.
      </p>
    </Card>
  );
}
