"use client";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useState, type MouseEvent } from "react";
import {
  Bookmark,
  MapPin,
  Briefcase,
  Clock,
  ArrowRight,
  Check,
  FileText,
  Building2,
  CircleDollarSign,
  Flame,
  Search,
} from "lucide-react";
import { useApp } from "@/components/provider";
import {
  Avatar,
  Badge,
  Button,
  ButtonLink,
  Card,
  Empty,
  Field,
  IconButton,
  Modal,
  PageHeading,
  Select,
  Status,
  Stepper,
  Tabs,
  TextArea,
} from "@/components/ui";
import { service, validateFile } from "@/services/aresa-service";
import type { Job, Application, ApplicationDetails } from "@/types";
import { companyOwnsJob } from "@/lib/company-workspaces";
import { getApplicationDetailsError } from "@/lib/application-details";
import { candidateOwnsApplication } from "@/lib/application-ownership";
import { deadlineExpired } from "@/lib/job-deadline";
import JobDetail from "./job-detail";
import CvMatchPanel from "./cv-match-panel";
import ApplicationInfoFields, {
  ApplicationInfoSummary,
} from "./application-info-fields";
import "./jobs.css";
import "./cv-match.css";
export function JobCard({
  job,
  selected = false,
  onSelect,
}: {
  job: Job;
  selected?: boolean;
  onSelect?: (id: string) => void;
}) {
  const { data, run, requireAuth } = useApp();
  const saved = !!data.session && job.saved;
  const router = useRouter();
  const [showAllSkills, setShowAllSkills] = useState(false);
  const selectFromLink = (event: MouseEvent<HTMLAnchorElement>) => {
    if (
      !onSelect ||
      event.button !== 0 ||
      event.metaKey ||
      event.ctrlKey ||
      event.shiftKey ||
      event.altKey ||
      !window.matchMedia("(min-width: 1200px)").matches
    )
      return;
    event.preventDefault();
    onSelect(job.id);
  };
  const benefits = job.benefits
    .split(/\r?\n/)
    .map((line) => line.replace(/^\s*[-•]\s*/, "").trim())
    .filter(Boolean)
    .slice(0, 3);
  const posted = job.postedAt ? new Date(job.postedAt) : null;
  const hours = posted
    ? Math.floor((Date.now() - posted.getTime()) / 3600000)
    : -1;
  const postedLabel =
    hours < 0 || !posted || Number.isNaN(hours)
      ? "Đang nhận hồ sơ"
      : hours < 1
        ? "Vừa đăng tuyển"
        : hours < 24
          ? `Đăng tải cách đây ${hours} giờ`
          : `Đăng ngày ${posted.toLocaleDateString("vi-VN")}`;
  return (
    <div
      className="job-card-hit"
      onClick={(event) => {
        if ((event.target as HTMLElement).closest("a, button")) return;
        if (onSelect && window.matchMedia("(min-width: 1200px)").matches)
          onSelect(job.id);
        else router.push(`/jobs/detail?id=${job.id}`);
      }}
    >
      <Card className={`job-card ${selected ? "job-card-selected" : ""}`}>
        <div className="job-card-top">
          <span className="job-posted">{postedLabel}</span>
          {job.featured && (
            <span className="job-ribbon">
              <Flame size={17} fill="currentColor" /> NỔI BẬT
            </span>
          )}
        </div>
        <Link
          className="job-title-link"
          href={`/jobs/detail?id=${job.id}`}
          onClick={selectFromLink}
        >
          <h3>{job.title}</h3>
        </Link>
        <div className="row job-company">
          <Avatar name={job.company} color={job.color} square size="lg" src={job.companyLogoUrl} />
          <p className="company-line">{job.company}</p>
        </div>
        <div className="job-salary" data-missing={!job.salary}>
          <CircleDollarSign size={22} />
          <strong>
            {job.salary || "Chưa có thông tin lương"}
            {!job.salary || job.salary === "Thỏa thuận" ? "" : " / tháng"}
          </strong>
        </div>
        <div className="job-facts">
          <div>
            <Briefcase size={19} />
            <span>Cấp bậc: {job.level || "Chưa cung cấp"}</span>
          </div>
          <div>
            <Building2 size={19} />
            <span>
              {job.mode === "Hybrid"
                ? "Làm việc kết hợp"
                : job.mode === "Remote"
                  ? "Làm việc từ xa"
                  : job.mode === "Onsite"
                    ? "Tại văn phòng"
                    : job.mode}
            </span>
            <span aria-hidden="true">·</span>
            <MapPin size={19} />
            <span>{job.location}</span>
          </div>
        </div>
        <div className="tag-list job-skills">
          {(showAllSkills ? job.skills : job.skills.slice(0, 5)).map((s) => (
            <span key={s} className="tag">
              {s}
            </span>
          ))}
          {job.skills.length > 5 && (
            <button
              type="button"
              className="tag job-skills-toggle"
              aria-expanded={showAllSkills}
              aria-label={
                showAllSkills
                  ? "Thu gọn kỹ năng"
                  : `Xem thêm ${job.skills.length - 5} kỹ năng`
              }
              onClick={() => setShowAllSkills(!showAllSkills)}
            >
              {showAllSkills ? "Thu gọn" : `+${job.skills.length - 5}`}
            </button>
          )}
        </div>
        {benefits.length > 0 && (
          <ul className="job-benefits">
            {benefits.map((benefit, index) => (
              <li key={index}>{benefit}</li>
            ))}
          </ul>
        )}
        <div className="job-bottom">
          <small>
            Nhận hồ sơ đến{" "}
            <strong className="key-info key-deadline">
              {job.deadline
                ? new Date(job.deadline).toLocaleDateString("vi-VN")
                : "Chưa cung cấp"}
            </strong>
          </small>
          <div className="row gap-sm job-card-actions">
            <IconButton
              label={saved ? `Bỏ lưu ${job.title}` : `Lưu ${job.title}`}
              aria-pressed={saved}
              onClick={() => {
                if (requireAuth(`/jobs/detail?id=${job.id}`))
                  run(service.saveJob(job.id));
              }}
            >
              <Bookmark
                size={20}
                color={saved ? "var(--blue)" : "currentColor"}
                fill={saved ? "var(--accent-soft)" : "none"}
              />
            </IconButton>
            <Link
              href={`/jobs/detail?id=${job.id}`}
              className="btn btn-secondary"
              onClick={selectFromLink}
            >
              Xem công việc
              <ArrowRight size={13} />
            </Link>
          </div>
        </div>
      </Card>
    </div>
  );
}
export default function Jobs({ mode }: { mode?: string }) {
  const { data, run } = useApp();
  const params = useSearchParams();
  const [search, setSearch] = useState(params.get("q") ?? "");
  const [searchDraft, setSearchDraft] = useState(params.get("q") ?? "");
  const [selectedJobId, setSelectedJobId] = useState(params.get("id") ?? "");
  const [location, setLocation] = useState(
    ["Hà Nội", "Đà Nẵng", "TP. Hồ Chí Minh"].includes(
      params.get("location") ?? "",
    )
      ? params.get("location")!
      : "Tất cả địa điểm",
  );
  const [work, setWork] = useState("Mọi hình thức");
  const [level, setLevel] = useState("Mọi cấp bậc");
  const job = data.jobs.find(
    (j) =>
      j.id === (params.get("id") ?? "j1") &&
      j.status !== "Đã xóa" &&
      (!["Nháp", "Chờ duyệt"].includes(j.status) ||
        (data.session?.role === "company" && companyOwnsJob(data.company, j))),
  );
  if (mode === "detail") {
    if (!job)
      return (
        <Empty
          title="Không tìm thấy công việc"
          action={<ButtonLink href="/jobs">Về việc làm</ButtonLink>}
        />
      );
    return <JobDetail job={job} />;
  }
  const jobs = data.jobs.filter(
    (j) =>
      j.status === "Đang tuyển" &&
      (mode !== "saved" || j.saved) &&
      `${j.title} ${j.company} ${j.skills.join(" ")}`
        .toLowerCase()
        .includes(search.toLowerCase()) &&
      (location === "Tất cả địa điểm" || j.location === location) &&
      (work === "Mọi hình thức" || j.mode === work) &&
      (level === "Mọi cấp bậc" || j.level === level),
  );
  const selectedJob = jobs.find((item) => item.id === selectedJobId) ?? jobs[0];
  return (
    <>
      {mode === "saved" ? (
        <PageHeading
          title="Việc làm đã lưu"
          description="Các cơ hội bạn muốn cân nhắc thêm."
        />
      ) : (
        <h1
          style={{
            position: "absolute",
            width: 1,
            height: 1,
            overflow: "hidden",
            clipPath: "inset(50%)",
            whiteSpace: "nowrap",
          }}
        >
          Việc làm
        </h1>
      )}
      <div className="filter-bar">
        <form
          role="search"
          className="job-search-form"
          onSubmit={(event) => {
            event.preventDefault();
            setSearch(searchDraft.trim());
          }}
        >
          <input
            type="search"
            aria-label="Tìm việc theo kỹ năng, chức danh hoặc công ty"
            placeholder="Nhập kỹ năng (Java, iOS...), chức danh hoặc công ty..."
            value={searchDraft}
            onChange={(event) => setSearchDraft(event.target.value)}
          />
          <button
            type="submit"
            aria-label="Tìm kiếm việc làm"
            title="Tìm kiếm việc làm"
          >
            <Search size={25} strokeWidth={2.2} aria-hidden="true" />
          </button>
        </form>
        <select
          aria-label="Địa điểm"
          value={location}
          onChange={(e) => setLocation(e.target.value)}
        >
          {["Tất cả địa điểm", "Đà Nẵng", "Hà Nội", "TP. Hồ Chí Minh"].map(
            (x) => (
              <option key={x}>{x}</option>
            ),
          )}
        </select>
        <select
          aria-label="Hình thức làm việc"
          value={work}
          onChange={(e) => setWork(e.target.value)}
        >
          {["Mọi hình thức", "Hybrid", "Remote", "Onsite"].map((x) => (
            <option key={x}>{x}</option>
          ))}
        </select>
        <select
          aria-label="Cấp bậc"
          value={level}
          onChange={(e) => setLevel(e.target.value)}
        >
          {["Mọi cấp bậc", "Intern", "Junior", "Middle", "Senior"].map((x) => (
            <option key={x}>{x}</option>
          ))}
        </select>
      </div>
      <div
        className="between"
        style={{ marginBottom: 20, flexWrap: "wrap", gap: 12 }}
      >
        <span className="small muted">
          {jobs.length} công việc{" "}
          {mode === "saved" ? "đã lưu" : "phù hợp với tìm kiếm"}
        </span>
        {data.session && (
          <ButtonLink variant="secondary" href="/career-preferences">
            Mong muốn nghề nghiệp
          </ButtonLink>
        )}
        {(search ||
          location !== "Tất cả địa điểm" ||
          work !== "Mọi hình thức" ||
          level !== "Mọi cấp bậc") && (
          <Button
            variant="ghost"
            onClick={() => {
              setSearch("");
              setSearchDraft("");
              setLocation("Tất cả địa điểm");
              setWork("Mọi hình thức");
              setLevel("Mọi cấp bậc");
            }}
          >
            Xóa bộ lọc
          </Button>
        )}
      </div>
      <div className="jobs-split">
        <div className="stack jobs-list">
          {jobs.map((j) => (
            <JobCard
              key={j.id}
              job={j}
              selected={selectedJob?.id === j.id}
              onSelect={setSelectedJobId}
            />
          ))}
          {!jobs.length && (
            <Card>
              <Empty
                title="Chưa tìm thấy công việc"
                description="Thử đổi từ khóa hoặc bớt bộ lọc để xem thêm cơ hội."
              />
            </Card>
          )}
        </div>
        {selectedJob && (
          <aside
            className="jobs-detail-pane"
            aria-label={`Chi tiết công việc ${selectedJob.title}`}
            key={selectedJob.id}
          >
            <JobDetail job={selectedJob} embedded />
          </aside>
        )}
      </div>
    </>
  );
}
export function Applications({ mode }: { mode?: string }) {
  const { data, run, toast, busy } = useApp();
  const params = useSearchParams();
  const [step, setStep] = useState(0);
  const [cv, setCv] = useState(data.profile.cv?.name ?? "");
  const [cvRevision, setCvRevision] = useState(0);
  const [information, setInformation] = useState<
    Omit<ApplicationDetails, "consent" | "preferredLocations">
  >({
    fullName: data.profile.name,
    phone: "",
    experience: "",
    noForeignLanguages: false,
    languages: [{ language: "", level: "" }],
    coverLetter: "",
  });
  const [consentJobId, setConsentJobId] = useState<string | null>(null);
  const [showDataTerms, setShowDataTerms] = useState(false);
  const [answers, setAnswers] = useState<string[]>([]);
  const [sent, setSent] = useState(false);
  const [tab, setTab] = useState("Tất cả");
  const [selected, setSelected] = useState<Application | null>(null);
  const job = data.jobs.find((j) => j.id === (params.get("id") ?? "j1"));
  const jobLocation = job?.location?.trim() ?? "";
  const applicationDetails: ApplicationDetails = {
    ...information,
    preferredLocations: jobLocation ? [jobLocation] : [],
    consent: !!job && consentJobId === job.id,
  };
  const selectCv = (name: string) => {
    setCv(name);
    setCvRevision((revision) => revision + 1);
  };
  if (mode === "apply") {
    if (!job)
      return (
        <Empty
          title="Không tìm thấy công việc"
          action={<ButtonLink href="/jobs">Tìm công việc khác</ButtonLink>}
        />
      );
    if (sent)
      return (
        <Card className="success-card">
          <div className="success-icon">
            <Check size={30} />
          </div>
          <h2>Hồ sơ đã sẵn sàng!</h2>
          <p>
            Đã lưu hồ sơ ứng tuyển {job.title} tại {job.company} trên trình
            duyệt này. Hồ sơ chưa được chuyển tới doanh nghiệp.
          </p>
          <ButtonLink href="/applications">
            Theo dõi hồ sơ
            <ArrowRight size={16} />
          </ButtonLink>
        </Card>
      );
    if (job.status !== "Đang tuyển" || deadlineExpired(job.deadline))
      return (
        <Empty
          title="Tin đã đóng hoặc hết hạn nhận hồ sơ"
          action={<ButtonLink href="/jobs">Tìm công việc khác</ButtonLink>}
        />
      );
    if (
      data.applications.some(
        (a) => candidateOwnsApplication(data.session, a) && a.jobId === job.id,
      )
    )
      return (
        <Empty
          title="Bạn đã ứng tuyển công việc này"
          action={
            <ButtonLink href="/applications">Xem hồ sơ đã gửi</ButtonLink>
          }
        />
      );
    return (
      <div className="application-flow">
        <PageHeading
          title={`Ứng tuyển ${job.title}`}
          description={job.company}
          back={`/jobs/detail?id=${job.id}`}
        />
        <Stepper
          steps={["Chọn CV", "Điền thông tin", "Kiểm tra"]}
          step={step}
        />
        <div className="application-layout">
          <Card>
            <form
              onSubmit={async (e) => {
                e.preventDefault();
                if (step === 0 && !cv) {
                  toast("Vui lòng chọn một CV.", true);
                  return;
                }
                if (step === 1) {
                  const error = getApplicationDetailsError(applicationDetails, {
                    requireConsent: false,
                  });
                  if (error) {
                    toast(error, true);
                    return;
                  }
                }
                if (step < 2) {
                  setStep(step + 1);
                  return;
                }
                if (
                  await run(
                    service.apply(job.id, cv, answers, applicationDetails),
                  )
                )
                  setSent(true);
              }}
            >
              <div className="stack">
                {step === 0 ? (
                  <>
                    <h2>Chọn CV của bạn</h2>
                    {data.profile.cv && (
                      <label className="file-row">
                        <input
                          type="radio"
                          name="cv"
                          checked={cv === data.profile.cv.name}
                          onChange={() => selectCv(data.profile.cv!.name)}
                        />
                        <FileText size={25} />
                        <div>
                          <strong>{data.profile.cv.name}</strong>
                          <p className="small muted">
                            CV đang dùng trong hồ sơ
                          </p>
                        </div>
                      </label>
                    )}
                    <label className="upload-box">
                      <FileText size={26} />
                      <strong>Hoặc tải lên CV khác</strong>
                      <small>PDF, DOCX · tối đa 5 MB</small>
                      <span className="upload-trigger">Chọn tệp CV</span>
                      <input
                        aria-label="Tải CV ứng tuyển"
                        type="file"
                        accept=".pdf,.docx"
                        onChange={(e) => {
                          const f = e.target.files?.[0];
                          if (!f) return;
                          try {
                            validateFile(f);
                            selectCv(f.name);
                          } catch (err) {
                            toast((err as Error).message, true);
                            e.target.value = "";
                          }
                        }}
                      />
                    </label>
                    {cv && <p className="small blue">Đã chọn: {cv}</p>}
                    <p className="small muted">
                      Đã lưu tên CV đã chọn. Tệp chưa được tải lên máy chủ.
                    </p>
                  </>
                ) : step === 1 ? (
                  <>
                    <ApplicationInfoFields
                      value={information}
                      jobLocation={jobLocation}
                      onChange={setInformation}
                    />
                    {job.questions.length > 0 && (
                      <h2>Câu hỏi từ nhà tuyển dụng</h2>
                    )}
                    {job.questions.length > 0 &&
                      job.questions.map((q, i) => (
                        <TextArea
                          key={q}
                          label={q}
                          value={answers[i] ?? ""}
                          required
                          maxLength={2000}
                          onChange={(e) => {
                            const next = [...answers];
                            next[i] = e.target.value;
                            setAnswers(next);
                          }}
                        />
                      ))}
                  </>
                ) : (
                  <>
                    <h2>Kiểm tra hồ sơ</h2>
                    <ApplicationInfoSummary details={applicationDetails} />
                    <dl className="info-list">
                      <div>
                        <dt>Email</dt>
                        <dd>{data.session?.email}</dd>
                      </div>
                      <div>
                        <dt>CV</dt>
                        <dd>{cv}</dd>
                      </div>
                    </dl>
                    {job.questions.map((q, i) => (
                      <div key={q}>
                        <strong className="small">{q}</strong>
                        <p className="muted small">{answers[i]}</p>
                      </div>
                    ))}
                    <label className="checkbox-row">
                      <input
                        type="checkbox"
                        required
                        checked={applicationDetails.consent}
                        onChange={(event) =>
                          setConsentJobId(event.target.checked ? job.id : null)
                        }
                      />
                      Tôi đã kiểm tra thông tin và đồng ý với thỏa thuận sử dụng
                      dữ liệu cá nhân cho hồ sơ ứng tuyển này.
                    </label>
                    <Button
                      type="button"
                      variant="ghost"
                      className="application-terms-link"
                      onClick={() => setShowDataTerms(true)}
                    >
                      Xem thỏa thuận sử dụng dữ liệu cá nhân
                    </Button>
                  </>
                )}
              </div>
              <div className="form-actions">
                {step > 0 && (
                  <Button
                    type="button"
                    variant="secondary"
                    onClick={() => setStep(step - 1)}
                  >
                    Quay lại
                  </Button>
                )}
                <Button type="submit" disabled={busy}>
                  {step === 2 ? "Gửi hồ sơ" : "Tiếp tục"}
                  <ArrowRight size={15} />
                </Button>
              </div>
            </form>
          </Card>
          <CvMatchPanel key={`${job.id}-${cvRevision}`} job={job} cvName={cv} />
        </div>
        {showDataTerms && (
          <Modal
            title="Thỏa thuận sử dụng dữ liệu cá nhân"
            onClose={() => setShowDataTerms(false)}
          >
            <div className="stack">
              <p>Thông tin sử dụng dữ liệu hồ sơ ứng tuyển.</p>
              <p>
                Thông tin cá nhân, câu trả lời và tên CV hiện được lưu trên
                trình duyệt này. Dữ liệu chưa được chuyển tới doanh nghiệp; tệp
                CV chưa được tải lên máy chủ.
              </p>
              <Button type="button" onClick={() => setShowDataTerms(false)}>
                Đã hiểu
              </Button>
            </div>
          </Modal>
        )}
      </div>
    );
  }
  const list = data.applications.filter(
    (a) =>
      candidateOwnsApplication(data.session, a) &&
      (tab === "Tất cả" || a.stage === tab),
  );
  return (
    <>
      <PageHeading
        title="Hồ sơ đã ứng tuyển"
        description="Theo dõi từng bước tiến tới công việc mới."
        action={
          <ButtonLink href="/jobs" variant="secondary">
            Tìm thêm việc làm
          </ButtonLink>
        }
      />
      <Tabs
        items={[
          "Tất cả",
          "Mới",
          "Đang xem xét",
          "Phỏng vấn",
          "Đã tuyển",
          "Từ chối",
        ]}
        value={tab}
        onChange={setTab}
      />
      <div className="stack">
        {list.map((a) => (
          <Card key={a.id}>
            <div className="row">
              <Avatar name={a.company} square />
              <div className="grow">
                <h3>{a.jobTitle}</h3>
                <p className="muted small">
                  {a.company} · Đã gửi {a.date}
                </p>
              </div>
              <Status value={a.stage} />
            </div>
            <div className="job-bottom">
              <span className="small muted">{a.cv}</span>
              <Button variant="secondary" onClick={() => setSelected(a)}>
                Xem hồ sơ
              </Button>
            </div>
          </Card>
        ))}
        {!list.length && (
          <Card>
            <Empty
              title="Chưa có hồ sơ trong mục này"
              action={<ButtonLink href="/jobs">Khám phá việc làm</ButtonLink>}
            />
          </Card>
        )}
      </div>
      {selected && candidateOwnsApplication(data.session, selected) && (
        <Modal title="Tiến trình ứng tuyển" onClose={() => setSelected(null)}>
          <div className="stack">
            <div>
              <h3>{selected.jobTitle}</h3>
              <p className="muted small">{selected.company}</p>
            </div>
            <div className="file-row">
              <FileText size={23} />
              <div>
                <strong className="small">{selected.cv}</strong>
                <p className="muted small">Thông tin tệp CV đã chọn</p>
              </div>
            </div>
            {selected.details && (
              <ApplicationInfoSummary details={selected.details} />
            )}
            <div className="timeline">
              {selected.history.map((h, i) => (
                <div key={i}>{h}</div>
              ))}
            </div>
            <ButtonLink
              href={`/jobs/detail?id=${selected.jobId}`}
              variant="secondary"
            >
              Xem lại công việc
            </ButtonLink>
          </div>
        </Modal>
      )}
    </>
  );
}
