"use client";

import Link from "next/link";
import {
  ArrowLeft,
  ArrowRight,
  Building2,
  Check,
  CircleDollarSign,
  Clock,
  Heart,
  MapPin,
} from "lucide-react";
import { Avatar, Badge, Button, ButtonLink, Card } from "@/components/ui";
import { useApp } from "@/components/provider";
import { service } from "@/services/aresa-service";
import { apiMode } from "@/services/backend-api";
import type { Job } from "@/types";
import { loginHref } from "@/lib/access";
import { deadlineExpired } from "@/lib/job-deadline";
import { useDeadlineClock } from "@/components/use-deadline-clock";
import { candidateOwnsApplication } from "@/lib/application-ownership";

const lines = (text: string) =>
  text
    .split(/\r?\n/)
    .map((line) => line.replace(/^\s*[-•]\s*/, "").trim())
    .filter(Boolean);

export default function JobDetail({
  job,
  embedded = false,
  alreadyApplied,
  otherRound,
}: {
  job: Job;
  embedded?: boolean;
  alreadyApplied?: boolean;
  otherRound?: boolean;
}) {
  const { data, run, requireAuth } = useApp();
  const now = useDeadlineClock([job.deadline]);
  const accepting =
    job.status === "Đang tuyển" && !deadlineExpired(job.deadline, now);
  const saved = !!data.session && job.saved;
  const applied =
    alreadyApplied ??
    (!!data.session &&
      data.applications.some(
        (item) =>
          candidateOwnsApplication(data.session, item) && item.jobId === job.id,
      ));
  const benefits = lines(job.benefits);
  const reasons = benefits.slice(0, 3);
  const requirements = lines(job.requirements);
  const isOwnCompany = job.company === data.company.name;
  const posted = job.postedAt ? new Date(job.postedAt) : null;
  const workMode =
    job.mode === "Hybrid"
      ? "Làm việc kết hợp (linh hoạt giữa nhà và văn phòng)"
      : job.mode === "Remote"
        ? "Làm việc từ xa"
        : job.mode === "Onsite"
          ? "Làm việc tại văn phòng"
          : job.mode;

  return (
    <div className={`job-detail-page ${embedded ? "job-detail-embedded" : ""}`}>
      {!embedded && (
        <Link href="/jobs" className="job-detail-back">
          <ArrowLeft size={18} /> Tất cả việc làm
        </Link>
      )}
      <Card className="job-detail-sheet">
        <article aria-labelledby="job-detail-title">
          <header className="job-detail-hero">
            <Avatar name={job.company} color={job.color} size="lg" square src={job.companyLogoUrl} />
            <div className="job-detail-heading">
              {embedded ? (
                <h2 id="job-detail-title">{job.title}</h2>
              ) : (
                <h1 id="job-detail-title">{job.title}</h1>
              )}
              {isOwnCompany || (apiMode && job.companySlug) ? (
                <Link
                  className="job-detail-company"
                  href={
                    apiMode
                      ? `/companies/lumi?companyId=${encodeURIComponent(job.companySlug!)}`
                      : "/companies/lumi"
                  }
                >
                  {job.company}
                </Link>
              ) : (
                <p className="job-detail-company">{job.company}</p>
              )}
              <div className="job-detail-salary" data-missing={!job.salary}>
                <CircleDollarSign size={24} />
                <strong>
                  {job.salary || "Chưa có thông tin lương"}
                  {!job.salary || job.salary === "Thỏa thuận" ? "" : " / tháng"}
                </strong>
              </div>
            </div>
          </header>

          <div className="job-detail-actions">
            {applied ? (
              <Button disabled className="job-applied" variant="secondary">
                <Check size={20} /> Đã ứng tuyển
              </Button>
            ) : apiMode && data.session?.role !== "member" ? (
              <Button disabled>Chỉ ứng viên mới có thể ứng tuyển</Button>
            ) : accepting ? (
              <ButtonLink
                href={
                  data.session
                    ? `/jobs/apply?id=${job.id}`
                    : loginHref(`/jobs/apply?id=${job.id}`)
                }
              >
                Ứng tuyển ngay <ArrowRight size={19} />
              </ButtonLink>
            ) : (
              <Button disabled>Đã dừng nhận hồ sơ</Button>
            )}
            <button
              type="button"
              className={`job-detail-save ${saved ? "is-saved" : ""}`}
              aria-label={saved ? "Bỏ lưu việc làm" : "Lưu việc làm"}
              title={saved ? "Bỏ lưu việc làm" : "Lưu việc làm"}
              aria-pressed={saved}
              onClick={() => {
                if (requireAuth(`/jobs/detail?id=${job.id}`))
                  run(service.saveJob(job.id));
              }}
            >
              <Heart size={32} fill={saved ? "currentColor" : "none"} />
            </button>
            {applied && (
              <p className="job-applied-info">
                {otherRound && "Hồ sơ ở đợt tuyển trước vẫn đang được xử lý. "}
                <Link href="/applications">Xem hồ sơ đã nộp</Link>
              </p>
            )}
          </div>

          <div className="job-detail-location">
            <p>
              <MapPin size={20} />
              <span>{job.location}</span>
            </p>
            <p>
              <Building2 size={20} />
              <span>{workMode}</span>
            </p>
            {posted && !Number.isNaN(posted.getTime()) && (
              <p>
                <Clock size={20} />
                <span>
                  Đăng ngày{" "}
                  <time dateTime={job.postedAt}>
                    {posted.toLocaleDateString("vi-VN")}
                  </time>
                </span>
              </p>
            )}
            <div className="job-detail-deadline">
              <span>
                Hạn ứng tuyển:{" "}
                <strong className="key-info key-deadline">
                  {job.deadline
                    ? new Date(job.deadline).toLocaleDateString("vi-VN")
                    : "Chưa cung cấp"}
                </strong>
              </span>
              <Badge tone={accepting ? "green" : "gray"}>
                {deadlineExpired(job.deadline, now) &&
                job.status === "Đang tuyển"
                  ? "Đã đóng"
                  : job.status}
              </Badge>
            </div>
          </div>

          <dl className="job-detail-attributes">
            {job.skills.length > 0 && (
              <div>
                <dt>Kỹ năng:</dt>
                <dd className="tag-list">
                  {job.skills.map((skill) => (
                    <span className="tag" key={skill}>
                      {skill}
                    </span>
                  ))}
                </dd>
              </div>
            )}
            <div>
              <dt>Cấp bậc:</dt>
              <dd>
                <span className="tag">{job.level || "Chưa cung cấp"}</span>
              </dd>
            </div>
            <div>
              <dt>Chuyên môn:</dt>
              <dd>{job.title}</dd>
            </div>
            {isOwnCompany && data.company.industry && (
              <div>
                <dt>Lĩnh vực công ty:</dt>
                <dd>
                  <span className="tag job-industry-tag">
                    {data.company.industry}
                  </span>
                </dd>
              </div>
            )}
          </dl>

          {reasons.length > 0 && (
            <section className="job-detail-section">
              <h2>
                {reasons.length} lý do hàng đầu để gia nhập cùng chúng tôi
              </h2>
              <ul>
                {reasons.map((reason, index) => (
                  <li key={index}>{reason}</li>
                ))}
              </ul>
            </section>
          )}
          <section className="job-detail-section">
            <h2>Mô tả công việc</h2>
            <div className="job-detail-copy">
              {job.description ? (
                lines(job.description).map((paragraph, index) => (
                  <p key={index}>{paragraph}</p>
                ))
              ) : (
                <p>Nhà tuyển dụng đang cập nhật mô tả công việc.</p>
              )}
            </div>
          </section>
          <section className="job-detail-section">
            <h2>Kỹ năng và kinh nghiệm của bạn</h2>
            <h3>Chúng tôi đang tìm kiếm điều gì?</h3>
            {requirements.length > 0 ? (
              <ul>
                {requirements.map((requirement, index) => (
                  <li key={index}>{requirement}</li>
                ))}
              </ul>
            ) : (
              <p>Nhà tuyển dụng đang cập nhật yêu cầu.</p>
            )}
          </section>
          {benefits.length > 3 && (
            <section className="job-detail-section">
              <h2>Các quyền lợi khác</h2>
              <ul>
                {benefits.slice(3).map((benefit, index) => (
                  <li key={index}>{benefit}</li>
                ))}
              </ul>
            </section>
          )}
        </article>
      </Card>
    </div>
  );
}
