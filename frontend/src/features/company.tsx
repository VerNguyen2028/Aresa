"use client";
import { useState } from "react";
import { useRouter } from "next/navigation";
import {
  Check,
  FileText,
  Plus,
  ShieldCheck,
  Trash2,
  Building2,
  MapPin,
  Users,
} from "lucide-react";
import {
  Avatar,
  Badge,
  Button,
  ButtonLink,
  Card,
  Empty,
  Field,
  FormActions,
  IconButton,
  Modal,
  PageHeading,
  Select,
  Status,
  Tabs,
  TextArea,
  Toggle,
} from "@/components/ui";
import { useApp } from "@/components/provider";
import { service, validateFile } from "@/services/aresa-service";
import { JobCard } from "./jobs";
export default function Company({ mode }: { mode?: string }) {
  const { data, run, toast, busy, requireAuth } = useApp();
  const router = useRouter();
  const [company, setCompany] = useState({ ...data.company });
  const [tab, setTab] = useState("Giới thiệu");
  const [invite, setInvite] = useState(false);
  const [email, setEmail] = useState("");
  const [role, setRole] = useState("Biên tập viên");
  const [tax, setTax] = useState("");
  const [evidence, setEvidence] = useState("");
  const [remove, setRemove] = useState<string | null>(null);
  const [test, setTest] = useState(false);
  const [question, setQuestion] = useState("");
  const [reply, setReply] = useState("");
  const [source, setSource] = useState("");
  const set = (key: string, value: string | boolean) =>
    setCompany((c) => ({ ...c, [key]: value }));
  const save = () =>
    run(
      service.update((d) => {
        const previous = d.company.name;
        d.company = { ...company };
        d.jobs.forEach((j) => {
          if (j.company === previous) j.company = company.name;
        });
        d.applications.forEach((a) => {
          if (a.company === previous) a.company = company.name;
        });
        d.requests.forEach((r) => {
          if (r.company === previous) r.company = company.name;
        });
      }),
      "Đã lưu thông tin doanh nghiệp",
    );
  if (mode === "public")
    return (
      <>
        <PageHeading
          title="Trang doanh nghiệp"
          description="Tìm hiểu đội ngũ trước khi bắt đầu hành trình mới."
        />
        <div className="stack">
          <Card className="profile-hero">
            <div className="large-banner" />
            <div className="profile-info">
              <Avatar name={data.company.name} size="xl" square />
              <div className="between">
                <div>
                  <h1>
                    {data.company.name}{" "}
                    {data.company.verified && (
                      <ShieldCheck size={21} className="blue" />
                    )}
                  </h1>
                  <p>
                    {data.company.industry} · {data.company.location}
                  </p>
                  <p className="small space-top">{data.company.size}</p>
                </div>
                <Button
                  variant={
                    data.session && data.company.following
                      ? "secondary"
                      : "primary"
                  }
                  onClick={() => {
                    if (requireAuth())
                      run(
                        service.update((d) => {
                          d.company.following = !d.company.following;
                        }),
                      );
                  }}
                >
                  {data.session && data.company.following ? (
                    <>
                      <Check size={16} />
                      Đang theo dõi
                    </>
                  ) : (
                    "+ Theo dõi"
                  )}
                </Button>
              </div>
            </div>
          </Card>
          <Tabs
            items={["Giới thiệu", "Việc làm"]}
            value={tab}
            onChange={setTab}
          />
          {tab === "Giới thiệu" ? (
            <Card>
              <h2>Về {data.company.name}</h2>
              <p className="pre-line muted space-top">{data.company.about}</p>
              <dl className="info-list section-gap">
                <div>
                  <dt>Lĩnh vực</dt>
                  <dd>{data.company.industry}</dd>
                </div>
                <div>
                  <dt>Quy mô</dt>
                  <dd>{data.company.size}</dd>
                </div>
                <div>
                  <dt>Địa chỉ</dt>
                  <dd>{data.company.location}</dd>
                </div>
                <div>
                  <dt>Website</dt>
                  <dd>{data.company.website}</dd>
                </div>
              </dl>
            </Card>
          ) : (
            data.jobs
              .filter(
                (j) =>
                  j.company === data.company.name && j.status === "Đang tuyển",
              )
              .map((j) => <JobCard key={j.id} job={j} />)
          )}
        </div>
      </>
    );
  if (mode === "edit")
    return (
      <div className="form-width">
        <PageHeading
          title="Thông tin doanh nghiệp"
          description="Một trang rõ ràng giúp ứng viên hiểu hơn về đội ngũ."
          action={
            <ButtonLink href="/companies/lumi" variant="secondary">
              Xem trang
            </ButtonLink>
          }
        />
        <Card>
          <form
            className="stack"
            onSubmit={(e) => {
              e.preventDefault();
              save();
            }}
          >
            <div className="row">
              <Avatar name={data.company.name} size="lg" square />
              <div>
                <h3>{company.name}</h3>
                <Status
                  value={company.verified ? "Đã xác minh" : "Chưa xác minh"}
                />
              </div>
            </div>
            <Field
              label="Tên doanh nghiệp"
              value={company.name}
              onChange={(e) => set("name", e.target.value)}
              required
            />
            <div className="form-grid">
              <Field
                label="Lĩnh vực"
                value={company.industry}
                onChange={(e) => set("industry", e.target.value)}
                required
              />
              <Select
                label="Quy mô"
                options={[
                  "1–10 nhân viên",
                  "11–50 nhân viên",
                  "51–200 nhân viên",
                  "201–500 nhân viên",
                  "Trên 500 nhân viên",
                ]}
                value={company.size}
                onChange={(e) => set("size", e.target.value)}
              />
              <Field
                label="Địa chỉ"
                value={company.location}
                onChange={(e) => set("location", e.target.value)}
                required
              />
              <Field
                label="Website"
                type="url"
                value={company.website}
                onChange={(e) => set("website", e.target.value)}
              />
            </div>
            <TextArea
              label="Giới thiệu doanh nghiệp"
              value={company.about}
              onChange={(e) => set("about", e.target.value)}
              rows={6}
              required
            />
            <FormActions>
              <Button type="submit" disabled={busy}>
                Lưu thay đổi
              </Button>
            </FormActions>
          </form>
        </Card>
      </div>
    );
  if (mode === "team")
    return (
      <>
        <PageHeading
          title="Quản trị viên trang"
          description="Phân công người cùng quản lý trang doanh nghiệp."
          action={
            <Button onClick={() => setInvite(true)}>
              <Plus size={16} />
              Mời quản trị viên
            </Button>
          }
        />
        <Card className="no-padding">
          <div className="table-scroll">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Thành viên</th>
                  <th>Vai trò</th>
                  <th>Trạng thái</th>
                  <th>Thao tác</th>
                </tr>
              </thead>
              <tbody>
                {data.company.admins.map((a) => (
                  <tr key={a.id}>
                    <td>
                      <div className="row">
                        <Avatar name={a.name} size="sm" />
                        <div>
                          <strong>{a.name}</strong>
                          <small>{a.email}</small>
                        </div>
                      </div>
                    </td>
                    <td>{a.role}</td>
                    <td>
                      <Status value={a.status} />
                    </td>
                    <td>
                      {a.role === "Quản trị viên chính" ? (
                        <span className="muted">Chủ sở hữu</span>
                      ) : (
                        <Button variant="ghost" onClick={() => setRemove(a.id)}>
                          Gỡ quyền
                        </Button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>
        {invite && (
          <Modal title="Mời quản trị viên" onClose={() => setInvite(false)}>
            <form
              className="stack"
              onSubmit={async (e) => {
                e.preventDefault();
                if (
                  data.company.admins.some(
                    (a) => a.email.toLowerCase() === email.toLowerCase(),
                  )
                ) {
                  toast("Email này đã có trong danh sách.", true);
                  return;
                }
                if (
                  await run(
                    service.update((d) => {
                      d.company.admins.push({
                        id: crypto.randomUUID(),
                        name: email.split("@")[0],
                        email,
                        role,
                        status: "Chờ chấp nhận",
                      });
                    }),
                    "Đã lưu lời mời mẫu. Chưa gửi email.",
                  )
                ) {
                  setInvite(false);
                  setEmail("");
                }
              }}
            >
              <Field
                label="Email"
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
              />
              <Select
                label="Vai trò"
                options={["Biên tập viên", "Nhà tuyển dụng"]}
                value={role}
                onChange={(e) => setRole(e.target.value)}
              />
              <p className="small muted">
                Biên tập viên quản lý nội dung trang. Nhà tuyển dụng quản lý tin
                đăng và ứng viên.
              </p>
              <Button type="submit">Lưu lời mời</Button>
            </form>
          </Modal>
        )}
        {remove && (
          <Modal title="Gỡ quyền quản trị?" onClose={() => setRemove(null)}>
            <p className="muted">
              Thành viên này sẽ được xóa khỏi danh sách quản trị trang.
            </p>
            <FormActions>
              <Button variant="secondary" onClick={() => setRemove(null)}>
                Hủy
              </Button>
              <Button
                variant="danger"
                onClick={async () => {
                  if (
                    await run(
                      service.update((d) => {
                        d.company.admins = d.company.admins.filter(
                          (a) => a.id !== remove,
                        );
                      }),
                      "Đã gỡ quyền",
                    )
                  )
                    setRemove(null);
                }}
              >
                Gỡ quyền
              </Button>
            </FormActions>
          </Modal>
        )}
      </>
    );
  if (mode === "verification") {
    const request = data.requests.find(
      (r) => r.company === data.company.name && r.kind === "Xác minh",
    );
    return (
      <div className="form-width">
        <PageHeading
          title="Xác minh doanh nghiệp"
          description="Xây dựng sự tin cậy với ứng viên và cộng đồng."
        />
        <Card>
          <div className="stack">
            <ShieldCheck size={34} className="blue" />
            {company.verified ? (
              <>
                <h2>Doanh nghiệp đã được xác minh</h2>
                <p className="muted">
                  Dấu xác minh đã được hiển thị trên trang của bạn.
                </p>
                <ButtonLink href="/companies/lumi" variant="secondary">
                  Xem trang doanh nghiệp
                </ButtonLink>
              </>
            ) : request?.status === "Chờ xét duyệt" ? (
              <>
                <h2>Yêu cầu đang được xem xét</h2>
                <p className="muted">
                  Hồ sơ của {request.company} được gửi ngày {request.date}.
                </p>
                <div className="file-row">
                  <FileText size={24} />
                  <span>{request.evidence}</span>
                </div>
                <Status value={request.status} />
                <p className="small muted">
                  Bạn có thể dùng tài khoản admin để trải nghiệm xét duyệt yêu
                  cầu này.
                </p>
              </>
            ) : (
              <>
                <h2>Gửi thông tin xác minh</h2>
                {request?.reason && (
                  <div className="notice-box amber">
                    Lý do yêu cầu trước chưa được duyệt: {request.reason}
                  </div>
                )}
                <form
                  className="stack"
                  onSubmit={async (e) => {
                    e.preventDefault();
                    if (!evidence) {
                      toast("Vui lòng chọn tài liệu xác minh.", true);
                      return;
                    }
                    await run(
                      service.update((d) => {
                        d.requests.unshift({
                          id: crypto.randomUUID(),
                          company: d.company.name,
                          sender: d.session?.name ?? "",
                          kind: "Xác minh",
                          tax,
                          date: new Date().toLocaleDateString("vi-VN"),
                          status: "Chờ xét duyệt",
                          evidence,
                        });
                      }),
                      "Đã lưu yêu cầu xác minh",
                    );
                  }}
                >
                  <Field
                    label="Mã số thuế"
                    pattern="[0-9]{10,13}"
                    required
                    value={tax}
                    onChange={(e) => setTax(e.target.value)}
                  />
                  <Field
                    label="Giấy đăng ký doanh nghiệp"
                    type="file"
                    accept=".pdf,.docx"
                    onChange={(e) => {
                      const f = e.target.files?.[0];
                      if (!f) return;
                      try {
                        validateFile(f, "document");
                        setEvidence(f.name);
                      } catch (err) {
                        toast((err as Error).message, true);
                      }
                    }}
                    required
                  />
                  <p className="small muted">
                    Bản mẫu chỉ lưu tên tài liệu. Chưa tải lên hoặc xác thực
                    giấy tờ.
                  </p>
                  <Button type="submit">Gửi yêu cầu mẫu</Button>
                </form>
              </>
            )}
          </div>
        </Card>
      </div>
    );
  }
  return (
    <div className="form-width">
      <PageHeading
        title="Trợ lý doanh nghiệp"
        description="Thiết lập cách hỗ trợ ứng viên khi bạn chưa thể trả lời."
        action={
          <Button variant="secondary" onClick={() => setTest(true)}>
            Xem hội thoại mẫu
          </Button>
        }
      />
      <Card>
        <div className="stack">
          <Toggle
            label="Bật trợ lý tự động"
            description="Lưu tùy chọn để tích hợp dịch vụ AI sau."
            checked={company.chatbot}
            onChange={(v) => set("chatbot", v)}
          />
          <div>
            <h3>Tài liệu tham khảo</h3>
            <p className="small muted space-top">
              Danh sách nguồn dự kiến dùng để trả lời câu hỏi tuyển dụng.
            </p>
          </div>
          {company.botSources.map((s, i) => (
            <div className="file-row" key={`${s}-${i}`}>
              <FileText size={19} />
              <span className="grow small">{s}</span>
              <IconButton
                label={`Xóa nguồn ${s}`}
                onClick={() =>
                  setCompany((c) => ({
                    ...c,
                    botSources: c.botSources.filter((_, index) => index !== i),
                  }))
                }
              >
                <Trash2 size={15} />
              </IconButton>
            </div>
          ))}
          <div className="row">
            <div className="grow">
              <Field
                label="Thêm tên tài liệu"
                value={source}
                onChange={(e) => setSource(e.target.value)}
                placeholder="Ví dụ: Chính sách làm việc hybrid"
              />
            </div>
            <Button
              variant="secondary"
              style={{ marginTop: 25 }}
              disabled={!source.trim()}
              onClick={() => {
                setCompany((c) => ({
                  ...c,
                  botSources: [...c.botSources, source.trim()],
                }));
                setSource("");
              }}
            >
              <Plus size={16} />
              Thêm
            </Button>
          </div>
          <TextArea
            label="Khi nào chuyển cho người phụ trách?"
            value={company.handoffRule}
            onChange={(e) => set("handoffRule", e.target.value)}
          />
          <FormActions>
            <Button onClick={save}>Lưu thiết lập</Button>
          </FormActions>
        </div>
      </Card>
      {test && (
        <Modal title="Hội thoại minh họa" onClose={() => setTest(false)}>
          <div className="stack">
            <div className="notice-box">
              Đây là câu trả lời cố định để xem bố cục, chưa kết nối AI.
            </div>
            <Field
              label="Câu hỏi của ứng viên"
              value={question}
              onChange={(e) => setQuestion(e.target.value)}
              placeholder="Công ty làm việc hybrid như thế nào?"
            />
            {reply && <div className="comment">{reply}</div>}
            <Button
              disabled={!question.trim()}
              onClick={() =>
                setReply(
                  "Cảm ơn bạn đã quan tâm! Mình đã ghi nhận câu hỏi. Bộ phận tuyển dụng sẽ trao đổi thêm về chính sách làm việc của Lumi. (Nội dung minh họa)",
                )
              }
            >
              Xem câu trả lời mẫu
            </Button>
          </div>
        </Modal>
      )}
    </div>
  );
}
