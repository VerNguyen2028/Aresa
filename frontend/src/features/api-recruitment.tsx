"use client";
import { ApplicationCv } from "./api-cv";

import { useEffect, useRef, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import Link from "next/link";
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
  TextArea,
} from "@/components/ui";
import {
  applicationLabels,
  nextApplicationStatuses,
  recApi,
  screeningQuestion,
  type ApplicationStatus,
  type JobContent,
  type ManagedCompany,
  type PageResult,
  type RecApplication,
  type RecJob,
} from "@/services/rec-api";
import { ApplicationAnswers } from "./api-applications";
import InterviewInvitationForm from "./interview-invitation-form";
import { formatInterviewTime } from "@/lib/interview-invitation";
import { interviewApi, type InterviewDetails, type SentInvitation } from "@/services/interview-api";
import {
  JobLifecycleDialog,
  jobActionLabels,
  type JobLifecycleAction,
} from "@/components/job-lifecycle-dialog";
import { useDeadlineClock } from "@/components/use-deadline-clock";
import {
  deadlineDate,
  deadlineExpired,
  deadlineISO,
  recruitmentDate,
} from "@/lib/job-deadline";
import "./recruitment.css";

const failure = (error: unknown) =>
  error instanceof Error
    ? error.message
    : "Không thể tải dữ liệu tuyển dụng. Vui lòng thử lại.";
const jobLabels = { DRAFT: "Nháp", PUBLISHED: "Đang tuyển", CLOSED: "Đã đóng" };
const emptyContent: JobContent = {
  title: "",
  description: "",
  requirements: "",
  location: "",
  employmentType: "Full-time",
  workMode: "Hybrid",
  skills: [],
  applicationDeadline: null,
  reapplyPolicy: "NEVER",
  screeningQuestions: [],
};

export function ApiRecruitment({ mode }: { mode?: string }) {
  return mode === "candidates" || mode === "candidate" ? (
    <RecruitmentCandidates detail={mode === "candidate"} />
  ) : (
    <RecruitmentJobs editor={mode === "editor"} />
  );
}

function useCompanyJobs() {
  const params = useSearchParams();
  const requested = params.get("companyId") ?? "";
  const [companies, setCompanies] = useState<ManagedCompany[]>([]);
  const [companyId, setCompanyId] = useState(requested);
  const [page, setPage] = useState(
    Math.max(0, Math.min(100000, Math.floor(Number(params.get("page")) || 0))),
  );
  const [result, setResult] = useState<PageResult<RecJob> | null>(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [revision, setRevision] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setError("");
    recApi
      .managedCompanies(controller.signal)
      .then(async (value) => {
        if (
          requested &&
          !value.items.some((entry) => entry.company.companyId === requested)
        ) {
          const requestedCompany = await recApi.managedCompany(
            requested,
            controller.signal,
          );
          value = { ...value, items: [...value.items, requestedCompany] };
        }
        if (controller.signal.aborted) return;
        setCompanies(value.items);
        setCompanyId(
          (current) => requested || current || value.items[0]?.company.companyId || "",
        );
        if (!value.items.length) setLoading(false);
      })
      .catch((cause) => {
        if (!controller.signal.aborted) {
          setError(failure(cause));
          setLoading(false);
        }
      });
    return () => controller.abort();
  }, [requested, revision]);
  const company = companies.find(
    (value) => value.company.companyId === companyId,
  )?.company;
  useEffect(() => {
    if (!companyId || !company) return;
    setResult(null);
    if (!company.canRecruit) {
      setLoading(false);
      return;
    }
    const controller = new AbortController();
    setLoading(true);
    setError("");
    recApi
      .companyJobs(companyId, page, controller.signal)
      .then((value) => {
        if (!controller.signal.aborted) setResult(value);
      })
      .catch((cause) => {
        if (!controller.signal.aborted) setError(failure(cause));
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [companyId, company, page]);
  return {
    companies,
    companyId,
    company,
    result,
    setResult,
    page,
    setPage,
    error,
    setError,
    loading,
    setCompanyId,
    reload: () => setRevision((value) => value + 1),
  };
}

function CompanyPicker({
  state,
}: {
  state: ReturnType<typeof useCompanyJobs>;
}) {
  return (
    <>
      {state.companies.length > 0 && (
        <label className="field">
          <span>Doanh nghiệp</span>
          <select
            value={state.companyId}
            onChange={(event) => {
              state.setCompanyId(event.target.value);
              state.setPage(0);
              const url = new URL(window.location.href);
              url.searchParams.set("companyId", event.target.value);
              url.searchParams.delete("page");
              window.history.replaceState(null, "", url);
            }}
          >
            {state.companies.map(({ company }) => (
              <option key={company.companyId} value={company.companyId}>
                {company.name}
              </option>
            ))}
          </select>
        </label>
      )}
      {state.error && (
        <Card>
          <p role="alert">{state.error}</p>
          <Button variant="secondary" onClick={state.reload}>
            Thử tải lại
          </Button>
        </Card>
      )}
      {state.loading && <p role="status">Đang tải tin tuyển dụng…</p>}
      {!state.loading && !state.error && !state.companies.length && (
        <Empty
          title="Chưa có doanh nghiệp được quản lý"
          action={
            <ButtonLink href="/company/settings">
              Tạo hồ sơ doanh nghiệp
            </ButtonLink>
          }
        />
      )}
      {state.company && !state.company.canRecruit && (
        <Card>
          <h2>Doanh nghiệp chưa được phép tuyển dụng</h2>
          <p>
            Hoàn thiện hồ sơ và chờ xác minh trước khi đăng tin hoặc quản lý ứng
            viên.
          </p>
          <ButtonLink
            href={`/company/verification?companyId=${encodeURIComponent(state.companyId)}`}
          >
            Xem hồ sơ xác minh
          </ButtonLink>
        </Card>
      )}
    </>
  );
}

function RecruitmentJobs({ editor }: { editor: boolean }) {
  const router = useRouter();
  const params = useSearchParams();
  const state = useCompanyJobs();
  const id = params.get("id") ?? "";
  const existing = state.result?.items.find((job) => job.jobId === id);
  const [content, setContent] = useState<JobContent>(emptyContent);
  const [skills, setSkills] = useState("");
  const [questions, setQuestions] = useState("");
  const [deadline, setDeadline] = useState("");
  const [busy, setBusy] = useState(false);
  const [closing, setClosing] = useState<RecJob | null>(null);
  const [lifecycle, setLifecycle] = useState<{
    job: RecJob;
    action: JobLifecycleAction;
  } | null>(null);
  const now = useDeadlineClock(
    state.result?.items.map((job) => job.applicationDeadline) ?? [],
  );
  const closed = (job: RecJob) =>
    job.status === "CLOSED" ||
    (job.status === "PUBLISHED" &&
      deadlineExpired(job.applicationDeadline, now));
  useEffect(() => {
    if (!editor || !existing) return;
    setContent(existing);
    setSkills(existing.skills.join(", "));
    setQuestions(existing.screeningQuestions.map(screeningQuestion).join("\n"));
    setDeadline(deadlineDate(existing.applicationDeadline));
  }, [editor, existing]);
  const change = (key: keyof JobContent, value: string) =>
    setContent((current) => ({ ...current, [key]: value }));
  const save = async (event: React.FormEvent) => {
    event.preventDefault();
    if (busy || !state.company?.canRecruit) return;
    let applicationDeadline: string;
    try {
      applicationDeadline = deadlineISO(deadline);
    } catch (cause) {
      state.setError(failure(cause));
      return;
    }
    if (!content.title.trim()) {
      state.setError("Vui lòng nhập tiêu đề công việc.");
      return;
    }
    const screeningQuestions =
      existing &&
      questions ===
        existing.screeningQuestions.map(screeningQuestion).join("\n")
        ? existing.screeningQuestions
        : questions
            .split("\n")
            .map((value) => value.trim())
            .filter(Boolean);
    if (screeningQuestions.length > 100) {
      state.setError("Mỗi tin có tối đa 100 câu hỏi sàng lọc.");
      return;
    }
    const parsedSkills = skills
      .split(",")
      .map((value) => value.trim())
      .filter(Boolean);
    if (
      parsedSkills.length > 64 ||
      parsedSkills.some((value) => value.length > 120)
    ) {
      state.setError("Tối đa 64 kỹ năng, mỗi kỹ năng không quá 120 ký tự.");
      return;
    }
    const payload: JobContent = {
      title: content.title.trim(),
      description: content.description,
      requirements: content.requirements,
      location: content.location,
      employmentType: content.employmentType,
      workMode: content.workMode,
      skills: parsedSkills,
      applicationDeadline,
      reapplyPolicy: content.reapplyPolicy,
      screeningQuestions,
      ...(existing ? { version: existing.version } : {}),
    };
    setBusy(true);
    state.setError("");
    try {
      if (existing) await recApi.updateJob(existing.jobId, payload);
      else await recApi.createJob(state.companyId, payload);
      router.push(
        `/company/jobs?companyId=${encodeURIComponent(state.companyId)}`,
      );
    } catch (cause) {
      state.setError(failure(cause));
    } finally {
      setBusy(false);
    }
  };
  const changeStatus = async (job: RecJob, action: "publish" | "close") => {
    if (busy) return;
    setBusy(true);
    state.setError("");
    try {
      const saved =
        action === "publish"
          ? await recApi.publishJob(job.jobId, job.version)
          : await recApi.closeJob(job.jobId, job.version);
      state.setResult((current) =>
        current
          ? {
              ...current,
              items: current.items.map((item) =>
                item.jobId === saved.jobId ? saved : item,
              ),
            }
          : null,
      );
      return true;
    } catch (cause) {
      state.setError(failure(cause));
      return false;
    } finally {
      setBusy(false);
    }
  };
  return (
    <>
      <PageHeading
        title={
          editor
            ? id
              ? "Chỉnh sửa tin tuyển dụng"
              : "Tạo tin tuyển dụng"
            : "Tin tuyển dụng"
        }
        back={editor ? "/company/jobs" : undefined}
        action={
          !editor && state.company?.canRecruit ? (
            <ButtonLink
              href={`/company/jobs/new?companyId=${encodeURIComponent(state.companyId)}`}
            >
              Tạo tin tuyển dụng
            </ButtonLink>
          ) : undefined
        }
      />
      <CompanyPicker state={state} />
      {state.company?.canRecruit &&
        !state.loading &&
        (editor ? (
          id && !existing ? (
            <Empty
              title="Không tìm thấy tin trong trang đã chọn"
              description="Tin có thể đã được thay đổi. Trở lại danh sách để mở lại tin tuyển dụng."
              action={
                <ButtonLink
                  href={`/company/jobs?companyId=${encodeURIComponent(state.companyId)}`}
                >
                  Về danh sách
                </ButtonLink>
              }
            />
          ) : existing && existing.status !== "DRAFT" ? (
            <Empty
              title="Chỉ có thể chỉnh sửa tin nháp"
              action={
                <ButtonLink href="/company/jobs">Về danh sách</ButtonLink>
              }
            />
          ) : (
            <Card className="form-width">
              <form onSubmit={save}>
                <Field
                  label="Tiêu đề công việc"
                  required
                  maxLength={300}
                  value={content.title}
                  onChange={(event) => change("title", event.target.value)}
                />
                <TextArea
                  label="Mô tả công việc"
                  maxLength={50000}
                  value={content.description ?? ""}
                  onChange={(event) =>
                    change("description", event.target.value)
                  }
                />
                <TextArea
                  label="Yêu cầu công việc"
                  maxLength={50000}
                  value={content.requirements ?? ""}
                  onChange={(event) =>
                    change("requirements", event.target.value)
                  }
                />
                <Field
                  label="Địa điểm"
                  maxLength={200}
                  value={content.location ?? ""}
                  onChange={(event) => change("location", event.target.value)}
                />
                <Select
                  label="Hình thức làm việc"
                  options={["Hybrid", "Onsite", "Remote"]}
                  value={content.workMode ?? "Hybrid"}
                  onChange={(event) => change("workMode", event.target.value)}
                />
                <Select
                  label="Loại hợp đồng"
                  options={["Full-time", "Part-time", "Contract", "Internship"]}
                  value={content.employmentType ?? "Full-time"}
                  onChange={(event) =>
                    change("employmentType", event.target.value)
                  }
                />
                <Field
                  label="Kỹ năng"
                  hint="Phân cách các kỹ năng bằng dấu phẩy."
                  value={skills}
                  onChange={(event) => setSkills(event.target.value)}
                />
                <Field
                  label="Hạn ứng tuyển"
                  type="date"
                  required
                  min={recruitmentDate()}
                  hint="Ngày kết thúc tuyển. Tin tự đóng sau 23:59 ngày đã chọn (giờ Việt Nam)."
                  value={deadline}
                  onChange={(event) => setDeadline(event.target.value)}
                />
                <label className="field">
                  <span>Chính sách nộp lại</span>
                  <select
                    value={content.reapplyPolicy}
                    onChange={(event) =>
                      change("reapplyPolicy", event.target.value)
                    }
                  >
                    <option value="NEVER">Không cho nộp lại</option>
                    <option value="AFTER_WITHDRAWAL">
                      Cho nộp lại sau khi rút hồ sơ
                    </option>
                  </select>
                </label>
                <TextArea
                  label="Câu hỏi sàng lọc"
                  placeholder="Mỗi câu hỏi trên một dòng."
                  value={questions}
                  onChange={(event) => setQuestions(event.target.value)}
                />
                <p>
                  Lưu tin tạo bản nháp. Xuất bản tin từ danh sách khi đã hoàn
                  tất mô tả và hạn ứng tuyển.
                </p>
                <FormActions>
                  <Button type="submit" disabled={busy}>
                    {busy ? "Đang lưu…" : "Lưu tin nháp"}
                  </Button>
                </FormActions>
              </form>
            </Card>
          )
        ) : (
          <>
            {!state.error && state.result?.items.length === 0 && (
              <Empty title="Chưa có tin tuyển dụng" />
            )}
            {!!state.result?.items.length && (
              <Card className="no-padding recruitment-job-list section-gap">
                <div className="table-scroll">
                  <table className="data-table recruitment-management-table">
                    <thead>
                      <tr>
                        <th scope="col">Tin tuyển dụng</th>
                        <th scope="col">Trạng thái</th>
                        <th scope="col">Hạn nhận hồ sơ</th>
                        <th scope="col">Thao tác</th>
                      </tr>
                    </thead>
                    <tbody>
                      {state.result.items.map((job) => {
                        const isClosed = closed(job);
                        const status = isClosed ? "Đã đóng" : jobLabels[job.status];
                        const workMode = { Hybrid: "Kết hợp", Onsite: "Tại văn phòng", Remote: "Từ xa" }[job.workMode ?? ""] ?? job.workMode;
                        return (
                          <tr key={job.jobId}>
                            <td>
                              <h2>{job.title}</h2>
                              <small>{[job.location, workMode].filter(Boolean).join(" · ")}</small>
                            </td>
                            <td data-label="Trạng thái">
                              <Badge tone={isClosed || job.status === "DRAFT" ? "gray" : "green"}>
                                {status}
                              </Badge>
                            </td>
                            <td data-label="Hạn nhận hồ sơ">
                              {job.applicationDeadline ? (
                                <time dateTime={job.applicationDeadline}>
                                  {new Date(job.applicationDeadline).toLocaleDateString("vi-VN", { timeZone: "Asia/Ho_Chi_Minh" })}
                                </time>
                              ) : "Chưa đặt hạn"}
                            </td>
                            <td>
                              <div className="row gap-sm wrap">
                                {job.status === "DRAFT" && (
                                  <>
                                    <ButtonLink
                                      href={`/company/jobs/new?id=${encodeURIComponent(job.jobId)}&companyId=${encodeURIComponent(state.companyId)}&page=${state.page}`}
                                      variant="secondary"
                                    >
                                      Chỉnh sửa
                                    </ButtonLink>
                                    <Button disabled={busy} onClick={() => changeStatus(job, "publish")}>
                                      Xuất bản
                                    </Button>
                                  </>
                                )}
                                {job.status !== "DRAFT" && (
                                  <Button
                                    variant="secondary"
                                    disabled={busy}
                                    onClick={() => setLifecycle({ job, action: "renew" })}
                                  >
                                    {jobActionLabels.renew}
                                  </Button>
                                )}
                                {isClosed ? (
                                  (["repost", "delete"] as const).map((action) => (
                                    <Button
                                      key={action}
                                      variant={action === "delete" ? "danger" : "secondary"}
                                      disabled={busy}
                                      onClick={() => setLifecycle({ job, action })}
                                    >
                                      {jobActionLabels[action]}
                                    </Button>
                                  ))
                                ) : (
                                  <Button variant="danger" disabled={busy} onClick={() => setClosing(job)}>
                                    Đóng tin
                                  </Button>
                                )}
                                <ButtonLink
                                  href={`/company/candidates?companyId=${encodeURIComponent(state.companyId)}&job=${encodeURIComponent(job.jobId)}&page=${state.page}`}
                                  variant="ghost"
                                >
                                  Xem ứng viên
                                </ButtonLink>
                              </div>
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
                <div className="table-caption">{state.result.total} tin tuyển dụng</div>
              </Card>
            )}
            {state.result && state.result.totalPages > 1 && (
              <FormActions>
                <Button
                  variant="secondary"
                  disabled={state.page === 0 || state.loading}
                  onClick={() => state.setPage((value) => value - 1)}
                >
                  Trang trước
                </Button>
                <span>
                  Trang {state.page + 1} / {state.result.totalPages}
                </span>
                <Button
                  variant="secondary"
                  disabled={
                    state.page + 1 >= state.result.totalPages || state.loading
                  }
                  onClick={() => state.setPage((value) => value + 1)}
                >
                  Trang sau
                </Button>
              </FormActions>
            )}
          </>
        ))}
      {closing && (
        <Modal
          title="Đóng tin tuyển dụng"
          onClose={() => {
            if (!busy) setClosing(null);
          }}
        >
          <h3>{closing.title}</h3>
          <p>
            Tin đã đóng sẽ dừng nhận hồ sơ. Thông tin và các hồ sơ đã nộp vẫn
            được giữ lại.
          </p>
          <FormActions>
            <Button
              variant="danger"
              disabled={busy}
              onClick={async () => {
                if (await changeStatus(closing, "close")) setClosing(null);
              }}
            >
              Xác nhận đóng tin
            </Button>
            <Button
              variant="ghost"
              disabled={busy}
              onClick={() => setClosing(null)}
            >
              Hủy
            </Button>
          </FormActions>
          {state.error && <p role="alert">{state.error}</p>}
        </Modal>
      )}
      {lifecycle && (
        <JobLifecycleDialog
          action={lifecycle.action}
          active={!closed(lifecycle.job)}
          title={lifecycle.job.title}
          deadline={lifecycle.job.applicationDeadline}
          onClose={() => setLifecycle(null)}
          onConfirm={async (date) => {
            const { action } = lifecycle;
            const job =
              state.result?.items.find(
                (item) => item.jobId === lifecycle.job.jobId,
              ) ?? lifecycle.job;
            try {
              if (action === "delete")
                await recApi.deleteJob(job.jobId, job.version);
              else if (action === "renew")
                await recApi.renewJob(
                  job.jobId,
                  job.version,
                  deadlineISO(date),
                );
              else
                await recApi.repostJob(
                  job.jobId,
                  job.version,
                  deadlineISO(date),
                );
            } finally {
              state.reload();
            }
          }}
        />
      )}
    </>
  );
}

function candidateName({ answers }: RecApplication) {
  if (!Array.isArray(answers)) {
    const details = answers.applicationDetails as { fullName?: unknown } | null | undefined;
    for (const value of [details?.fullName, answers["Họ và tên"], answers["Họ tên"]]) {
      if (typeof value === "string" && value.trim()) return value.trim();
    }
  }
  return "Chưa cung cấp họ tên";
}

function CandidateProgress({
  application,
  busy,
  update,
}: {
  application: RecApplication;
  busy: boolean;
  update: (next: ApplicationStatus | boolean) => void;
}) {
  const [status, setStatus] = useState(application.status);
  const next = nextApplicationStatuses[application.status];

  return (
    <Card className="stack-sm">
      <h3>Tiến trình tuyển dụng</h3>
      {next.length ? (
        <form className="stack-sm" onSubmit={(event) => {
          event.preventDefault();
          if (status !== application.status) update(status);
        }}>
          <label className="field">
            <span>Trạng thái</span>
            <select
              value={status}
              disabled={busy}
              onChange={(event) => setStatus(event.target.value as ApplicationStatus)}
            >
              {[application.status, ...next].map((option) => (
                <option key={option} value={option}>{applicationLabels[option]}</option>
              ))}
            </select>
          </label>
          <Button type="submit" disabled={busy || status === application.status}>
            Lưu trạng thái
          </Button>
          <Button
            type="button"
            variant="secondary"
            disabled={busy}
            onClick={() => update(!application.shortlisted)}
          >
            {application.shortlisted ? "Bỏ khỏi danh sách chọn" : "Thêm vào danh sách chọn"}
          </Button>
        </form>
      ) : (
        <Badge>{applicationLabels[application.status]}</Badge>
      )}
    </Card>
  );
}

function InterviewInvitationPanel({ application, company }: { application: RecApplication; company: string }) {
  const [latest, setLatest] = useState<SentInvitation>();
  const [ready, setReady] = useState(false);
  const [error, setError] = useState("");
  const [open, setOpen] = useState(false);
  const [revision, setRevision] = useState(0);
  const attempt = useRef<{ file: File; fingerprint: string; key: string } | null>(null);
  useEffect(() => {
    const controller = new AbortController();
    setError("");
    interviewApi.latest(application.id, controller.signal)
      .then((value) => {
        if (!controller.signal.aborted) setLatest(value);
      })
      .catch((cause) => {
        if (!controller.signal.aborted) setError(failure(cause));
      })
      .finally(() => {
        if (!controller.signal.aborted) setReady(true);
      });
    return () => controller.abort();
  }, [application.id, revision]);

  async function send(details: InterviewDetails, file: File) {
    const fingerprint = JSON.stringify(details);
    if (attempt.current?.file !== file || attempt.current.fingerprint !== fingerprint) {
      attempt.current = { file, fingerprint, key: crypto.randomUUID() };
    }
    setLatest(await interviewApi.send(application.id, details, file, attempt.current.key));
  }

  return (
    <Card className="stack-sm">
      <h3>Thư mời phỏng vấn</h3>
      {latest ? (
        <>
          <Badge tone="green">Đã gửi thư mời</Badge>
          <p className="small muted">{latest.invitation.details.subject}</p>
          <p className="small">{formatInterviewTime(latest.invitation.details.startsAt)}</p>
        </>
      ) : (
        <p className="small muted">Ứng viên sẽ nhận thư và tệp đính kèm trong mục Thông báo.</p>
      )}
      {error && (
        <>
          <p role="alert">{error}</p>
          <Button variant="ghost" onClick={() => setRevision((value) => value + 1)}>Thử lại</Button>
        </>
      )}
      <Button variant="secondary" disabled={!ready} onClick={() => {
        attempt.current = null;
        setOpen(true);
      }}>
        {latest ? "Gửi thư mời mới" : "Gửi thư mời"}
      </Button>
      {open && (
        <InterviewInvitationForm
          application={{
            id: application.id,
            name: candidateName(application),
            company,
            jobTitle: application.jobSnapshot.title || "đã ứng tuyển",
          }}
          submit={send}
          onClose={() => setOpen(false)}
          onSent={() => setOpen(false)}
        />
      )}
    </Card>
  );
}

function RecruitmentCandidates({ detail }: { detail: boolean }) {
  const params = useSearchParams();
  const state = useCompanyJobs();
  const [jobId, setJobId] = useState(params.get("job") ?? "");
  const [page, setPage] = useState(0);
  const [applications, setApplications] =
    useState<PageResult<RecApplication> | null>(null);
  const [selected, setSelected] = useState<RecApplication | null>(null);
  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [revision, setRevision] = useState(0);
  const applicationId = detail ? params.get("id") : null;
  const listQuery = new URLSearchParams({ companyId: state.companyId });
  if (jobId) listQuery.set("job", jobId);
  const listUrl = `/company/candidates?${listQuery}`;
  useEffect(() => {
    if (!state.result) return;
    setJobId((current) =>
      state.result?.items.some((job) => job.jobId === current)
        ? current
        : (state.result?.items[0]?.jobId ?? ""),
    );
    setPage(0);
  }, [state.result]);
  useEffect(() => {
    if (!state.company?.canRecruit || (!applicationId && (detail || !jobId))) return;
    const controller = new AbortController();
    setLoading(true);
    setError("");
    setApplications(null);
    setSelected(null);
    const request = applicationId
      ? recApi.application(applicationId, controller.signal).then((value) => {
          if (!controller.signal.aborted) setSelected(value);
        })
      : recApi.jobApplications(jobId, page, controller.signal).then((value) => {
          if (!controller.signal.aborted) setApplications(value);
        });
    request
      .catch((cause) => {
        if (!controller.signal.aborted) setError(failure(cause));
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [state.company, jobId, page, applicationId, revision, detail]);
  const update = async (
    application: RecApplication,
    next: ApplicationStatus | boolean,
  ) => {
    if (busy) return;
    setBusy(true);
    setError("");
    try {
      const value =
        typeof next === "boolean"
          ? await recApi.shortlist(application.id, application.version, next)
          : await recApi.status(application.id, application.version, next);
      setApplications((current) =>
        current
          ? {
              ...current,
              items: current.items.map((item) =>
                item.id === value.id ? value : item,
              ),
            }
          : null,
      );
      setSelected((current) => (current?.id === value.id ? value : current));
    } catch (cause) {
      setError(failure(cause));
    } finally {
      setBusy(false);
    }
  };
  if (detail && selected) {
    const name = candidateName(selected);
    return (
      <>
        <PageHeading title="Hồ sơ ứng viên" description={selected.jobSnapshot.title} back={listUrl} />
        <div className="detail-layout">
          <div className="stack">
            <Card>
              <div className="row">
                <Avatar name={name} size="lg" />
                <h2>{name}</h2>
              </div>
              <div className="divider" />
              <div className="between wrap">
                <span className="muted">Ứng tuyển ngày {new Date(selected.submittedAt).toLocaleDateString("vi-VN")}</span>
                <Badge>{applicationLabels[selected.status]}</Badge>
              </div>
              <div className="file-row section-gap">
                <ApplicationCv application={selected} />
              </div>
            </Card>
            <Card className="stack-sm">
              <h3>Thông tin ứng tuyển</h3>
              <ApplicationAnswers answers={selected.answers} />
            </Card>
          </div>
          <div className="stack">
            <CandidateProgress
              key={`${selected.id}:${selected.version}`}
              application={selected}
              busy={busy}
              update={(next) => update(selected, next)}
            />
            {selected.status === "INTERVIEW" && (
              <InterviewInvitationPanel
                key={selected.id}
                application={selected}
                company={selected.jobSnapshot.companyName || state.company?.name || "Doanh nghiệp"}
              />
            )}
            {error && <p role="alert">{error}</p>}
          </div>
        </div>
      </>
    );
  }

  return (
    <>
      <PageHeading
        title={detail ? "Hồ sơ ứng viên" : "Ứng viên"}
        description={detail ? undefined : "Theo dõi hồ sơ đã gửi cho các tin tuyển dụng của doanh nghiệp."}
        back={detail ? listUrl : undefined}
      />
      <CompanyPicker state={state} />
      {state.company?.canRecruit && (
        <>
          {!detail && !!state.result?.items.length && (
            <label className="field">
              <span>Tin tuyển dụng</span>
              <select
                value={jobId}
                onChange={(event) => {
                  setJobId(event.target.value);
                  setPage(0);
                }}
              >
                {state.result.items.map((job) => (
                  <option key={job.jobId} value={job.jobId}>
                    {job.title}
                  </option>
                ))}
              </select>
            </label>
          )}
          {error && (
            <Card>
              <p role="alert">{error}</p>
              <Button variant="secondary" onClick={() => setRevision((value) => value + 1)}>
                Thử tải lại
              </Button>
            </Card>
          )}
          {loading && <p role="status">Đang tải hồ sơ ứng viên…</p>}
          {!loading && !error && applications?.items.length === 0 && (
            <Empty title="Chưa có hồ sơ ứng tuyển" />
          )}
          {applications && applications.items.length > 0 && (
            <Card className="no-padding recruitment-job-list section-gap">
              <div className="table-scroll">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th scope="col">Ứng viên</th>
                      <th scope="col">Vị trí</th>
                      <th scope="col">Trạng thái</th>
                      <th scope="col">Thao tác</th>
                    </tr>
                  </thead>
                  <tbody>
                    {applications.items.map((application) => {
                      const name = candidateName(application);
                      const query = new URLSearchParams(listQuery);
                      query.set("id", application.id);
                      return (
                        <tr key={application.id}>
                          <td>
                            <div className="row">
                              <Avatar name={name} size="sm" />
                              <div>
                                <strong>{name}</strong>
                                <small>{new Date(application.submittedAt).toLocaleDateString("vi-VN")}</small>
                              </div>
                            </div>
                          </td>
                          <td data-label="Vị trí">{application.jobSnapshot.title || "Chưa có chức danh"}</td>
                          <td data-label="Trạng thái">
                            <Badge>{applicationLabels[application.status]}</Badge>
                          </td>
                          <td>
                            <Link href={`/company/candidates/detail?${query}`}>Xem hồ sơ</Link>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
              <div className="table-caption">{applications.total} hồ sơ</div>
            </Card>
          )}
          {applications && applications.totalPages > 1 && (
            <FormActions>
              <Button
                variant="secondary"
                disabled={page === 0 || loading}
                onClick={() => setPage((value) => value - 1)}
              >
                Trang trước
              </Button>
              <span>Trang {page + 1} / {applications.totalPages}</span>
              <Button
                variant="secondary"
                disabled={page + 1 >= applications.totalPages || loading}
                onClick={() => setPage((value) => value + 1)}
              >
                Trang sau
              </Button>
            </FormActions>
          )}
          {!state.loading && !state.result?.items.length && !detail && (
            <Empty title="Chưa có tin tuyển dụng để xem ứng viên" />
          )}
          {detail && !applicationId && <Empty title="Chưa chọn hồ sơ ứng viên" />}
        </>
      )}
    </>
  );
}
