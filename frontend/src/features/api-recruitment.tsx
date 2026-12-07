"use client";
import { ApplicationCv } from "./api-cv";
import { cvApi } from "@/services/cv-api";

import { useCallback, useEffect, useRef, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import Link from "next/link";
import Image from "next/image";
import { Archive, BriefcaseBusiness, CalendarDays, ChevronDown, Download, History, MapPin, Pause, Plus, Trash2, Users } from "lucide-react";
import type { ReactNode } from "react";
import { useApp } from "@/components/provider";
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
import { messagingApi } from "@/services/messaging-api";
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
import "./hiring-workspace.css";

const failure = (error: unknown) =>
  error instanceof Error
    ? error.message
    : "Không thể tải dữ liệu tuyển dụng. Vui lòng thử lại.";
const jobLabels = { DRAFT: "Nháp", PUBLISHED: "Đang tuyển", PAUSED: "Tạm dừng", CLOSED: "Đã đóng", DELETED: "Đã xóa" };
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
    <RecruitmentJobs editor={mode === "editor"} history={mode === "history"} />
  );
}

function useCompanyJobs(listing: "ALL" | "ACTIVE" | "HISTORY" = "ALL") {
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
      .companyJobs(companyId, page, controller.signal, listing)
      .then((value) => {
        if (controller.signal.aborted) return;
        if (page > Math.max(0, value.totalPages - 1)) {
          setPage(Math.max(0, value.totalPages - 1));
        } else {
          setResult(value);
        }
      })
      .catch((cause) => {
        if (!controller.signal.aborted) setError(failure(cause));
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [companyId, company, page, listing, revision]);
  const reload = useCallback(() => setRevision((value) => value + 1), []);
  return {
    companies,
    companyId,
    company,
    result,
    page,
    setPage,
    error,
    setError,
    loading,
    setCompanyId,
    reload,
  };
}

function useCompanyJob(companyId: string, jobId: string) {
  const [result, setResult] = useState<{ companyId: string; jobId: string; job?: RecJob; error?: string }>();
  useEffect(() => {
    if (!companyId || !jobId) return;
    const request = new AbortController();
    recApi.companyJob(companyId, jobId, request.signal).then(
      (job) => {
        if (!request.signal.aborted) setResult({ companyId, jobId, job });
      },
      (cause) => {
        if (!request.signal.aborted) setResult({ companyId, jobId, error: failure(cause) });
      },
    );
    return () => request.abort();
  }, [companyId, jobId]);
  return result?.companyId === companyId && result.jobId === jobId ? result : undefined;
}

function CompanyPicker({
  state,
  locked = false,
}: {
  state: ReturnType<typeof useCompanyJobs>;
  locked?: boolean;
}) {
  return (
    <>
      {state.companies.length > 0 && (
        <label className="field">
          <span>Doanh nghiệp</span>
          <select
            value={state.companyId}
            disabled={locked}
            onChange={(event) => {
              state.setCompanyId(event.target.value);
              state.setPage(0);
              const url = new URL(window.location.href);
              url.searchParams.set("companyId", event.target.value);
              url.searchParams.delete("page");
              url.searchParams.delete("job");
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

function RecruitmentJobs({ editor, history }: { editor: boolean; history: boolean }) {
  const { toast } = useApp();
  const router = useRouter();
  const params = useSearchParams();
  const state = useCompanyJobs(history ? "HISTORY" : "ACTIVE");
  const id = params.get("id") ?? "";
  const detail = useCompanyJob(editor && state.company?.canRecruit ? state.companyId : "", id);
  const existing = detail?.job;
  const companyQuery = new URLSearchParams({ companyId: state.companyId });
  const activeUrl = `/company/jobs?${companyQuery}`;
  const historyUrl = `/company/jobs/history?${companyQuery}`;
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
  const datedJobs = state.result?.items.filter((job) => job.status === "PUBLISHED" || job.status === "PAUSED") ?? [];
  const now = useDeadlineClock(datedJobs.map((job) => job.applicationDeadline));
  const expiredIds = datedJobs.filter((job) => deadlineExpired(job.applicationDeadline, now))
    .map((job) => job.jobId).join(",");
  const refreshedExpiry = useRef("");
  const { reload } = state;
  useEffect(() => {
    if (editor || history || !expiredIds || refreshedExpiry.current === expiredIds) return;
    refreshedExpiry.current = expiredIds;
    reload();
  }, [editor, history, expiredIds, reload]);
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
  const changeStatus = async (job: RecJob, action: "publish" | "close" | "pause" | "reopen") => {
    if (busy) return;
    setBusy(true);
    state.setError("");
    try {
      const update = {
        publish: recApi.publishJob, close: recApi.closeJob,
        pause: recApi.pauseJob, reopen: recApi.reopenJob,
      }[action];
      await update(job.jobId, job.version);
      reload();
      toast({ publish: "Đã xuất bản tin.", close: "Đã chuyển tin và hồ sơ vào lịch sử.",
        pause: "Đã tạm dừng nhận hồ sơ. Bạn có thể chỉnh sửa tin.", reopen: "Tin đã mở lại và tiếp tục nhận hồ sơ." }[action]);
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
      {editor ? (
        <PageHeading title={id ? "Chỉnh sửa tin tuyển dụng" : "Tạo tin tuyển dụng"} back={activeUrl} />
      ) : (
        <>
          <section className="hiring-header" aria-labelledby="hiring-title">
            <div className="hiring-header-copy">
              <h1 id="hiring-title">{history ? "Lịch sử tuyển dụng" : "Tin tuyển dụng"}</h1>
              <p>{history
                ? "Xem hồ sơ của từng đợt đã kết thúc và mở lại tin khi cần tuyển thêm."
                : "Theo dõi các vị trí đang mở và quản lý hồ sơ ứng viên."}</p>
              {!history && state.company?.canRecruit && (
                <Link className="hiring-create" href={`/company/jobs/new?${companyQuery}`}>
                  <Plus size={18} aria-hidden="true" /> Tạo tin tuyển dụng
                </Link>
              )}
            </div>
            <div className="hiring-header-photo">
              <Image
                src={history ? "/landing/career-workspace.webp" : "/landing/team-collaboration-wide.webp"}
                alt=""
                fill
                sizes="(max-width: 600px) 100vw, (max-width: 1200px) 260px, 420px"
              />
            </div>
          </section>
          <nav className="hiring-tabs" aria-label="Quản lý tin tuyển dụng">
            <Link href={activeUrl} aria-current={!history ? "page" : undefined}>
              <BriefcaseBusiness size={18} aria-hidden="true" /> Tin đang quản lý
            </Link>
            <Link href={historyUrl} aria-current={history ? "page" : undefined}>
              <History size={18} aria-hidden="true" /> Lịch sử tuyển dụng
            </Link>
          </nav>
        </>
      )}
      <div className={editor ? undefined : "hiring-toolbar"}>
        <CompanyPicker state={state} locked={editor && !!id} />
        {!editor && state.result && !state.loading && (
          <span className="hiring-count">{state.result.total} tin tuyển dụng</span>
        )}
      </div>
      {state.company?.canRecruit &&
        !state.loading &&
        (editor ? (
          id && !detail ? <p role="status">Đang tải tin tuyển dụng…</p> : id && !existing ? (
            <Empty
              title="Không tải được tin tuyển dụng"
              description={detail?.error}
              action={
                <ButtonLink
                  href={`/company/jobs?companyId=${encodeURIComponent(state.companyId)}`}
                >
                  Về danh sách
                </ButtonLink>
              }
            />
          ) : existing && existing.status !== "DRAFT" && existing.status !== "PAUSED" ? (
            <Empty
              title="Chỉ chỉnh sửa tin nháp hoặc tin đang tạm dừng"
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
                <p>{existing?.status === "PAUSED"
                  ? "Lưu chỉnh sửa rồi chọn Mở lại khi bạn muốn tiếp tục nhận hồ sơ."
                  : "Tin được lưu dưới dạng nháp. Chọn Xuất bản khi đã hoàn tất nội dung."}</p>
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
              <Empty title={history ? "Chưa có tin trong lịch sử tuyển dụng" : "Chưa có tin tuyển dụng đang quản lý"} />
            )}
            {!!state.result?.items.length && (
              <ul className="hiring-list" aria-label={history ? "Tin đã kết thúc" : "Tin đang quản lý"}>
                {state.result.items.map((job) => {
                  const isPaused = job.status === "PAUSED";
                  const isDraft = job.status === "DRAFT";
                  const endDate = history ? job.closedAt : job.applicationDeadline;
                  const expired = history && job.status === "CLOSED" && job.closedAt === job.applicationDeadline;
                  const status = expired ? "Hết hạn" : jobLabels[job.status];
                  const workMode = { Hybrid: "Kết hợp", Onsite: "Tại văn phòng", Remote: "Từ xa" }[job.workMode ?? ""] ?? job.workMode;
                  const canRestart = history && job.status === "CLOSED";
                  return (
                    <li className="hiring-job" key={job.jobId} data-status={expired ? "EXPIRED" : job.status}>
                      <div className="hiring-job-body">
                        <div className="hiring-job-info">
                          <div className="hiring-job-title">
                            <h2>{job.title}</h2>
                            <span className="hiring-status">{status}</span>
                          </div>
                          <div className="hiring-job-meta">
                            {job.location && <span><MapPin size={15} aria-hidden="true" /> {job.location}</span>}
                            {workMode && <span><BriefcaseBusiness size={15} aria-hidden="true" /> {workMode}</span>}
                          </div>
                          {!history && job.skills.length > 0 && (
                            <ul className="hiring-skills" aria-label="Kỹ năng yêu cầu">
                              {job.skills.slice(0, 3).map((skill, index) => <li key={index}>{skill}</li>)}
                            </ul>
                          )}
                        </div>
                        <div className="hiring-date">
                          <CalendarDays size={17} aria-hidden="true" />
                          <div>
                            <span>{history ? "Ngày kết thúc" : "Hạn nhận hồ sơ"}</span>
                            {endDate ? (
                              <time dateTime={endDate}>
                                {new Date(endDate).toLocaleDateString("vi-VN", { timeZone: "Asia/Ho_Chi_Minh" })}
                              </time>
                            ) : <strong>{history ? "Chưa ghi nhận" : "Chưa đặt hạn"}</strong>}
                          </div>
                        </div>
                      </div>
                      <div className="hiring-job-actions">
                        {!history && (isDraft || isPaused) && (
                          <>
                            <Button disabled={busy} onClick={() => changeStatus(job, isDraft ? "publish" : "reopen")}>
                              {isDraft ? "Xuất bản" : "Mở lại"}
                            </Button>
                            <ButtonLink
                              href={`/company/jobs/new?id=${encodeURIComponent(job.jobId)}&companyId=${encodeURIComponent(state.companyId)}&page=${state.page}`}
                              variant="ghost"
                            >
                              Chỉnh sửa
                            </ButtonLink>
                          </>
                        )}
                        {canRestart && (
                          <Button disabled={busy} onClick={() => setLifecycle({ job, action: "restart" })}>
                            {jobActionLabels.restart}
                          </Button>
                        )}
                        {!isDraft && (
                          <ButtonLink
                            href={`/company/candidates?${new URLSearchParams({
                              companyId: state.companyId, job: job.jobId, ...(history ? { from: "history" } : {}),
                            })}`}
                            variant={canRestart || isPaused ? "ghost" : "secondary"}
                          >
                            <Users size={16} aria-hidden="true" /> Xem ứng viên
                          </ButtonLink>
                        )}
                        <JobActions title={job.title} exportOnly={history}>
                          {!history && !isDraft && (
                            <button type="button" data-close-job-actions disabled={busy}
                              onClick={() => setLifecycle({ job, action: "renew" })}>
                              <CalendarDays size={16} aria-hidden="true" /> {jobActionLabels.renew}
                            </button>
                          )}
                          {!history && job.status === "PUBLISHED" && (
                            <button type="button" data-close-job-actions disabled={busy}
                              onClick={() => changeStatus(job, "pause")}>
                              <Pause size={16} aria-hidden="true" /> Tạm dừng
                            </button>
                          )}
                          {!history && !isDraft && (
                            <button type="button" data-close-job-actions disabled={busy} onClick={() => setClosing(job)}>
                              <Archive size={16} aria-hidden="true" /> Đóng tin
                            </button>
                          )}
                          {!isDraft && <ApplicationExportActions jobId={job.jobId} />}
                          {!history && (
                            <button type="button" className="hiring-action-danger" data-close-job-actions disabled={busy}
                              onClick={() => setLifecycle({ job, action: "delete" })}>
                              <Trash2 size={16} aria-hidden="true" /> Xóa tin
                            </button>
                          )}
                        </JobActions>
                      </div>
                    </li>
                  );
                })}
              </ul>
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
            Tin sẽ dừng nhận hồ sơ và chuyển vào lịch sử tuyển dụng cùng các hồ sơ đã nộp.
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
          active={!history}
          paused={lifecycle.job.status === "PAUSED"}
          draft={lifecycle.job.status === "DRAFT"}
          title={lifecycle.job.title}
          deadline={lifecycle.job.applicationDeadline}
          onClose={() => setLifecycle(null)}
          onConfirm={async (date, keepApplications) => {
            const { action } = lifecycle;
            const job =
              state.result?.items.find(
                (item) => item.jobId === lifecycle.job.jobId,
              ) ?? lifecycle.job;
            try {
              if (action === "delete") {
                await recApi.deleteJob(job.jobId, job.version);
                toast("Đã xóa tin tuyển dụng.");
              } else if (action === "renew") {
                await recApi.renewJob(
                  job.jobId,
                  job.version,
                  deadlineISO(date),
                );
                toast("Đã cập nhật hạn nhận hồ sơ.");
              } else if (keepApplications) {
                await recApi.reopenJob(job.jobId, job.version, deadlineISO(date));
                toast("Đã mở lại tin và giữ nguyên hồ sơ cũ.");
              } else {
                await recApi.repostJob(
                  job.jobId,
                  job.version,
                  deadlineISO(date),
                );
                toast("Đã tạo đợt tuyển mới. Hồ sơ cũ vẫn nằm trong lịch sử.");
              }
            } finally {
              state.reload();
            }
          }}
        />
      )}
    </>
  );
}

function JobActions({ title, exportOnly, children }: {
  title: string;
  exportOnly: boolean;
  children: ReactNode;
}) {
  return (
    <details
      className="hiring-action-menu"
      onBlur={(event) => {
        if (!event.currentTarget.contains(event.relatedTarget)) event.currentTarget.open = false;
      }}
      onKeyDown={(event) => {
        if (event.key !== "Escape" || !event.currentTarget.open) return;
        event.stopPropagation();
        event.currentTarget.open = false;
        event.currentTarget.querySelector("summary")?.focus();
      }}
      onClick={(event) => {
        if (!(event.target instanceof Element) || !event.target.closest("[data-close-job-actions]")) return;
        event.currentTarget.open = false;
        event.currentTarget.querySelector("summary")?.focus();
      }}
    >
      <summary aria-label={`${exportOnly ? "Xuất CSV" : "Thao tác"} cho tin ${title}`}>
        {exportOnly && <Download size={16} aria-hidden="true" />}
        {exportOnly ? "Xuất CSV" : "Thao tác"}
        <ChevronDown size={16} aria-hidden="true" />
      </summary>
      <div className="hiring-action-panel">{children}</div>
    </details>
  );
}

function ApplicationExportActions({ jobId }: { jobId: string }) {
  const [exporting, setExporting] = useState<"hired" | "all" | null>(null);
  const [error, setError] = useState("");

  const download = async (kind: "hired" | "all") => {
    setExporting(kind);
    setError("");
    try {
      const file = await recApi.exportApplications(jobId, kind === "hired");
      const url = URL.createObjectURL(file);
      const link = document.createElement("a");
      link.href = url;
      link.download = `${kind === "hired" ? "ung-vien-da-tuyen" : "danh-sach-ung-vien"}-${jobId}.csv`;
      link.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (cause) {
      setError(failure(cause));
    } finally {
      setExporting(null);
    }
  };

  return (
    <div className="hiring-export-actions">
      <button type="button" disabled={exporting !== null} onClick={() => download("hired")}>
        <Download size={16} aria-hidden="true" />
        {exporting === "hired" ? "Đang xuất…" : "Xuất ứng viên đã tuyển"}
      </button>
      <button type="button" disabled={exporting !== null} onClick={() => download("all")}>
        <Download size={16} aria-hidden="true" />
        {exporting === "all" ? "Đang xuất…" : "Xuất tất cả ứng viên"}
      </button>
      {error && <small role="alert">{error}</small>}
    </div>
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
  const history = params.get("from") === "history";
  const requestedCompany = params.get("companyId");
  const requestedJob = params.get("job") ?? "";
  const chatRouter = useRouter();
  const openingChat = useRef(false);
  const [chatBusy, setChatBusy] = useState(false);
  const [chatError, setChatError] = useState("");
  const [jobId, setJobId] = useState(requestedJob);
  const [page, setPage] = useState(0);
  const [applications, setApplications] =
    useState<PageResult<RecApplication> | null>(null);
  const [selected, setSelected] = useState<RecApplication | null>(null);
  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [exporting, setExporting] = useState(false);
  const [exportError, setExportError] = useState("");
  const [revision, setRevision] = useState(0);
  const applicationId = detail ? params.get("id") : null;
  const listQuery = new URLSearchParams({ companyId: state.companyId });
  if (jobId) listQuery.set("job", jobId);
  if (history) listQuery.set("from", "history");
  const listUrl = `/company/candidates?${listQuery}`;
  const requestedDetail = useCompanyJob(
    state.company?.canRecruit && state.companyId === requestedCompany ? state.companyId : "",
    requestedJob,
  );
  const jobOptions = state.result?.items ?? [];
  const requestedSelection = !!requestedJob && state.companyId === requestedCompany && jobId === requestedJob;
  const historyUrl = `/company/jobs/history?${new URLSearchParams({ companyId: state.companyId })}`;
  useEffect(() => {
    if (!state.result) return;
    setJobId((current) =>
      (!!requestedJob && state.companyId === requestedCompany && current === requestedJob) ||
      state.result?.items.some((job) => job.jobId === current)
        ? current
        : (state.result?.items[0]?.jobId ?? ""),
    );
    setPage(0);
  }, [state.result, state.companyId, requestedCompany, requestedJob]);
  useEffect(() => {
    if (!state.company?.canRecruit || (!applicationId && (detail || !jobId))) return;
    if (!applicationId && requestedSelection && !requestedDetail?.job) return;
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
  }, [state.company, jobId, page, applicationId, revision, detail, requestedSelection, requestedDetail]);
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
  const openChat = async (id: string) => {
    if (openingChat.current) return;
    openingChat.current = true;
    setChatBusy(true);
    setChatError("");
    try {
      const conversation = await messagingApi.open(id);
      chatRouter.push("/company/inbox?id=" + encodeURIComponent(conversation.id));
    } catch (failure) {
      setChatError(failure instanceof Error ? failure.message : "Không mở được cuộc trò chuyện.");
    } finally {
      openingChat.current = false;
      setChatBusy(false);
    }
  };
  const handleExport = async () => {
    if (!state.companyId || exporting) return;
    setExporting(true);
    setExportError("");
    try {
      const blob = await recApi.downloadAcceptedCandidates(
        state.companyId,
        jobId || undefined,
      );
      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = `ung-vien-da-chap-nhan-${jobId || state.companyId}.csv`;
      document.body.appendChild(link);
      link.click();
      link.remove();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (cause) {
      setExportError(failure(cause));
    } finally {
      setExporting(false);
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
                <Button variant="secondary" disabled={chatBusy} onClick={() => openChat(selected.id)}>
                  {chatBusy ? "Đang mở…" : "Nhắn tin"}
                </Button>
              </div>
              {chatError && <p role="alert">{chatError}</p>}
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
        back={detail ? listUrl : history ? historyUrl : undefined}
        action={
          !detail && (
            <FormActions>
              {state.company?.canRecruit && (
                <Button
                  variant="secondary"
                  disabled={exporting || !state.companyId}
                  onClick={() => void handleExport()}
                >
                  {exporting
                    ? "Đang xuất CSV…"
                    : "Xuất danh sách ứng viên đã nhận việc (CSV)"}
                </Button>
              )}
              <ButtonLink variant="secondary" href="/network">Khám phá ứng viên</ButtonLink>
            </FormActions>
          )
        }
      />
      {exportError && <p role="alert">{exportError}</p>}
      <CompanyPicker state={state} locked={detail} />
      {state.company?.canRecruit && (
        <>
          {!detail && (jobOptions.length > 0 || !!jobId) && (
            <label className="field">
              <span>Tin tuyển dụng</span>
              <select
                value={jobId}
                onChange={(event) => {
                  setJobId(event.target.value);
                  setPage(0);
                }}
              >
                {jobId && !jobOptions.some(job => job.jobId === jobId) && (
                  <option value={jobId}>{requestedDetail?.job?.title ?? "Tin tuyển dụng đã chọn"}</option>
                )}
                {jobOptions.map((job) => (
                  <option key={job.jobId} value={job.jobId}>
                    {job.title}
                  </option>
                ))}
              </select>
            </label>
          )}
          {!detail && requestedSelection && requestedDetail?.error && <p role="alert">{requestedDetail.error}</p>}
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
                      <th scope="col">CV đính kèm</th>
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
                          <td data-label="CV đính kèm">
                            {application.cvFileId ? (
                              <a
                                href={cvApi.applicationDownload(application.id)}
                                target="_blank"
                                rel="noopener"
                              >
                                {application.cvFileName || "Tải CV"}
                              </a>
                            ) : (
                              <span className="muted">Chưa đính kèm</span>
                            )}
                          </td>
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
          {!state.loading && !state.result?.items.length && !jobId && !detail && (
            <Empty title="Chưa có tin tuyển dụng để xem ứng viên" />
          )}
          {detail && !applicationId && <Empty title="Chưa chọn hồ sơ ứng viên" />}
        </>
      )}
    </>
  );
}
