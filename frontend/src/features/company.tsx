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
import { isCompanyApproved } from "@/lib/company-verification";
import { companyOwnsJob } from "@/lib/company-workspaces";
import { CompanyVerificationBadge } from "./company-verification";
export default function Company({ mode }: { mode?: string }) {
  const { data, run, toast, busy, requireAuth } = useApp();
  const router = useRouter();
  const [company, setCompany] = useState({ ...data.company });
  const [tab, setTab] = useState("Giới thiệu");
  const [test, setTest] = useState(false);
  const [question, setQuestion] = useState("");
  const [reply, setReply] = useState("");
  const [source, setSource] = useState("");
  const set = (key: string, value: string | boolean) =>
    setCompany((c) => ({ ...c, [key]: value }));
  const save = () =>
    run(service.saveCompanyProfile(company), "Đã lưu thông tin doanh nghiệp");
  if (mode === "public" || mode === "preview")
    return (
      <>
        <PageHeading
          title={
            mode === "preview"
              ? "Xem trước trang doanh nghiệp"
              : "Trang doanh nghiệp"
          }
          description={
            mode === "preview"
              ? "Kiểm tra thông tin và các tin đang tuyển của doanh nghiệp."
              : "Tìm hiểu đội ngũ trước khi bắt đầu hành trình mới."
          }
          back={mode === "preview" ? "/company/settings" : undefined}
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
                    {isCompanyApproved(data) && (
                      <ShieldCheck size={21} className="success-color" />
                    )}
                  </h1>
                  <p>
                    {data.company.industry} · {data.company.location}
                  </p>
                  <p className="small space-top">{data.company.size}</p>
                </div>
                {mode === "preview" ? (
                  <ButtonLink href="/company/settings" variant="secondary">
                    Chỉnh sửa thông tin
                  </ButtonLink>
                ) : (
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
                )}
              </div>
            </div>
          </Card>
          <Tabs
            items={
              mode === "preview" && !isCompanyApproved(data)
                ? ["Giới thiệu"]
                : ["Giới thiệu", "Việc làm"]
            }
            value={
              mode === "preview" && !isCompanyApproved(data)
                ? "Giới thiệu"
                : tab
            }
            onChange={setTab}
          />
          {tab === "Giới thiệu" ||
          (mode === "preview" && !isCompanyApproved(data)) ? (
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
                  j.company === data.company.name &&
                  j.status === "Đang tuyển" &&
                  (mode !== "preview" || companyOwnsJob(data.company, j)),
              )
              .map((j) =>
                mode === "preview" ? (
                  <Card key={j.id}>
                    <div className="between wrap">
                      <div>
                        <h2>{j.title}</h2>
                        <p className="muted">
                          {j.location} · {j.salary}
                        </p>
                      </div>
                      <Status value={j.status} />
                    </div>
                    <div className="row wrap space-top">
                      <ButtonLink
                        href={`/company/jobs/new?id=${j.id}`}
                        variant="secondary"
                      >
                        Chỉnh sửa tin
                      </ButtonLink>
                      <ButtonLink
                        href={`/company/candidates?job=${j.id}`}
                        variant="secondary"
                      >
                        Xem ứng viên
                      </ButtonLink>
                    </div>
                  </Card>
                ) : (
                  <JobCard key={j.id} job={j} />
                ),
              )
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
            <ButtonLink href="/company/preview" variant="secondary">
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
                <CompanyVerificationBadge />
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
              <label className="field">
                <span>
                  Quy mô <b className="required">*</b>
                </span>
                <select
                  value={company.size}
                  onChange={(e) => set("size", e.target.value)}
                  required
                >
                  <option value="" disabled>
                    Chọn quy mô doanh nghiệp
                  </option>
                  {[
                    "1–10 nhân viên",
                    "11–50 nhân viên",
                    "51–200 nhân viên",
                    "201–500 nhân viên",
                    "Trên 500 nhân viên",
                  ].map((size) => (
                    <option key={size}>{size}</option>
                  ))}
                </select>
              </label>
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
        <PageHeading title="Tài khoản doanh nghiệp" />
        <Card>
          <dl className="info-list">
            <div>
              <dt>Chủ tài khoản</dt>
              <dd>{data.session?.name || "Chưa cung cấp"}</dd>
            </div>
            <div>
              <dt>Email đăng nhập</dt>
              <dd>{data.session?.email || "Chưa cung cấp"}</dd>
            </div>
          </dl>
          <p className="muted section-gap">
            Doanh nghiệp sử dụng duy nhất tài khoản đã tạo khi đăng ký.
          </p>
        </Card>
      </>
    );
  return (
    <div className="form-width">
      <PageHeading
        title="Trợ lý doanh nghiệp"
        description="Thiết lập cách hỗ trợ ứng viên khi bạn chưa thể trả lời."
        action={
          <Button variant="secondary" onClick={() => setTest(true)}>
            Kiểm tra kết nối trợ lý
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
            label="Khi nào chuyển cho đội ngũ tuyển dụng?"
            value={company.handoffRule}
            onChange={(e) => set("handoffRule", e.target.value)}
          />
          <FormActions>
            <Button onClick={save}>Lưu thiết lập</Button>
          </FormActions>
        </div>
      </Card>
      {test && (
        <Modal title="Kết nối trợ lý" onClose={() => setTest(false)}>
          <div className="stack">
            <div className="notice-box">
              Dịch vụ trợ lý chưa được kết nối. Câu hỏi chưa được gửi để xử lý.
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
                  "Chưa thể xử lý câu hỏi vì dịch vụ trợ lý chưa được kết nối. Vui lòng thử lại sau.",
                )
              }
            >
              Kiểm tra kết nối
            </Button>
          </div>
        </Modal>
      )}
    </div>
  );
}
