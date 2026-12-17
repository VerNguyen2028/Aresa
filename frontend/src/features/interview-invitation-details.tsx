"use client";

import { Download } from "lucide-react";
import { Button } from "@/components/ui";
import { formatInterviewTime } from "@/lib/interview-invitation";
import type { InterviewDetails } from "@/services/interview-api";
import "./interview-notifications.css";

export default function InterviewInvitationDetails({
  details,
  company,
  jobTitle,
  candidateName,
  attachment,
  onClose,
}: {
  details: InterviewDetails;
  company?: string | null;
  jobTitle?: string | null;
  candidateName?: string;
  attachment?: { name: string; size: number; href: string; error?: string };
  onClose: () => void;
}) {
  const online = details.format === "online";
  const safeMeetingUrl = online && /^https:\/\//i.test(details.meetingUrl) ? details.meetingUrl : "";
  const facts = [
    ["Doanh nghiệp", company],
    ["Vị trí ứng tuyển", jobTitle],
    ["Ứng viên", candidateName],
    ["Thời gian", `${formatInterviewTime(details.startsAt)} (giờ Việt Nam)`],
    ["Hình thức", online ? "Trực tuyến" : "Trực tiếp"],
    online
      ? ["Liên kết phỏng vấn", safeMeetingUrl ? (
          <a href={safeMeetingUrl} target="_blank" rel="noopener noreferrer">
            {safeMeetingUrl}
          </a>
        ) : "Liên kết không hợp lệ. Vui lòng liên hệ doanh nghiệp."]
      : ["Địa điểm", details.location],
    ["Liên hệ", details.contact],
  ];

  return (
    <div className="stack interview-invitation-details">
      <h3>{details.subject}</h3>
      <dl className="interview-invitation-summary">
        {facts.map(([label, value]) => value && (
          <div key={String(label)}>
            <dt>{label}</dt>
            <dd>{value}</dd>
          </div>
        ))}
      </dl>
      <section>
        <h3>Nội dung thư mời</h3>
        <p className="pre-line space-top">{details.message}</p>
      </section>
      {attachment && <section className="stack-sm">
        <h3>Tệp thư mời</h3>
        <p>{attachment.name} · {Math.ceil(attachment.size / 1024)} KB</p>
        {attachment.error ? (
          <p role="status">{attachment.error}</p>
        ) : (
          <a className="btn btn-secondary" href={attachment.href} download={attachment.name}>
            <Download size={17} /> Tải thư mời phỏng vấn
          </a>
        )}
      </section>}
      <Button variant="secondary" onClick={onClose}>Đóng thư mời</Button>
    </div>
  );
}
