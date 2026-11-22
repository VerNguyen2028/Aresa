"use client";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useState } from "react";
import {
  ArrowRight,
  ArrowUpRight,
  Briefcase,
  Building2,
  Flag,
  FileText,
  History,
  Sparkles,
  UserRound,
  Users,
} from "lucide-react";
import {
  Avatar,
  Badge,
  Button,
  Card,
  Empty,
  FormActions,
  Modal,
  PageHeading,
  TextArea,
} from "@/components/ui";
import { useApp } from "@/components/provider";
import {
  AdminFilters,
  AdminIdentity,
  AdminStatus,
  adminStatusCounts,
} from "@/components/admin-display";
import { service } from "@/services/aresa-service";
import type { Account } from "@/types";
import {
  getCompanyAccountSlug,
  getCompanyProfile,
} from "@/lib/company-workspaces";
import { VerificationInfoDetails } from "./verification-info";
export default function Admin({ mode }: { mode?: string }) {
  const { data, run, busy } = useApp();
  const params = useSearchParams();
  const [search, setSearch] = useState("");
  const [tab, setTab] = useState("Tất cả");
  const [reason, setReason] = useState("");
  const [decision, setDecision] = useState<string | null>(null);
  const [accountType, setAccountType] = useState(
    params.get("type") === "company" ? "Quản trị doanh nghiệp" : "Thành viên",
  );
  const [selectedAccount, setSelectedAccount] = useState<Account | null>(null);
  const id = params.get("id");
  const account = data.accounts.find((a) => a.id === (id ?? "acc1"));
  const report = data.reports.find((r) => r.id === (id ?? "r1"));
  const request = data.requests.find((r) => r.id === (id ?? "req1"));
  const accountDecision = mode === "account" || mode === "accounts";
  const targetAccount = mode === "accounts" ? selectedAccount : account;
  const decisionLabel = accountDecision
    ? decision === "Đang hoạt động"
      ? "Mở khóa tài khoản"
      : decision === "Đã xóa"
        ? "Xóa tài khoản"
        : "Khóa tài khoản"
    : decision;
  const manageAccount = (target: Account, next: string) => {
    setSelectedAccount(target);
    setReason("");
    setDecision(next);
  };
  const decisionModal = decision && (
    <Modal title="Xác nhận xử lý" onClose={() => setDecision(null)}>
      <div className="stack">
        <p>
          Thao tác: <strong>{decisionLabel}</strong>
        </p>
        {accountDecision && targetAccount && (
          <p>
            <strong>{targetAccount.name}</strong> · {targetAccount.email}
          </p>
        )}
        <p className="muted small">
          {accountDecision && decision === "Đã xóa"
            ? "Tài khoản sẽ bị xóa khỏi danh sách và không thể đăng nhập lại. Lịch sử ứng tuyển và tuyển dụng được giữ lại."
            : "Quyết định và lý do sẽ được ghi vào lịch sử quản trị."}
        </p>
        <TextArea
          label="Lý do xử lý"
          value={reason}
          onChange={(e) => setReason(e.target.value)}
          required
          maxLength={1000}
        />
        <FormActions>
          <Button variant="secondary" onClick={() => setDecision(null)}>
            Hủy
          </Button>
          <Button
            disabled={busy || !reason.trim()}
            onClick={async () => {
              const kind = accountDecision
                ? "account"
                : mode === "report"
                  ? "report"
                  : "request";
              const target = accountDecision
                ? targetAccount
                : mode === "report"
                  ? report
                  : request;
              if (
                target &&
                (await run(
                  service.moderate(kind, target.id, decision, reason),
                  "Đã lưu quyết định",
                ))
              ) {
                setDecision(null);
                setReason("");
              }
            }}
          >
            Xác nhận
          </Button>
        </FormActions>
      </div>
    </Modal>
  );
  if (mode === "account") {
    if (!account || account.status === "Đã xóa")
      return <Empty title="Không tìm thấy tài khoản" />;
    return (
      <>
        <PageHeading
          title="Chi tiết tài khoản"
          back={
            account.role === "Quản trị doanh nghiệp"
              ? "/admin/accounts?type=company"
              : "/admin/accounts"
          }
        />
        <div className="detail-layout">
          <Card>
            <div className="row">
              <Avatar name={account.name} size="lg" />
              <div>
                <h2>{account.name}</h2>
                <p className="muted small">{account.email}</p>
              </div>
            </div>
            <dl className="info-list section-gap">
              <div>
                <dt>Vai trò</dt>
                <dd>{account.role}</dd>
              </div>
              <div>
                <dt>Tham gia</dt>
                <dd>{account.joined}</dd>
              </div>
              <div>
                <dt>Trạng thái</dt>
                <dd>
                  <AdminStatus value={account.status} />
                </dd>
              </div>
            </dl>
            {account.reason && (
              <div className="notice-box amber">
                Lý do gần nhất: {account.reason}
              </div>
            )}
          </Card>
          <Card>
            <h3>Quản lý truy cập</h3>
            <p className="muted small space-top">
              Khóa tài khoản khi có vi phạm được xác định. Ghi rõ lý do để có
              thể xem lại.
            </p>
            <Button
              className="full space-top"
              variant={account.status === "Đã khóa" ? "secondary" : "danger"}
              disabled={busy || account.role === "Quản trị hệ thống"}
              onClick={() =>
                manageAccount(
                  account,
                  account.status === "Đã khóa" ? "Đang hoạt động" : "Đã khóa",
                )
              }
            >
              {account.status === "Đã khóa"
                ? "Mở khóa tài khoản"
                : "Khóa tài khoản"}
            </Button>
            <Button
              className="full space-top"
              variant="danger"
              disabled={busy || account.role === "Quản trị hệ thống"}
              onClick={() => manageAccount(account, "Đã xóa")}
            >
              Xóa tài khoản
            </Button>
            {account.email === data.session?.email && (
              <p className="small muted space-top">
                Đây là tài khoản bạn đang sử dụng.
              </p>
            )}
          </Card>
        </div>
        {decisionModal}
      </>
    );
  }
  if (mode === "report") {
    if (!report) return <Empty title="Không tìm thấy báo cáo" />;
    return (
      <>
        <PageHeading
          title="Xem xét báo cáo"
          description={`Báo cáo ${report.id} · ${report.date}`}
          back="/admin/reports"
        />
        <div className="detail-layout">
          <div className="stack">
            <Card>
              <div className="between">
                <Badge tone="amber">{report.type}</Badge>
                <AdminStatus value={report.status} />
              </div>
              <h2 className="space-top">{report.target}</h2>
              <p className="small muted space-top">
                Người đăng: {report.author}
              </p>
              <div className="comment section-gap">
                <p className="pre-line">{report.content}</p>
              </div>
            </Card>
            <Card>
              <h3>Thông tin báo cáo</h3>
              <dl className="info-list section-gap">
                <div>
                  <dt>Nguồn</dt>
                  <dd>{report.source}</dd>
                </div>
                <div>
                  <dt>Lý do</dt>
                  <dd>{report.reason}</dd>
                </div>
              </dl>
              {report.resolution && (
                <p className="notice-box">Kết quả: {report.resolution}</p>
              )}
            </Card>
          </div>
          <Card>
            <h3>Quyết định xử lý</h3>
            <p className="small muted space-top">
              Đọc ngữ cảnh và lý do trước khi đưa ra quyết định.
            </p>
            {report.status === "Chờ xử lý" ? (
              <div className="stack-sm section-gap">
                <Button variant="danger" onClick={() => setDecision("Đã gỡ")}>
                  Gỡ nội dung vi phạm
                </Button>
                <Button
                  variant="secondary"
                  onClick={() => setDecision("Đã bỏ qua")}
                >
                  Bỏ qua báo cáo
                </Button>
              </div>
            ) : (
              <div className="notice-box section-gap">
                Báo cáo này đã được xử lý.
              </div>
            )}
          </Card>
        </div>
        {decisionModal}
      </>
    );
  }
  if (mode === "request") {
    if (!request) return <Empty title="Không tìm thấy yêu cầu" />;
    return (
      <>
        <PageHeading
          title="Xét duyệt yêu cầu"
          description={request.company}
          back="/admin/requests"
        />
        <div className="detail-layout">
          <Card>
            <div className="row">
              <Avatar name={request.company} size="lg" square />
              <div>
                <h2>{request.company}</h2>
                <p className="muted small">
                  Yêu cầu {request.kind.toLowerCase()}
                </p>
              </div>
            </div>
            <dl className="info-list section-gap">
              <div>
                <dt>Người gửi</dt>
                <dd>{request.sender}</dd>
              </div>
              <div>
                <dt>Email người gửi</dt>
                <dd>{request.senderEmail || "Chưa cung cấp"}</dd>
              </div>
              <div>
                <dt>Ngày gửi</dt>
                <dd>{request.date}</dd>
              </div>
              <div>
                <dt>Trạng thái</dt>
                <dd>
                  <AdminStatus value={request.status} />
                </dd>
              </div>
            </dl>
            {request.kind === "Xác minh" && (
              <div className="section-gap">
                <VerificationInfoDetails
                  info={request.businessInfo}
                  legalName={request.company}
                  taxId={request.tax}
                />
              </div>
            )}
            <h3 className="section-gap">
              {request.kind === "Xác minh"
                ? "Giấy chứng nhận đăng ký doanh nghiệp"
                : "Tài liệu đính kèm"}
            </h3>
            <div className="file-row">
              <FileText size={25} />
              <span className="small">{request.evidence}</span>
            </div>
            <p className="small muted space-top">
              Hiện lưu tên tài liệu. Chưa kết nối dịch vụ lưu trữ để xem nội
              dung tệp.
            </p>
            {request.reason && (
              <div className="notice-box section-gap">
                Nhận xét: {request.reason}
              </div>
            )}
          </Card>
          <Card>
            <h3>Kết quả xét duyệt</h3>
            {request.kind === "Xác minh" && (
              <p className="small muted space-top">
                Khi được phê duyệt, doanh nghiệp có thể đăng tin tuyển dụng,
                đăng bài viết và liên hệ ứng viên.
              </p>
            )}
            {request.status === "Chờ xét duyệt" ? (
              <div className="stack-sm section-gap">
                <Button onClick={() => setDecision("Đã phê duyệt")}>
                  Phê duyệt yêu cầu
                </Button>
                <Button
                  variant="danger"
                  onClick={() => setDecision("Đã từ chối")}
                >
                  Từ chối
                </Button>
              </div>
            ) : (
              <div className="notice-box section-gap">
                Yêu cầu đã được xử lý.
              </div>
            )}
          </Card>
        </div>
        {decisionModal}
      </>
    );
  }
  if (mode === "accounts") {
    const accounts = data.accounts.filter((a) => a.status !== "Đã xóa");
    const groupAccounts = accounts.filter((a) => a.role === accountType);
    const items = groupAccounts.filter(
      (a) =>
        `${a.name} ${a.email}`.toLowerCase().includes(search.toLowerCase()) &&
        (tab === "Tất cả" || a.status === tab),
    );
    return (
      <>
        <PageHeading
          title="Quản lý tài khoản"
          description="Quản lý riêng tài khoản ứng viên và tài khoản doanh nghiệp."
        />
        <div
          className="admin-account-types"
          role="tablist"
          aria-label="Loại tài khoản"
        >
          {[
            {
              label: "Tài khoản ứng viên",
              value: "Thành viên",
              Icon: UserRound,
            },
            {
              label: "Tài khoản doanh nghiệp",
              value: "Quản trị doanh nghiệp",
              Icon: Briefcase,
            },
          ].map(({ label, value, Icon }) => (
            <button
              type="button"
              role="tab"
              key={value}
              aria-selected={accountType === value}
              onClick={() => {
                setAccountType(value);
                setTab("Tất cả");
                setSearch("");
              }}
            >
              <span className="admin-type-icon" aria-hidden="true">
                <Icon size={20} />
              </span>
              <span>
                <strong>{label}</strong>
                <small aria-hidden="true">
                  {accounts.filter((a) => a.role === value).length} tài khoản
                </small>
              </span>
            </button>
          ))}
        </div>
        <h2 className="admin-list-heading">
          {accountType === "Thành viên"
            ? "Quản lý tài khoản ứng viên"
            : "Quản lý tài khoản doanh nghiệp"}
        </h2>
        <AdminFilters
          statuses={["Tất cả", "Đang hoạt động", "Đã khóa"]}
          counts={adminStatusCounts(groupAccounts)}
          value={tab}
          onChange={setTab}
          search={search}
          onSearch={setSearch}
          placeholder="Tên hoặc email tài khoản"
        />
        <Card className="no-padding admin-table">
          <div
            className="table-scroll"
            role="region"
            aria-label="Danh sách tài khoản"
            tabIndex={0}
          >
            <table
              className="data-table account-management-table admin-responsive-table"
              role="table"
            >
              <thead role="rowgroup">
                <tr role="row">
                  <th role="columnheader">Tài khoản</th>
                  {accountType === "Quản trị doanh nghiệp" && (
                    <th role="columnheader">Doanh nghiệp</th>
                  )}
                  <th role="columnheader">Trạng thái</th>
                  <th role="columnheader">Ngày tham gia</th>
                  <th role="columnheader">Thao tác</th>
                </tr>
              </thead>
              <tbody role="rowgroup">
                {items.map((a) => (
                  <tr key={a.id} role="row">
                    <td role="cell" className="admin-account-name">
                      <AdminIdentity name={a.name} detail={a.email} />
                    </td>
                    {accountType === "Quản trị doanh nghiệp" && (
                      <td role="cell" className="admin-account-company">
                        {getCompanyProfile(data, getCompanyAccountSlug(a) ?? "")
                          ?.name ?? "Chưa có trang doanh nghiệp"}
                      </td>
                    )}
                    <td role="cell" className="admin-account-status">
                      <AdminStatus value={a.status} />
                    </td>
                    <td role="cell" className="admin-account-date">
                      <span>Tham gia </span>
                      {a.joined}
                    </td>
                    <td role="cell" className="admin-account-actions">
                      <div className="row">
                        <Link href={`/admin/accounts/detail?id=${a.id}`}>
                          Chi tiết
                        </Link>
                        <Button
                          variant="secondary"
                          disabled={busy}
                          onClick={() =>
                            manageAccount(
                              a,
                              a.status === "Đã khóa"
                                ? "Đang hoạt động"
                                : "Đã khóa",
                            )
                          }
                        >
                          {a.status === "Đã khóa" ? "Mở khóa" : "Khóa"}
                        </Button>
                        <Button
                          variant="danger"
                          disabled={busy}
                          onClick={() => manageAccount(a, "Đã xóa")}
                        >
                          Xóa
                        </Button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {!items.length && <Empty title="Không có tài khoản phù hợp" />}
          <div className="table-caption">{items.length} tài khoản</div>
        </Card>
        {decisionModal}
      </>
    );
  }
  if (mode === "reports") {
    const items = data.reports.filter(
      (r) =>
        `${r.target} ${r.reason}`
          .toLowerCase()
          .includes(search.toLowerCase()) &&
        (tab === "Tất cả" || r.status === tab),
    );
    return (
      <>
        <PageHeading
          title="Báo cáo vi phạm"
          description="Xem xét nội dung được cộng đồng và hệ thống báo cáo."
        />
        <AdminFilters
          statuses={["Tất cả", "Chờ xử lý", "Đã gỡ", "Đã bỏ qua"]}
          counts={adminStatusCounts(data.reports)}
          value={tab}
          onChange={setTab}
          search={search}
          onSearch={setSearch}
          placeholder="Tìm báo cáo"
        />
        <Card className="no-padding admin-table">
          <div
            className="table-scroll"
            role="region"
            aria-label="Danh sách báo cáo vi phạm"
            tabIndex={0}
          >
            <table className="data-table admin-responsive-table" role="table">
              <thead role="rowgroup">
                <tr role="row">
                  <th role="columnheader">Nội dung</th>
                  <th role="columnheader">Nguồn</th>
                  <th role="columnheader">Trạng thái</th>
                  <th role="columnheader">Thao tác</th>
                </tr>
              </thead>
              <tbody role="rowgroup">
                {items.map((r) => (
                  <tr key={r.id} role="row">
                    <td role="cell" className="admin-account-name">
                      <strong>{r.target}</strong>
                      <small>
                        {r.type} · {r.date}
                      </small>
                    </td>
                    <td role="cell" className="admin-account-company">
                      <span className="admin-meta-chip">
                        {r.source.startsWith("AI") ? (
                          <Sparkles size={14} aria-hidden="true" />
                        ) : (
                          <UserRound size={14} aria-hidden="true" />
                        )}
                        {r.source}
                      </span>
                    </td>
                    <td role="cell" className="admin-account-status">
                      <AdminStatus value={r.status} />
                    </td>
                    <td role="cell" className="admin-account-actions">
                      <Link href={`/admin/reports/detail?id=${r.id}`}>
                        Xem xét <ArrowRight size={15} aria-hidden="true" />
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {!items.length && <Empty title="Không có báo cáo trong mục này" />}
          <div className="table-caption">{items.length} báo cáo</div>
        </Card>
      </>
    );
  }
  if (mode === "requests") {
    const items = data.requests.filter(
      (r) =>
        r.company.toLowerCase().includes(search.toLowerCase()) &&
        (tab === "Tất cả" || r.status === tab),
    );
    return (
      <>
        <PageHeading
          title="Yêu cầu doanh nghiệp"
          description="Xác minh và quản lý hoạt động các trang doanh nghiệp."
        />
        <AdminFilters
          statuses={["Tất cả", "Chờ xét duyệt", "Đã phê duyệt", "Đã từ chối"]}
          counts={adminStatusCounts(data.requests)}
          value={tab}
          onChange={setTab}
          search={search}
          onSearch={setSearch}
          placeholder="Tìm tên doanh nghiệp"
        />
        <Card className="no-padding admin-table">
          <div
            className="table-scroll"
            role="region"
            aria-label="Danh sách yêu cầu doanh nghiệp"
            tabIndex={0}
          >
            <table className="data-table admin-responsive-table" role="table">
              <thead role="rowgroup">
                <tr role="row">
                  <th role="columnheader">Doanh nghiệp</th>
                  <th role="columnheader">Loại yêu cầu</th>
                  <th role="columnheader">Ngày gửi</th>
                  <th role="columnheader">Trạng thái</th>
                  <th role="columnheader">Thao tác</th>
                </tr>
              </thead>
              <tbody role="rowgroup">
                {items.map((r) => (
                  <tr key={r.id} role="row">
                    <td role="cell" className="admin-account-name">
                      <AdminIdentity name={r.company} detail={r.sender} />
                    </td>
                    <td role="cell" className="admin-account-company">
                      <span className="admin-meta-chip">{r.kind}</span>
                    </td>
                    <td role="cell" className="admin-account-date">
                      {r.date}
                    </td>
                    <td role="cell" className="admin-account-status">
                      <AdminStatus value={r.status} />
                    </td>
                    <td role="cell" className="admin-account-actions">
                      <Link href={`/admin/requests/detail?id=${r.id}`}>
                        Xét duyệt <ArrowRight size={15} aria-hidden="true" />
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {!items.length && <Empty title="Không có yêu cầu trong mục này" />}
          <div className="table-caption">{items.length} yêu cầu</div>
        </Card>
      </>
    );
  }
  const pendingReports = data.reports.filter((r) => r.status === "Chờ xử lý");
  const pendingRequests = data.requests.filter(
    (r) => r.status === "Chờ xét duyệt",
  );
  return (
    <>
      <PageHeading
        title="Tổng quan hệ thống"
        description="Theo dõi tài khoản, báo cáo vi phạm và yêu cầu từ doanh nghiệp."
      />
      <dl className="admin-metrics">
        {[
          {
            title: "Tài khoản hoạt động",
            count: data.accounts.filter((a) => a.status === "Đang hoạt động")
              .length,
            Icon: Users,
          },
          {
            title: "Báo cáo chờ xử lý",
            count: pendingReports.length,
            Icon: Flag,
          },
          {
            title: "Yêu cầu chờ xét duyệt",
            count: pendingRequests.length,
            Icon: Building2,
          },
        ].map(({ title, count, Icon }) => (
          <div key={title}>
            <dt>
              {title}
              <span className="admin-metric-icon" aria-hidden="true">
                <Icon size={20} />
              </span>
            </dt>
            <dd>{count}</dd>
          </div>
        ))}
      </dl>
      <div className="admin-queues">
        <Card className="admin-queue">
          <div className="admin-queue-heading">
            <h2>
              <Building2 size={17} aria-hidden="true" /> Yêu cầu doanh nghiệp
            </h2>
            <Link
              href="/admin/requests"
              className="admin-queue-all"
              aria-label="Xem tất cả yêu cầu"
            >
              Xem tất cả <ArrowUpRight size={15} aria-hidden="true" />
            </Link>
          </div>
          <ul className="admin-queue-list">
            {pendingRequests.slice(0, 3).map((r) => (
              <li key={r.id}>
                <Link
                  href={`/admin/requests/detail?id=${r.id}`}
                  className="admin-queue-row"
                >
                  <Avatar name={r.company} square />
                  <div className="admin-queue-label">
                    <strong>{r.company}</strong>
                    <p>
                      {r.kind} · {r.date}
                    </p>
                  </div>
                  <AdminStatus value="Chờ duyệt" />
                  <ArrowRight size={16} aria-hidden="true" />
                </Link>
              </li>
            ))}
            {!pendingRequests.length && (
              <li className="admin-queue-empty">Không có yêu cầu đang chờ.</li>
            )}
          </ul>
        </Card>
        <Card className="admin-queue">
          <div className="admin-queue-heading">
            <h2>
              <Flag size={17} aria-hidden="true" /> Báo cáo cần xem xét
            </h2>
            <Link
              href="/admin/reports"
              className="admin-queue-all"
              aria-label="Xem tất cả báo cáo"
            >
              Xem tất cả <ArrowUpRight size={15} aria-hidden="true" />
            </Link>
          </div>
          <ul className="admin-queue-list">
            {pendingReports.slice(0, 3).map((r) => (
              <li key={r.id}>
                <Link
                  href={`/admin/reports/detail?id=${r.id}`}
                  className="admin-queue-row"
                >
                  <span className="admin-flag-icon" aria-hidden="true">
                    <Flag size={16} />
                  </span>
                  <div className="admin-queue-label">
                    <strong>{r.target}</strong>
                    <p>{r.reason}</p>
                  </div>
                  <ArrowRight size={16} aria-hidden="true" />
                </Link>
              </li>
            ))}
            {!pendingReports.length && (
              <li className="admin-queue-empty">Không có báo cáo đang chờ.</li>
            )}
          </ul>
        </Card>
      </div>
      <Card className="admin-audit">
        <div className="admin-queue-heading">
          <h2>
            <History size={17} aria-hidden="true" /> Lịch sử quản trị
          </h2>
        </div>
        <ol className="admin-audit-list">
          {!data.audit.length && (
            <li className="admin-queue-empty">Chưa có thao tác quản trị.</li>
          )}
          {data.audit.slice(0, 8).map((a, i) => (
            <li key={i}>{a}</li>
          ))}
        </ol>
      </Card>
    </>
  );
}
