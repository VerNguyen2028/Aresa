"use client";

import Link from "next/link";
import { useState, type FormEvent } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import {
  ArrowRight,
  ArrowUpRight,
  MapPin,
  Search,
  MoveUpRight,
  Briefcase,
  X,
} from "lucide-react";
import { Brand } from "@/components/shell";
import { Avatar, ButtonLink } from "@/components/ui";
import { loginHref, safeReturnTo, withReturnTo } from "@/lib/access";
import { initialData } from "@/lib/seed";
import {
  CategoriesSection,
  CareerToolsSection,
  EmployerSection,
  LandingFooter,
} from "./landing-sections";
import "./landing.css";
import "./landing-jobs.css";

const demoCompanies = [
  { name: "MB Bank", field: "Ngân hàng", location: "Hà Nội", color: "blue" },
  {
    name: "Lumi Technology",
    field: "Công nghệ phần mềm",
    location: "Đà Nẵng",
    color: "blue",
  },
  {
    name: "Mono Studio",
    field: "Thiết kế sản phẩm",
    location: "TP. Hồ Chí Minh",
    color: "peach",
  },
  {
    name: "Nova Digital",
    field: "Sản phẩm số",
    location: "Hà Nội",
    color: "violet",
  },
];
const demoJobs = initialData.jobs.filter((job) => job.status === "Đang tuyển");
const locations = ["Hà Nội", "Đà Nẵng", "TP. Hồ Chí Minh"];
const categoryNames: Record<string, string> = {
  frontend: "Frontend",
  backend: "Backend",
  design: "Thiết kế UI/UX",
  fullstack: "Fullstack",
};
const workModes: Record<string, string> = {
  Hybrid: "Làm việc kết hợp",
  Remote: "Từ xa",
  Onsite: "Tại văn phòng",
};
const normalize = (value: string) =>
  value
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/[đĐ]/g, "d")
    .toLowerCase()
    .trim();
const jobCategory = (title: string) => {
  const text = normalize(title);
  if (text.includes("frontend")) return "frontend";
  if (text.includes("backend")) return "backend";
  if (text.includes("fullstack")) return "fullstack";
  if (text.includes("designer") || text.includes("design")) return "design";
  return "other";
};
const revealJobs = () => {
  window.history.replaceState(window.history.state, "", "#demo-jobs");
  document.getElementById("demo-jobs")?.scrollIntoView({
    behavior: window.matchMedia("(prefers-reduced-motion: reduce)").matches
      ? "auto"
      : "smooth",
    block: "start",
  });
};

export default function Landing() {
  const params = useSearchParams();
  const router = useRouter();
  const returnTo = safeReturnTo(params.get("next"));
  const login = withReturnTo("/login", returnTo);
  const register = withReturnTo("/register", returnTo);
  const [draft, setDraft] = useState("");
  const [cityDraft, setCityDraft] = useState("");
  const [query, setQuery] = useState("");
  const [city, setCity] = useState("");
  const [category, setCategory] = useState("all");
  const [intent, setIntent] = useState<"work" | "hire">("work");
  const words = normalize(query).split(/\s+/).filter(Boolean);
  const jobs = demoJobs.filter(
    (job) =>
      (!city || job.location === city) &&
      (category === "all" || jobCategory(job.title) === category) &&
      words.every((word) =>
        normalize([job.title, job.company, ...job.skills].join(" ")).includes(
          word,
        ),
      ),
  );
  const filtered = !!query || !!city || category !== "all";
  const resetFilters = () => {
    setDraft("");
    setCityDraft("");
    setQuery("");
    setCity("");
    setCategory("all");
  };
  const search = (event: FormEvent) => {
    event.preventDefault();
    if (intent === "hire") {
      const jobDraft = new URLSearchParams();
      if (draft.trim()) jobDraft.set("title", draft.trim());
      if (cityDraft) jobDraft.set("location", cityDraft);
      const suffix = jobDraft.toString();
      router.push(loginHref(`/company/jobs/new${suffix ? `?${suffix}` : ""}`));
      return;
    }
    setQuery(draft.trim());
    setCity(cityDraft);
    setCategory("all");
    revealJobs();
  };
  const selectCity = (value: string) => {
    setCity(value);
    setCityDraft(value);
    setDraft("");
    setQuery("");
  };
  const selectCategory = (value: string) => {
    resetFilters();
    setCategory(value);
    revealJobs();
  };

  return (
    <div className="landing-page">
      <a className="skip-link" href="#main-content">
        Chuyển đến nội dung chính
      </a>
      <header className="landing-header">
        <div className="landing-header-inner">
          <Brand href="/" />
          <nav className="landing-nav" aria-label="Khám phá Aresa">
            <a href="#demo-jobs">Việc làm</a>
            <a href="#companies">Công ty</a>
            <a href="#career-tools">CV & kết nối</a>
          </nav>
          <Link
            className="landing-employer-nav"
            href={loginHref("/company/jobs")}
          >
            Đăng tuyển
          </Link>
          <div className="landing-auth-actions">
            <Link className="landing-login" href={login}>
              Đăng nhập
            </Link>
            <ButtonLink href={register}>Đăng ký</ButtonLink>
          </div>
        </div>
      </header>

      <main id="main-content" className="landing-main">
        <section
          id="about"
          className="landing-hero"
          aria-labelledby="landing-title"
        >
          <img
            className="landing-hero-photo"
            src="/landing/office-team-hero.webp"
            alt=""
            aria-hidden="true"
            fetchPriority="high"
            decoding="async"
          />
          <div className="landing-hero-content">
            <h1 id="landing-title">
              Tìm đúng việc.
              <br />
              <span>Kết nối đúng người.</span>
            </h1>
            <p className="landing-hero-copy">
              Khám phá công việc phù hợp và kết nối với những người cùng chí
              hướng. Bước tiếp trong sự nghiệp, cùng Aresa.
            </p>
            <div className="landing-hero-controls">
              <div
                className="landing-intent-switch"
                role="group"
                aria-label="Bạn muốn làm gì?"
              >
                <button
                  type="button"
                  aria-pressed={intent === "work"}
                  onClick={() => setIntent("work")}
                >
                  Tôi muốn tìm việc
                </button>
                <button
                  type="button"
                  aria-pressed={intent === "hire"}
                  onClick={() => setIntent("hire")}
                >
                  Tôi muốn tuyển dụng
                </button>
              </div>
              <form
                className="landing-search"
                aria-label={
                  intent === "work"
                    ? "Tìm việc làm demo"
                    : "Chuẩn bị tin tuyển dụng"
                }
                onSubmit={search}
              >
                <div className="landing-search-keyword">
                  <input
                    aria-label={
                      intent === "work"
                        ? "Từ khóa công việc"
                        : "Vị trí muốn tuyển dụng"
                    }
                    placeholder={
                      intent === "work"
                        ? "Vị trí, kỹ năng hoặc công ty..."
                        : "Nhập vị trí bạn muốn tuyển dụng..."
                    }
                    maxLength={intent === "hire" ? 120 : undefined}
                    value={draft}
                    onChange={(event) => setDraft(event.target.value)}
                  />
                </div>
                <div className="landing-search-location">
                  <MapPin size={18} aria-hidden="true" />
                  <select
                    aria-label="Địa điểm làm việc"
                    value={cityDraft}
                    onChange={(event) => setCityDraft(event.target.value)}
                  >
                    <option value="">Tất cả địa điểm</option>
                    {locations.map((location) => (
                      <option key={location} value={location}>
                        {location}
                      </option>
                    ))}
                  </select>
                </div>
                <button type="submit" className="btn btn-primary">
                  <Search size={20} aria-hidden="true" />
                  {intent === "work" ? "Tìm kiếm" : "Đăng tuyển"}
                </button>
              </form>
              <div className="landing-quick-search" aria-label="Gợi ý tìm kiếm">
                {["React", "UI/UX", "Java"].map((term) => (
                  <button
                    key={term}
                    type="button"
                    onClick={() => {
                      if (intent === "hire") {
                        setDraft(
                          term === "UI/UX"
                            ? "UI/UX Designer"
                            : `${term} Developer`,
                        );
                        return;
                      }
                      resetFilters();
                      setDraft(term);
                      setQuery(term);
                      revealJobs();
                    }}
                  >
                    {term}
                    <ArrowRight size={17} aria-hidden="true" />
                  </button>
                ))}
              </div>
              <p className="landing-demo-note">
                {intent === "work"
                  ? "Khám phá công ty và việc làm demo. Đăng nhập để xem chi tiết và ứng tuyển."
                  : "Đăng nhập để đăng tin tuyển dụng và quản lý ứng viên."}
              </p>
            </div>
          </div>
        </section>

        <section
          id="demo-jobs"
          className="landing-section landing-jobs-section"
          aria-labelledby="landing-jobs-title"
        >
          <div className="landing-section-heading landing-heading-row">
            <div>
              <span className="landing-section-kicker">BƯỚC TIẾP THEO</span>
              <h2 id="landing-jobs-title">Việc làm nổi bật</h2>
              <p>Các vị trí demo để bạn khám phá cơ hội phù hợp.</p>
            </div>
            <Link className="landing-section-link" href={loginHref("/jobs")}>
              Xem tất cả việc làm <ArrowRight size={17} aria-hidden="true" />
            </Link>
          </div>
          <div className="landing-job-toolbar">
            <div
              className="landing-job-filters"
              aria-label="Lọc việc làm demo theo địa điểm"
            >
              <span>
                <MapPin size={17} aria-hidden="true" />
                Địa điểm:
              </span>
              {["", ...locations].map((location) => (
                <button
                  key={location}
                  type="button"
                  aria-pressed={city === location}
                  onClick={() => selectCity(location)}
                >
                  {location || "Tất cả"}
                </button>
              ))}
            </div>
            <div className="landing-results">
              <p role="status" aria-live="polite">
                {jobs.length} việc làm demo{query ? ` cho “${query}”` : ""}
                {category !== "all" ? ` · ${categoryNames[category]}` : ""}
              </p>
              {filtered && (
                <button type="button" onClick={resetFilters}>
                  <X size={16} aria-hidden="true" />
                  Xóa bộ lọc
                </button>
              )}
            </div>
          </div>
          {jobs.length > 0 ? (
            <div className="landing-jobs-grid">
              {jobs.map((job) => (
                <article className="landing-job-card" key={job.id}>
                  <div className="landing-job-card-top">
                    <span className="landing-job-type">
                      {categoryNames[jobCategory(job.title)] ?? "Công nghệ"}
                    </span>
                    <span className="landing-demo-badge">Demo</span>
                  </div>
                  <h3 className="landing-job-title">
                    <Link href={loginHref(`/jobs/detail?id=${job.id}`)}>
                      {job.title.replace(/ · Tin mẫu$/, "")}
                    </Link>
                  </h3>
                  <div className="landing-job-company">
                    <Avatar
                      name={job.company}
                      color={job.color}
                      size="lg"
                      square
                    />
                    <div>
                      <strong>{job.company}</strong>
                      <span>
                        {
                          demoCompanies.find(
                            (company) => company.name === job.company,
                          )?.field
                        }
                      </span>
                    </div>
                  </div>
                  <div className="landing-job-meta">
                    <span className="landing-location">
                      <MapPin size={17} aria-hidden="true" />
                      {job.location}
                    </span>
                    <span className="landing-job-workmode">
                      <Briefcase size={17} aria-hidden="true" />
                      {workModes[job.mode] ?? job.mode}
                    </span>
                  </div>
                  <ul className="landing-skills" aria-label="Kỹ năng">
                    {job.skills.slice(0, 3).map((skill) => (
                      <li key={skill}>{skill}</li>
                    ))}
                  </ul>
                  <div className="landing-job-footer">
                    <div className="landing-salary">
                      <span className="landing-salary-label">Mức lương</span>
                      <strong>{job.salary}</strong>
                    </div>
                    <Link
                      className="btn btn-secondary landing-job-action"
                      href={loginHref(`/jobs/detail?id=${job.id}`)}
                    >
                      Xem công việc{" "}
                      <ArrowUpRight size={17} aria-hidden="true" />
                    </Link>
                  </div>
                </article>
              ))}
            </div>
          ) : (
            <div className="landing-empty">
              <Briefcase size={32} aria-hidden="true" />
              <h3>Chưa có công việc demo phù hợp</h3>
              <p>Thử từ khóa khác hoặc xóa bộ lọc để xem các vị trí mẫu.</p>
            </div>
          )}
        </section>

        <section
          id="companies"
          className="landing-section"
          aria-labelledby="landing-companies-title"
        >
          <div className="landing-section-heading landing-heading-row">
            <div>
              <span className="landing-section-kicker">
                KHÔNG GIAN PHÁT TRIỂN
              </span>
              <h2 id="landing-companies-title">Khám phá công ty</h2>
              <p>Những thương hiệu trong bản demo Aresa.</p>
            </div>
            <span className="landing-companies-caption">
              Tìm nơi bạn muốn thuộc về{" "}
              <MoveUpRight size={19} aria-hidden="true" />
            </span>
          </div>
          <div className="landing-companies-grid">
            {demoCompanies.map((company, index) => {
              const target =
                company.name === "Lumi Technology"
                  ? "/companies/lumi"
                  : `/jobs?q=${encodeURIComponent(company.name)}`;
              return (
                <article
                  className={`landing-company-card landing-company-${index}`}
                  key={company.name}
                >
                  <div className="landing-company-top">
                    <Avatar
                      name={company.name}
                      color={company.color}
                      size="lg"
                      square
                    />
                    <span className="landing-demo-badge">Demo</span>
                  </div>
                  <h3>{company.name}</h3>
                  <p>{company.field}</p>
                  <p className="landing-location">
                    <MapPin size={17} aria-hidden="true" />
                    {company.location}
                  </p>
                  <Link className="landing-card-link" href={loginHref(target)}>
                    {company.name === "Lumi Technology"
                      ? "Xem công ty"
                      : "Xem việc làm"}
                    <ArrowRight size={17} aria-hidden="true" />
                  </Link>
                </article>
              );
            })}
          </div>
        </section>
        <CategoriesSection
          selectedCategory={category}
          onSelectCategory={selectCategory}
        />
        <CareerToolsSection />
        <EmployerSection />
      </main>
      <LandingFooter />
    </div>
  );
}
