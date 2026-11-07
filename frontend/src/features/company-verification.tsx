"use client";

import { useState } from "react";
import {
  ArrowRight,
  Building2,
  Check,
  CheckCircle2,
  Clock3,
  FileText,
  LockKeyhole,
  ShieldCheck,
  ShieldX,
} from "lucide-react";
import { useApp } from "@/components/provider";
import { Button, ButtonLink, Card, Field, PageHeading } from "@/components/ui";
import { getCompanyVerification } from "@/lib/company-verification";
import {
  emptyVerificationInfo,
  getVerificationInfoError,
} from "@/lib/verification-info";
import { service, validateFile } from "@/services/aresa-service";
import type { CompanyVerificationInfo } from "@/types";
import {
  VerificationInfoDetails,
  VerificationInfoFields,
} from "./verification-info";
import "./company-verification.css";

const statusLabels = {
  unsubmitted: "Chưa gửi xác minh",
  pending: "Chờ xét duyệt",
  approved: "Đã duyệt xác minh",
  rejected: "Chưa được duyệt",
} as const;

const compactStatusLabels = {
  unsubmitted: "Chưa gửi",
  pending: "Chờ duyệt",
  approved: "Đã duyệt",
  rejected: "Chưa duyệt",
} as const;

function StatusIcon({ status }: { status: keyof typeof statusLabels }) {
  if (status === "approved") return <ShieldCheck size={18} />;
  if (status === "pending") return <Clock3 size={18} />;
  if (status === "rejected") return <ShieldX size={18} />;
  return <LockKeyhole size={18} />;
}

export function CompanyVerificationBadge({
  className = "",
}: {
  className?: string;
}) {
  const { data } = useApp();
  const { status } = getCompanyVerification(data);
  return (
    <span
      className={`company-verification-badge is-${status} ${className}`.trim()}
      aria-label={statusLabels[status]}
      title={statusLabels[status]}
    >
      <StatusIcon status={status} />
      <span className="company-verification-full-label">
        {statusLabels[status]}
      </span>
      <span className="company-verification-compact-label" aria-hidden="true">
        {compactStatusLabels[status]}
      </span>
    </span>
  );
}

const statusDescriptions = {
  unsubmitted:
    "Gửi hồ sơ xác minh để được duyệt quyền đăng tin, đăng bài viết và quản lý tuyển dụng.",
  pending:
    "Hồ sơ đã được gửi. Các tính năng tuyển dụng sẽ mở khi quản trị viên duyệt doanh nghiệp.",
  rejected:
    "Xem lý do chưa được duyệt, bổ sung thông tin và gửi lại yêu cầu xác minh.",
  approved:
    "Doanh nghiệp đã được duyệt và có thể sử dụng các tính năng tuyển dụng.",
} as const;

export function CompanyVerificationBanner() {
  const { data } = useApp();
  const { status } = getCompanyVerification(data);
  return (
    <aside
      className={`company-verification-banner is-${status}`}
      aria-label="Trạng thái xác minh doanh nghiệp"
    >
      <span className="company-verification-banner-icon">
        <StatusIcon status={status} />
      </span>
      <div>
        <strong>{statusLabels[status]}</strong>
        <p>{statusDescriptions[status]}</p>
      </div>
      <ButtonLink href="/company/verification" variant="secondary">
        {status === "unsubmitted"
          ? "Xác minh ngay"
          : status === "rejected"
            ? "Bổ sung hồ sơ"
            : "Xem xác minh"}
        <ArrowRight size={16} />
      </ButtonLink>
    </aside>
  );
}

function VerificationSteps({
  submitted,
  approved = false,
}: {
  submitted: boolean;
  approved?: boolean;
}) {
  const steps = [
    {
      title: "Thông tin doanh nghiệp",
      description: "Cung cấp thông tin pháp lý, địa chỉ và thông tin liên hệ.",
      done: submitted,
    },
    {
      title: "Gửi hồ sơ xác minh",
      description: "Cung cấp mã số thuế và giấy đăng ký doanh nghiệp.",
      done: submitted,
    },
    {
      title: "Quản trị viên xét duyệt",
      description: "Được duyệt để bắt đầu sử dụng các tính năng.",
      done: approved,
    },
  ];
  return (
    <ol className="company-verification-steps">
      {steps.map((step, index) => (
        <li key={step.title} className={step.done ? "is-complete" : ""}>
          <span className="company-verification-step-number">
            {step.done ? <Check size={16} /> : index + 1}
          </span>
          <div>
            <strong>{step.title}</strong>
            <p>{step.description}</p>
          </div>
        </li>
      ))}
    </ol>
  );
}

export function CompanyVerificationGate({
  featureName,
}: {
  featureName?: string;
}) {
  const { data } = useApp();
  const { status, request } = getCompanyVerification(data);
  return (
    <div className="company-verification-page company-verification-gate">
      <Card className="company-verification-gate-card">
        <span className={`company-verification-main-icon is-${status}`}>
          {status === "pending" ? (
            <Clock3 size={34} />
          ) : (
            <LockKeyhole size={34} />
          )}
        </span>
        <CompanyVerificationBadge />
        <h1>
          {status === "pending"
            ? "Doanh nghiệp đang chờ duyệt"
            : "Hoàn tất xác minh doanh nghiệp"}
        </h1>
        <p className="company-verification-gate-description">
          {featureName
            ? `Tính năng ${featureName} chỉ dành cho doanh nghiệp đã được duyệt xác minh. `
            : "Các tính năng tuyển dụng chỉ dành cho doanh nghiệp đã được duyệt xác minh. "}
          {status === "pending"
            ? "Bạn vẫn có thể cập nhật thông tin doanh nghiệp và theo dõi hồ sơ đã gửi."
            : "Cập nhật thông tin và gửi hồ sơ để quản trị viên xét duyệt."}
        </p>
        {status === "rejected" && request?.reason && (
          <div className="company-verification-reason">
            <strong>Lý do chưa được duyệt</strong>
            <p>{request.reason}</p>
          </div>
        )}
        <div className="company-verification-gate-actions">
          <ButtonLink href="/company/verification">
            {status === "pending"
              ? "Xem hồ sơ đã gửi"
              : status === "rejected"
                ? "Bổ sung hồ sơ xác minh"
                : "Gửi hồ sơ xác minh"}
            <ArrowRight size={18} />
          </ButtonLink>
          <ButtonLink href="/company/settings" variant="secondary">
            Thông tin doanh nghiệp
          </ButtonLink>
        </div>
        <VerificationSteps submitted={status === "pending"} />
      </Card>
    </div>
  );
}

export default function CompanyVerification({
  mode: _mode,
}: {
  mode?: string;
}) {
  const { data, busy, run, toast } = useApp();
  const { status, request } = getCompanyVerification(data);
  const [info, setInfo] = useState<CompanyVerificationInfo>(() => ({
    ...emptyVerificationInfo,
    legalName: data.company.name,
    taxId: request?.tax ?? "",
    registeredAddress: data.company.location,
    industry: data.company.industry,
    companySize: data.company.size,
    website: data.company.website,
    description: data.company.about,
    contactEmail: data.session?.email ?? "",
    ...request?.businessInfo,
  }));
  const [evidence, setEvidence] = useState("");
  const [fileError, setFileError] = useState("");
  const [logoError, setLogoError] = useState("");
  const editable = status === "unsubmitted" || status === "rejected";

  return (
    <div className="company-verification-page">
      <PageHeading
        title="Xác minh doanh nghiệp"
        description="Xác nhận thông tin để bắt đầu tuyển dụng và kết nối với ứng viên."
      />
      <div className="company-verification-layout">
        <Card className="company-verification-main-card">
          <div className="company-verification-company">
            <span className="company-verification-company-icon">
              <Building2 size={27} />
            </span>
            <div>
              <h2>{data.company.name}</h2>
              <CompanyVerificationBadge />
            </div>
          </div>

          {status === "approved" ? (
            <div className="company-verification-approved">
              <span className="company-verification-main-icon is-approved">
                <ShieldCheck size={38} />
              </span>
              <h2>Doanh nghiệp đã được duyệt xác minh</h2>
              <p>
                Bạn có thể đăng tin tuyển dụng, chia sẻ bài viết và quản lý ứng
                viên. Dấu xác minh được hiển thị trên trang doanh nghiệp.
              </p>
              <VerificationInfoDetails
                info={request?.businessInfo}
                legalName={request?.company ?? data.company.name}
                taxId={request?.tax}
              />
              <dl className="company-verification-receipt">
                <div>
                  <dt>Ngày gửi</dt>
                  <dd>{request?.date || "Chưa cung cấp"}</dd>
                </div>
                <div>
                  <dt>Giấy đăng ký doanh nghiệp</dt>
                  <dd className="company-verification-document">
                    <FileText size={19} />
                    <span>{request?.evidence || "Chưa cung cấp"}</span>
                  </dd>
                </div>
              </dl>
              <ButtonLink href="/company/jobs">
                Quản lý tuyển dụng <ArrowRight size={18} />
              </ButtonLink>
              <ButtonLink href="/company/preview" variant="ghost">
                Xem trang doanh nghiệp
              </ButtonLink>
            </div>
          ) : status === "pending" ? (
            <div className="company-verification-pending">
              <div className="company-verification-pending-heading">
                <Clock3 size={26} />
                <div>
                  <h2>Hồ sơ đang được xét duyệt</h2>
                  <p>
                    Bạn không cần gửi lại yêu cầu. Các tính năng sẽ được mở sau
                    khi quản trị viên phê duyệt.
                  </p>
                </div>
              </div>
              <VerificationInfoDetails
                info={request?.businessInfo}
                legalName={request?.company ?? data.company.name}
                taxId={request?.tax}
              />
              <dl className="company-verification-receipt">
                <div>
                  <dt>Ngày gửi</dt>
                  <dd>{request?.date || "—"}</dd>
                </div>
                <div>
                  <dt>Tài liệu đã chọn</dt>
                  <dd className="company-verification-document">
                    <FileText size={19} />
                    <span>{request?.evidence || "Chưa cung cấp"}</span>
                  </dd>
                </div>
              </dl>
              <p className="company-verification-note">
                Trong lúc chờ, bạn vẫn có thể cập nhật thông tin doanh nghiệp.
              </p>
              <ButtonLink href="/company/settings" variant="secondary">
                Cập nhật thông tin
              </ButtonLink>
            </div>
          ) : null}

          {editable && (
            <div className="company-verification-submission">
              <h2>
                {status === "rejected"
                  ? "Bổ sung và gửi lại hồ sơ"
                  : "Gửi hồ sơ xác minh"}
              </h2>
              <p>
                Thông tin cần khớp với giấy đăng ký doanh nghiệp để quản trị
                viên kiểm tra và phê duyệt.
              </p>
              {status === "rejected" && (
                <div className="company-verification-reason">
                  <strong>Lý do chưa được duyệt</strong>
                  <p>
                    {request?.reason ||
                      "Hồ sơ cần được bổ sung. Vui lòng kiểm tra thông tin và tài liệu xác minh."}
                  </p>
                </div>
              )}
              <form
                className="company-verification-form"
                onSubmit={async (event) => {
                  event.preventDefault();
                  const infoError = getVerificationInfoError(info);
                  if (infoError) {
                    toast(infoError, true);
                    return;
                  }
                  if (!evidence) {
                    setFileError("Vui lòng chọn giấy đăng ký doanh nghiệp.");
                    return;
                  }
                  if (
                    await run(
                      service.submitCompanyVerification(info, evidence),
                      "Đã gửi hồ sơ xác minh. Vui lòng chờ quản trị viên xét duyệt.",
                    )
                  ) {
                    setEvidence("");
                  }
                }}
              >
                <VerificationInfoFields
                  value={info}
                  onChange={setInfo}
                  disabled={busy}
                />
                <div className="company-verification-file-field">
                  <Field
                    label="Logo doanh nghiệp"
                    type="file"
                    accept=".jpg,.jpeg,.png,.webp"
                    disabled={busy}
                    hint="Không bắt buộc · JPG, PNG hoặc WebP · tối đa 2 MB. Chỉ lưu tên tệp, chưa tải ảnh lên máy chủ."
                    onChange={(event) => {
                      const file = event.target.files?.[0];
                      setLogoError("");
                      setInfo((current) => ({ ...current, logoFileName: "" }));
                      if (!file) return;
                      try {
                        validateFile(file, "image");
                        setInfo((current) => ({
                          ...current,
                          logoFileName: file.name,
                        }));
                      } catch (error) {
                        const message =
                          error instanceof Error
                            ? error.message
                            : "Logo không hợp lệ.";
                        setLogoError(message);
                        event.target.value = "";
                        toast(message, true);
                      }
                    }}
                  />
                  {info.logoFileName && (
                    <p className="company-verification-selected-file">
                      <CheckCircle2 size={17} />
                      <span>{info.logoFileName}</span>
                    </p>
                  )}
                  {logoError && (
                    <p className="company-verification-file-error" role="alert">
                      {logoError}
                    </p>
                  )}
                </div>
                <div className="company-verification-file-field">
                  <Field
                    label="Giấy đăng ký doanh nghiệp"
                    type="file"
                    accept=".pdf,.docx"
                    required
                    disabled={busy}
                    hint="PDF hoặc DOCX · tối đa 10 MB"
                    onChange={(event) => {
                      const file = event.target.files?.[0];
                      setEvidence("");
                      setFileError("");
                      if (!file) return;
                      try {
                        validateFile(file, "document");
                        if (!/\.(pdf|docx)$/i.test(file.name))
                          throw new Error(
                            "Vui lòng chọn tài liệu PDF hoặc DOCX.",
                          );
                        setEvidence(file.name);
                      } catch (error) {
                        const message =
                          error instanceof Error
                            ? error.message
                            : "Tài liệu không hợp lệ.";
                        setFileError(message);
                        event.target.value = "";
                        toast(message, true);
                      }
                    }}
                  />
                  {evidence && (
                    <p className="company-verification-selected-file">
                      <CheckCircle2 size={17} />
                      <span>{evidence}</span>
                    </p>
                  )}
                  {fileError && (
                    <p className="company-verification-file-error" role="alert">
                      {fileError}
                    </p>
                  )}
                </div>
                <p className="company-verification-note">
                  Đã lưu tên tài liệu. Tệp chưa được tải lên máy chủ.
                </p>
                <div className="company-verification-form-actions">
                  <Button type="submit" disabled={busy || !evidence}>
                    {busy
                      ? "Đang gửi…"
                      : status === "rejected"
                        ? "Gửi lại yêu cầu"
                        : "Gửi yêu cầu xác minh"}
                    <ArrowRight size={18} />
                  </Button>
                </div>
              </form>
            </div>
          )}
        </Card>
        <aside className="company-verification-sidebar">
          <Card>
            <h2>Quy trình xác minh</h2>
            <VerificationSteps
              submitted={status === "pending" || status === "approved"}
              approved={status === "approved"}
            />
            <div className="company-verification-access-note">
              <LockKeyhole size={19} />
              <p>
                Chỉ doanh nghiệp đã được duyệt mới được đăng tin tuyển dụng,
                đăng bài viết và sử dụng các công cụ tuyển dụng.
              </p>
            </div>
          </Card>
        </aside>
      </div>
    </div>
  );
}
