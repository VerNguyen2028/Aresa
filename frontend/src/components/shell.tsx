"use client";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useRef, useState, type ReactNode } from "react";
import {
  Home,
  Users,
  Briefcase,
  MessageSquare,
  Bell,
  Search,
  ChevronDown,
  Bookmark,
  FileText,
  Settings,
  LogOut,
  ArrowUpRight,
  LayoutDashboard,
  ShieldCheck,
  Building2,
  Plus,
  ChevronRight,
  Sparkles,
  CircleHelp,
  Globe,
  Menu,
  X,
} from "lucide-react";
import { useApp } from "./provider";
import {
  Avatar,
  Badge,
  Button,
  ButtonLink,
  IconButton,
  Modal,
  Skeleton,
} from "./ui";
import { service } from "@/services/aresa-service";
import { canVisitAsGuest, landingHref, signedInHome } from "@/lib/access";
import type { Screen } from "@/lib/routes";

const memberNav = [
  { href: "/feed", label: "Bảng tin", icon: Home },
  { href: "/network", label: "Mạng lưới", icon: Users },
  { href: "/jobs", label: "Việc làm", icon: Briefcase },
  { href: "/messages", label: "Tin nhắn", icon: MessageSquare },
  { href: "/notifications", label: "Thông báo", icon: Bell },
];
export function Brand({ href }: { href?: string } = {}) {
  const { data } = useApp();
  const destination = href ?? (data.session ? "/feed" : "/");
  return (
    <Link
      href={destination}
      className="brand"
      aria-label={
        destination === "/" ? "Aresa — trang giới thiệu" : "Aresa — về bảng tin"
      }
    >
      <span className="brand-mark">
        a<span />
      </span>
      <span>
        aresa<span className="brand-dot">.</span>
      </span>
    </Link>
  );
}
export function Shell({
  screen,
  children,
}: {
  screen: Screen;
  children: ReactNode;
}) {
  const { data, ready, run } = useApp();
  const path = usePathname();
  const router = useRouter();
  const [accountOpen, setAccountOpen] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [help, setHelp] = useState(false);
  const [search, setSearch] = useState("");
  const accountRef = useRef<HTMLDivElement>(null);
  const trigger = useRef<HTMLButtonElement>(null);
  const role = data.session?.role;
  const guest = !data.session;
  useEffect(() => {
    setAccountOpen(false);
    setMobileOpen(false);
  }, [path]);
  useEffect(() => {
    if (!accountOpen) return;
    const onPointer = (e: PointerEvent) => {
      if (!accountRef.current?.contains(e.target as Node))
        setAccountOpen(false);
    };
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        setAccountOpen(false);
        trigger.current?.focus();
      }
    };
    document.addEventListener("pointerdown", onPointer);
    document.addEventListener("keydown", onKey);
    return () => {
      document.removeEventListener("pointerdown", onPointer);
      document.removeEventListener("keydown", onKey);
    };
  }, [accountOpen]);
  useEffect(() => {
    if (!ready) return;
    if (!data.session && !canVisitAsGuest(screen.path))
      router.replace(
        landingHref(window.location.pathname + window.location.search),
      );
    else if (data.session && screen.area === "public")
      router.replace(signedInHome(data.session.role));
  }, [ready, data.session, screen.path, screen.area, router]);
  if (!ready) return <Skeleton />;
  if (guest && !canVisitAsGuest(screen.path)) return <Skeleton />;
  if (data.session && screen.area === "public") return <Skeleton />;
  if (screen.area === "auth" || screen.area === "public")
    return <>{children}</>;
  const allowed = screen.area === "member" || screen.area === role;
  const businessNav =
    screen.area === "admin"
      ? [
          { href: "/admin", label: "Tổng quan", icon: LayoutDashboard },
          { href: "/admin/accounts", label: "Tài khoản", icon: Users },
          {
            href: "/admin/reports",
            label: "Báo cáo vi phạm",
            icon: ShieldCheck,
          },
          {
            href: "/admin/requests",
            label: "Yêu cầu doanh nghiệp",
            icon: Building2,
          },
        ]
      : [
          { href: "/company/jobs", label: "Tin tuyển dụng", icon: Briefcase },
          { href: "/company/candidates", label: "Ứng viên", icon: Users },
          { href: "/company/inbox", label: "Hộp thư", icon: MessageSquare },
          {
            href: "/company/settings",
            label: "Thông tin trang",
            icon: Building2,
          },
          { href: "/company/team", label: "Quản trị viên", icon: Users },
          {
            href: "/company/verification",
            label: "Xác minh trang",
            icon: ShieldCheck,
          },
          {
            href: "/company/chatbot",
            label: "Trợ lý doanh nghiệp",
            icon: Sparkles,
          },
        ];
  const isWork = screen.area === "company" || screen.area === "admin";
  const logout = async () => {
    if (await run(service.logout())) router.push("/");
  };
  return (
    <>
      <a className="skip-link" href="#main-content">
        Chuyển đến nội dung chính
      </a>
      <header className="topbar">
        <div className="topbar-inner">
          <Brand />
          <form
            className="header-search"
            onSubmit={(e) => {
              e.preventDefault();
              router.push(`/jobs?q=${encodeURIComponent(search)}`);
            }}
          >
            <Search size={18} />
            <input
              aria-label="Tìm công việc, kỹ năng"
              placeholder="Tìm kiếm trên Aresa"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </form>
          <nav className="top-nav" aria-label="Điều hướng chính">
            {memberNav.map(({ href, label, icon: Icon }) => (
              <Link
                key={href}
                href={href}
                className={
                  path === href ||
                  (href !== "/feed" && path.startsWith(href + "/"))
                    ? "active"
                    : ""
                }
              >
                <span className="nav-icon">
                  <Icon size={21} strokeWidth={1.7} />
                  {href === "/notifications" &&
                    data.notifications.some((n) => !n.read) && <i />}
                </span>
                <span>{label}</span>
              </Link>
            ))}
          </nav>
          {data.session ? (
            <div ref={accountRef} className="account-container">
              <button
                ref={trigger}
                className={`account-trigger ${accountOpen ? "selected" : ""}`}
                aria-label="Mở menu tài khoản"
                aria-expanded={accountOpen}
                aria-controls="account-menu"
                onClick={() => setAccountOpen(!accountOpen)}
              >
                <Avatar name={data.session.name} size="sm" />
                <ChevronDown size={15} />
              </button>
              {accountOpen && (
                <div className="account-menu" id="account-menu">
                  <div className="account-summary">
                    <Avatar name={data.session.name} />
                    <div>
                      <strong>{data.session.name}</strong>
                      <p>
                        {role === "admin"
                          ? "Quản trị hệ thống Aresa"
                          : role === "company"
                            ? "Quản trị Lumi Technology"
                            : data.profile.headline}
                      </p>
                    </div>
                  </div>
                  <ButtonLink
                    href="/profile"
                    variant="secondary"
                    className="full"
                  >
                    Xem hồ sơ
                  </ButtonLink>
                  {!data.settings.verified && (
                    <Link className="verify-link" href="/verify-email">
                      <ShieldCheck size={15} /> Xác minh email{" "}
                      <ChevronRight size={14} />
                    </Link>
                  )}
                  <div className="menu-divider" />
                  <span className="menu-label">TÀI KHOẢN</span>
                  <Link href="/settings">
                    <Settings size={17} /> Cài đặt và quyền riêng tư
                  </Link>
                  <button
                    onClick={() => {
                      setAccountOpen(false);
                      setHelp(true);
                    }}
                  >
                    <CircleHelp size={17} /> Trợ giúp
                  </button>
                  <Link href="/settings?tab=Quyền%20riêng%20tư">
                    <Globe size={17} /> Tiếng Việt
                  </Link>
                  <div className="menu-divider" />
                  <span className="menu-label">QUẢN LÝ</span>
                  <Link href="/profile?tab=activity">
                    <FileText size={17} /> Bài đăng và hoạt động
                  </Link>
                  <Link href="/cv">
                    <FileText size={17} /> CV của tôi
                  </Link>
                  <Link href="/applications">
                    <Briefcase size={17} /> Hồ sơ đã ứng tuyển
                  </Link>
                  {role === "company" && (
                    <Link href="/company/jobs">
                      <Building2 size={17} /> Quản lý doanh nghiệp
                    </Link>
                  )}
                  {role === "admin" && (
                    <Link href="/admin">
                      <ShieldCheck size={17} /> Trang quản trị hệ thống
                    </Link>
                  )}
                  <div className="menu-divider" />
                  <button onClick={logout}>
                    <LogOut size={17} /> Đăng xuất
                  </button>
                </div>
              )}
            </div>
          ) : null}
          <button
            className="mobile-menu-btn icon-btn"
            aria-label="Mở điều hướng"
            onClick={() => setMobileOpen(!mobileOpen)}
          >
            {mobileOpen ? <X size={22} /> : <Menu size={22} />}
          </button>
        </div>
      </header>
      <div
        className={`app-grid ${isWork ? "workspace-grid" : ""} ${screen.feature === "jobs" ? "jobs-grid" : ""}`}
      >
        <aside
          className={`sidebar ${mobileOpen ? "mobile-open" : ""}`}
          aria-label="Điều hướng khu vực"
        >
          {isWork ? (
            <>
              <div className="workspace-identity">
                <Avatar
                  name={screen.area === "admin" ? "A" : data.company.name}
                  square
                />
                <div>
                  <strong>
                    {screen.area === "admin"
                      ? "Aresa Admin"
                      : data.company.name}
                  </strong>
                  <span>
                    {screen.area === "admin"
                      ? "Quản trị hệ thống"
                      : "Không gian doanh nghiệp"}
                  </span>
                </div>
              </div>
              <nav className="side-nav">
                {businessNav.map(({ href, label, icon: Icon }) => (
                  <Link
                    key={href}
                    href={href}
                    className={
                      path === href ||
                      (href !== "/admin" && path.startsWith(href + "/"))
                        ? "active"
                        : ""
                    }
                  >
                    <Icon size={19} />
                    {label}
                  </Link>
                ))}
              </nav>
              <Link className="workspace-return" href="/feed">
                <ArrowUpRight size={17} /> Trở về bảng tin
              </Link>
            </>
          ) : (
            <>
              <div className="sidebar-profile">
                <div className="profile-banner" />
                <Avatar name={data.profile.name} size="lg" />
                <Link href="/profile">
                  <strong>{data.profile.name}</strong>
                </Link>
                <p>{data.profile.headline}</p>
                <span className="small muted">{data.profile.location}</span>
                <div className="sidebar-profile-bottom">
                  <span>Hồ sơ của bạn</span>
                  <Link href="/profile/edit">
                    Chỉnh sửa <ArrowUpRight size={13} />
                  </Link>
                </div>
              </div>
              <nav className="side-nav">
                {memberNav.slice(0, 3).map(({ href, label, icon: Icon }) => (
                  <Link
                    key={href}
                    href={href}
                    className={path === href ? "active" : ""}
                  >
                    <Icon size={19} />
                    {label}
                  </Link>
                ))}
                {memberNav.slice(3).map(({ href, label, icon: Icon }) => (
                  <Link
                    key={href}
                    href={href}
                    className={`mobile-nav-link ${path === href ? "active" : ""}`}
                  >
                    <Icon size={19} />
                    {label}
                  </Link>
                ))}
                <div className="nav-separator" />
                <Link className={path === "/cv" ? "active" : ""} href="/cv">
                  <FileText size={19} /> CV của tôi
                </Link>
                <Link
                  className={path === "/applications" ? "active" : ""}
                  href="/applications"
                >
                  <Briefcase size={19} /> Đã ứng tuyển
                </Link>
                <Link
                  className={path === "/jobs/saved" ? "active" : ""}
                  href="/jobs/saved"
                >
                  <Bookmark size={19} /> Việc làm đã lưu
                </Link>
                <Link
                  className={path === "/saved-posts" ? "active" : ""}
                  href="/saved-posts"
                >
                  <Bookmark size={19} /> Bài viết đã lưu
                </Link>
              </nav>
              {role === "company" && (
                <Link className="workspace-return" href="/company/jobs">
                  <Building2 size={18} /> Quản lý doanh nghiệp{" "}
                  <ArrowUpRight size={15} />
                </Link>
              )}
              {role === "admin" && (
                <Link className="workspace-return" href="/admin">
                  <ShieldCheck size={18} /> Quản trị hệ thống{" "}
                  <ArrowUpRight size={15} />
                </Link>
              )}
            </>
          )}
          <div className="sidebar-foot">
            <span>Aresa © 2026</span>
            <span className="preview-label">Bản trải nghiệm</span>
          </div>
        </aside>
        <main id="main-content" className="main-content">
          {allowed ? (
            children
          ) : (
            <div className="card access-denied">
              <ShieldCheck size={40} />
              <h1>Khu vực cần quyền truy cập</h1>
              <p>
                Đăng nhập bằng tài khoản{" "}
                {screen.area === "admin"
                  ? "quản trị hệ thống"
                  : "quản trị doanh nghiệp"}{" "}
                để tiếp tục.
              </p>
              <ButtonLink href="/login">Chọn tài khoản trải nghiệm</ButtonLink>
            </div>
          )}
        </main>
      </div>
      {help && (
        <Modal title="Bạn cần trợ giúp?" onClose={() => setHelp(false)}>
          <div className="stack">
            <p>
              Bắt đầu bằng việc hoàn thiện hồ sơ, tải CV rồi khám phá việc làm
              phù hợp.
            </p>
            <details>
              <summary>Cách ứng tuyển công việc</summary>
              <p>
                Mở Việc làm → chọn một công việc → Ứng tuyển. Chọn CV, trả lời
                câu hỏi và kiểm tra trước khi gửi.
              </p>
            </details>
            <details>
              <summary>Dữ liệu của bản trải nghiệm</summary>
              <p>
                Các thay đổi được lưu trên trình duyệt này. Bạn có thể đặt lại
                dữ liệu trong Cài đặt. Email, tin nhắn và hồ sơ chưa được gửi ra
                bên ngoài.
              </p>
            </details>
            <Button onClick={() => setHelp(false)}>Đã hiểu</Button>
          </div>
        </Modal>
      )}
    </>
  );
}
