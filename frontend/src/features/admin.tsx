"use client";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useState } from "react";
import {
  ArrowRight,
  ShieldCheck,
  Users,
  Flag,
  Building2,
  FileText,
} from "lucide-react";
import {
  Avatar,
  Badge,
  Button,
  ButtonLink,
  Card,
  Empty,
  FormActions,
  Modal,
  PageHeading,
  SearchInput,
  Status,
  Tabs,
  TextArea,
} from "@/components/ui";
import { useApp } from "@/components/provider";
import { service } from "@/services/aresa-service";
import { VerificationInfoDetails } from "./verification-info";
export default function Admin({ mode }: { mode?: string }) {
  const { data, run, busy } = useApp();
  const params = useSearchParams();
  const [search, setSearch] = useState("");
  const [tab, setTab] = useState("Tất cả");
  const [reason, setReason] = useState("");
  const [decision, setDecision] = useState<string | null>(null);
  const id = params.get("id");
  const account = data.accounts.find((a) => a.id === (id ?? "acc1"));
  const report = data.reports.find((r) => r.id === (id ?? "r1"));
  const request = data.requests.find((r) => r.id === (id ?? "req1"));
  const decisionModal = decision && (
    <Modal title="Xác nhận xử lý" onClose={() => setDecision(null)}>
      <div className="stack">
        <p>
          Thao tác: <strong>{decision}</strong>
        </p>
        <p className="muted small">
          Quyết định và lý do sẽ được ghi vào lịch sử quản trị của bản trải
          nghiệm.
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
              const kind =
                mode === "account"
                  ? "account"
                  : mode === "report"
                    ? "report"
                    : "request";
              const target =
                mode === "account"
                  ? account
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
    if (!account) return <Empty title="Không tìm thấy tài khoản" />;
    return (
      <>
        <PageHeading title="Chi tiết tài khoản" back="/admin/accounts" />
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
                  <Status value={account.status} />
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
              disabled={account.email === data.session?.email}
              onClick={() =>
                setDecision(
                  account.status === "Đã khóa" ? "Đang hoạt động" : "Đã khóa",
                )
              }
            >
              {account.status === "Đã khóa"
                ? "Mở khóa tài khoản"
                : "Khóa tài khoản"}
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
                <Status value={report.status} />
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
                  <Status value={request.status} />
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
    const items = data.accounts.filter(
      (a) =>
        `${a.name} ${a.email}`.toLowerCase().includes(search.toLowerCase()) &&
        (tab === "Tất cả" || a.status === tab),
    );
    return (
      <>
        <PageHeading
          title="Quản lý tài khoản"
          description="Tra cứu người dùng và trạng thái truy cập."
        />
        <Tabs
          items={["Tất cả", "Đang hoạt động", "Đã khóa"]}
          value={tab}
          onChange={setTab}
        />
        <div className="filter-bar">
          <SearchInput
            value={search}
            onChange={setSearch}
            placeholder="Tên hoặc email tài khoản"
          />
        </div>
        <Card className="no-padding">
          <div className="table-scroll">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Tài khoản</th>
                  <th>Vai trò</th>
                  <th>Trạng thái</th>
                  <th>Ngày tham gia</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {items.map((a) => (
                  <tr key={a.id}>
                    <td>
                      <strong>{a.name}</strong>
                      <small>{a.email}</small>
                    </td>
                    <td>{a.role}</td>
                    <td>
                      <Status value={a.status} />
                    </td>
                    <td>{a.joined}</td>
                    <td>
                      <Link href={`/admin/accounts/detail?id=${a.id}`}>
                        Chi tiết
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {!items.length && <Empty title="Không có tài khoản phù hợp" />}
          <div className="table-caption">{items.length} tài khoản</div>
        </Card>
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
        <Tabs
          items={["Tất cả", "Chờ xử lý", "Đã gỡ", "Đã bỏ qua"]}
          value={tab}
          onChange={setTab}
        />
        <div className="filter-bar">
          <SearchInput
            value={search}
            onChange={setSearch}
            placeholder="Tìm báo cáo"
          />
        </div>
        <Card className="no-padding">
          <div className="table-scroll">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Nội dung</th>
                  <th>Nguồn</th>
                  <th>Trạng thái</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {items.map((r) => (
                  <tr key={r.id}>
                    <td>
                      <strong>{r.target}</strong>
                      <small>
                        {r.type} · {r.date}
                      </small>
                    </td>
                    <td>{r.source}</td>
                    <td>
                      <Status value={r.status} />
                    </td>
                    <td>
                      <Link href={`/admin/reports/detail?id=${r.id}`}>
                        Xem xét
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {!items.length && <Empty title="Không có báo cáo trong mục này" />}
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
        <Tabs
          items={["Tất cả", "Chờ xét duyệt", "Đã phê duyệt", "Đã từ chối"]}
          value={tab}
          onChange={setTab}
        />
        <div className="filter-bar">
          <SearchInput
            value={search}
            onChange={setSearch}
            placeholder="Tìm tên doanh nghiệp"
          />
        </div>
        <Card className="no-padding">
          <div className="table-scroll">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Doanh nghiệp</th>
                  <th>Loại yêu cầu</th>
                  <th>Ngày gửi</th>
                  <th>Trạng thái</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {items.map((r) => (
                  <tr key={r.id}>
                    <td>
                      <strong>{r.company}</strong>
                      <small>{r.sender}</small>
                    </td>
                    <td>{r.kind}</td>
                    <td>{r.date}</td>
                    <td>
                      <Status value={r.status} />
                    </td>
                    <td>
                      <Link href={`/admin/requests/detail?id=${r.id}`}>
                        Xét duyệt
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {!items.length && <Empty title="Không có yêu cầu trong mục này" />}
        </Card>
      </>
    );
  }
  return (
    <>
      <PageHeading
        title="Tổng quan hệ thống"
        description="Tập trung vào các nội dung cần xử lý hôm nay."
      />
      <div className="stats-grid">
        <Card className="stat-card">
          <span>Tài khoản hoạt động</span>
          <strong>
            {data.accounts.filter((a) => a.status === "Đang hoạt động").length}
          </strong>
        </Card>
        <Card className="stat-card">
          <span>Báo cáo chờ xử lý</span>
          <strong>
            {data.reports.filter((r) => r.status === "Chờ xử lý").length}
          </strong>
        </Card>
        <Card className="stat-card">
          <span>Yêu cầu chờ xét duyệt</span>
          <strong>
            {data.requests.filter((r) => r.status === "Chờ xét duyệt").length}
          </strong>
        </Card>
      </div>
      <div className="two-columns">
        <Card>
          <div className="between">
            <h2>Cần xem xét</h2>
            <Flag size={19} className="muted" />
          </div>
          <div className="stack-sm section-gap">
            {data.reports
              .filter((r) => r.status === "Chờ xử lý")
              .slice(0, 3)
              .map((r) => (
                <Link
                  key={r.id}
                  href={`/admin/reports/detail?id=${r.id}`}
                  className="file-row"
                >
                  <div className="grow">
                    <strong className="small">{r.target}</strong>
                    <p className="small muted">{r.reason}</p>
                  </div>
                  <ArrowRight size={16} className="blue" />
                </Link>
              ))}
            {!data.reports.some((r) => r.status === "Chờ xử lý") && (
              <p className="muted small">Không có báo cáo đang chờ.</p>
            )}
          </div>
          <ButtonLink
            href="/admin/reports"
            variant="ghost"
            className="space-top"
          >
            Tất cả báo cáo
            <ArrowRight size={15} />
          </ButtonLink>
        </Card>
        <Card>
          <div className="between">
            <h2>Yêu cầu doanh nghiệp</h2>
            <Building2 size={20} className="muted" />
          </div>
          <div className="stack-sm section-gap">
            {data.requests
              .filter((r) => r.status === "Chờ xét duyệt")
              .slice(0, 3)
              .map((r) => (
                <Link
                  href={`/admin/requests/detail?id=${r.id}`}
                  key={r.id}
                  className="file-row"
                >
                  <Avatar name={r.company} square size="sm" />
                  <div className="grow">
                    <strong className="small">{r.company}</strong>
                    <p className="small muted">
                      {r.kind} · {r.date}
                    </p>
                  </div>
                  <ArrowRight size={16} className="blue" />
                </Link>
              ))}
            {!data.requests.some((r) => r.status === "Chờ xét duyệt") && (
              <p className="small muted">Các yêu cầu đã được xử lý.</p>
            )}
          </div>
          <ButtonLink
            href="/admin/requests"
            variant="ghost"
            className="space-top"
          >
            Tất cả yêu cầu
            <ArrowRight size={15} />
          </ButtonLink>
        </Card>
      </div>
      <Card className="section-gap">
        <h2>Lịch sử quản trị</h2>
        <div className="space-top">
          {data.audit.slice(0, 8).map((a, i) => (
            <div className="audit-row" key={i}>
              {a}
            </div>
          ))}
        </div>
      </Card>
    </>
  );
}
