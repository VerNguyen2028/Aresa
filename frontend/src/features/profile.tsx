"use client";
import { useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import {
  Check,
  FileText,
  Upload,
  Download,
  Trash2,
  MapPin,
  Briefcase,
  GraduationCap,
  ShieldCheck,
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
  Modal,
  PageHeading,
  Select,
  Tabs,
  TextArea,
  Toggle,
} from "@/components/ui";
import { useApp } from "@/components/provider";
import { service, validateFile, downloadText } from "@/services/aresa-service";
import { PostCard } from "./feed";
export default function Profile({ mode }: { mode?: string }) {
  const { data, run, busy } = useApp();
  const router = useRouter();
  const params = useSearchParams();
  const [profile, setProfile] = useState({ ...data.profile });
  const [skills, setSkills] = useState(data.profile.skills.join(", "));
  const [tab, setTab] = useState(
    params.get("tab") === "activity" ? "Hoạt động" : "Giới thiệu",
  );
  const edit = (key: string, value: string | boolean) =>
    setProfile((p) => ({ ...p, [key]: value }));
  if (mode === "edit" || mode === "preferences")
    return (
      <div className="form-width">
        <PageHeading
          title={mode === "edit" ? "Chỉnh sửa hồ sơ" : "Mong muốn nghề nghiệp"}
          description="Giúp những cơ hội phù hợp tìm đến bạn."
          back={mode === "edit" ? "/profile" : "/jobs"}
        />
        <Card>
          <form
            onSubmit={async (e) => {
              e.preventDefault();
              if (
                await run(
                  service.saveProfile({
                    ...profile,
                    skills: skills
                      .split(",")
                      .map((s) => s.trim())
                      .filter(Boolean),
                  }),
                  "Đã lưu hồ sơ",
                )
              )
                router.push(mode === "edit" ? "/profile" : "/jobs");
            }}
            className="stack"
          >
            {mode === "edit" ? (
              <>
                <div className="row">
                  <Avatar name={profile.name} size="lg" />
                  <p className="small muted">Ảnh đại diện mẫu của hồ sơ</p>
                </div>
                <div className="form-grid">
                  <Field
                    label="Họ và tên"
                    value={profile.name}
                    onChange={(e) => edit("name", e.target.value)}
                    required
                    maxLength={80}
                  />
                  <Field
                    label="Chức danh"
                    value={profile.headline}
                    onChange={(e) => edit("headline", e.target.value)}
                    required
                    maxLength={120}
                  />
                  <Field
                    label="Địa điểm"
                    value={profile.location}
                    onChange={(e) => edit("location", e.target.value)}
                  />
                  <Field
                    label="Công ty hiện tại"
                    value={profile.company}
                    onChange={(e) => edit("company", e.target.value)}
                  />
                </div>
                <TextArea
                  label="Giới thiệu"
                  value={profile.about}
                  onChange={(e) => edit("about", e.target.value)}
                  maxLength={2000}
                />
                <TextArea
                  label="Kinh nghiệm làm việc"
                  value={profile.experience}
                  onChange={(e) => edit("experience", e.target.value)}
                  maxLength={3000}
                />
                <Field
                  label="Học vấn"
                  value={profile.school}
                  onChange={(e) => edit("school", e.target.value)}
                />
                <Field
                  label="Chứng chỉ"
                  value={profile.certificate}
                  onChange={(e) => edit("certificate", e.target.value)}
                />
                <Field
                  label="Kỹ năng"
                  value={skills}
                  onChange={(e) => setSkills(e.target.value)}
                  hint="Phân cách các kỹ năng bằng dấu phẩy."
                />
              </>
            ) : (
              <>
                <Toggle
                  label="Sẵn sàng cho cơ hội mới"
                  description="Cho phép nhà tuyển dụng biết bạn đang tìm việc."
                  checked={profile.openToWork}
                  onChange={(v) => edit("openToWork", v)}
                />
                <Field
                  label="Vị trí mong muốn"
                  required
                  value={profile.desiredRole}
                  onChange={(e) => edit("desiredRole", e.target.value)}
                />
                <div className="form-grid">
                  <Field
                    label="Mức lương mong muốn"
                    value={profile.salary}
                    onChange={(e) => edit("salary", e.target.value)}
                  />
                  <Select
                    label="Hình thức làm việc"
                    options={["Hybrid", "Remote", "Onsite"]}
                    value={profile.workMode}
                    onChange={(e) => edit("workMode", e.target.value)}
                  />
                </div>
                <Select
                  label="Ai có thể thấy trạng thái tìm việc?"
                  options={[
                    "Nhà tuyển dụng",
                    "Tất cả mọi người",
                    "Chỉ mình tôi",
                  ]}
                  value={profile.visibility}
                  onChange={(e) => edit("visibility", e.target.value)}
                />
              </>
            )}
            <FormActions>
              <ButtonLink variant="secondary" href="/profile">
                Hủy
              </ButtonLink>
              <Button type="submit" disabled={busy}>
                Lưu thay đổi
              </Button>
            </FormActions>
          </form>
        </Card>
      </div>
    );
  return (
    <>
      <PageHeading
        title="Hồ sơ của tôi"
        description="Câu chuyện nghề nghiệp của bạn, trong một nơi."
        action={
          <ButtonLink href="/profile/edit" variant="secondary">
            Chỉnh sửa hồ sơ
          </ButtonLink>
        }
      />
      <div className="stack">
        <Card className="profile-hero">
          <div className="large-banner" />
          <div className="profile-info">
            <Avatar name={data.profile.name} size="xl" />
            <div className="between">
              <div>
                <h1>{data.profile.name}</h1>
                <p>{data.profile.headline}</p>
                <p className="row gap-sm space-top small">
                  <MapPin size={14} />
                  {data.profile.location}
                </p>
              </div>
              <ButtonLink href="/cv" variant="secondary">
                <FileText size={16} />
                CV của tôi
              </ButtonLink>
            </div>
            <div className="tag-list">
              {data.profile.openToWork && (
                <Badge tone="green">Sẵn sàng cho cơ hội mới</Badge>
              )}
              {data.settings.verified && (
                <Badge>
                  <ShieldCheck size={12} />
                  Email đã xác minh
                </Badge>
              )}
            </div>
          </div>
        </Card>
        <Tabs
          items={["Giới thiệu", "Hoạt động"]}
          value={tab}
          onChange={setTab}
        />
        {tab === "Hoạt động" ? (
          <>
            {data.posts
              .filter((p) => p.own)
              .map((p) => (
                <PostCard post={p} key={p.id} />
              ))}
            {!data.posts.some((p) => p.own) && (
              <Card>
                <Empty
                  title="Chia sẻ câu chuyện đầu tiên"
                  description="Một kiến thức mới, một dự án hay một trải nghiệm làm việc."
                  action={<ButtonLink href="/posts/new">Viết bài</ButtonLink>}
                />
              </Card>
            )}
          </>
        ) : (
          <>
            <Card>
              <h2>Giới thiệu</h2>
              <p className="pre-line muted space-top">
                {data.profile.about || "Bạn chưa thêm lời giới thiệu."}
              </p>
            </Card>
            <div className="two-columns">
              <Card>
                <h2>Kinh nghiệm</h2>
                <div className="row space-top">
                  <Avatar name={data.profile.company || "CV"} square />
                  <div>
                    <strong className="small">{data.profile.company}</strong>
                    <p className="small muted pre-line">
                      {data.profile.experience}
                    </p>
                  </div>
                </div>
              </Card>
              <Card>
                <h2>Học vấn & chứng chỉ</h2>
                <div className="row space-top">
                  <GraduationCap className="blue" size={25} />
                  <div>
                    <strong className="small">{data.profile.school}</strong>
                    <p className="small muted">{data.profile.certificate}</p>
                  </div>
                </div>
              </Card>
            </div>
            <Card>
              <h2>Kỹ năng</h2>
              <div className="tag-list space-top">
                {data.profile.skills.map((s) => (
                  <Badge key={s}>{s}</Badge>
                ))}
              </div>
            </Card>
          </>
        )}
      </div>
    </>
  );
}
export function Settings() {
  const { data, run } = useApp();
  const params = useSearchParams();
  const [tab, setTab] = useState(params.get("tab") ?? "Tài khoản");
  const [reset, setReset] = useState(false);
  const set = (k: string, v: string | boolean) =>
    run(
      service.update((d) => {
        d.settings[k] = v;
      }),
      "Đã lưu cài đặt",
    );
  return (
    <div className="form-width">
      <PageHeading
        title="Cài đặt"
        description="Quản lý tài khoản theo cách phù hợp với bạn."
      />
      <Tabs
        items={["Tài khoản", "Thông báo", "Quyền riêng tư"]}
        value={tab}
        onChange={setTab}
      />
      <Card>
        {tab === "Tài khoản" ? (
          <div className="stack">
            <div>
              <h3>Thông tin đăng nhập</h3>
              <p className="muted small space-top">{data.session?.email}</p>
            </div>
            <ButtonLink variant="secondary" href="/reset-password">
              Xem luồng đổi mật khẩu
            </ButtonLink>
            <div className="divider" />
            <div>
              <h3>Dữ liệu trải nghiệm</h3>
              <p className="small muted space-top">
                Bài viết, tin nhắn và thao tác mẫu được lưu riêng trong trình
                duyệt này. Đặt lại để bắt đầu từ dữ liệu ban đầu.
              </p>
            </div>
            <Button variant="danger" onClick={() => setReset(true)}>
              Đặt lại dữ liệu mẫu
            </Button>
          </div>
        ) : tab === "Thông báo" ? (
          <>
            {[
              {
                k: "email",
                l: "Thông báo qua email",
                d: "Lưu tùy chọn nhận email khi kết nối backend.",
              },
              {
                k: "jobs",
                l: "Cơ hội việc làm",
                d: "Việc làm mới và tiến trình ứng tuyển.",
              },
              {
                k: "messages",
                l: "Tin nhắn",
                d: "Khi có cuộc trò chuyện mới.",
              },
              {
                k: "network",
                l: "Kết nối",
                d: "Lời mời và cập nhật từ mạng lưới.",
              },
            ].map((x) => (
              <Toggle
                key={x.k}
                label={x.l}
                description={x.d}
                checked={!!data.settings[x.k]}
                onChange={(v) => set(x.k, v)}
              />
            ))}
          </>
        ) : (
          <div className="stack">
            <Select
              label="Ai có thể xem hồ sơ?"
              options={["Công khai", "Kết nối", "Chỉ mình tôi"]}
              value={String(data.settings.visibility)}
              onChange={(e) => set("visibility", e.target.value)}
            />
            <Toggle
              label="Hiển thị đã đọc tin nhắn"
              checked={!!data.settings.readReceipts}
              onChange={(v) => set("readReceipts", v)}
            />
            <Toggle
              label="Chia sẻ cập nhật hồ sơ"
              description="Thông báo cho mạng lưới khi bạn thay đổi thông tin nghề nghiệp."
              checked={!!data.settings.profileUpdates}
              onChange={(v) => set("profileUpdates", v)}
            />
            <Select
              label="Ngôn ngữ"
              options={["Tiếng Việt"]}
              value="Tiếng Việt"
            />
            <p className="small muted">
              Các tùy chọn được lưu để tích hợp dịch vụ backend sau.
            </p>
          </div>
        )}
      </Card>
      {reset && (
        <Modal title="Đặt lại dữ liệu mẫu?" onClose={() => setReset(false)}>
          <p className="muted">
            Các thay đổi trong bản trải nghiệm sẽ được thay bằng dữ liệu ban
            đầu.
          </p>
          <FormActions>
            <Button variant="secondary" onClick={() => setReset(false)}>
              Hủy
            </Button>
            <Button
              variant="danger"
              onClick={async () => {
                if (await run(service.reset(), "Đã đặt lại dữ liệu"))
                  setReset(false);
              }}
            >
              Đặt lại
            </Button>
          </FormActions>
        </Modal>
      )}
    </div>
  );
}
export function CV({ mode }: { mode?: string }) {
  const { data, run, toast } = useApp();
  const [text, setText] = useState(data.drafts.cv);
  const [remove, setRemove] = useState(false);
  const [jobId, setJobId] = useState(useSearchParams().get("id") ?? "j1");
  const job = data.jobs.find((j) => j.id === jobId);
  const cv = data.profile.cv;
  const paper = (
    <div className="paper">
      <h2>{data.profile.name}</h2>
      <p className="blue">{data.profile.headline}</p>
      <p className="muted small">
        {data.profile.location} · {data.session?.email}
      </p>
      <h3>Giới thiệu</h3>
      <p>{text}</p>
      <h3>Kinh nghiệm</h3>
      <p>{data.profile.experience}</p>
      <h3>Học vấn</h3>
      <p>{data.profile.school}</p>
      <h3>Kỹ năng</h3>
      <p>{data.profile.skills.join(" · ")}</p>
      <h3>Chứng chỉ</h3>
      <p>{data.profile.certificate}</p>
    </div>
  );
  if (mode === "editor")
    return (
      <>
        <PageHeading
          title="Biên tập CV"
          description="Một CV gọn gàng, thể hiện đúng thế mạnh của bạn."
          back="/cv"
          action={
            <Button variant="secondary" onClick={() => window.print()}>
              <Download size={15} />
              In / Lưu PDF
            </Button>
          }
        />
        <div className="two-columns">
          <Card className="cv-editor-panel">
            <div className="stack">
              <h2>Nội dung CV</h2>
              <p className="small muted">
                Mẫu này được tạo từ hồ sơ Aresa, không chỉnh sửa trực tiếp tệp
                CV đã tải lên.
              </p>
              <TextArea
                label="Tóm tắt chuyên môn"
                rows={9}
                value={text}
                onChange={(e) => setText(e.target.value)}
              />
              <Button
                onClick={() =>
                  run(
                    service.update((d) => {
                      d.drafts.cv = text;
                    }),
                    "Đã lưu nội dung CV",
                  )
                }
              >
                Lưu nội dung
              </Button>
              <ButtonLink href="/profile/edit" variant="secondary">
                Sửa kinh nghiệm và kỹ năng
              </ButtonLink>
            </div>
          </Card>
          {paper}
        </div>
      </>
    );
  if (mode === "analysis")
    return (
      <>
        <PageHeading
          title="Phân tích CV"
          description="Xem trước cách trình bày kết quả đối chiếu với công việc."
          back="/cv"
        />
        <div className="notice-box" style={{ marginBottom: 22 }}>
          Dữ liệu minh họa giao diện. Điểm số và nhận xét bên dưới là mẫu, chưa
          đọc tệp CV hay gọi mô hình AI.
        </div>
        <Card>
          <label className="field">
            <span>Công việc đối chiếu</span>
            <select value={jobId} onChange={(e) => setJobId(e.target.value)}>
              {data.jobs
                .filter((j) => j.status === "Đang tuyển")
                .map((j) => (
                  <option key={j.id} value={j.id}>
                    {j.title} — {j.company}
                  </option>
                ))}
            </select>
          </label>
        </Card>
        <div className="two-columns section-gap">
          <div>{paper}</div>
          <div className="stack">
            <Card>
              <div className="row">
                <div className="score-circle">
                  <strong>{job?.match ?? 85}</strong>
                  <span>/100 · mẫu</span>
                </div>
                <div>
                  <Badge tone="green">Kết quả minh họa</Badge>
                  <h3 className="space-top">Mức độ phù hợp với vị trí</h3>
                  <p className="muted small">{job?.title}</p>
                </div>
              </div>
            </Card>
            <Card>
              <h3>Gợi ý cải thiện</h3>
              <div className="stack-sm space-top">
                <div className="check-row">
                  <Check size={17} />
                  <span>Nêu rõ công nghệ đã dùng và vai trò trong dự án.</span>
                </div>
                <div className="check-row">
                  <Check size={17} />
                  <span>
                    Bổ sung kết quả đo được thay vì chỉ liệt kê nhiệm vụ.
                  </span>
                </div>
                <div className="notice-box amber">
                  Thêm đường dẫn dự án hoặc portfolio để người đọc hiểu rõ hơn.
                </div>
              </div>
              <ButtonLink className="full section-gap" href="/cv/editor">
                Chỉnh sửa CV mẫu
              </ButtonLink>
            </Card>
          </div>
        </div>
      </>
    );
  return (
    <div className="form-width">
      <PageHeading
        title="CV của tôi"
        description="Chuẩn bị một hồ sơ rõ ràng cho cơ hội tiếp theo."
        action={
          <ButtonLink href="/cv/editor" variant="secondary">
            Tạo CV từ hồ sơ
          </ButtonLink>
        }
      />
      <Card>
        <div className="stack">
          <label className="upload-box">
            <Upload size={28} />
            <strong>Chọn CV từ thiết bị</strong>
            <small>PDF, DOCX · dung lượng tối đa 5 MB</small>
            <input
              aria-label="Tải CV"
              type="file"
              accept=".pdf,.docx"
              onChange={(e) => {
                const f = e.target.files?.[0];
                if (!f) return;
                try {
                  validateFile(f);
                  run(
                    service.saveProfile({
                      cv: {
                        name: f.name,
                        size: f.size,
                        updated: new Date().toLocaleDateString("vi-VN"),
                      },
                    }),
                    "Đã lưu thông tin CV",
                  );
                } catch (error) {
                  toast((error as Error).message, true);
                  e.target.value = "";
                }
              }}
            />
          </label>
          <p className="small muted">
            Bản frontend lưu thông tin tệp trên trình duyệt. Nội dung tệp sẽ
            được tải lên khi có dịch vụ backend.
          </p>
          {cv ? (
            <>
              <div className="file-row">
                <FileText size={29} />
                <div className="grow">
                  <strong className="small">{cv.name}</strong>
                  <p className="small muted">
                    {Math.round(cv.size / 1024)} KB · Cập nhật {cv.updated}
                  </p>
                </div>
                <Button
                  variant="ghost"
                  aria-label="Xóa CV"
                  onClick={() => setRemove(true)}
                >
                  <Trash2 size={16} />
                </Button>
              </div>
              <div className="row wrap">
                <ButtonLink href="/cv/analysis">Xem phân tích mẫu</ButtonLink>
                <ButtonLink href="/career-preferences" variant="secondary">
                  Mong muốn nghề nghiệp
                </ButtonLink>
              </div>
            </>
          ) : (
            <Empty
              title="Bạn chưa có CV"
              description="Chọn tệp hoặc tạo CV từ hồ sơ Aresa để bắt đầu."
            />
          )}
        </div>
      </Card>
      {remove && (
        <Modal title="Xóa CV khỏi hồ sơ?" onClose={() => setRemove(false)}>
          <p className="muted">
            Thông tin CV trong các hồ sơ đã ứng tuyển vẫn được giữ lại.
          </p>
          <FormActions>
            <Button variant="secondary" onClick={() => setRemove(false)}>
              Hủy
            </Button>
            <Button
              variant="danger"
              onClick={async () => {
                if (await run(service.saveProfile({ cv: null }), "Đã xóa CV"))
                  setRemove(false);
              }}
            >
              Xóa CV
            </Button>
          </FormActions>
        </Modal>
      )}
    </div>
  );
}
