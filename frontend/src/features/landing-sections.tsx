"use client";

import Link from "next/link";
import { useState } from "react";
import {
  ArrowRight,
  BriefcaseBusiness,
  Layers3,
  Monitor,
  Palette,
  Server,
  Pause,
  Play,
} from "lucide-react";
import { ButtonLink } from "@/components/ui";
import { loginHref } from "@/lib/access";
import "./landing-sections.css";

const categories = [
  {
    id: "frontend",
    label: "Frontend",
    description: "Biến ý tưởng thành giao diện",
    icon: Monitor,
  },
  {
    id: "backend",
    label: "Backend",
    description: "Xây dựng nền tảng vững chắc",
    icon: Server,
  },
  {
    id: "design",
    label: "Thiết kế UI/UX",
    description: "Tạo trải nghiệm có ý nghĩa",
    icon: Palette,
  },
  {
    id: "fullstack",
    label: "Fullstack",
    description: "Kết nối toàn bộ sản phẩm",
    icon: Layers3,
  },
];

export function CategoriesSection({
  selectedCategory,
  onSelectCategory,
}: {
  selectedCategory: string;
  onSelectCategory: (category: string) => void;
}) {
  return (
    <section
      id="categories"
      className="landing-section landing-categories"
      aria-labelledby="landing-categories-title"
    >
      <div className="landing-section-heading">
        <div>
          <span className="landing-section-kicker">
            THEO ĐUỔI ĐIỀU BẠN GIỎI
          </span>
          <h2 id="landing-categories-title">Khám phá theo chuyên môn</h2>
        </div>
        <p>Chọn lĩnh vực bạn quan tâm để xem công việc demo phù hợp.</p>
      </div>
      <div className="landing-categories-grid">
        {categories.map(({ id, label, description, icon: Icon }) => (
          <button
            key={id}
            type="button"
            className={`landing-categories-card landing-category-${id}`}
            aria-label={label}
            aria-pressed={selectedCategory === id}
            onClick={() => onSelectCategory(id)}
          >
            <span className="landing-categories-icon">
              <Icon size={25} aria-hidden="true" />
            </span>
            <span className="landing-categories-copy">
              <span className="landing-categories-label">{label}</span>
              <span className="landing-categories-description">
                {description}
              </span>
            </span>
            <ArrowRight
              size={19}
              className="landing-categories-arrow"
              aria-hidden="true"
            />
          </button>
        ))}
      </div>
    </section>
  );
}

export function CareerToolsSection() {
  const [motionPaused, setMotionPaused] = useState(false);
  return (
    <section
      id="career-tools"
      className="landing-section landing-tools"
      aria-labelledby="landing-tools-title"
    >
      <div className="landing-section-heading">
        <h2 id="landing-tools-title">Công cụ phát triển sự nghiệp</h2>
        <p>Một hồ sơ tốt. Những kết nối mới. Nhiều cơ hội hơn.</p>
      </div>
      <div className="landing-tools-grid">
        <article className="landing-tools-card landing-tools-cv">
          <div
            className="landing-tools-visual landing-tools-brand"
            data-paused={motionPaused}
          >
            <div
              className="landing-tools-brand-background"
              aria-hidden="true"
            />
            <div className="landing-tools-brand-copy" aria-hidden="true">
              <span className="landing-tools-wordmark">
                aresa<span>.</span>
              </span>
              <span className="landing-tools-brand-tagline">
                Bắt đầu cùng bạn
              </span>
            </div>
            <button
              type="button"
              className="landing-tools-motion-toggle"
              aria-label={
                motionPaused ? "Tiếp tục hiệu ứng nền" : "Tạm dừng hiệu ứng nền"
              }
              onClick={() => setMotionPaused((paused) => !paused)}
            >
              {motionPaused ? (
                <Play size={19} aria-hidden="true" />
              ) : (
                <Pause size={19} aria-hidden="true" />
              )}
            </button>
          </div>
          <div className="landing-tools-content">
            <h3>Tạo hồ sơ, sẵn sàng ứng tuyển</h3>
            <Link href={loginHref("/cv")} className="landing-tools-link">
              Tạo CV <ArrowRight size={17} aria-hidden="true" />
            </Link>
          </div>
        </article>
        <article className="landing-tools-card landing-tools-jobs">
          <div className="landing-tools-visual">
            <img
              src="/landing/career-job-search.webp"
              alt=""
              loading="lazy"
              decoding="async"
              width={900}
              height={563}
            />
          </div>
          <div className="landing-tools-content">
            <h3>Tìm công việc phù hợp với bạn</h3>
            <Link href={loginHref("/jobs")} className="landing-tools-link">
              Tìm việc làm <ArrowRight size={17} aria-hidden="true" />
            </Link>
          </div>
        </article>
        <article className="landing-tools-card landing-tools-network">
          <div className="landing-tools-visual">
            <img
              src="/landing/career-network.webp"
              alt=""
              loading="lazy"
              decoding="async"
              width={900}
              height={563}
            />
          </div>
          <div className="landing-tools-content">
            <h3>Kết nối để mở rộng cơ hội</h3>
            <Link href={loginHref("/network")} className="landing-tools-link">
              Khám phá mạng lưới <ArrowRight size={17} aria-hidden="true" />
            </Link>
          </div>
        </article>
      </div>
    </section>
  );
}

export function EmployerSection() {
  return (
    <section
      id="employers"
      className="landing-employer"
      aria-labelledby="landing-employer-title"
    >
      <div className="landing-employer-copy">
        <span className="landing-employer-eyebrow">
          <BriefcaseBusiness size={19} aria-hidden="true" /> DÀNH CHO DOANH
          NGHIỆP
        </span>
        <h2 id="landing-employer-title">
          Đội ngũ tốt.
          <br />
          <span>Khởi đầu từ kết nối đúng.</span>
        </h2>
        <p>
          Tìm đồng đội phù hợp cùng Aresa. Đăng tin tuyển dụng và quản lý ứng
          viên trong một không gian.
        </p>
      </div>
      <div className="landing-employer-action">
        <ButtonLink href={loginHref("/company/jobs")}>
          Dành cho nhà tuyển dụng <ArrowRight size={18} aria-hidden="true" />
        </ButtonLink>
        <span>Đăng nhập để bắt đầu tuyển dụng</span>
      </div>
    </section>
  );
}

export function LandingFooter() {
  return (
    <footer className="landing-site-footer">
      <div className="landing-site-footer-inner">
        <div className="landing-site-footer-grid">
          <div className="landing-site-footer-brand">
            <Link
              href="/"
              className="landing-site-footer-logo"
              aria-label="Aresa - Trang chủ"
            >
              aresa<span>.</span>
            </Link>
            <p>
              Việc làm và mạng lưới nghề nghiệp, cùng bạn tìm cơ hội tiếp theo.
            </p>
            <a href="#about">
              Giới thiệu Aresa <ArrowRight size={15} aria-hidden="true" />
            </a>
          </div>
          <nav aria-label="Khám phá việc làm">
            <h2>Khám phá</h2>
            <a href="#demo-jobs">Việc làm demo</a>
            <a href="#companies">Công ty nổi bật</a>
            <a href="#categories">Chuyên môn</a>
          </nav>
          <nav aria-label="Dành cho ứng viên">
            <h2>Ứng viên</h2>
            <Link href={loginHref("/cv")}>Tạo CV</Link>
            <Link href={loginHref("/network")}>Mạng lưới nghề nghiệp</Link>
            <Link href="/register">Tạo tài khoản</Link>
          </nav>
          <nav aria-label="Dành cho doanh nghiệp">
            <h2>Nhà tuyển dụng</h2>
            <Link href={loginHref("/company/jobs")}>Đăng tin tuyển dụng</Link>
            <Link href="/login">Đăng nhập</Link>
          </nav>
        </div>
        <div className="landing-site-footer-bottom">
          <span>Aresa · Kết nối để tiến xa</span>
          <p className="landing-site-footer-note">
            Các công ty và việc làm trên trang này là nội dung demo.
          </p>
        </div>
      </div>
    </footer>
  );
}
