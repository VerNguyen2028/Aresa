"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { ArrowUpRight, Building2, Flag, Users } from "lucide-react";
import { useCallback, useEffect, useState, type FormEvent } from "react";
import { useApp } from "@/components/provider";
import { Badge, Button, ButtonLink, Card, Empty, FormActions, Modal, PageHeading, TextArea } from "@/components/ui";
import { adminAccountsApi } from "@/services/admin-accounts-api";
import { govApi, type ModerationAction, type Report, type ReportStatus } from "@/services/gov-api";
import { isOrgId, orgApi } from "@/services/org-api";
import { ResourceStatus, useOrgResource } from "./api-company";
import "./api-admin.css";

const reportStatuses: Record<ReportStatus, string> = {
  PENDING: "Chờ xử lý",
  IN_REVIEW: "Đang xem xét",
  RESOLVED: "Đã xử lý",
  DISMISSED: "Đã bác bỏ",
};
const reasonNames: Record<string, string> = {
  SPAM: "Spam",
  FRAUD: "Lừa đảo",
  INAPPROPRIATE: "Nội dung không phù hợp",
  OTHER: "Lý do khác",
};

const targetLabel = (target: Report["targetType"]) => target === "POST" ? "Bài viết" : "Doanh nghiệp";
const date = (value: string) => new Date(value).toLocaleString("vi-VN");
const number = new Intl.NumberFormat("vi-VN");

const verificationTotals = async (signal: AbortSignal) => {
  const [pending, approved, rejected] = await Promise.all([
    orgApi.verifications("PENDING", 0, signal, 4),
    orgApi.verifications("APPROVED", 0, signal, 1),
    orgApi.verifications("REJECTED", 0, signal, 1),
  ]);
  return { pending, approved: approved.total, rejected: rejected.total };
};

function Metrics({ values }: { values: [string, number][] }) {
  return <dl className="admin-live-metrics">{values.map(([label, count]) => (
    <div key={label}><dt>{label}</dt><dd data-empty={count === 0}>{number.format(count)}</dd></div>
  ))}</dl>;
}

function Dashboard() {
  const accounts = useOrgResource(adminAccountsApi.summary);
  const verifications = useOrgResource(verificationTotals);
  const reports = useOrgResource(govApi.summary);
  return (
    <div className="stack">
      <PageHeading title="Tổng quan quản trị" description="Theo dõi tài khoản và các hồ sơ cần xử lý." />
      <div className="admin-live-grid">
        <Card className="admin-live-card">
          <div className="admin-live-title"><Users aria-hidden="true" /><h2>Tài khoản</h2></div>
          <ResourceStatus {...accounts} />
          {accounts.value && !accounts.loading && !accounts.error && <Metrics values={[
            ["Ứng viên", accounts.value.members], ["Doanh nghiệp", accounts.value.companies],
            ["Đang khóa", accounts.value.locked],
          ]} />}
          <Link href="/admin/accounts">Quản lý tài khoản <ArrowUpRight size={15} aria-hidden="true" /></Link>
        </Card>
        <Card className="admin-live-card">
          <div className="admin-live-title"><Building2 aria-hidden="true" /><h2>Xác minh doanh nghiệp</h2></div>
          <ResourceStatus {...verifications} />
          {verifications.value && !verifications.loading && !verifications.error && <Metrics values={[
            ["Chờ xét duyệt", verifications.value.pending.total], ["Đã duyệt", verifications.value.approved],
            ["Cần bổ sung", verifications.value.rejected],
          ]} />}
          <Link href="/admin/requests">Xem hồ sơ xác minh <ArrowUpRight size={15} aria-hidden="true" /></Link>
        </Card>
        <Card className="admin-live-card">
          <div className="admin-live-title"><Flag aria-hidden="true" /><h2>Báo cáo vi phạm</h2></div>
          <ResourceStatus {...reports} />
          {reports.value && !reports.loading && !reports.error && <Metrics values={[
            ["Chờ xử lý", reports.value.PENDING], ["Đang xem xét", reports.value.IN_REVIEW],
            ["Đã xử lý", reports.value.RESOLVED], ["Đã bác bỏ", reports.value.DISMISSED],
          ]} />}
          <Link href="/admin/reports">Xem báo cáo <ArrowUpRight size={15} aria-hidden="true" /></Link>
        </Card>
      </div>
      {verifications.value && !verifications.loading && !verifications.error && (
        <section className="admin-review-list">
          <div className="between wrap">
            <h2>Hồ sơ chờ xét duyệt</h2>
            <Link href="/admin/requests">Xem tất cả <ArrowUpRight size={15} aria-hidden="true" /></Link>
          </div>
          {verifications.value.pending.items.map(item =>
            <Link key={item.companyId} href={"/admin/requests/detail?id=" + encodeURIComponent(item.companyId)}>
              <strong>{typeof item.businessInfo.legalName === "string" && item.businessInfo.legalName.trim() || "Yêu cầu xác minh"}</strong>
              <time dateTime={item.submittedAt}>{date(item.submittedAt)}</time>
              <span>Xem hồ sơ <ArrowUpRight size={15} aria-hidden="true"/></span>
            </Link>)}
          {!verifications.value.pending.total && <p className="muted">Không còn hồ sơ chờ xét duyệt.</p>}
        </section>
      )}
    </div>
  );
}

function Reports() {
  const [status, setStatus] = useState<ReportStatus | "">("");
  const [page, setPage] = useState(0);
  const state = useOrgResource(useCallback((signal: AbortSignal) => govApi.list(status, page, signal), [status, page]));
  return (
    <div className="stack">
      <PageHeading title="Báo cáo vi phạm" description="Xem và xử lý báo cáo về bài viết hoặc doanh nghiệp." />
      <label className="field admin-live-filter">
        <span>Trạng thái báo cáo</span>
        <select value={status} onChange={(event) => { setStatus(event.target.value as ReportStatus | ""); setPage(0); }}>
          <option value="">Tất cả</option>
          {Object.entries(reportStatuses).map(([key, label]) => <option key={key} value={key}>{label}</option>)}
        </select>
      </label>
      <ResourceStatus {...state} />
      {state.value && !state.loading && !state.error && (
        <>
          <Card className="no-padding">
            {state.value.items.length ? (
              <div className="table-scroll" role="region" aria-label="Danh sách báo cáo" tabIndex={0}>
                <table className="data-table">
                  <thead><tr><th>Đối tượng</th><th>Lý do</th><th>Ngày gửi</th><th>Trạng thái</th><th>Thao tác</th></tr></thead>
                  <tbody>{state.value.items.map((report) => (
                    <tr key={report.id}>
                      <td>{targetLabel(report.targetType)}</td>
                      <td>{reasonNames[report.reasonCode] ?? report.reasonCode}</td>
                      <td>{date(report.createdAt)}</td>
                      <td><Badge tone={report.status === "PENDING" ? "amber" : "blue"}>{reportStatuses[report.status]}</Badge></td>
                      <td><Link href={`/admin/reports/detail?id=${report.id}`}>Xem báo cáo</Link></td>
                    </tr>
                  ))}</tbody>
                </table>
              </div>
            ) : <Empty title="Không có báo cáo ở trạng thái này" />}
          </Card>
          {state.value.totalPages > 1 && (
            <div className="between wrap">
              <Button variant="secondary" disabled={page === 0} onClick={() => setPage(page - 1)}>Trang trước</Button>
              <span>Trang {page + 1}/{state.value.totalPages}</span>
              <Button variant="secondary" disabled={page + 1 >= state.value.totalPages} onClick={() => setPage(page + 1)}>Trang sau</Button>
            </div>
          )}
        </>
      )}
    </div>
  );
}

function ReportDetail({ id }: { id: string }) {
  const { toast } = useApp();
  const state = useOrgResource(useCallback((signal: AbortSignal) => govApi.detail(id, signal), [id]));
  const [action, setAction] = useState<"KEEP" | "REMOVE">("KEEP");
  const [confirmRemoval, setConfirmRemoval] = useState(false);
  const [reason, setReason] = useState("");
  const [pending, setPending] = useState(false);
  const [error, setError] = useState("");
  const [retry, setRetry] = useState<{ payload: string; operationId: string }>();
  const report = state.value;
  const isPost = report?.targetType === "POST";
  const canDecide = !!report?.caseId && report.caseVersion !== null && ["PENDING", "IN_REVIEW"].includes(report.status);
  const canRemove = !!report?.caseId && isPost && report.caseVersion !== null &&
    (canDecide || (report.status === "RESOLVED" && report.decisionAction === "REMOVE"));
  const awaitingDelivery = isPost && report?.enforcementState === "PENDING";
  const applied = report?.enforcementState === "APPLIED";
  const removed = applied && report?.decisionAction === "REMOVE_NOW";
  const reload = state.reload;

  useEffect(() => {
    if (!awaitingDelivery || pending || confirmRemoval) return;
    const timer = window.setInterval(reload, 5000);
    return () => window.clearInterval(timer);
  }, [awaitingDelivery, confirmRemoval, pending, reload]);

  async function decide(next: ModerationAction) {
    if (pending || !report?.caseId || report.caseVersion === null || (next !== "KEEP" && !reason.trim())) return;
    const payload = JSON.stringify([report.caseVersion, next, reason.trim()]);
    const operationId = retry?.payload === payload ? retry.operationId : crypto.randomUUID();
    setRetry({ payload, operationId });
    setPending(true);
    setError("");
    try {
      await govApi.decide(report.caseId, report.caseVersion, next, reason.trim(), operationId);
      setConfirmRemoval(false);
      setReason("");
      toast(next === "KEEP" ? "Đã bác báo cáo." : "Đã ghi nhận quyết định. Đang thực thi.");
      state.reload();
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : "Chưa lưu được quyết định.");
    } finally {
      setPending(false);
    }
  }

  return (
    <div className="stack">
      <PageHeading title="Chi tiết báo cáo vi phạm" back="/admin/reports" />
      <ResourceStatus {...state} />
      {report && !state.error && (
        <Card className="stack">
          <div className="between wrap">
            <h2>{targetLabel(report.targetType)} bị báo cáo</h2>
            <Badge tone={report.status === "PENDING" ? "amber" : "blue"}>{reportStatuses[report.status]}</Badge>
          </div>
          <dl className="info-list">
            <div><dt>Lý do báo cáo</dt><dd>{reasonNames[report.reasonCode] ?? report.reasonCode}</dd></div>
            <div><dt>Ngày gửi</dt><dd>{date(report.createdAt)}</dd></div>
            <div><dt>Mô tả</dt><dd className="pre-line">{report.description || "Không có nội dung bổ sung."}</dd></div>
          </dl>
          {!removed && (
            <ButtonLink variant="secondary" href={isPost
              ? `/posts/detail?id=${report.targetId}`
              : `/companies/lumi?companyId=${report.targetId}`}>Mở đối tượng được báo cáo</ButtonLink>
          )}
          {awaitingDelivery && <p role="status">
            {report.decisionAction === "REMOVE_NOW" ? "Đang gỡ bài và gửi thông báo." : "Đang gửi yêu cầu gỡ bài."}
          </p>}
          {removed && <p role="status">Đã gỡ bài và gửi thông báo.</p>}
          {applied && report.decisionAction === "REMOVE" && <p role="status">Đã gửi yêu cầu tự gỡ bài.</p>}
          {report.enforcementState === "FAILED" && <p role="alert">Không thể thực thi vì không tìm thấy bài viết hoặc doanh nghiệp nhận thông báo.</p>}
          {(canDecide || canRemove) && (
            <form className="stack" onSubmit={(event: FormEvent) => {
              event.preventDefault();
              if (canDecide) void decide(action);
            }}>
              {canDecide && isPost && (
                <label className="field">
                  <span>Quyết định kiểm duyệt</span>
                  <select value={action} onChange={(event) => setAction(event.target.value as "KEEP" | "REMOVE")} disabled={pending}>
                    <option value="KEEP">Bác báo cáo, giữ nội dung</option>
                    <option value="REMOVE">Yêu cầu doanh nghiệp tự gỡ bài</option>
                  </select>
                </label>
              )}
              <TextArea label="Lý do xử lý" value={reason} maxLength={500}
                required={!canDecide || action === "REMOVE"} onChange={(event) => setReason(event.target.value)} disabled={pending} />
              {error && !confirmRemoval && <p role="alert">{error}</p>}
              <FormActions>
                {canDecide && (
                  <Button type="submit" disabled={pending || (action === "REMOVE" && !reason.trim())}>
                    {pending ? "Đang lưu…" : action === "REMOVE" ? "Gửi yêu cầu gỡ bài" : "Bác báo cáo"}
                  </Button>
                )}
                {canRemove && (
                  <Button type="button" variant="danger" disabled={pending || !reason.trim()} onClick={() => {
                    setError("");
                    setConfirmRemoval(true);
                  }}>Gỡ bài ngay</Button>
                )}
              </FormActions>
            </form>
          )}
          {confirmRemoval && (
            <Modal title="Gỡ bài viết ngay?" onClose={() => { if (!pending) setConfirmRemoval(false); }}>
              <p>Bài viết sẽ biến mất khỏi bảng tin. Hệ thống sẽ gửi thông báo và lý do xử lý cho người quản lý bài viết.</p>
              {error && <p role="alert">{error}</p>}
              <FormActions>
                <Button variant="secondary" disabled={pending} onClick={() => setConfirmRemoval(false)}>Hủy</Button>
                <Button variant="danger" disabled={pending} onClick={() => void decide("REMOVE_NOW")}>
                  {pending ? "Đang xử lý…" : "Xác nhận gỡ bài"}
                </Button>
              </FormActions>
            </Modal>
          )}
        </Card>
      )}
    </div>
  );
}

export function ApiAdmin({ mode }: { mode?: string }) {
  const params = useSearchParams();
  if (mode === "reports") return <Reports />;
  if (mode === "report") {
    const id = params.get("id");
    return id && isOrgId(id) ? <ReportDetail id={id} /> : <Empty title="Mã báo cáo không hợp lệ" />;
  }
  return <Dashboard />;
}
