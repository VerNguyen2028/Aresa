"use client";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useState } from "react";
import {
  ArrowUpRight,
  Download,
  FileText,
  Plus,
  Users,
  Briefcase,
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
  SearchInput,
  Select,
  Status,
  Tabs,
  TextArea,
} from "@/components/ui";
import { useApp } from "@/components/provider";
import { service, downloadText } from "@/services/aresa-service";
import type { Job } from "@/types";
import {
  companyOwnsApplication,
  companyOwnsJob,
} from "@/lib/company-workspaces";
import { ApplicationInfoSummary } from "./application-info-fields";
import {
  JobLifecycleDialog,
  jobActionLabels,
  type JobLifecycleAction,
} from "@/components/job-lifecycle-dialog";
import { deadlineISO, recruitmentDate } from "@/lib/job-deadline";
import "./recruitment.css";
import InterviewInvitationForm from "./interview-invitation-form";
const stages = ["Mới", "Đang xem xét", "Phỏng vấn", "Đã tuyển", "Từ chối"];
export default function Recruitment({ mode }: { mode?: string }) {
  const { data, run, busy, toast } = useApp();
  const router = useRouter();
  const params = useSearchParams();
  const existing = data.jobs.find(
    (j) => j.id === params.get("id") && companyOwnsJob(data.company, j),
  );
  const [job, setJob] = useState<Job>(
    existing ?? {
      id: "",
      title:
        mode === "editor"
          ? (params.get("title") ?? "").trim().slice(0, 120)
          : "",
      company: data.company.name,
      companySlug: data.company.slug,
      initials: data.company.name.charAt(0),
      color: "blue",
      location: ["Hà Nội", "Đà Nẵng", "TP. Hồ Chí Minh"].includes(
        params.get("location") ?? "",
      )
        ? params.get("location")!
        : "Đà Nẵng",
      salary: "",
      mode: "Hybrid",
      level: "Middle",
      skills: [],
      description: "",
      requirements: "",
      benefits: "",
      deadline: "",
      status: "Nháp",
      saved: false,
      match: 0,
      questions: [],
      criteria: "",
      owned: true,
    },
  );
  const [skills, setSkills] = useState(existing?.skills.join(", ") ?? "");
  const [questions, setQuestions] = useState(
    existing?.questions.join("\n") ?? "",
  );
  const [search, setSearch] = useState("");
  const [tab, setTab] = useState("Tất cả");
  const [view, setView] = useState("Danh sách");
  const [filterJob, setFilterJob] = useState(params.get("job") ?? "all");
  const [note, setNote] = useState("");
  const [showCV, setShowCV] = useState(false);
  const [showInterview, setShowInterview] = useState(false);
  const [lifecycle, setLifecycle] = useState<{
    job: Job;
    action: JobLifecycleAction;
  } | null>(null);
  const candidate = data.applications.find(
    (a) =>
      a.id === (params.get("id") ?? "a2") &&
      companyOwnsApplication(data.company, a, data.jobs),
  );
  const [stage, setStage] = useState(candidate?.stage ?? "Mới");
  const set = (key: string, value: string) =>
    setJob((j) => ({ ...j, [key]: value }));
  const owned = data.jobs.filter(
    (j) => companyOwnsJob(data.company, j) && j.status !== "Đã xóa",
  );
  const companyApplications = data.applications.filter((a) =>
    companyOwnsApplication(data.company, a, data.jobs),
  );
  const candidates = companyApplications.filter(
    (a) =>
      a.name.toLowerCase().includes(search.toLowerCase()) &&
      (filterJob === "all" || a.jobId === filterJob) &&
      (tab === "Tất cả" || a.stage === tab),
  );
  if (mode === "editor" && params.get("id") && !existing)
    return (
      <Empty
        title="Không tìm thấy tin tuyển dụng"
        action={<ButtonLink href="/company/jobs">Về tin tuyển dụng</ButtonLink>}
      />
    );
  if (
    mode === "editor" &&
    existing &&
    ["Đã đóng", "Đã xóa"].includes(existing.status)
  )
    return (
      <Empty
        title="Tin đã đóng tuyển dụng"
        description="Về danh sách để gia hạn thời gian hoặc đăng tuyển lại."
        action={<ButtonLink href="/company/jobs">Về tin tuyển dụng</ButtonLink>}
      />
    );
  if (mode === "editor")
    return (
      <div className="form-width">
        <PageHeading
          title={existing ? "Chỉnh sửa tin tuyển dụng" : "Tạo tin tuyển dụng"}
          description="Mô tả rõ công việc và những điều ứng viên cần biết."
          back="/company/jobs"
        />
        <Card>
          <form
            className="stack"
            onSubmit={async (e) => {
              e.preventDefault();
              try {
                deadlineISO(job.deadline);
              } catch {
                toast("Ngày kết thúc tuyển phải từ hôm nay trở đi.", true);
                return;
              }
              const submitter = (e.nativeEvent as SubmitEvent)
                .submitter as HTMLButtonElement | null;
              const status =
                submitter?.value === "publish" ? "Đang tuyển" : "Nháp";
              if (
                await run(
                  service.upsertJob({
                    ...job,
                    status,
                    skills: skills
                      .split(",")
                      .map((s) => s.trim())
                      .filter(Boolean),
                    questions: questions
                      .split("\n")
                      .map((q) => q.trim())
                      .filter(Boolean),
                  }),
                  status === "Nháp"
                    ? "Đã lưu bản nháp"
                    : "Đã lưu tin tuyển dụng trên trình duyệt",
                )
              )
                router.push("/company/jobs");
            }}
          >
            <Field
              label="Chức danh tuyển dụng"
              placeholder="Ví dụ: Frontend Developer"
              required
              value={job.title}
              onChange={(e) => set("title", e.target.value)}
              maxLength={120}
            />
            <div className="form-grid">
              <Field
                label="Địa điểm"
                required
                value={job.location}
                onChange={(e) => set("location", e.target.value)}
              />
              <Field
                label="Mức lương"
                placeholder="18–28 triệu"
                required
                value={job.salary}
                onChange={(e) => set("salary", e.target.value)}
              />
              <Select
                label="Hình thức"
                options={["Hybrid", "Remote", "Onsite"]}
                value={job.mode}
                onChange={(e) => set("mode", e.target.value)}
              />
              <Select
                label="Cấp bậc"
                options={["Intern", "Junior", "Middle", "Senior", "Lead"]}
                value={job.level}
                onChange={(e) => set("level", e.target.value)}
              />
            </div>
            <TextArea
              label="Mô tả công việc"
              required
              value={job.description}
              onChange={(e) => set("description", e.target.value)}
              rows={5}
            />
            <TextArea
              label="Yêu cầu ứng viên"
              required
              value={job.requirements}
              onChange={(e) => set("requirements", e.target.value)}
            />
            <TextArea
              label="Quyền lợi"
              value={job.benefits}
              onChange={(e) => set("benefits", e.target.value)}
            />
            <Field
              label="Kỹ năng"
              value={skills}
              onChange={(e) => setSkills(e.target.value)}
              hint="Phân cách bằng dấu phẩy."
            />
            <Field
              label="Hạn nhận hồ sơ"
              type="date"
              required
              min={recruitmentDate()}
              hint="Ngày kết thúc tuyển. Tin tự đóng sau 23:59 ngày đã chọn (giờ Việt Nam)."
              value={job.deadline}
              onChange={(e) => set("deadline", e.target.value)}
            />
            <details>
              <summary className="blue bold">
                Câu hỏi và tiêu chí sàng lọc
              </summary>
              <div className="stack space-top">
                <TextArea
                  label="Câu hỏi dành cho ứng viên"
                  value={questions}
                  onChange={(e) => setQuestions(e.target.value)}
                  placeholder="Mỗi câu hỏi trên một dòng"
                />
                <TextArea
                  label="Tiêu chí đánh giá"
                  value={job.criteria}
                  onChange={(e) => set("criteria", e.target.value)}
                />
                <p className="small muted">
                  Tiêu chí được lưu để tích hợp dịch vụ sàng lọc sau.
                </p>
              </div>
            </details>
            <FormActions>
              <Button
                type="submit"
                value="draft"
                variant="secondary"
                disabled={busy}
              >
                Lưu nháp
              </Button>
              <Button type="submit" value="publish" disabled={busy}>
                {existing ? "Lưu và mở tuyển" : "Đăng tin tuyển dụng"}
              </Button>
            </FormActions>
          </form>
        </Card>
      </div>
    );
  if (mode === "candidate") {
    if (!candidate)
      return (
        <Empty
          title="Không tìm thấy hồ sơ"
          action={
            <ButtonLink href="/company/candidates">
              Về danh sách ứng viên
            </ButtonLink>
          }
        />
      );
    return (
      <>
        <PageHeading
          title="Hồ sơ ứng viên"
          description={candidate.jobTitle}
          back="/company/candidates"
        />
        <div className="detail-layout">
          <div className="stack">
            <Card>
              <div className="row">
                <Avatar name={candidate.name} size="lg" />
                <div>
                  <h2>{candidate.name}</h2>
                  <p className="small muted">{candidate.headline}</p>
                  <p className="small blue">{candidate.email}</p>
                </div>
              </div>
              <div className="divider" />
              <div className="between">
                <span className="small muted">
                  Ứng tuyển ngày {candidate.date}
                </span>
                <Status value={candidate.stage} />
              </div>
              <div className="file-row section-gap">
                <FileText size={26} />
                <span className="grow small">{candidate.cv}</span>
                <Button variant="secondary" onClick={() => setShowCV(true)}>
                  Xem thông tin CV
                </Button>
              </div>
            </Card>
            {candidate.details && (
              <Card>
                <h3>Thông tin ứng tuyển</h3>
                <ApplicationInfoSummary details={candidate.details} />
              </Card>
            )}
            <Card>
              <h3>Câu trả lời ứng tuyển</h3>
              <div className="stack section-gap">
                {candidate.answers.map((a, i) => (
                  <div key={i}>
                    <p className="small bold">
                      {data.jobs.find((j) => j.id === candidate.jobId)
                        ?.questions[i] ?? `Câu hỏi ${i + 1}`}
                    </p>
                    <p className="small muted space-top">{a}</p>
                  </div>
                ))}
              </div>
            </Card>
            <Card>
              <h3>Ghi chú nội bộ</h3>
              <div className="stack-sm space-top">
                {candidate.notes.map((n, i) => (
                  <div className="comment" key={i}>
                    {n}
                  </div>
                ))}
                <TextArea
                  label="Thêm ghi chú"
                  value={note}
                  onChange={(e) => setNote(e.target.value)}
                  placeholder="Nhận xét sau khi xem hồ sơ…"
                  maxLength={2000}
                />
                <Button
                  variant="secondary"
                  disabled={!note.trim()}
                  onClick={async () => {
                    if (
                      await run(
                        service.updateApplication(
                          candidate.id,
                          candidate.stage,
                          candidate.assignee,
                          note,
                        ),
                        "Đã thêm ghi chú",
                      )
                    )
                      setNote("");
                  }}
                >
                  Lưu ghi chú
                </Button>
              </div>
            </Card>
          </div>
          <div className="stack">
            <Card>
              <div className="stack">
                <h3>Tiến trình tuyển dụng</h3>
                <Select
                  label="Trạng thái"
                  options={stages}
                  value={stage}
                  onChange={(e) => setStage(e.target.value)}
                />
                {stage === "Phỏng vấn" &&
                  !["Đã tuyển", "Từ chối"].includes(candidate.stage) && (
                    <Button
                      variant="secondary"
                      disabled={busy}
                      onClick={() => setShowInterview(true)}
                    >
                      Gửi thông báo cho ứng viên
                    </Button>
                  )}
                <Button
                  onClick={() =>
                    run(
                      service.updateApplication(
                        candidate.id,
                        stage,
                        candidate.assignee,
                      ),
                      "Đã cập nhật hồ sơ",
                    )
                  }
                >
                  Lưu trạng thái
                </Button>
              </div>
            </Card>
            <Card>
              <h3>Lịch sử</h3>
              <div className="timeline section-gap">
                {candidate.history.map((h, i) => (
                  <div key={i}>{h}</div>
                ))}
              </div>
            </Card>
            <div className="notice-box">
              Chưa có kết quả phân tích CV từ dịch vụ đánh giá.
            </div>
          </div>
        </div>
        {showCV && (
          <Modal title="Thông tin CV" onClose={() => setShowCV(false)}>
            <div className="stack">
              <div className="notice-box">
                Thông tin dưới đây được lấy từ hồ sơ ứng tuyển. Nội dung tệp gốc{" "}
                {candidate.cv} chưa được tải lên máy chủ.
              </div>
              <h2>{candidate.name}</h2>
              <p>{candidate.headline}</p>
              <p className="muted">
                Ứng tuyển {candidate.jobTitle} tại {candidate.company}.
              </p>
              <Button
                variant="secondary"
                onClick={() =>
                  downloadText(
                    `${candidate.name}-thong-tin.txt`,
                    `${candidate.name}\n${candidate.headline}\n${candidate.email}\n${candidate.jobTitle}\n\n${candidate.answers.join("\n")}`,
                  )
                }
              >
                <Download size={15} />
                Tải thông tin TXT
              </Button>
            </div>
          </Modal>
        )}
        {showInterview && (
          <InterviewInvitationForm
            application={candidate}
            onClose={() => setShowInterview(false)}
            onSent={() => {
              setStage("Phỏng vấn");
              setShowInterview(false);
            }}
          />
        )}
      </>
    );
  }
  if (mode === "candidates")
    return (
      <>
        <PageHeading
          title="Ứng viên"
          description="Theo dõi hồ sơ và đưa ra bước tiếp theo."
          action={
            <Button
              variant="secondary"
              onClick={() => {
                const safe = (v: string) =>
                  '"' +
                  (/^[=+@\-]/.test(v) ? "'" : "") +
                  v.replaceAll('"', '""') +
                  '"';
                downloadText(
                  "ung-vien.csv",
                  "\uFEFF" +
                    [
                      ["Họ tên", "Email", "Vị trí", "Trạng thái"],
                      ...candidates.map((a) => [
                        a.name,
                        a.email,
                        a.jobTitle,
                        a.stage,
                      ]),
                    ]
                      .map((row) => row.map(safe).join(","))
                      .join("\r\n"),
                  "text/csv;charset=utf-8",
                );
              }}
            >
              <Download size={15} />
              Xuất danh sách
            </Button>
          }
        />
        <div className="filter-bar">
          <SearchInput
            value={search}
            onChange={setSearch}
            placeholder="Tìm ứng viên theo tên"
          />
          <select
            aria-label="Lọc theo vị trí"
            value={filterJob}
            onChange={(e) => setFilterJob(e.target.value)}
          >
            <option value="all">Tất cả vị trí</option>
            {owned.map((j) => (
              <option key={j.id} value={j.id}>
                {j.title}
              </option>
            ))}
          </select>
          <select
            aria-label="Cách hiển thị"
            value={view}
            onChange={(e) => setView(e.target.value)}
          >
            <option>Danh sách</option>
            <option>Bảng tiến trình</option>
          </select>
        </div>
        <Tabs items={["Tất cả", ...stages]} value={tab} onChange={setTab} />
        {!candidates.length ? (
          <Card>
            <Empty
              title="Chưa có hồ sơ phù hợp"
              description="Thử thay đổi bộ lọc hoặc chọn vị trí khác."
            />
          </Card>
        ) : view === "Bảng tiến trình" ? (
          <div className="kanban">
            {stages.map((s) => (
              <div className="kanban-column" key={s}>
                <h3>
                  {s} · {candidates.filter((a) => a.stage === s).length}
                </h3>
                {candidates
                  .filter((a) => a.stage === s)
                  .map((a) => (
                    <Link
                      key={a.id}
                      className="kanban-item"
                      href={`/company/candidates/detail?id=${a.id}`}
                    >
                      <Avatar name={a.name} size="sm" />
                      <p>
                        <strong>{a.name}</strong>
                      </p>
                      <p>{a.jobTitle}</p>
                      <Badge>{a.date}</Badge>
                    </Link>
                  ))}
              </div>
            ))}
          </div>
        ) : (
          <Card className="no-padding">
            <div className="table-scroll">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Ứng viên</th>
                    <th>Vị trí</th>
                    <th>Trạng thái</th>
                    <th />
                  </tr>
                </thead>
                <tbody>
                  {candidates.map((a) => (
                    <tr key={a.id}>
                      <td>
                        <div className="row">
                          <Avatar name={a.name} size="sm" />
                          <div>
                            <strong>{a.name}</strong>
                            <small>{a.date}</small>
                          </div>
                        </div>
                      </td>
                      <td>{a.jobTitle}</td>
                      <td>
                        <Status value={a.stage} />
                      </td>
                      <td>
                        <Link href={`/company/candidates/detail?id=${a.id}`}>
                          Xem hồ sơ
                        </Link>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="table-caption">{candidates.length} hồ sơ</div>
          </Card>
        )}
      </>
    );
  const jobs = owned.filter(
    (j) =>
      (tab === "Tất cả" || j.status === tab) &&
      j.title.toLowerCase().includes(search.toLowerCase()),
  );
  return (
    <>
      <PageHeading
        title="Tin tuyển dụng"
        description="Quản lý cơ hội và tìm đồng đội mới cho doanh nghiệp."
        action={
          <ButtonLink href="/company/jobs/new">
            <Plus size={16} />
            Tạo tin tuyển dụng
          </ButtonLink>
        }
      />
      <div className="stats-grid">
        <Card className="stat-card">
          <span>Tin đang tuyển</span>
          <strong>
            {owned.filter((j) => j.status === "Đang tuyển").length}
          </strong>
        </Card>
        <Card className="stat-card">
          <span>Hồ sơ ứng viên</span>
          <strong>{companyApplications.length}</strong>
        </Card>
        <Card className="stat-card">
          <span>Chờ xem xét</span>
          <strong>
            {companyApplications.filter((a) => a.stage === "Mới").length}
          </strong>
        </Card>
      </div>
      <Tabs
        items={["Tất cả", "Đang tuyển", "Nháp", "Tạm dừng", "Đã đóng"]}
        value={tab}
        onChange={setTab}
      />
      <div className="filter-bar">
        <SearchInput
          value={search}
          onChange={setSearch}
          placeholder="Tìm tin tuyển dụng"
        />
      </div>
      <Card className="no-padding recruitment-job-list">
        <div className="table-scroll">
          <table className="data-table">
            <thead>
              <tr>
                <th>Tin tuyển dụng</th>
                <th>Hồ sơ</th>
                <th>Trạng thái</th>
                <th>Ngày kết thúc tuyển</th>
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {jobs.map((j) => (
                <tr key={j.id}>
                  <td>
                    <Link href={`/company/jobs/new?id=${j.id}`}>
                      <strong>{j.title}</strong>
                    </Link>
                    <small>
                      {j.location} · {j.mode}
                    </small>
                  </td>
                  <td data-label="Hồ sơ">
                    <Link href={`/company/candidates?job=${j.id}`}>
                      {
                        companyApplications.filter((a) => a.jobId === j.id)
                          .length
                      }{" "}
                      ứng viên
                    </Link>
                  </td>
                  <td data-label="Trạng thái">
                    <Status value={j.status} />
                  </td>
                  <td data-label="Ngày kết thúc tuyển">
                    {j.deadline
                      ? new Date(j.deadline).toLocaleDateString("vi-VN")
                      : "Chưa đặt hạn"}
                  </td>
                  <td data-label="Thao tác">
                    <div className="row gap-sm wrap">
                      {j.status === "Đã đóng" ? (
                        (["renew", "repost", "delete"] as const).map(
                          (action) => (
                            <Button
                              key={action}
                              variant={
                                action === "delete" ? "danger" : "secondary"
                              }
                              disabled={busy}
                              onClick={() => setLifecycle({ job: j, action })}
                            >
                              {jobActionLabels[action]}
                            </Button>
                          ),
                        )
                      ) : (
                        <>
                          <Link href={`/company/jobs/new?id=${j.id}`}>
                            Chỉnh sửa
                          </Link>
                          {j.status !== "Nháp" && (
                            <Button
                              variant="ghost"
                              onClick={() =>
                                run(
                                  service.upsertJob({
                                    ...j,
                                    status:
                                      j.status === "Đang tuyển"
                                        ? "Tạm dừng"
                                        : "Đang tuyển",
                                  }),
                                  "Đã cập nhật trạng thái",
                                )
                              }
                            >
                              {j.status === "Đang tuyển"
                                ? "Tạm dừng"
                                : "Mở tuyển"}
                            </Button>
                          )}
                        </>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {!jobs.length && (
          <Empty
            title="Chưa có tin tuyển dụng"
            action={
              <ButtonLink href="/company/jobs/new">Tạo tin đầu tiên</ButtonLink>
            }
          />
        )}
        <div className="table-caption">{jobs.length} tin tuyển dụng</div>
      </Card>
      {lifecycle && (
        <JobLifecycleDialog
          action={lifecycle.action}
          title={lifecycle.job.title}
          deadline={lifecycle.job.deadline}
          onClose={() => setLifecycle(null)}
          onConfirm={(deadline) =>
            run(
              lifecycle.action === "renew"
                ? service.renewJob(lifecycle.job.id, deadline)
                : lifecycle.action === "repost"
                  ? service.repostJob(lifecycle.job.id, deadline)
                  : service.deleteJob(lifecycle.job.id),
              lifecycle.action === "delete"
                ? "Đã xóa bài đăng tuyển"
                : lifecycle.action === "renew"
                  ? "Đã gia hạn và mở tuyển lại"
                  : "Đã tạo đợt tuyển mới",
            )
          }
        />
      )}
    </>
  );
}
