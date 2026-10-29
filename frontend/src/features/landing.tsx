"use client";

import Link from "next/link";
import { useState, type FormEvent } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import {
  ArrowRight,
  ArrowUpRight,
  BriefcaseBusiness,
  MapPin,
  Search,
} from "lucide-react";
import { Brand } from "@/components/shell";
import { ButtonLink } from "@/components/ui";
import { loginHref, safeReturnTo, withReturnTo } from "@/lib/access";
import {
  CategoriesSection,
  CareerToolsSection,
  EmployerSection,
  LandingFooter,
} from "./landing-sections";
import "./landing.css";

const locations = ["Hà Nội", "Đà Nẵng", "TP. Hồ Chí Minh"];
const categoryQueries: Record<string, string> = {
  frontend: "Frontend",
  backend: "Backend",
  design: "UI/UX",
  fullstack: "Fullstack",
};

export default function Landing() {
  const params = useSearchParams();
  const router = useRouter();
  const returnTo = safeReturnTo(params.get("next"));
  const login = withReturnTo("/login", returnTo);
  const register = withReturnTo("/register", returnTo);
  const [draft, setDraft] = useState("");
  const [cityDraft, setCityDraft] = useState("");
  const [intent, setIntent] = useState<"work" | "hire">("work");
  const openJobs = (keyword: string, location = "") => {
    const filters = new URLSearchParams();
    if (keyword.trim()) filters.set("q", keyword.trim());
    if (location) filters.set("location", location);
    const query = filters.toString();
    router.push(loginHref(`/jobs${query ? `?${query}` : ""}`));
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
    openJobs(draft, cityDraft);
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
            <Link href={loginHref("/jobs")}>Việc làm</Link>
            <a href="#categories">Chuyên môn</a>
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
          <div className="landing-hero-photo-frame">
            <img
              className="landing-hero-photo"
              src="/landing/team-collaboration-wide.webp"
              alt="Ba đồng nghiệp cùng làm việc bên máy tính xách tay trong văn phòng sáng"
              fetchPriority="high"
              decoding="async"
              width={2000}
              height={1333}
            />
          </div>
          <div className="landing-hero-content">
            <span className="landing-hero-eyebrow">
              <span aria-hidden="true" /> VIỆC LÀM & KẾT NỐI NGHỀ NGHIỆP
            </span>
            <h1 id="landing-title">
              Tìm đúng việc.
              <br />
              <span>Đi xa cùng nhau.</span>
            </h1>
            <p className="landing-hero-copy">
              Một công việc bạn yêu thích. Những người cùng chí hướng. Bước tiếp
              theo trong sự nghiệp bắt đầu từ Aresa.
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
                  <Search size={18} aria-hidden="true" />
                  Tôi muốn tìm việc
                </button>
                <button
                  type="button"
                  aria-pressed={intent === "hire"}
                  onClick={() => setIntent("hire")}
                >
                  <BriefcaseBusiness size={18} aria-hidden="true" />
                  Tôi muốn tuyển dụng
                </button>
              </div>
              <form
                className="landing-search"
                aria-label={
                  intent === "work" ? "Tìm việc làm" : "Chuẩn bị tin tuyển dụng"
                }
                onSubmit={search}
              >
                <div className="landing-search-keyword">
                  <Search size={19} aria-hidden="true" />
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
                    <option value="">Mọi địa điểm</option>
                    {locations.map((location) => (
                      <option key={location} value={location}>
                        {location}
                      </option>
                    ))}
                  </select>
                </div>
                <button type="submit" className="btn btn-primary">
                  {intent === "work" ? "Tìm kiếm" : "Đăng tuyển"}
                  <ArrowUpRight size={19} aria-hidden="true" />
                </button>
              </form>
              <div className="landing-quick-search" aria-label="Gợi ý tìm kiếm">
                <span>Thử tìm:</span>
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
                      openJobs(term);
                    }}
                  >
                    {term}
                    <ArrowRight size={17} aria-hidden="true" />
                  </button>
                ))}
              </div>
              <p className="landing-demo-note">
                {intent === "work"
                  ? "Cơ hội phù hợp đang chờ bạn. Đăng nhập để khám phá."
                  : "Kết nối đúng nhân tài. Đăng nhập để bắt đầu tuyển dụng."}
              </p>
            </div>
          </div>
        </section>

        <CategoriesSection
          onSelectCategory={(category) =>
            openJobs(categoryQueries[category] ?? "")
          }
        />
        <CareerToolsSection />
        <EmployerSection />
      </main>
      <LandingFooter />
    </div>
  );
}
