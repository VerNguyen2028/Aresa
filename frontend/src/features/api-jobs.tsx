"use client";

import { useEffect, useState } from "react";
import { useSearchParams } from "next/navigation";
import { Search } from "lucide-react";
import {
  Button,
  ButtonLink,
  Card,
  Empty,
  PageHeading,
  Skeleton,
} from "@/components/ui";
import {
  searchApi,
  type SearchJob,
  type SearchResult,
  type Suggestion,
} from "@/services/search-api";
import { recApi, screeningQuestion, type ApplicationCheck } from "@/services/rec-api";
import { orgApi } from "@/services/org-api";
import type { Job } from "@/types";
import { JobCard } from "./jobs";
import { useApp } from "@/components/provider";
import { companyLogoUrl } from "@/lib/company-logo";
import JobDetail from "./job-detail";
import "./jobs.css";
import "./api-jobs.css";

function preview(job: SearchJob): Job {
  return {
    ...job,
    companyLogoUrl: companyLogoUrl(job.companyLogoFileId),
    postedAt: job.publishedAt ?? undefined,
    initials: job.company.slice(0, 2),
    color: "blue",
    requirements: "",
    benefits: "",
    deadline: job.applicationDeadline ?? "",
    status: "Đang tuyển",
    saved: false,
    match: 0,
    questions: [],
    criteria: "",
  };
}

function ApiJobDetail({
  id,
  embedded = false,
}: {
  id: string;
  embedded?: boolean;
}) {
  const { data } = useApp();
  const candidateEmail = data.session?.role === "member" ? data.session.email ?? "" : undefined;
  const [result, setResult] = useState<{ job: Job; status: ApplicationCheck; candidateEmail?: string }>();
  const [error, setError] = useState("");
  const [attempt, setAttempt] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    setResult(undefined);
    setError("");
    if (!/^[0-9a-f-]{36}$/i.test(id)) {
      setError("Tin này chưa có dữ liệu tuyển dụng để ứng tuyển.");
      return () => controller.abort();
    }
    (async () => {
      const source = await recApi.publishedJob(id, controller.signal);
      const [company, status] = await Promise.all([
        orgApi.get(source.companyId, controller.signal),
        candidateEmail !== undefined
          ? recApi.applicationStatus(id, controller.signal)
          : Promise.resolve({ alreadyApplied: false }),
      ]);
      if (controller.signal.aborted) return;
      const job: Job = {
        id: source.jobId,
        companyLogoUrl: companyLogoUrl(company.logoFileId),
        companySlug: source.companyId,
        title: source.title,
        company: company.name,
        initials: company.name.slice(0, 2),
        color: "blue",
        location: source.location || "",
        salary: "",
        mode: source.workMode || "",
        level: "",
        skills: source.skills,
        description: source.description || "",
        requirements: source.requirements || "",
        benefits: "",
        deadline: source.applicationDeadline || "",
        postedAt: source.publishedAt || undefined,
        status:
          source.status === "PUBLISHED" &&
          (!source.applicationDeadline ||
            Date.parse(source.applicationDeadline) > Date.now())
            ? "Đang tuyển"
            : "Đã đóng",
        saved: false,
        match: 0,
        questions: source.screeningQuestions.map(screeningQuestion),
        criteria: "",
      };
      setResult({ job, status, candidateEmail });
    })().catch((reason) => {
      if (!controller.signal.aborted)
        setError(
          reason instanceof Error ? reason.message : "Không thể tải công việc.",
        );
    });
    return () => controller.abort();
  }, [id, attempt, candidateEmail]);
  useEffect(() => {
    if (candidateEmail === undefined || !result) return;
    // Refresh only this candidate's status after submitting in another tab.
    let pending: AbortController | undefined;
    const refresh = async () => {
      pending?.abort();
      const controller = new AbortController();
      pending = controller;
      try {
        const status = await recApi.applicationStatus(id, controller.signal);
        if (!controller.signal.aborted) setResult({ ...result, status });
      } catch {
        if (!controller.signal.aborted) setError("Không thể kiểm tra trạng thái ứng tuyển.");
      }
    };
    window.addEventListener("focus", refresh);
    return () => {
      pending?.abort();
      window.removeEventListener("focus", refresh);
    };
  }, [candidateEmail, id, result]);
  if (error)
    return (
      <Card>
        <Empty
          title="Chưa tải được công việc"
          description={error}
          action={
            <Button onClick={() => setAttempt(attempt + 1)} variant="secondary">
              Thử lại
            </Button>
          }
        />
      </Card>
    );
  if (!result || result.job.id !== id || result.candidateEmail !== candidateEmail)
    return (
      <div role="status" aria-label="Đang tải chi tiết công việc">
        <Skeleton />
      </div>
    );
  return <JobDetail job={result.job} {...result.status} embedded={embedded} />;
}

export default function ApiJobs({ mode }: { mode?: string }) {
  const params = useSearchParams();
  const [draft, setDraft] = useState(params.get("q") || "");
  const [q, setQuery] = useState(params.get("q") || "");
  const [location, setLocation] = useState(params.get("location") || "");
  const [work, setWork] = useState("");
  const [cursor, setCursor] = useState("");
  const [result, setResult] = useState<SearchResult>();
  const [items, setItems] = useState<SearchJob[]>([]);
  const [suggestions, setSuggestions] = useState<Suggestion[]>([]);
  const [selected, setSelected] = useState(params.get("id") || "");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [retry, setRetry] = useState(0);
  const [suggestOpen, setSuggestOpen] = useState(false);
  useEffect(() => {
    if (mode === "detail" || mode === "saved") return;
    const controller = new AbortController();
    setLoading(true);
    setError("");
    searchApi
      .jobs({ q, location, mode: work, cursor }, controller.signal)
      .then((next) => {
        if (controller.signal.aborted) return;
        setResult(next);
        setItems((current) =>
          cursor
            ? [
                ...current,
                ...next.items.filter(
                  (job) => !current.some((item) => item.id === job.id),
                ),
              ]
            : next.items,
        );
        if (!cursor)
          setSelected((current) =>
            next.items.some((job) => job.id === current)
              ? current
              : next.items[0]?.id || "",
          );
      })
      .catch((reason) => {
        if (!controller.signal.aborted)
          setError(
            reason instanceof Error
              ? reason.message
              : "Không thể tìm công việc.",
          );
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [q, location, work, cursor, retry, mode]);
  useEffect(() => {
    const controller = new AbortController();
    if (!suggestOpen || draft.trim().length < 2) {
      setSuggestions([]);
      return;
    }
    const timer = setTimeout(() => {
      searchApi
        .suggestions(draft.trim(), controller.signal)
        .then((next) => {
          if (!controller.signal.aborted) setSuggestions(next.suggestions);
        })
        .catch(() => {
          if (!controller.signal.aborted) setSuggestions([]);
        });
    }, 250);
    return () => {
      clearTimeout(timer);
      controller.abort();
    };
  }, [draft, suggestOpen]);
  if (mode === "detail") return <ApiJobDetail id={params.get("id") || ""} />;
  if (mode === "saved")
    return (
      <>
        <PageHeading title="Việc làm đã lưu" />
        <Empty
          title="Chưa có dịch vụ lưu việc làm"
          description="Bạn có thể tiếp tục tìm và ứng tuyển các công việc đang tuyển."
          action={<ButtonLink href="/jobs">Tìm việc làm</ButtonLink>}
        />
      </>
    );
  return (
    <>
      <h1 className="api-screen-reader">Việc làm</h1>
      <div className="filter-bar">
        <form
          className="job-search-form api-job-search"
          role="search"
          onSubmit={(event) => {
            event.preventDefault();
            setQuery(draft.trim());
            setCursor("");
            setSuggestOpen(false);
            setRetry(retry + 1);
          }}
        >
          <input
            type="search"
            maxLength={120}
            value={draft}
            aria-label="Tìm việc theo kỹ năng, chức danh hoặc công ty"
            placeholder="Nhập kỹ năng, chức danh hoặc công ty..."
            onChange={(event) => {
              setDraft(event.target.value);
              setSuggestOpen(true);
            }}
            onFocus={() => setSuggestOpen(true)}
            onKeyDown={(event) => {
              if (event.key === "Escape") setSuggestOpen(false);
            }}
          />
          <button type="submit" aria-label="Tìm kiếm việc làm">
            <Search size={24} />
          </button>
          {suggestOpen && suggestions.length > 0 && (
            <ul className="api-job-suggestions" aria-label="Gợi ý công việc">
              {suggestions.map((item) => (
                <li key={item.id}>
                  <button
                    type="button"
                    onClick={() => {
                      setDraft(item.title);
                      setQuery(item.title);
                      setCursor("");
                      setSelected(item.id);
                      setSuggestOpen(false);
                    }}
                  >
                    <strong>{item.title}</strong>
                    <span>
                      {item.company} · {item.location}
                    </span>
                  </button>
                </li>
              ))}
            </ul>
          )}
        </form>
        <select
          aria-label="Địa điểm"
          value={location}
          onChange={(event) => {
            setLocation(event.target.value);
            setCursor("");
          }}
        >
          <option value="">Tất cả địa điểm</option>
          {["Hà Nội", "Đà Nẵng", "TP. Hồ Chí Minh"].map((city) => (
            <option key={city}>{city}</option>
          ))}
        </select>
        <select
          aria-label="Hình thức làm việc"
          value={work}
          onChange={(event) => {
            setWork(event.target.value);
            setCursor("");
          }}
        >
          <option value="">Mọi hình thức</option>
          {["Hybrid", "Onsite", "Remote"].map((value) => (
            <option key={value}>{value}</option>
          ))}
        </select>
      </div>
      <div className="between" style={{ marginBottom: 20 }}>
        <p className="small muted" role="status">
          {error ? "Chưa thể xác định số việc làm" : loading
            ? "Đang tìm công việc…"
            : result?.totalRelation === "candidate_window"
              ? `${items.length} gợi ý trong tập kết quả được xếp hạng`
              : `${result?.total ?? 0} công việc phù hợp`}
        </p>
        {(q || location || work) && (
          <Button
            variant="ghost"
            onClick={() => {
              setDraft("");
              setQuery("");
              setLocation("");
              setWork("");
              setCursor("");
              setSuggestOpen(false);
            }}
          >
            Xóa bộ lọc
          </Button>
        )}
      </div>
      {error ? (
        <Card>
          <Empty
            title="Chưa tải được việc làm"
            description={error}
            action={
              <Button variant="secondary" onClick={() => setRetry(retry + 1)}>
                Thử lại
              </Button>
            }
          />
        </Card>
      ) : (
        <div className="jobs-split">
          <div className="stack jobs-list">
            {items.map((job) => (
              <JobCard
                key={job.id}
                job={preview(job)}
                selected={selected === job.id}
                onSelect={setSelected}
              />
            ))}
            {!loading && !items.length && (
              <Card>
                <Empty
                  title="Chưa tìm thấy công việc"
                  description="Thử đổi từ khóa hoặc bớt bộ lọc."
                />
              </Card>
            )}
            {loading && (
              <div role="status" aria-label="Đang tải việc làm">
                <Skeleton />
              </div>
            )}
            {result?.nextCursor && (
              <Button
                disabled={loading}
                variant="secondary"
                onClick={() => setCursor(result.nextCursor!)}
              >
                Xem thêm công việc
              </Button>
            )}
          </div>
          {selected && (
            <aside className="jobs-detail-pane" aria-label="Chi tiết công việc">
              <ApiJobDetail key={selected} id={selected} embedded />
            </aside>
          )}
        </div>
      )}
    </>
  );
}
