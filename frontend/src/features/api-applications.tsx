"use client";

import { useEffect, useRef, useState } from "react";
import { useSearchParams } from "next/navigation";
import { useApp } from "@/components/provider";
import {
  Badge,
  Button,
  ButtonLink,
  Card,
  Empty,
  FormActions,
  Modal,
  PageHeading,
  TextArea,
} from "@/components/ui";
import { getApplicationDetailsError } from "@/lib/application-details";
import type { ApplicationDetails } from "@/types";
import {
  applicationLabels,
  recApi,
  screeningQuestion,
  type PageResult,
  type RecApplication,
  type RecJob,
} from "@/services/rec-api";
import ApplicationInfoFields from "./application-info-fields";
import { ApplicationCv, CvPicker } from "./api-cv";
import type { SavedCv } from "@/services/cv-api";
import { deadlineExpired } from "@/lib/job-deadline";
import { useDeadlineClock } from "@/components/use-deadline-clock";

const message = (error: unknown) =>
  error instanceof Error
    ? error.message
    : "Không thể tải hồ sơ. Vui lòng thử lại.";
const formatDate = (value: string) => new Date(value).toLocaleString("vi-VN");

export function ApplicationAnswers({
  answers,
}: {
  answers: RecApplication["answers"];
}) {
  const payload = !Array.isArray(answers) ? answers : {};
  const details =
    payload.applicationDetails && typeof payload.applicationDetails === "object"
      ? (payload.applicationDetails as Record<string, unknown>)
      : {};
  const fields = [
    ["Họ và tên", details.fullName],
    ["Số điện thoại", details.phone],
    ["Kinh nghiệm", details.experience],
    ["Thư giới thiệu", details.coverLetter],
  ].filter(
    (entry): entry is [string, string] =>
      typeof entry[1] === "string" && !!entry[1],
  );
  const locations = Array.isArray(details.preferredLocations)
    ? details.preferredLocations.filter((item) => typeof item === "string")
    : [];
  const screening = Array.isArray(payload.screeningAnswers)
    ? payload.screeningAnswers.filter(
        (item): item is { question: string; answer: string } =>
          !!item &&
          typeof item === "object" &&
          typeof item.question === "string" &&
          typeof item.answer === "string",
      )
    : [];
  const languages = Array.isArray(details.languages)
    ? details.languages.filter(
        (entry): entry is { language: string; level: string } =>
          !!entry &&
          typeof entry === "object" &&
          typeof entry.language === "string" &&
          typeof entry.level === "string",
      )
    : [];
  return (
    <>
      <dl>
        {fields.map(([label, value]) => (
          <div key={label}>
            <dt>
              <strong>{label}</strong>
            </dt>
            <dd style={{ whiteSpace: "pre-wrap", overflowWrap: "anywhere" }}>
              {value}
            </dd>
          </div>
        ))}
        {locations.length > 0 && (
          <div>
            <dt>
              <strong>Địa điểm mong muốn</strong>
            </dt>
            <dd>{locations.join(", ")}</dd>
          </div>
        )}
      </dl>
      {details.noForeignLanguages === true ? (
        <p>Không có ngoại ngữ.</p>
      ) : (
        languages.length > 0 && (
          <p>
            Ngoại ngữ:{" "}
            {languages
              .map((entry) => `${entry.language} · ${entry.level}`)
              .join(", ")}
          </p>
        )
      )}
      {screening.map((entry, index) => (
        <div key={index}>
          <strong>{entry.question}</strong>
          <p style={{ whiteSpace: "pre-wrap" }}>{entry.answer}</p>
        </div>
      ))}
      {!fields.length && !screening.length && (
        <details>
          <summary>Thông tin đã gửi</summary>
          <pre style={{ whiteSpace: "pre-wrap", overflowWrap: "anywhere" }}>
            {JSON.stringify(answers, null, 2)}
          </pre>
        </details>
      )}
    </>
  );
}

export function ApiApplications({ mode }: { mode?: string }) {
  return mode === "apply" ? <ApplyForm /> : <MyApplications />;
}

function ApplyForm() {
  const params = useSearchParams();
  const jobId = params.get("id") ?? "";
  const { data } = useApp();
  const [job, setJob] = useState<RecJob | null>(null);
  const now = useDeadlineClock([job?.applicationDeadline]);
  const accepting =
    job?.status === "PUBLISHED" &&
    !deadlineExpired(job.applicationDeadline, now);
  const [loading, setLoading] = useState(true);
  const [revision, setRevision] = useState(0);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [sent, setSent] = useState<RecApplication | null>(null);
  const [information, setInformation] = useState<
    Omit<ApplicationDetails, "consent">
  >({
    fullName: data.session?.name ?? "",
    phone: "",
    preferredLocations: [],
    experience: "",
    noForeignLanguages: false,
    languages: [{ language: "", level: "" }],
    coverLetter: "",
  });
  const [consent, setConsent] = useState(false);
  const [cv, setCv] = useState<SavedCv | null>(null);
  const [cvUploading, setCvUploading] = useState(false);
  const [answers, setAnswers] = useState<string[]>([]);
  const attempt = useRef<{ body: string; key: string } | null>(null);
  const submitting = useRef(false);
  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setError("");
    setJob(null);
    setSent(null);
    setAnswers([]);
    setConsent(false);
    attempt.current = null;
    if (!jobId) {
      setError("Chưa chọn công việc để ứng tuyển.");
      setLoading(false);
      return;
    }
    recApi
      .publishedJob(jobId, controller.signal)
      .then((result) => {
        if (!controller.signal.aborted) setJob(result);
      })
      .catch((cause) => {
        if (!controller.signal.aborted) setError(message(cause));
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [jobId, revision]);
  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!job || submitting.current || cvUploading) return;
    if (
      job.status !== "PUBLISHED" ||
      deadlineExpired(job.applicationDeadline)
    ) {
      setError("Tin đã đóng hoặc hết hạn nhận hồ sơ.");
      return;
    }
    const details = { ...information, consent };
    const invalid = getApplicationDetailsError(details);
    if (invalid) {
      setError(invalid);
      return;
    }
    if (job.screeningQuestions.some((_, index) => !answers[index]?.trim())) {
      setError("Vui lòng trả lời đầy đủ câu hỏi của nhà tuyển dụng.");
      return;
    }
    const payload = {
      ...(cv && {
        cvFileId: cv.cvFileId,
        cvFileVersion: cv.cvFileVersion,
        cvFileName: cv.cvFileName,
        cvMimeType: cv.cvMimeType,
        cvSizeBytes: cv.cvSizeBytes,
      }),
      answers: {
        applicationDetails: details,
        screeningAnswers: job.screeningQuestions.map((question, index) => ({
          question: screeningQuestion(question, index),
          answer: answers[index].trim(),
        })),
      },
    };
    const body = JSON.stringify(payload);
    if (body.length > 65536) {
      setError("Nội dung ứng tuyển quá dài. Vui lòng rút gọn câu trả lời.");
      return;
    }
    if (attempt.current?.body !== body)
      attempt.current = { body, key: crypto.randomUUID() };
    submitting.current = true;
    setBusy(true);
    setError("");
    try {
      setSent(await recApi.apply(job.jobId, payload, attempt.current.key));
    } catch (cause) {
      setError(message(cause));
    } finally {
      submitting.current = false;
      setBusy(false);
    }
  };
  if (sent)
    return (
      <Card className="success-card">
        <h1>Đã gửi hồ sơ ứng tuyển</h1>
        <p>{job?.title}</p>
        <p>Mã hồ sơ: {sent.id}</p>
        <p>Trạng thái: {applicationLabels[sent.status]}</p>
        <ApplicationCv application={sent} />
        <ButtonLink href="/applications">Theo dõi hồ sơ</ButtonLink>
      </Card>
    );
  return (
    <div className="form-width">
      <PageHeading
        title={job ? `Ứng tuyển ${job.title}` : "Ứng tuyển"}
        back={
          job ? `/jobs/detail?id=${encodeURIComponent(job.jobId)}` : "/jobs"
        }
      />
      {loading ? (
        <p role="status">Đang tải công việc…</p>
      ) : !job ? (
        <Card>
          <p role="alert">{error}</p>
          <Button onClick={() => setRevision((value) => value + 1)}>
            Thử lại
          </Button>
        </Card>
      ) : !accepting ? (
        <Empty
          title="Tin đã đóng hoặc hết hạn nhận hồ sơ"
          action={<ButtonLink href="/jobs">Tìm việc làm khác</ButtonLink>}
        />
      ) : (
        <Card>
          <form onSubmit={submit} className="stack">
            <CvPicker selected={cv} onSelect={setCv} onUploading={setCvUploading} disabled={busy} />
            <ApplicationInfoFields
              value={information}
              onChange={setInformation}
            />
            {job.screeningQuestions.length > 0 && (
              <section>
                <h2>Câu hỏi nhà tuyển dụng</h2>
                {job.screeningQuestions.map((question, index) => (
                  <TextArea
                    key={index}
                    label={screeningQuestion(question, index)}
                    value={answers[index] ?? ""}
                    required
                    maxLength={4000}
                    onChange={(event) =>
                      setAnswers((current) => {
                        const next = [...current];
                        next[index] = event.target.value;
                        return next;
                      })
                    }
                  />
                ))}
              </section>
            )}
            <label className="check-line">
              <input
                type="checkbox"
                required
                checked={consent}
                onChange={(event) => setConsent(event.target.checked)}
              />
              Tôi đồng ý gửi thông tin ứng tuyển cho doanh nghiệp tuyển vị trí
              này.
            </label>
            {error && <p role="alert">{error}</p>}
            <FormActions>
              <Button type="submit" disabled={busy || cvUploading}>
                {busy ? "Đang gửi…" : "Gửi hồ sơ ứng tuyển"}
              </Button>
              <ButtonLink href="/applications" variant="ghost">
                Hồ sơ đã ứng tuyển
              </ButtonLink>
            </FormActions>
          </form>
        </Card>
      )}
    </div>
  );
}

function MyApplications() {
  const [page, setPage] = useState(0);
  const [result, setResult] = useState<PageResult<RecApplication> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [revision, setRevision] = useState(0);
  const [selected, setSelected] = useState<RecApplication | null>(null);
  const [reason, setReason] = useState("");
  const [withdrawing, setWithdrawing] = useState(false);
  const [busy, setBusy] = useState(false);
  const detailRequest = useRef<AbortController | null>(null);
  useEffect(() => () => detailRequest.current?.abort(), []);
  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setError("");
    setResult(null);
    recApi
      .mine(page, controller.signal)
      .then((value) => {
        if (!controller.signal.aborted) setResult(value);
      })
      .catch((cause) => {
        if (!controller.signal.aborted) setError(message(cause));
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [page, revision]);
  const open = async (applicationId: string) => {
    detailRequest.current?.abort();
    const controller = new AbortController();
    detailRequest.current = controller;
    setBusy(true);
    setError("");
    try {
      const value = await recApi.application(applicationId, controller.signal);
      if (!controller.signal.aborted) {
        setSelected(value);
        setWithdrawing(false);
        setReason("");
      }
    } catch (cause) {
      if (!controller.signal.aborted) setError(message(cause));
    } finally {
      if (!controller.signal.aborted) setBusy(false);
    }
  };
  const withdraw = async () => {
    if (!selected || busy) return;
    setBusy(true);
    setError("");
    try {
      const value = await recApi.withdraw(
        selected.id,
        selected.version,
        reason.trim(),
      );
      setSelected(value);
      setWithdrawing(false);
      setRevision((current) => current + 1);
    } catch (cause) {
      setError(message(cause));
    } finally {
      setBusy(false);
    }
  };
  return (
    <>
      <PageHeading
        title="Hồ sơ đã ứng tuyển"
        description="Theo dõi trạng thái hồ sơ đã gửi tới doanh nghiệp."
      />
      {error && (
        <Card>
          <p role="alert">{error}</p>
          <Button
            variant="secondary"
            onClick={() => setRevision((value) => value + 1)}
          >
            Thử tải lại
          </Button>
        </Card>
      )}
      {loading && <p role="status">Đang tải hồ sơ…</p>}
      {!loading && !error && result?.items.length === 0 && (
        <Empty
          title="Bạn chưa gửi hồ sơ ứng tuyển"
          action={<ButtonLink href="/jobs">Tìm việc làm</ButtonLink>}
        />
      )}
      {result?.items.map((application) => (
        <Card key={application.id}>
          <h2>{application.jobSnapshot.title || "Công việc"}</h2>
          {application.jobSnapshot.companyName && (
            <p>{application.jobSnapshot.companyName}</p>
          )}
          <p>
            <Badge>{applicationLabels[application.status]}</Badge> ·{" "}
            {formatDate(application.submittedAt)}
          </p>
          <Button
            variant="secondary"
            disabled={busy}
            onClick={() => open(application.id)}
          >
            Xem hồ sơ
          </Button>
        </Card>
      ))}
      {result && result.totalPages > 1 && (
        <FormActions>
          <Button
            variant="secondary"
            disabled={page === 0 || loading}
            onClick={() => setPage((value) => value - 1)}
          >
            Trang trước
          </Button>
          <span>
            Trang {page + 1} / {result.totalPages} · {result.total} hồ sơ
          </span>
          <Button
            variant="secondary"
            disabled={page + 1 >= result.totalPages || loading}
            onClick={() => setPage((value) => value + 1)}
          >
            Trang sau
          </Button>
        </FormActions>
      )}
      {selected && (
        <Modal
          title="Hồ sơ ứng tuyển"
          onClose={() => {
            if (!busy) {
              setSelected(null);
              detailRequest.current?.abort();
            }
          }}
        >
          <h3>{selected.jobSnapshot.title || "Công việc"}</h3>
          <p>
            <Badge>{applicationLabels[selected.status]}</Badge> ·{" "}
            {formatDate(selected.submittedAt)}
          </p>
          <ApplicationCv application={selected} />
          <h3>Thông tin đã gửi</h3>
          <ApplicationAnswers answers={selected.answers} />
          {selected.withdrawReason && (
            <p>Lý do rút: {selected.withdrawReason}</p>
          )}
          {withdrawing ? (
            <>
              <TextArea
                label="Lý do rút hồ sơ"
                maxLength={2000}
                value={reason}
                onChange={(event) => setReason(event.target.value)}
              />
              <p>
                Doanh nghiệp sẽ nhận trạng thái hồ sơ đã rút. Bạn chỉ có thể nộp
                lại nếu công việc cho phép.
              </p>
              <FormActions>
                <Button variant="danger" disabled={busy} onClick={withdraw}>
                  Xác nhận rút hồ sơ
                </Button>
                <Button
                  variant="ghost"
                  disabled={busy}
                  onClick={() => setWithdrawing(false)}
                >
                  Hủy
                </Button>
              </FormActions>
            </>
          ) : (
            !["HIRED", "REJECTED", "WITHDRAWN"].includes(selected.status) && (
              <Button
                variant="danger"
                disabled={busy}
                onClick={() => setWithdrawing(true)}
              >
                Rút hồ sơ
              </Button>
            )
          )}
          {error && <p role="alert">{error}</p>}
        </Modal>
      )}
    </>
  );
}
