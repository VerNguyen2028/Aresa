"use client";

import Link from "next/link";
import { useEffect, useId, useState } from "react";
import { ArrowUpRight, BarChart3, TrendingUp } from "lucide-react";
import { useApp } from "@/components/provider";
import { Avatar } from "@/components/ui";
import { loginHref } from "@/lib/access";
import { initialData } from "@/lib/seed";
import type { Job } from "@/types";
import MarketIllustration from "./landing-market-illustration";
import "./landing-market.css";
import { apiMode } from "@/services/backend-api";
import { searchApi } from "@/services/search-api";

type MarketJob = Pick<
  Job,
  "id" | "title" | "company" | "companySlug" | "location" | "postedAt"
>;

const number = new Intl.NumberFormat("vi-VN");
const date = new Intl.DateTimeFormat("vi-VN", {
  day: "2-digit",
  month: "2-digit",
  year: "numeric",
  timeZone: "Asia/Ho_Chi_Minh",
});

function OpportunityChart() {
  return (
    <article className="market-chart-card">
      <header>
        <h3>
          <TrendingUp aria-hidden="true" />
          Cơ hội việc làm theo thời gian
        </h3>
      </header>
      <div className="market-chart-empty" role="status">
        <p>Chưa có dữ liệu lịch sử theo ngày.</p>
        <span>Xu hướng sẽ hiển thị khi có dữ liệu theo thời gian.</span>
      </div>
    </article>
  );
}

function DemandChart({ jobs }: { jobs: MarketJob[] }) {
  const [group, setGroup] = useState("location");
  const id = useId();
  const totals = new Map<string, number>();
  for (const job of jobs) {
    const location = job.location.trim() || "Chưa cập nhật";
    totals.set(location, (totals.get(location) ?? 0) + 1);
  }
  const items = [...totals.entries()].sort(
    ([left, leftCount], [right, rightCount]) =>
      rightCount - leftCount || left.localeCompare(right, "vi"),
  );
  const ceiling = Math.max(1, ...items.map(([, count]) => count));
  return (
    <article className="market-chart-card">
      <header>
        <h3 id={`${id}-title`}>
          <BarChart3 aria-hidden="true" />
          Nhu cầu tuyển dụng
        </h3>
        <div className="market-filter">
          <select
            aria-label="Thống kê nhu cầu tuyển dụng theo"
            value={group}
            onChange={(event) => setGroup(event.target.value)}
          >
            <option value="location">Địa điểm</option>
            <option value="industry">Ngành nghề</option>
          </select>
        </div>
      </header>
      {group === "industry" ? (
        <div className="market-chart-empty" role="status">
          <p>Chưa có dữ liệu phân loại ngành nghề.</p>
          <span>Bạn có thể xem thống kê theo địa điểm.</span>
        </div>
      ) : items.length > 0 ? (
        <div className="market-bar-chart">
          <ul
            className="market-chart-legend"
            aria-label="Nhu cầu theo địa điểm"
          >
            {items.map(([location, count]) => (
              <li key={location}>
                <div>
                  <span>{location}</span>
                  <strong>{number.format(count)}</strong>
                </div>
                <span className="market-demand-track" aria-hidden="true">
                  <i
                    className="market-bar"
                    style={{ width: `${(count / ceiling) * 100}%` }}
                  />
                </span>
              </li>
            ))}
          </ul>
        </div>
      ) : (
        <div className="market-chart-empty" role="status">
          <p>Chưa có tin tuyển dụng để thống kê.</p>
        </div>
      )}
    </article>
  );
}

export default function LandingMarket() {
  const { data } = useApp();
  const signedIn = Boolean(data.session);
  const [reportDate, setReportDate] = useState<Date | null>(null);
  const [remoteJobs, setRemoteJobs] = useState<MarketJob[]>([]);
  const [loading, setLoading] = useState(apiMode);
  const [error, setError] = useState("");
  useEffect(() => setReportDate(new Date()), []);
  useEffect(() => {
    if (!apiMode || !signedIn) return;
    const controller = new AbortController();
    searchApi
      .jobs({}, controller.signal)
      .then((result) => {
        if (!controller.signal.aborted) setRemoteJobs(result.items);
      })
      .catch((reason) => {
        if (!controller.signal.aborted)
          setError(
            reason instanceof Error
              ? reason.message
              : "Chưa tải được tin tuyển dụng.",
          );
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [signedIn]);
  if (apiMode && !signedIn) return null;
  const source = data.session ? data.jobs : initialData.jobs;
  const jobs: MarketJob[] = apiMode
    ? remoteJobs
    : source.filter(
        (job) =>
          job.status === "Đang tuyển" &&
          (!reportDate || new Date(`${job.deadline}T23:59:59`) >= reportDate),
      );
  const latestJobs = [...jobs]
    .sort((left, right) =>
      (right.postedAt ?? "").localeCompare(left.postedAt ?? ""),
    )
    .slice(0, 3);
  const stats = [
    { value: jobs.length, label: "Việc làm đang tuyển" },
    {
      value: new Set(jobs.map((job) => job.companySlug ?? job.company)).size,
      label: "Công ty đang tuyển",
    },
    {
      value: new Set(jobs.map((job) => job.location)).size,
      label: "Địa điểm tuyển dụng",
    },
  ];
  return (
    <section
      className="landing-market"
      id="job-market"
      aria-labelledby="market-title"
    >
      <header className="market-heading">
        <div>
          <h2 id="market-title">Việc làm trên Aresa hôm nay</h2>
          <time dateTime={reportDate?.toISOString()}>
            {reportDate ? date.format(reportDate) : ""}
          </time>
        </div>
        <span className="market-source-label">
          {apiMode
            ? "Thống kê trong tối đa 10 tin đang hiển thị"
            : "Thống kê từ các tin đang hiển thị"}
        </span>
      </header>
      <div className="market-layout">
        <aside className="market-sidebar" aria-labelledby="market-latest-title">
          <div className="market-illustration">
            <MarketIllustration />
          </div>
          <div className="market-latest-heading">
            <h3 id="market-latest-title">
              {apiMode ? "Việc làm đang tuyển" : "Việc làm mới nhất"}
            </h3>
            <ArrowUpRight size={17} aria-hidden="true" />
          </div>
          <div className="market-latest-jobs">
            {latestJobs.map((job) => (
              <Link
                className="market-latest-job"
                key={job.id}
                href={loginHref(
                  `/jobs/detail?id=${encodeURIComponent(job.id)}`,
                )}
              >
                <Avatar name={job.company} square />
                <div>
                  <strong>{job.title.replace(/ · Tin mẫu$/, "")}</strong>
                  <span>{job.company}</span>
                  <small>{job.location}</small>
                </div>
              </Link>
            ))}
            {(loading || error || latestJobs.length === 0) && (
              <p className="market-empty-jobs" role="status">
                {loading
                  ? "Đang tải tin tuyển dụng…"
                  : error || "Chưa có tin tuyển dụng đang nhận hồ sơ."}
              </p>
            )}
          </div>
        </aside>
        <div className="market-main" data-ui="job-market-charts">
          <div className="market-stats">
            {stats.map((stat) => (
              <article className="market-stat" key={stat.label}>
                <span>{stat.label}</span>
                <strong>
                  {loading || error ? "—" : number.format(stat.value)}
                </strong>
              </article>
            ))}
          </div>
          <div className="market-charts">
            <OpportunityChart />
            <DemandChart jobs={jobs} />
          </div>
        </div>
      </div>
    </section>
  );
}
