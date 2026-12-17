"use client";
import Link from "next/link";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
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
import { apiMode } from "@/services/backend-api";
import { messagingApi, messagingReadEvent } from "@/services/messaging-api";
import { inboxChangedEvent, notificationsApi } from "@/services/interview-api";
import { isOrgId, orgApi, type OrgCompany } from "@/services/org-api";
import { companyLogoUrl } from "@/lib/company-logo";
import { noticeBelongsToSession } from "@/lib/interview-invitation";
import {
  canAccessScreen,
  canVisitAsGuest,
  isPublicFeedPost,
  landingHref,
  signedInHome,
  withReturnTo,
} from "@/lib/access";
import type { Screen } from "@/lib/routes";
import { MemberNavigation } from "./member-navigation";
import {
  companyScreenNeedsApproval,
  isCompanyApproved,
} from "@/lib/company-verification";
import {
  CompanyVerificationBadge,
  CompanyVerificationBanner,
  CompanyVerificationGate,
} from "@/features/company-verification";
import "./workspace-shell.css";
import "./admin-workspace.css";
import "./workspace-ui.css";

const memberNav = [
  { href: "/feed", label: "Bảng tin", icon: Home },
  { href: "/network", label: "Mạng lưới", icon: Users },
  { href: "/jobs", label: "Việc làm", icon: Briefcase },
  { href: "/messages", label: "Tin nhắn", icon: MessageSquare },
  { href: "/notifications", label: "Thông báo", icon: Bell },
];
export function Brand({ href }: { href?: string } = {}) {
  const { data } = useApp();
  const destination =
    href ?? (data.session ? signedInHome(data.session.role) : "/");
  return (
    <Link
      href={destination}
      className="brand"
      aria-label={
        destination === "/"
          ? "Aresa — trang giới thiệu"
          : destination === "/admin"
            ? "Aresa — về trang quản trị"
            : destination === "/company/jobs"
              ? "Aresa — về trang doanh nghiệp"
              : "Aresa — về bảng tin"
      }
    >
      <span className="brand-mark" aria-hidden="true">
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
  const requestedCompanyId = useSearchParams().get("companyId") || "";
  const [accountOpen, setAccountOpen] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [help, setHelp] = useState(false);
  const [search, setSearch] = useState("");
  const accountRef = useRef<HTMLDivElement>(null);
  const trigger = useRef<HTMLButtonElement>(null);
  const role = data.session?.role;
  const guest = !data.session;
  const inboxOwner = apiMode && ready && (role === "member" || role === "company") ? data.session?.email : undefined;
  const [unreadFor, setUnreadFor] = useState<{ owner: string; unread: boolean }>();
  useEffect(() => {
    if (!inboxOwner) return;
    let request: AbortController | undefined;
    function refresh() {
      if (!inboxOwner || document.hidden) return;
      request?.abort();
      const controller = new AbortController();
      request = controller;
      notificationsApi.unread(controller.signal)
        .then((unread) => {
          if (!controller.signal.aborted) setUnreadFor({ owner: inboxOwner, unread });
        })
        .catch(() => {
          if (!controller.signal.aborted) setUnreadFor(undefined);
        });
    }
    refresh();
    const timer = window.setInterval(refresh, 15000);
    window.addEventListener("focus", refresh);
    window.addEventListener(inboxChangedEvent, refresh);
    return () => {
      request?.abort();
      window.clearInterval(timer);
      window.removeEventListener("focus", refresh);
      window.removeEventListener(inboxChangedEvent, refresh);
    };
  }, [inboxOwner, path]);
  const hasUnread = apiMode
    ? !!inboxOwner && unreadFor?.owner === inboxOwner && unreadFor.unread
    : data.notifications.some((notice) => !notice.read && noticeBelongsToSession(notice, data.session));
  const [messageUnreadFor, setMessageUnreadFor] = useState<{ owner: string; count: number }>();
  useEffect(() => {
    if (!inboxOwner) return;
    let request: AbortController | undefined;
    function refresh() {
      if (!inboxOwner || document.hidden) return;
      request?.abort();
      const controller = new AbortController();
      request = controller;
      void messagingApi.inbox(controller.signal).then((threads) => {
        if (controller.signal.aborted) return;
        const count = threads.filter((thread) => (thread.unreadCount ?? 0) > 0).length;
        setMessageUnreadFor({ owner: inboxOwner, count });
      }).catch(() => {
        // Keep the last count while the inbox is temporarily unavailable.
      });
    }
    refresh();
    const timer = window.setInterval(refresh, 5000);
    window.addEventListener("focus", refresh);
    window.addEventListener(messagingReadEvent, refresh);
    return () => {
      request?.abort();
      window.clearInterval(timer);
      window.removeEventListener("focus", refresh);
      window.removeEventListener(messagingReadEvent, refresh);
    };
  }, [inboxOwner, path]);
  const unreadConversations = inboxOwner && messageUnreadFor?.owner === inboxOwner ? messageUnreadFor.count : 0;
  const companyEmail = ready && role === "company" ? data.session?.email : undefined;
  const companyLookupKey = JSON.stringify([companyEmail, requestedCompanyId, path]);
  const [workspace, setWorkspace] = useState<{
    key: string;
    company?: OrgCompany;
    failed?: boolean;
  }>();
  const [workspaceRetry, setWorkspaceRetry] = useState(0);
  const companyLookup = workspace?.key === companyLookupKey ? workspace : undefined;
  const workspaceCompany = companyLookup?.company;
  useEffect(() => {
    if (!apiMode || !companyEmail) return;
    let controller: AbortController | undefined;
    function refresh() {
      controller?.abort();
      const pending = new AbortController();
      controller = pending;
      const request = isOrgId(requestedCompanyId)
        ? orgApi.manage(requestedCompanyId, pending.signal).then((record) => record.company)
        : orgApi.managed(0, pending.signal).then((page) => page.items[0]?.company);
      request
        .then((company) => {
          if (!pending.signal.aborted) setWorkspace({ key: companyLookupKey, company });
        })
        .catch(() => {
          if (!pending.signal.aborted) setWorkspace({ key: companyLookupKey, failed: true });
        });
    }
    refresh();
    window.addEventListener("focus", refresh);
    return () => {
      controller?.abort();
      window.removeEventListener("focus", refresh);
    };
  }, [companyEmail, requestedCompanyId, companyLookupKey, workspaceRetry]);

  const companyName = (apiMode ? workspaceCompany?.name : data.company.name) || "Doanh nghiệp";
  const workspaceLogo = companyLogoUrl(workspaceCompany?.logoFileId);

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
    if (!data.session && screen.area === "admin")
      router.replace(
        withReturnTo(
          "/admin",
          window.location.pathname + window.location.search,
        ),
      );
    else if (!data.session && !canVisitAsGuest(screen.path))
      router.replace(
        landingHref(window.location.pathname + window.location.search),
      );
    else if (data.session && screen.area === "public")
      router.replace(signedInHome(data.session.role));
  }, [ready, data.session, screen.path, screen.area, router]);
  if (!ready) return <Skeleton />;
  if (guest && !canVisitAsGuest(screen.path)) return <Skeleton />;
  if (data.session && screen.area === "public") return <Skeleton />;
  if (
    (screen.area === "auth" && (!role || canAccessScreen(role, screen))) ||
    screen.area === "public"
  )
    return <>{children}</>;
  const allowed = role ? canAccessScreen(role, screen) : isPublicFeedPost(screen.path);
  const companyLocked =
    !apiMode &&
    role === "company" &&
    !isCompanyApproved(data) &&
    companyScreenNeedsApproval(screen);
  const restrictedCompanyScreen =
    apiMode && role === "company" && companyScreenNeedsApproval(screen);
  const businessNav =
    role === "admin"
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
          { href: "/company/posts", label: "Bài viết", icon: FileText },
          { href: "/company/candidates", label: "Ứng viên", icon: Users },
          { href: "/company/inbox", label: "Hộp thư", icon: MessageSquare },
          ...(apiMode ? [{ href: "/company/notifications", label: "Thông báo", icon: Bell }] : []),
          {
            href: "/company/settings",
            label: "Thông tin trang",
            icon: Building2,
          },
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
  const isAdmin = role === "admin";
  const isWork = role === "company" || isAdmin;
  const isWideMemberScreen =
    !isWork &&
    allowed &&
    (["messages", "notifications", "network-person"].includes(screen.feature) ||
      screen.path === "/profile" ||
      screen.path === "/profile/edit");
  const primaryNav = isWork ? businessNav.slice(0, role === "company" && apiMode ? 5 : 4) : memberNav;
  const logout = async () => {
    if (await run(service.logout()))
      router.push(role === "admin" ? "/admin" : "/");
  };
  return (
    <>
      <a className="skip-link" href="#main-content">
        Chuyển đến nội dung chính
      </a>
      <header
        className={`topbar ${isWork ? "workspace-topbar" : "member-topbar"}${isAdmin ? " admin-topbar" : ""}`}
      >
        <div className="topbar-inner">
          <Brand />
          {isWork ? (
            <div className="workspace-header-label">
              {isAdmin ? (
                <strong>Quản trị hệ thống</strong>
              ) : (
                <div className="workspace-company-title">
                  <strong>{companyName}</strong>
                </div>
              )}
              {role === "company" && !apiMode && (
                <CompanyVerificationBadge className="company-header-verification" />
              )}
            </div>
          ) : (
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
          )}
          {isAdmin ? null : isWork ? (
            <nav className="top-nav" aria-label="Điều hướng chính">
              {primaryNav.map(({ href, label, icon: Icon }) => (
                <Link
                  key={href}
                  href={href}
                  className={
                    path === href ||
                    (href !== "/feed" &&
                      href !== "/admin" &&
                      path.startsWith(href + "/"))
                      ? "active"
                      : ""
                  }
                  aria-current={
                    path === href ||
                    (href !== "/feed" &&
                      href !== "/admin" &&
                      path.startsWith(href + "/"))
                      ? "page"
                      : undefined
                  }
                >
                  <span className="nav-icon">
                    {Icon === Home ? (
                      <svg
                        width="21"
                        height="21"
                        viewBox="0 0 24 24"
                        fill="currentColor"
                        aria-hidden="true"
                      >
                        <path d="M12 2 2 10v2h2v10h6v-7h4v7h6V12h2v-2l-3-2.4V3h-3v2.2L12 2Z" />
                      </svg>
                    ) : (
                      <Icon size={21} strokeWidth={2.5} aria-hidden="true" />
                    )}
                    {href === "/company/inbox" && unreadConversations > 0 && <b className="message-unread-badge nav-message-unread" aria-label={unreadConversations + " cuộc hội thoại chưa đọc"}>{unreadConversations}</b>}
                    {href === "/company/notifications" && hasUnread && <i aria-label="Có thông báo chưa đọc" />}
                  </span>
                  <span>{label}</span>
                </Link>
              ))}
            </nav>
          ) : (
            <MemberNavigation
              items={memberNav}
              pathname={path}
              hasUnreadNotifications={hasUnread}
              unreadConversations={unreadConversations}
            />
          )}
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
                <Avatar
                  name={role === "company" ? companyName : data.session.name}
                  src={role === "company" ? workspaceLogo : undefined}
                  square={role === "company"}
                  size="sm"
                />
                {isAdmin && <span className="admin-account-label">Admin</span>}
                <ChevronDown size={15} />
              </button>
              {accountOpen && (
                <div className="account-menu" id="account-menu">
                  <div className="account-summary">
                    <Avatar
                      name={role === "company" ? companyName : data.session.name}
                      src={role === "company" ? workspaceLogo : undefined}
                      square={role === "company"}
                    />
                    <div>
                      <strong>{role === "company" ? companyName : data.session.name}</strong>
                      <p>
                        {role === "admin"
                          ? "Quản trị hệ thống Aresa"
                          : role === "company"
                            ? "Tài khoản quản trị doanh nghiệp"
                            : data.profile.headline}
                      </p>
                    </div>
                  </div>
                  {!data.settings.verified && (apiMode || !isWork) && (
                    <Link className="verify-link" href="/verify-email">
                      <ShieldCheck size={15} /> Xác minh email
                      <ChevronRight size={14} />
                    </Link>
                  )}
                  {isWork ? (
                    <>
                      <ButtonLink
                        href={signedInHome(role!)}
                        variant="secondary"
                        className="full"
                      >
                        {role === "admin"
                          ? "Trang quản trị hệ thống"
                          : "Quản lý tuyển dụng"}
                      </ButtonLink>
                      <div className="menu-divider" />
                      <span className="menu-label">
                        {role === "admin" ? "QUẢN TRỊ" : "DOANH NGHIỆP"}
                      </span>
                      {(role === "admin"
                        ? businessNav.slice(1)
                        : businessNav.filter((item) =>
                            [
                              "/company/posts",
                              "/company/settings",
                              "/company/verification",
                            ].includes(item.href),
                          )
                      ).map(({ href, label, icon: Icon }) => (
                        <Link key={href} href={href}>
                          <Icon size={17} />
                          {label}
                        </Link>
                      ))}
                      <button
                        onClick={() => {
                          setAccountOpen(false);
                          setHelp(true);
                        }}
                      >
                        <CircleHelp size={17} /> Trợ giúp
                      </button>
                    </>
                  ) : (
                    <>
                      <ButtonLink
                        href="/profile"
                        variant="secondary"
                        className="full"
                      >
                        Xem hồ sơ
                      </ButtonLink>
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
                    </>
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
            aria-expanded={mobileOpen}
            aria-controls="area-navigation"
            onClick={() => setMobileOpen(!mobileOpen)}
          >
            {mobileOpen ? <X size={22} /> : <Menu size={22} />}
          </button>
        </div>
      </header>
      <div
        className={`app-grid ${isWork ? "workspace-grid" : ""} ${isAdmin ? "admin-workspace" : ""} ${screen.path === "/feed" ? "feed-grid" : ""} ${screen.feature === "jobs" ? "jobs-grid" : ""} ${!isWork && allowed && screen.feature === "network" ? "network-grid" : ""} ${isWideMemberScreen ? "member-wide-grid" : ""}`}
      >
        <aside
          id="area-navigation"
          className={`sidebar ${mobileOpen ? "mobile-open" : ""}`}
          aria-label="Điều hướng khu vực"
        >
          {isWork ? (
            <>
              {!isAdmin && (
                <div className="workspace-identity">
                  <Avatar name={companyName} src={workspaceLogo} square />
                  <div>
                    <strong>{companyName}</strong>
                    {!apiMode && (
                      <CompanyVerificationBadge className="company-sidebar-verification" />
                    )}
                  </div>
                </div>
              )}
              {isAdmin && <p className="admin-nav-label">Điều hướng</p>}
              <nav
                className="side-nav"
                aria-label={
                  isAdmin ? "Điều hướng quản trị" : "Điều hướng doanh nghiệp"
                }
              >
                {businessNav.map(({ href, label, icon: Icon }) => {
                  const active =
                    path === href ||
                    (href !== "/admin" && path.startsWith(href + "/"));
                  return (
                    <Link
                      key={href}
                      href={href}
                      className={active ? "active" : ""}
                      aria-current={active ? "page" : undefined}
                    >
                      {isAdmin ? (
                        <span className="admin-nav-icon" aria-hidden="true">
                          <Icon size={16} />
                        </span>
                      ) : (
                        <Icon size={18} aria-hidden="true" />
                      )}
                      {label}
                    </Link>
                  );
                })}
              </nav>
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
            </>
          )}
          <div className="sidebar-foot">
            <span>Aresa © 2026</span>
          </div>
        </aside>
        <main id="main-content" className="main-content">
          {!apiMode &&
            role === "company" &&
            allowed &&
            !companyLocked &&
            !isCompanyApproved(data) &&
            screen.path !== "/company/verification" && (
              <CompanyVerificationBanner />
            )}
          {allowed ? (
            restrictedCompanyScreen && !workspaceCompany?.canRecruit ? (
              !companyLookup ? <Skeleton /> : (
                <div className="card access-denied">
                  <ShieldCheck size={40} />
                  <h1>{companyLookup.failed ? "Chưa kiểm tra được quyền doanh nghiệp" : "Cần xác minh doanh nghiệp"}</h1>
                  <p>
                    {companyLookup.failed
                      ? "Vui lòng thử lại hoặc mở thông tin để chọn trang doanh nghiệp."
                      : workspaceCompany?.status === "PENDING"
                        ? "Hồ sơ đang chờ quản trị viên xét duyệt."
                        : "Hoàn tất hồ sơ xác minh để mở quyền sử dụng các chức năng doanh nghiệp."}
                  </p>
                  <div className="row wrap">
                    <ButtonLink href={workspaceCompany
                      ? `/company/verification?companyId=${encodeURIComponent(workspaceCompany.companyId)}`
                      : "/company/settings"}>
                      {workspaceCompany ? "Xem hồ sơ xác minh" : "Thông tin doanh nghiệp"}
                    </ButtonLink>
                    {companyLookup.failed && <Button variant="secondary" onClick={() => {
                      setWorkspace(undefined);
                      setWorkspaceRetry((attempt) => attempt + 1);
                    }}>Thử lại</Button>}
                  </div>
                </div>
              )
            ) : companyLocked ? (
              <CompanyVerificationGate featureName={screen.title} />
            ) : (
              children
            )
          ) : (
            <div className="card access-denied">
              <ShieldCheck size={40} />
              <h1>Khu vực cần quyền truy cập</h1>
              <p>
                Đăng nhập bằng tài khoản{" "}
                {screen.area === "admin"
                  ? "quản trị hệ thống"
                  : screen.area === "company"
                    ? "quản trị doanh nghiệp"
                    : "ứng viên"}{" "}
                để tiếp tục.
              </p>
              <div className="row wrap">
                <ButtonLink href={signedInHome(role!)}>
                  Về khu vực của bạn
                </ButtonLink>
                <ButtonLink href="/login" variant="secondary">
                  Đăng nhập bằng tài khoản khác
                </ButtonLink>
              </div>
            </div>
          )}
        </main>
      </div>
      {help && (
        <Modal title="Bạn cần trợ giúp?" onClose={() => setHelp(false)}>
          <div className="stack">
            {isWork ? (
              <>
                <p>
                  {role === "admin"
                    ? "Quản lý tài khoản, xem xét báo cáo vi phạm và xét duyệt yêu cầu doanh nghiệp trong menu quản trị."
                    : "Đăng tin tuyển dụng, xem hồ sơ ứng viên và trao đổi qua hộp thư doanh nghiệp trong menu bên trái."}
                </p>
                <details>
                  <summary>
                    {role === "admin"
                      ? "Xử lý báo cáo và yêu cầu"
                      : "Quản lý tuyển dụng"}
                  </summary>
                  <p>
                    {role === "admin"
                      ? "Mở một báo cáo hoặc yêu cầu, xem nội dung và nhập lý do trước khi xác nhận quyết định."
                      : "Mở Tin tuyển dụng để tạo hoặc chỉnh sửa tin. Mở Ứng viên để xem hồ sơ và cập nhật trạng thái tuyển dụng."}
                  </p>
                </details>
              </>
            ) : (
              <>
                <p>
                  Bắt đầu bằng việc hoàn thiện hồ sơ, tải CV rồi khám phá việc
                  làm phù hợp.
                </p>
                <details>
                  <summary>Cách ứng tuyển công việc</summary>
                  <p>
                    Mở Việc làm → chọn một công việc → Ứng tuyển. Chọn CV, trả
                    lời câu hỏi và kiểm tra trước khi gửi.
                  </p>
                </details>
              </>
            )}
            <details>
              <summary>Trạng thái kết nối dịch vụ</summary>
              <p>
                {apiMode
                  ? "Trang web dùng kết nối ORG, REC và tìm kiếm. Dịch vụ tài khoản cần được cấu hình để đăng nhập. Gửi email, tin nhắn và tải tệp chưa có trong ba service này."
                  : "Thông tin hiện được lưu trên trình duyệt này. Chưa kết nối dịch vụ gửi email, đồng bộ tin nhắn và nhận hồ sơ trên máy chủ."}
              </p>
            </details>
            <Button onClick={() => setHelp(false)}>Đã hiểu</Button>
          </div>
        </Modal>
      )}
    </>
  );
}
