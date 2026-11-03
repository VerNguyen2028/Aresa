"use client";

import Link from "next/link";
import { useEffect, useId, useState } from "react";
import { ArrowUpRight, BarChart3, TrendingUp } from "lucide-react";
import { useApp } from "@/components/provider";
import { Avatar } from "@/components/ui";
import { loginHref } from "@/lib/access";
import MarketIllustration from "./landing-market-illustration";
import "./landing-market.css";

const number = new Intl.NumberFormat("vi-VN");
const date = new Intl.DateTimeFormat("vi-VN", {
  day: "2-digit",
  month: "2-digit",
  year: "numeric",
  timeZone: "Asia/Ho_Chi_Minh",
});
const shortDate = new Intl.DateTimeFormat("vi-VN", {
  day: "2-digit",
  month: "2-digit",
  timeZone: "Asia/Ho_Chi_Minh",
});

// Demo market figures are illustrative, independent of the small demo job catalog.
const opportunities = [
  47950, 48200, 46300, 46000, 46850, 48450, 47300, 46200, 43850, 44200, 45400,
  47000, 46600, 45300, 43300, 43350, 44000, 45350, 44600, 43500, 42100, 41200,
  42000, 43700, 44900, 44400, 43900, 43400, 42500, 42100, 41524,
];
const demand = {
  industry: [
    { label: "Công nghệ thông tin", short: "CNTT", value: 10480 },
    { label: "Kinh doanh / Bán hàng", short: "Bán hàng", value: 6970 },
    { label: "Marketing / Truyền thông", short: "Marketing", value: 5800 },
    { label: "Kế toán / Tài chính", short: "Kế toán", value: 5680 },
    { label: "Thiết kế / Sáng tạo", short: "Thiết kế", value: 5120 },
  ],
  location: [
    { label: "TP. Hồ Chí Minh", short: "TP.HCM", value: 14750 },
    { label: "Hà Nội", short: "Hà Nội", value: 11080 },
    { label: "Đà Nẵng", short: "Đà Nẵng", value: 6830 },
    { label: "Bình Dương", short: "Bình Dương", value: 4510 },
    { label: "Hải Phòng", short: "Hải Phòng", value: 2890 },
  ],
};
const stats = [
  { value: 662, label: "Việc làm mới 24h gần nhất" },
  { value: opportunities.at(-1)!, label: "Việc làm đang tuyển" },
  { value: 14937, label: "Công ty đang tuyển" },
];

function OpportunityChart({ reportDate }: { reportDate: Date | null }) {
  const id = useId().replace(/:/g, "");
  const [active, setActive] = useState(opportunities.length - 1);
  const points = opportunities.map((value, i) => ({
    x: 68 + (i / (opportunities.length - 1)) * 352,
    y: 18 + ((49000 - value) / 8000) * 182,
  }));
  const path = points.reduce((result, point, i) => {
    if (!i) return `M ${point.x} ${point.y}`;
    return `${result} L ${point.x} ${point.y}`;
  }, "");
  const day = (index: number) =>
    reportDate
      ? shortDate.format(
          new Date(
            reportDate.getTime() -
              (opportunities.length - 1 - index) * 86400000,
          ),
        )
      : "";

  return (
    <article className="market-chart-card">
      <header>
        <h3 id={`${id}-title`}>
          <TrendingUp aria-hidden="true" />
          Cơ hội việc làm trong 31 ngày
        </h3>
      </header>
      <div className="market-line-chart">
        <svg
          viewBox="0 0 440 250"
          role="group"
          tabIndex={0}
          aria-labelledby={`${id}-title`}
          aria-describedby={`${id}-instructions ${id}-summary`}
          onMouseMove={(event) => {
            const bounds = event.currentTarget.getBoundingClientRect();
            const x = ((event.clientX - bounds.left) / bounds.width) * 440;
            setActive(
              Math.max(
                0,
                Math.min(
                  points.length - 1,
                  Math.round(((x - 68) / 352) * (points.length - 1)),
                ),
              ),
            );
          }}
          onMouseLeave={() => setActive(points.length - 1)}
          onKeyDown={(event) => {
            if (!["ArrowLeft", "ArrowRight", "Home", "End"].includes(event.key))
              return;
            event.preventDefault();
            setActive((current) =>
              event.key === "Home"
                ? 0
                : event.key === "End"
                  ? points.length - 1
                  : Math.max(
                      0,
                      Math.min(
                        points.length - 1,
                        current + (event.key === "ArrowRight" ? 1 : -1),
                      ),
                    ),
            );
          }}
        >
          <desc id={`${id}-instructions`}>
            Số việc làm minh hoạ trong 31 ngày gần nhất. Dùng phím mũi tên trái,
            phải để xem từng ngày; Home và End để đến ngày đầu hoặc cuối.
          </desc>
          {[49000, 47000, 45000, 43000, 41000].map((value) => {
            const y = 18 + ((49000 - value) / 8000) * 182;
            return (
              <g key={value}>
                <line
                  x1={68}
                  x2={420}
                  y1={y}
                  y2={y}
                  className="market-grid-line"
                />
                <text
                  x={58}
                  y={y + 4}
                  textAnchor="end"
                  className="market-axis-label"
                >
                  {number.format(value)}
                </text>
              </g>
            );
          })}
          <path d={path} className="market-line-stroke" />
          <line
            x1={points[active].x}
            x2={points[active].x}
            y1={18}
            y2={200}
            className="market-grid-line"
          />
          <g className="market-line-marker">
            <circle cx={points[active].x} cy={points[active].y} r={5} />
          </g>
          {[0, 10, 20, 30].map((index) => (
            <text
              key={index}
              x={points[index].x}
              y={235}
              textAnchor={
                index === 0 ? "start" : index === 30 ? "end" : "middle"
              }
              className="market-axis-label"
            >
              {day(index)}
            </text>
          ))}
        </svg>
      </div>
      <p
        className="market-trend-summary"
        id={`${id}-summary`}
        aria-live="polite"
      >
        <span>Ngày {day(active)}</span>
        <strong>{number.format(opportunities[active])} cơ hội</strong>
      </p>
    </article>
  );
}

function DemandChart() {
  const [group, setGroup] = useState<keyof typeof demand>("industry");
  const id = useId();
  const items = demand[group];
  const ceiling = group === "industry" ? 12000 : 16000;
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
            onChange={(event) =>
              setGroup(event.target.value as keyof typeof demand)
            }
          >
            <option value="industry">Ngành nghề</option>
            <option value="location">Địa điểm</option>
          </select>
        </div>
      </header>
      <div className="market-bar-chart">
        <ul
          className="market-chart-legend"
          aria-label={`Nhu cầu theo ${group === "industry" ? "ngành nghề" : "địa điểm"}`}
        >
          {items.map((item) => (
            <li key={item.label}>
              <div>
                <span>{item.label}</span>
                <strong>{number.format(item.value)}</strong>
              </div>
              <span className="market-demand-track" aria-hidden="true">
                <i
                  className="market-bar"
                  style={{ width: `${(item.value / ceiling) * 100}%` }}
                />
              </span>
            </li>
          ))}
        </ul>
      </div>
    </article>
  );
}

export default function LandingMarket() {
  const { data } = useApp();
  const [reportDate, setReportDate] = useState<Date | null>(null);
  useEffect(() => setReportDate(new Date()), []);
  const latestJobs = data.jobs
    .filter((job) => job.status === "Đang tuyển")
    .slice(0, 3);
  return (
    <section
      className="landing-market"
      id="job-market"
      aria-labelledby="market-title"
    >
      <header className="market-heading">
        <div>
          <h2 id="market-title">Thị trường việc làm hôm nay</h2>
          <time dateTime={reportDate?.toISOString()}>
            {reportDate ? date.format(reportDate) : ""}
          </time>
        </div>
        <span className="market-demo-label">Dữ liệu minh hoạ</span>
      </header>
      <div className="market-layout">
        <aside className="market-sidebar" aria-labelledby="market-latest-title">
          <div className="market-illustration">
            <MarketIllustration />
          </div>
          <div className="market-latest-heading">
            <h3 id="market-latest-title">Việc làm mới nhất</h3>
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
          </div>
        </aside>
        <div className="market-main" data-ui="job-market-charts">
          <div className="market-stats">
            {stats.map((stat) => (
              <article className="market-stat" key={stat.label}>
                <span>{stat.label}</span>
                <strong>{number.format(stat.value)}</strong>
              </article>
            ))}
          </div>
          <div className="market-charts">
            <OpportunityChart reportDate={reportDate} />
            <DemandChart />
          </div>
        </div>
      </div>
    </section>
  );
}
