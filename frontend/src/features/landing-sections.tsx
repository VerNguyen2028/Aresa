"use client";

import Link from "next/link";
import {
  ArrowRight,
  BriefcaseBusiness,
  Check,
  FileText,
  Layers3,
  Monitor,
  Palette,
  Server,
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
  onSelectCategory,
}: {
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
          <span className="landing-section-kicker">TỪ ĐIỀU BẠN LÀM TỐT</span>
          <h2 id="landing-categories-title">Tìm hướng đi của bạn.</h2>
        </div>
        <p>
          Khám phá công việc theo chuyên môn và bắt đầu bước tiếp theo trong sự
          nghiệp.
        </p>
      </div>
      <div className="landing-categories-grid">
        {categories.map(({ id, label, description, icon: Icon }) => (
          <button
            key={id}
            type="button"
            className={`landing-categories-card landing-category-${id}`}
            aria-label={label}
            onClick={() => onSelectCategory(id)}
          >
            <span className="landing-categories-icon">
              <Icon size={26} strokeWidth={1.7} aria-hidden="true" />
            </span>
            <span className="landing-categories-copy">
              <span className="landing-categories-label">{label}</span>
              <span className="landing-categories-description">
                {description}
              </span>
            </span>
            <ArrowRight
              size={20}
              className="landing-categories-arrow"
              aria-hidden="true"
            />
          </button>
        ))}
      </div>
    </section>
  );
}

function CvIllustration() {
  return (
    <div className="landing-tools-visual landing-cv-visual" aria-hidden="true">
      <span className="landing-cv-orbit landing-cv-orbit-one" />
      <span className="landing-cv-orbit landing-cv-orbit-two" />
      <div className="landing-cv-sheet">
        <div className="landing-cv-sheet-top">
          <span className="landing-cv-monogram">MA</span>
          <div>
            <strong>Nguyễn Minh Anh</strong>
            <span>Frontend Developer</span>
          </div>
          <FileText size={17} />
        </div>
        <div className="landing-cv-sheet-divider" />
        <span className="landing-cv-mini-label">VỀ TÔI</span>
        <div className="landing-cv-sheet-lines">
          <i />
          <i />
          <i />
        </div>
        <span className="landing-cv-mini-label">KINH NGHIỆM & KỸ NĂNG</span>
        <div className="landing-cv-mini-experience">
          <b />
          <div>
            <i />
            <i />
          </div>
        </div>
        <div className="landing-cv-mini-tags">
          <span>React</span>
          <span>TypeScript</span>
          <span>Next.js</span>
        </div>
      </div>
      <div className="landing-cv-ready">
        <span>
          <Check size={17} strokeWidth={2.5} />
        </span>
        CV của riêng bạn
      </div>
    </div>
  );
}

export function CareerToolsSection() {
  return (
    <section
      id="career-tools"
      className="landing-section landing-tools"
      aria-labelledby="landing-tools-title"
    >
      <div className="landing-section-heading">
        <div>
          <span className="landing-section-kicker">BẠN ĐÃ SẴN SÀNG?</span>
          <h2 id="landing-tools-title">
            Cơ hội mới.
            <br />
            Bắt đầu từ chính bạn.
          </h2>
        </div>
        <p>
          Một hồ sơ chỉn chu, một công việc phù hợp và những kết nối giúp bạn
          tiến xa hơn.
        </p>
      </div>
      <div className="landing-tools-grid">
        <article className="landing-tools-card landing-tools-cv">
          <CvIllustration />
          <div className="landing-tools-content">
            <span className="landing-tools-step">01 / HỒ SƠ CÁ NHÂN</span>
            <h3>Để năng lực của bạn lên tiếng.</h3>
            <p>
              Tạo CV và thể hiện kinh nghiệm, kỹ năng theo cách rõ ràng và
              chuyên nghiệp.
            </p>
            <Link href={loginHref("/cv")} className="landing-tools-link">
              Tạo CV <ArrowRight size={19} aria-hidden="true" />
            </Link>
          </div>
        </article>
        <article className="landing-tools-card landing-tools-jobs">
          <div className="landing-tools-visual">
            <img
              src="/landing/career-workspace.webp"
              alt="Người phụ nữ làm việc trên máy tính xách tay cạnh cửa sổ"
              loading="lazy"
              decoding="async"
              width={1200}
              height={800}
            />
          </div>
          <div className="landing-tools-content">
            <span className="landing-tools-step">02 / CÔNG VIỆC PHÙ HỢP</span>
            <h3>Bước tiếp trên con đường bạn chọn.</h3>
            <p>
              Khám phá công việc theo kỹ năng, địa điểm và định hướng nghề
              nghiệp của bạn.
            </p>
            <Link href={loginHref("/jobs")} className="landing-tools-link">
              Tìm việc làm <ArrowRight size={19} aria-hidden="true" />
            </Link>
          </div>
        </article>
        <article className="landing-tools-card landing-tools-network">
          <div className="landing-tools-visual">
            <img
              src="/landing/career-conversation.webp"
              alt="Nhóm đồng nghiệp trao đổi với nhau bên máy tính xách tay"
              loading="lazy"
              decoding="async"
              width={1200}
              height={800}
            />
          </div>
          <div className="landing-tools-content">
            <span className="landing-tools-step">03 / KẾT NỐI NGHỀ NGHIỆP</span>
            <h3>
              Gặp gỡ hôm nay.
              <br />
              Mở lối ngày mai.
            </h3>
            <p>
              Chia sẻ kinh nghiệm, học hỏi và kết nối với những người cùng chí
              hướng.
            </p>
            <Link href={loginHref("/network")} className="landing-tools-link">
              Khám phá mạng lưới <ArrowRight size={19} aria-hidden="true" />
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
      <div className="landing-employer-decoration" aria-hidden="true">
        <span />
        <span />
        <span />
      </div>
      <div className="landing-employer-copy">
        <span className="landing-employer-eyebrow">
          <BriefcaseBusiness size={19} aria-hidden="true" /> DÀNH CHO DOANH
          NGHIỆP
        </span>
        <h2 id="landing-employer-title">
          Đúng người.
          <br />
          <span>Cùng nhau tiến xa.</span>
        </h2>
        <p>
          Kết nối với nhân tài phù hợp. Đăng tin tuyển dụng và quản lý ứng viên
          cùng Aresa.
        </p>
      </div>
      <div className="landing-employer-action">
        <ButtonLink href={loginHref("/company/jobs")}>
          Dành cho nhà tuyển dụng <ArrowRight size={19} aria-hidden="true" />
        </ButtonLink>
        <Link href="/register?role=company">
          Đăng ký tài khoản doanh nghiệp
        </Link>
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
              Kết nối đúng người.
              <br />
              Mở lối cho sự nghiệp.
            </p>
            <a href="#about">
              Giới thiệu Aresa <ArrowRight size={17} aria-hidden="true" />
            </a>
          </div>
          <nav aria-label="Khám phá việc làm">
            <h2>Khám phá</h2>
            <Link href={loginHref("/jobs")}>Việc làm</Link>
            <a href="#categories">Chuyên môn</a>
            <a href="#career-tools">Công cụ sự nghiệp</a>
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
            <Link href="/register?role=company">Đăng ký doanh nghiệp</Link>
            <Link href={loginHref("/company/jobs")}>Đăng nhập</Link>
          </nav>
        </div>
        <div className="landing-site-footer-bottom">
          <span>Aresa · Kết nối để tiến xa</span>
          <p className="landing-site-footer-note">
            Phiên bản trải nghiệm Aresa.
          </p>
        </div>
      </div>
    </footer>
  );
}
