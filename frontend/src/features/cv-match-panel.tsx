"use client";

import { FileText, Sparkles } from "lucide-react";
import { Button, Card } from "@/components/ui";
import type { Job } from "@/types";

export default function CvMatchPanel({
  job,
  cvName,
}: {
  job: Job;
  cvName: string;
}) {
  return (
    <Card className="cv-match-panel">
      <div className="cv-match-heading">
        <h2>Mức độ phù hợp CV</h2>
      </div>
      <p className="cv-match-copy">
        Đối chiếu kỹ năng và kinh nghiệm trong CV với yêu cầu tuyển dụng.
      </p>
      {cvName && (
        <p className="cv-match-file" title={cvName}>
          <FileText size={18} aria-hidden="true" />
          <span>{cvName}</span>
        </p>
      )}
      <div className="cv-match-empty" role="status">
        <p>Dịch vụ phân tích CV chưa được kết nối.</p>
        {!cvName && <p>Chọn hoặc tải lên CV để hoàn tất hồ sơ ứng tuyển.</p>}
      </div>
      <div className="cv-match-requirements">
        <h3>Kỹ năng công việc yêu cầu</h3>
        {job.skills.length > 0 ? (
          <ul className="cv-match-skill-list">
            {job.skills.map((skill, index) => (
              <li className="cv-match-skill" key={`${skill}-${index}`}>
                {skill}
              </li>
            ))}
          </ul>
        ) : (
          <p className="cv-match-copy">Tin tuyển dụng chưa liệt kê kỹ năng.</p>
        )}
      </div>
      <Button type="button" className="cv-match-action" disabled>
        <Sparkles size={18} aria-hidden="true" />
        Phân tích CV
      </Button>
      <p className="cv-match-note">
        Bạn vẫn có thể tiếp tục hoàn tất hồ sơ ứng tuyển.
      </p>
    </Card>
  );
}
