"use client";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import {
  useEffect,
  useState,
  type FormEvent,
  type InputHTMLAttributes,
  type ReactNode,
} from "react";
import {
  ArrowRight,
  BriefcaseBusiness,
  Building2,
  CircleAlert,
  Eye,
  EyeOff,
  FileText,
  LockKeyhole,
  LogOut,
  Mail,
  MapPin,
  ShieldCheck,
  UserRound,
  Users,
  type LucideIcon,
} from "lucide-react";
import { Brand } from "@/components/shell";
import { Button, Field } from "@/components/ui";
import { useApp } from "@/components/provider";
import { service } from "@/services/aresa-service";
import { apiMode, envoyUrl } from "@/services/backend-api";
import { GoogleSignIn } from "@/components/google-sign-in";
import { safeReturnTo, signedInDestination, withReturnTo } from "@/lib/access";
import "./auth-bluebird.css";

function AuthInput({
  icon: Icon,
  trailing,
  label,
  type,
  ...props
}: InputHTMLAttributes<HTMLInputElement> & {
  label: string;
  hint?: string;
  icon: LucideIcon;
  trailing?: ReactNode;
}) {
  const [visible, setVisible] = useState(false);
  const passwordField = type === "password";
  const passwordName =
    label === "Nhập lại mật khẩu" ? "mật khẩu xác nhận" : "mật khẩu";
  return (
    <div
      className={`bluebird-field ${passwordField ? "bluebird-password" : ""}`}
    >
      <Field
        {...props}
        label={label}
        aria-label={label}
        type={passwordField && visible ? "text" : type}
      />
      <Icon className="bluebird-field-icon" size={20} aria-hidden="true" />
      {trailing && <div className="bluebird-forgot">{trailing}</div>}
      {passwordField && (
        <button
          type="button"
          className="bluebird-password-toggle"
          aria-label={`${visible ? "Ẩn" : "Hiện"} ${passwordName}`}
          aria-pressed={visible}
          disabled={props.disabled}
          onClick={() => setVisible(!visible)}
        >
          {visible ? <EyeOff size={20} /> : <Eye size={20} />}
        </button>
      )}
    </div>
  );
}

export default function Auth({ mode = "login" }: { mode?: string }) {
  const { data, run, busy, toast } = useApp();
  const router = useRouter();
  const params = useSearchParams();
  const authError = params.get("auth_error");
  const googleRegistrationRequired = authError === "AUTH_GOOGLE_REGISTRATION_REQUIRED";
  const returnTo = safeReturnTo(params.get("next"));
  const companyReturnTo =
    returnTo !== null &&
    /^\/company(?:\/|$)/.test(
      new URL(returnTo, "https://aresa.local").pathname,
    );
  const [registrationRole, setRegistrationRole] = useState<
    "member" | "company"
  >(params.get("role") === "company" || companyReturnTo ? "company" : "member");
  const adminLogin = mode === "admin";
  const linkGmailMode = mode === "link-gmail";
  const signInError: Record<string, string> = {
    AUTH_SESSION_UNAVAILABLE: "Chưa thể xác minh phiên đăng nhập. Vui lòng thử lại sau.",
    AUTH_GOOGLE_UNCONFIGURED: "Đăng nhập Google chưa được cấu hình. Bạn có thể dùng tên tài khoản và mật khẩu.",
    AUTH_GMAIL_INVALID: "Vui lòng chọn tài khoản Google sử dụng địa chỉ @gmail.com hợp lệ để liên kết.",
    AUTH_GMAIL_ALREADY_LINKED: "Tài khoản Gmail này đã được liên kết với một tài khoản Aresa khác. Vui lòng chọn Gmail khác.",
    AUTH_ACCOUNT_DISABLED: adminLogin
      ? "Tài khoản đang bị khóa hoặc chưa được cấp quyền quản trị."
      : "Tài khoản đang bị hạn chế truy cập. Vui lòng liên hệ quản trị viên.",
  };
  const loginMode = mode === "login" || adminLogin;
  const companyAccount = !adminLogin && registrationRole === "company";
  const companyRegistration = mode === "register" && companyAccount;
  const entryMode = mode === "login" || mode === "register";
  const oidcEntry = false;
  const localKeycloak =
    process.env.NEXT_PUBLIC_IAM_LOGIN_PROVIDER === "keycloak";
  const authEntry = adminLogin ? "admin"
    : companyRegistration ? "company"
    : companyAccount && loginMode ? "company-login"
    : mode;
  const iamHref = localKeycloak
    ? "/api/auth/iam/google?entry=" + encodeURIComponent(authEntry)
    : "/api/auth/iam/google?entry=" +
      (companyRegistration ? "google-company-register" : mode === "register" ? "google-register" : "google");
  const forwarding = oidcEntry && localKeycloak && !authError;
  useEffect(() => {
    if (forwarding) window.location.replace(iamHref);
  }, [forwarding, iamHref]);
  const registrationReturnTo = companyAccount
    ? companyReturnTo
      ? returnTo
      : null
    : companyReturnTo
      ? null
      : returnTo;
  const authHref = (path: "/login" | "/register") => {
    const query = new URLSearchParams();
    if (registrationReturnTo) query.set("next", registrationReturnTo);
    if (companyAccount) query.set("role", "company");
    return query.size ? `${path}?${query.toString()}` : path;
  };
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [confirm, setConfirm] = useState("");
  const [name, setName] = useState("");
  const [companyName, setCompanyName] = useState("");
  const [code, setCode] = useState("");
  const [sent, setSent] = useState(false);
  const [accepted, setAccepted] = useState(false);
  const [location, setLocation] = useState(data.profile.location);
  const [headline, setHeadline] = useState(data.profile.headline);

  useEffect(() => {
    if (linkGmailMode && apiMode && data.session && !data.session.requiresGmailLink) {
      router.replace(signedInDestination(data.session.role, returnTo));
    }
  }, [linkGmailMode, data.session, router, returnTo]);

  if (forwarding) {
    return <p className="bluebird-sr-only" role="status">Đang mở biểu mẫu Aresa…</p>;
  }

  const titles: Record<string, [string, string]> = {
    admin: [
      "Đăng nhập quản trị",
      "Dành cho quản trị viên được cấp quyền của Aresa.",
    ],
    login: [
      "Chào mừng bạn trở lại",
      "Tiếp tục kết nối và tìm cơ hội dành cho bạn.",
    ],
    register: ["Bắt đầu hành trình mới", "Một hồ sơ, nhiều kết nối và cơ hội."],
    "link-gmail": [
      "Liên kết tài khoản Gmail",
      "Hoàn tất liên kết với một tài khoản Gmail để bảo mật và mở khóa đầy đủ tính năng Aresa.",
    ],
    verify: [
      "Xác minh email",
      "Hoàn tất bước xác minh để hồ sơ đáng tin cậy hơn.",
    ],
    forgot: ["Quên mật khẩu?", "Nhập email để khôi phục tài khoản."],
    reset: ["Đặt lại mật khẩu", "Chọn mật khẩu mới có ít nhất 8 ký tự."],
    onboarding: [
      "Rất vui được gặp bạn",
      "Giới thiệu một chút về bản thân để bắt đầu.",
    ],
  };

  const linkGoogleUrl = envoyUrl(
    `/oauth2/authorization/keycloak?entry=link-google${
      returnTo ? `&next=${encodeURIComponent(returnTo)}` : ""
    }`,
  );

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (loginMode) {
      if (
        await run(
          service.login(email, password, adminLogin ? "admin" : undefined),
        )
      ) {
        const session = service.read().session;
        if (apiMode && session?.requiresGmailLink) {
          router.push(withReturnTo("/link-gmail", returnTo));
        } else {
          router.push(signedInDestination(session?.role ?? "member", returnTo));
        }
      }
    } else if (mode === "register") {
      if (password !== confirm) {
        toast("Mật khẩu xác nhận chưa khớp.", true);
        return;
      }
      if (
        await run(
          service.register(name.trim(), email.trim(), password, {
            role: registrationRole,
            companyName: companyName.trim(),
          }),
          companyRegistration
            ? "Đã tạo tài khoản doanh nghiệp"
            : "Đã tạo tài khoản",
        )
      ) {
        const session = service.read().session;
        const postLinkDestination = companyRegistration
          ? apiMode
            ? `/company/settings?name=${encodeURIComponent(companyName.trim())}`
            : "/company/verification"
          : apiMode
            ? signedInDestination(session?.role ?? "member", registrationReturnTo)
            : withReturnTo("/verify-email", registrationReturnTo);
        if (apiMode && session?.requiresGmailLink) {
          router.push(withReturnTo("/link-gmail", postLinkDestination));
        } else {
          router.push(postLinkDestination);
        }
      }
    } else if (mode === "verify") {
      if (apiMode) {
        toast("Xác minh email chưa có API trong ba service này.", true);
        return;
      }
      if (code !== "123456") {
        toast("Mã xác minh không hợp lệ.", true);
        return;
      }
      if (
        await run(
          service.update((d) => {
            d.settings.verified = true;
          }),
          "Đã cập nhật trạng thái xác minh",
        )
      )
        router.push(withReturnTo("/onboarding", returnTo));
    } else if (mode === "forgot") setSent(true);
    else if (mode === "reset") {
      if (password !== confirm) {
        toast("Mật khẩu xác nhận chưa khớp.", true);
        return;
      }
      setSent(true);
    } else if (
      await run(service.saveProfile({ headline, location }), "Đã lưu thông tin")
    )
      router.push(
        signedInDestination(service.read().session?.role ?? "member", returnTo),
      );
  };

  return (
    <div className="bluebird-auth">
      <aside className="bluebird-visual">
        <img
          src="/images/bluebird-auth-visual.jpg"
          alt=""
          width={1024}
          height={1408}
          fetchPriority="high"
        />
        <div className="bluebird-visual-content">
          <Brand href="/" />
          <div className="bluebird-story" key={registrationRole}>
            <h2>
              {adminLogin
                ? "Không gian quản trị Aresa."
                : linkGmailMode
                  ? "Bảo vệ và xác thực danh tính tài khoản."
                  : companyAccount
                    ? "Nền tảng kết nối cho doanh nghiệp hiện đại."
                    : "Làm việc thông minh hơn, mỗi ngày."}
            </h2>
            <p>
              {adminLogin
                ? "Quản lý hệ thống và xét duyệt doanh nghiệp trong một không gian riêng dành cho quản trị viên."
                : linkGmailMode
                  ? "Liên kết một tài khoản Gmail cố định giúp khôi phục truy cập an toàn và đồng bộ đăng nhập một chạm."
                  : companyAccount
                    ? "Xây dựng thương hiệu, đăng tin tuyển dụng và tìm những người phù hợp để cùng phát triển."
                    : "Tìm công việc bạn yêu thích, kết nối với những người cùng chí hướng và phát triển sự nghiệp cùng Aresa."}
            </p>
            <div className="bluebird-feature-glass">
              <div className="bluebird-feature-icons" aria-hidden="true">
                <span>
                  <FileText size={18} />
                </span>
                <span>
                  <Users size={18} />
                </span>
                <span>
                  <BriefcaseBusiness size={18} />
                </span>
              </div>
              <div>
                <strong>
                  {adminLogin
                    ? "Quản lý tập trung."
                    : linkGmailMode
                      ? "Liên kết Gmail 1-1."
                      : companyAccount
                        ? "Đội ngũ tốt. Cơ hội mới."
                        : "Một hồ sơ. Nhiều cơ hội."}
                </strong>
                <span>
                  {adminLogin
                    ? "Truy cập theo quyền được cấp"
                    : linkGmailMode
                      ? "Bắt buộc cho tài khoản mật khẩu"
                      : companyAccount
                        ? "Kết nối doanh nghiệp với ứng viên"
                        : "Kết nối để đi xa hơn"}
                </span>
              </div>
            </div>
          </div>
          <div className="bluebird-visual-footer">
            <span>
              <Users size={17} aria-hidden="true" /> Cộng đồng nghề nghiệp
            </span>
            <span>
              <BriefcaseBusiness size={17} aria-hidden="true" /> Cơ hội dành cho
              bạn
            </span>
          </div>
        </div>
      </aside>
      <main className="bluebird-form-panel">
        <div
          className={`auth-form bluebird-form ${mode === "register" ? "bluebird-register" : ""}`}
        >
          <div className="bluebird-mobile-brand">
            <Brand href="/" />
          </div>
          {entryMode && !oidcEntry && (
            <>
              <fieldset className="bluebird-role-choice" disabled={busy}>
                <legend className="bluebird-sr-only">Loại tài khoản</legend>
                {[
                  {
                    value: "member" as const,
                    label: "Cá nhân",
                    accessibleLabel: "Ứng viên",
                    Icon: UserRound,
                  },
                  {
                    value: "company" as const,
                    label: "Doanh nghiệp",
                    accessibleLabel: "Doanh nghiệp",
                    Icon: Building2,
                  },
                ].map(({ value, label, accessibleLabel, Icon }) => (
                  <label
                    key={value}
                    className={`bluebird-role ${registrationRole === value ? "is-selected" : ""}`}
                  >
                    <input
                      type="radio"
                      name="registration-role"
                      value={value}
                      aria-label={accessibleLabel}
                      checked={registrationRole === value}
                      onChange={() => setRegistrationRole(value)}
                    />
                    <span className="bluebird-role-icon">
                      <Icon size={21} aria-hidden="true" />
                    </span>
                    <strong>{label}</strong>
                  </label>
                ))}
              </fieldset>
              <nav
                className="bluebird-mode-tabs"
                aria-label="Đăng nhập hoặc đăng ký"
              >
                <Link
                  href={authHref("/login")}
                  aria-current={mode === "login" ? "page" : undefined}
                >
                  Đăng nhập
                </Link>
                <Link
                  href={authHref("/register")}
                  aria-current={mode === "register" ? "page" : undefined}
                >
                  Đăng ký
                </Link>
              </nav>
            </>
          )}
          <h1
            className={
              entryMode && !oidcEntry ? "bluebird-sr-only" : "bluebird-heading"
            }
          >
            {companyRegistration ? "Đăng ký doanh nghiệp" : titles[mode]?.[0]}
          </h1>
          {(!entryMode || returnTo || oidcEntry) && (
            <p className="bluebird-intro">
              {googleRegistrationRequired
                ? "Tài khoản Google này chưa đăng ký Aresa. Vui lòng đăng ký trước khi đăng nhập."
                : oidcEntry
                ? localKeycloak
                  ? authError
                    ? Object.hasOwn(signInError, authError)
                      ? signInError[authError]
                      : "Không thể đăng nhập. Vui lòng kiểm tra tài khoản và thử lại."
                    : "Đang mở biểu mẫu Aresa…"
                  : "Sử dụng tài khoản Google để tiếp tục vào Aresa."
                : mode === "login" && returnTo
                  ? "Đăng nhập để tiếp tục, bạn sẽ trở lại trang đang xem."
                  : titles[mode]?.[1]}
            </p>
          )}
          {authError && (
            <div className="notice-box" role="alert">
              {googleRegistrationRequired
                ? "Tài khoản Google này chưa đăng ký Aresa. Vui lòng đăng ký trước khi đăng nhập."
                : Object.hasOwn(signInError, authError)
                  ? signInError[authError]
                  : "Không thể đăng nhập. Vui lòng kiểm tra tài khoản và thử lại."}
            </div>
          )}
          {linkGmailMode ? (
            <div className="stack bluebird-fields">
              <div className="notice-box">
                <ShieldCheck size={18} aria-hidden="true" />{" "}
                <span>
                  Tài khoản <strong>{data.session?.name || data.session?.email || "Aresa"}</strong>{" "}
                  đăng ký bằng mật khẩu cần liên kết cố định với <strong>1 địa chỉ Gmail (@gmail.com)</strong>{" "}
                  trước khi sử dụng các tính năng của hệ thống.
                </span>
              </div>
              <button
                type="button"
                className="btn google-placeholder full"
                disabled={busy}
                onClick={() => window.location.assign(linkGoogleUrl)}
              >
                <span className="google-letter" aria-hidden="true">
                  G
                </span>{" "}
                Liên kết với tài khoản Gmail
              </button>
              <Button
                type="button"
                variant="secondary"
                className="full"
                disabled={busy}
                onClick={async () => {
                  if (await run(service.logout())) router.push("/login");
                }}
              >
                <LogOut size={16} aria-hidden="true" /> Đăng xuất / Dùng tài khoản khác
              </Button>
            </div>
          ) : oidcEntry ? (
            <div className="stack bluebird-service-note">
              {googleRegistrationRequired && (
                <a className="btn btn-secondary full" href="/register">Đăng ký tài khoản</a>
              )}
              <a className="btn btn-primary full" href={iamHref}>
                {localKeycloak
                  ? mode === "register" ? "Đăng ký" : "Đăng nhập"
                  : "Tiếp tục với Google"}
                <ArrowRight size={17} aria-hidden="true" />
              </a>
            </div>
          ) : sent ? (
            <div className="stack bluebird-service-note" role="status">
              <CircleAlert size={36} aria-hidden="true" />
              <h2>Dịch vụ mật khẩu chưa sẵn sàng</h2>
              <p>
                Chưa kết nối dịch vụ khôi phục mật khẩu. Chưa có email nào được
                gửi và mật khẩu hiện tại chưa thay đổi.
              </p>
              <Link
                className="btn btn-primary"
                href={mode === "forgot" ? "/reset-password" : "/login"}
              >
                {mode === "forgot" ? "Đặt lại mật khẩu" : "Về đăng nhập"}
                <ArrowRight size={16} />
              </Link>
            </div>
          ) : (
            <form onSubmit={submit} className="bluebird-fields">
              {mode === "register" && (
                <>
                  {companyRegistration && (
                    <AuthInput
                      icon={Building2}
                      label="Tên doanh nghiệp"
                      autoComplete="organization"
                      value={companyName}
                      onChange={(e) => setCompanyName(e.target.value)}
                      placeholder="Công ty của bạn"
                      required
                      maxLength={120}
                      disabled={busy}
                    />
                  )}
                  <AuthInput
                    icon={UserRound}
                    label="Họ và tên"
                    autoComplete="name"
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                    placeholder="Nguyễn Văn A"
                    required
                    maxLength={80}
                    disabled={busy}
                  />
                </>
              )}
              {(loginMode || ["register", "forgot"].includes(mode)) && (
                <AuthInput
                  icon={companyAccount ? Building2 : Mail}
                  label={
                    adminLogin
                      ? "Email quản trị"
                      : mode === "register"
                        ? companyAccount
                          ? "Tên đăng nhập hoặc Email công việc"
                          : "Tên đăng nhập hoặc Email"
                        : mode === "login"
                          ? "Email hoặc tên đăng nhập"
                          : "Email"
                  }
                  type={mode === "forgot" ? "email" : "text"}
                  autoComplete="username"
                  placeholder={
                    adminLogin
                      ? "admin@aresa.vn"
                      : companyAccount
                        ? "Congty hoặc ten@congty.vn"
                        : "tendangnhap hoặc ban@email.com"
                  }
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  required
                  minLength={3}
                  maxLength={254}
                  disabled={busy}
                />
              )}
              {(loginMode || ["register", "reset"].includes(mode)) && (
                <AuthInput
                  icon={LockKeyhole}
                  label="Mật khẩu"
                  type="password"
                  autoComplete={loginMode ? "current-password" : "new-password"}
                  placeholder={
                    loginMode ? "Nhập mật khẩu" : "Tối thiểu 8 ký tự"
                  }
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                  minLength={8}
                  maxLength={1024}
                  disabled={busy}
                  trailing={
                    mode === "login" ? (
                      <Link href="/forgot-password">Quên mật khẩu?</Link>
                    ) : undefined
                  }
                />
              )}
              {["register", "reset"].includes(mode) && (
                <AuthInput
                  icon={LockKeyhole}
                  label="Xác nhận mật khẩu"
                  type="password"
                  autoComplete="new-password"
                  placeholder="Nhập lại mật khẩu"
                  value={confirm}
                  onChange={(e) => setConfirm(e.target.value)}
                  required
                  minLength={8}
                  maxLength={1024}
                  disabled={busy}
                />
              )}
              {mode === "verify" && (
                <>
                  <div className="notice-box">
                    Dịch vụ gửi mã xác minh email chưa được kết nối.
                  </div>
                  <AuthInput
                    icon={Mail}
                    label="Mã xác minh"
                    inputMode="numeric"
                    autoComplete="one-time-code"
                    pattern="[0-9]{6}"
                    value={code}
                    onChange={(e) => setCode(e.target.value)}
                    maxLength={6}
                    required
                    disabled={busy}
                  />
                </>
              )}
              {mode === "onboarding" && (
                <>
                  <AuthInput
                    icon={BriefcaseBusiness}
                    label="Chức danh hoặc chuyên môn"
                    value={headline}
                    onChange={(e) => setHeadline(e.target.value)}
                    required
                    disabled={busy}
                  />
                  <AuthInput
                    icon={MapPin}
                    label="Nơi sinh sống"
                    value={location}
                    onChange={(e) => setLocation(e.target.value)}
                    required
                    disabled={busy}
                  />
                  <div className="notice-box">
                    Bạn có thể bổ sung kinh nghiệm và CV bất cứ lúc nào trong hồ
                    sơ.
                  </div>
                </>
              )}
              {mode === "register" && (
                <p className="bluebird-verification-note">
                  {companyRegistration
                    ? "Sau khi tạo tài khoản, bạn sẽ liên kết với 1 tài khoản Gmail và hoàn thiện hồ sơ xác minh doanh nghiệp."
                    : "Sau khi đăng ký bằng mật khẩu, bạn cần liên kết với một tài khoản @gmail.com cố định để xác thực."}
                </p>
              )}
              {mode === "register" && (
                <label className="bluebird-consent">
                  <input
                    type="checkbox"
                    required
                    checked={accepted}
                    disabled={busy}
                    onChange={(e) => setAccepted(e.target.checked)}
                  />
                  <span>
                    Tôi đồng ý tạo tài khoản và sử dụng thông tin đã cung cấp
                    cho hồ sơ Aresa.
                  </span>
                </label>
              )}
              <Button
                type="submit"
                className="full bluebird-submit"
                disabled={busy}
              >
                {busy
                  ? "Đang xử lý…"
                  : loginMode
                    ? "Đăng nhập"
                    : mode === "register"
                      ? companyRegistration
                        ? "Tạo tài khoản doanh nghiệp"
                        : "Tạo tài khoản"
                      : mode === "verify"
                        ? "Xác minh email"
                        : mode === "forgot"
                          ? "Tiếp tục"
                          : mode === "reset"
                            ? "Lưu mật khẩu"
                            : "Bắt đầu khám phá"}
                <ArrowRight size={18} aria-hidden="true" />
              </Button>
            </form>
          )}
          {entryMode && (apiMode || !companyAccount) && (
            <GoogleSignIn
              disabled={busy}
              returnTo={
                companyRegistration && companyName.trim()
                  ? `/company/settings?name=${encodeURIComponent(companyName.trim())}`
                  : registrationReturnTo
              }
              mode={mode}
              companyAccount={companyAccount}
            />
          )}
          {!oidcEntry && !linkGmailMode && (
            <div className="bluebird-switch">
              {mode === "login" ? (
                <>
                  {companyAccount
                    ? "Doanh nghiệp chưa có tài khoản?"
                    : "Chưa có tài khoản?"}{" "}
                  <Link href={authHref("/register")}>Đăng ký ngay</Link>
                </>
              ) : mode === "register" ? (
                <>
                  Đã có tài khoản?{" "}
                  <Link href={authHref("/login")}>Đăng nhập</Link>
                </>
              ) : adminLogin ? (
                <Link href="/">Về trang giới thiệu</Link>
              ) : (
                <Link href={authHref("/login")}>Quay lại đăng nhập</Link>
              )}
            </div>
          )}
          {entryMode && (
            <Link className="bluebird-explore" href="/">
              Khám phá Aresa trước <ArrowRight size={15} aria-hidden="true" />
            </Link>
          )}
        </div>
      </main>
    </div>
  );
}
