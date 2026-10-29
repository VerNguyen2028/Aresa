"use client";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useState, type FormEvent } from "react";
import { ArrowRight, Building2, CheckCircle2, UserRound } from "lucide-react";
import { Brand } from "@/components/shell";
import { Button, Field } from "@/components/ui";
import { AuthCareerScene } from "@/components/auth-career-scene";
import { useApp } from "@/components/provider";
import { service } from "@/services/aresa-service";
import { GoogleSignIn } from "@/components/google-sign-in";
import { safeReturnTo, signedInDestination, withReturnTo } from "@/lib/access";
import "./auth-registration.css";

export default function Auth({ mode = "login" }: { mode?: string }) {
  const { data, run, busy, toast } = useApp();
  const router = useRouter();
  const params = useSearchParams();
  const returnTo = safeReturnTo(params.get("next"));
  const companyReturnTo =
    returnTo !== null &&
    /^\/company(?:\/|$)/.test(
      new URL(returnTo, "https://aresa.local").pathname,
    );
  const [registrationRole, setRegistrationRole] = useState<
    "member" | "company"
  >(params.get("role") === "company" || companyReturnTo ? "company" : "member");
  const companyRegistration =
    mode === "register" && registrationRole === "company";
  const registrationReturnTo =
    mode === "register" && registrationRole === "member" && companyReturnTo
      ? null
      : returnTo;
  const authHref = (path: "/login" | "/register") => {
    const query = new URLSearchParams();
    if (registrationReturnTo) query.set("next", registrationReturnTo);
    const employerIntent =
      mode === "register"
        ? registrationRole === "company"
        : params.get("role") === "company" || companyReturnTo;
    if (employerIntent) query.set("role", "company");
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
  const titles: Record<string, [string, string]> = {
    login: [
      "Chào mừng bạn trở lại",
      "Tiếp tục kết nối và tìm cơ hội dành cho bạn.",
    ],
    register: ["Bắt đầu hành trình mới", "Một hồ sơ, nhiều kết nối và cơ hội."],
    verify: [
      "Xác minh email",
      "Hoàn tất bước xác minh để hồ sơ đáng tin cậy hơn.",
    ],
    forgot: [
      "Quên mật khẩu?",
      "Nhập email để xem trước luồng khôi phục tài khoản.",
    ],
    reset: ["Đặt lại mật khẩu", "Chọn mật khẩu mới có ít nhất 8 ký tự."],
    onboarding: [
      "Rất vui được gặp bạn",
      "Giới thiệu một chút về bản thân để bắt đầu.",
    ],
  };
  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (mode === "login") {
      if (await run(service.login(email, password))) {
        const role = service.read().session?.role;
        router.push(signedInDestination(role ?? "member", returnTo));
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
            : "Đã tạo hồ sơ trải nghiệm",
        )
      )
        router.push(
          companyRegistration
            ? "/company/verification"
            : withReturnTo("/verify-email", registrationReturnTo),
        );
    } else if (mode === "verify") {
      if (code !== "123456") {
        toast("Mã dùng thử là 123456.", true);
        return;
      }
      if (
        await run(
          service.update((d) => {
            d.settings.verified = true;
          }),
          "Đã xác minh trong bản trải nghiệm",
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
    <div className="auth-page">
      <aside className="auth-story">
        <Brand />
        <div className="auth-story-content">
          <span className="eyebrow">KẾT NỐI ĐỂ ĐI XA HƠN</span>
          <h1 className="space-top">
            {companyRegistration ? "Đội ngũ phù hợp." : "Cơ hội tốt hơn."}
            <br />
            <span>
              {companyRegistration ? "Bắt đầu từ Aresa." : "Bắt đầu từ bạn."}
            </span>
          </h1>
          <p>
            {companyRegistration
              ? "Xây dựng thương hiệu doanh nghiệp, chia sẻ câu chuyện đội ngũ và kết nối với ứng viên phù hợp."
              : "Một nơi để chia sẻ, gặp gỡ những người cùng chí hướng và tìm công việc bạn yêu thích."}
          </p>
          <AuthCareerScene />
        </div>
        <span className="auth-footer">Aresa © 2026 · Kết nối nghề nghiệp</span>
      </aside>
      <main className="auth-form-panel">
        <div
          className={`auth-form ${mode === "register" ? "auth-registration-form" : ""}`}
        >
          <Brand />
          <h1>
            {companyRegistration ? "Đăng ký doanh nghiệp" : titles[mode]?.[0]}
          </h1>
          <p>
            {companyRegistration
              ? "Tạo tài khoản để giới thiệu doanh nghiệp và tuyển dụng trên Aresa."
              : mode === "login" && returnTo
                ? "Đăng nhập để tiếp tục, bạn sẽ trở lại trang đang xem."
                : titles[mode]?.[1]}
          </p>
          {sent ? (
            <div className="stack">
              <CheckCircle2 size={40} className="success-color" />
              <h2>
                {mode === "forgot"
                  ? "Xem trước bước khôi phục"
                  : "Đã hoàn tất biểu mẫu mẫu"}
              </h2>
              <p className="muted">
                Bản frontend chưa gửi email hay thay đổi mật khẩu thật. Tài
                khoản trải nghiệm vẫn dùng mật khẩu Aresa123!.
              </p>
              <Link
                className="btn btn-primary"
                href={mode === "forgot" ? "/reset-password" : "/login"}
              >
                {mode === "forgot" ? "Tiếp tục xem trước" : "Về đăng nhập"}
                <ArrowRight size={16} />
              </Link>
            </div>
          ) : (
            <form onSubmit={submit}>
              {mode === "register" && (
                <>
                  <fieldset className="auth-role-choice" disabled={busy}>
                    <legend>Bạn muốn đăng ký với vai trò nào?</legend>
                    <div className="auth-role-options">
                      {[
                        {
                          value: "member" as const,
                          label: "Ứng viên",
                          description: "Tìm việc và kết nối",
                          Icon: UserRound,
                        },
                        {
                          value: "company" as const,
                          label: "Doanh nghiệp",
                          description: "Tuyển dụng nhân tài",
                          Icon: Building2,
                        },
                      ].map(({ value, label, description, Icon }) => (
                        <label
                          key={value}
                          className={`auth-role-option ${registrationRole === value ? "is-selected" : ""}`}
                        >
                          <input
                            type="radio"
                            name="registration-role"
                            value={value}
                            aria-label={label}
                            checked={registrationRole === value}
                            onChange={() => setRegistrationRole(value)}
                          />
                          <Icon size={24} aria-hidden="true" />
                          <strong>{label}</strong>
                          <span>{description}</span>
                        </label>
                      ))}
                    </div>
                  </fieldset>
                  {companyRegistration && (
                    <div className="auth-company-registration-note">
                      <Building2 size={20} aria-hidden="true" />
                      <p>
                        Sau khi đăng ký, hoàn thiện thông tin và gửi hồ sơ xác
                        minh doanh nghiệp. Các tính năng tuyển dụng sẽ mở khi
                        được quản trị viên duyệt.
                      </p>
                    </div>
                  )}
                  {companyRegistration && (
                    <Field
                      label="Tên doanh nghiệp"
                      autoComplete="organization"
                      value={companyName}
                      onChange={(e) => setCompanyName(e.target.value)}
                      placeholder="Nhập tên doanh nghiệp"
                      required
                      maxLength={120}
                      disabled={busy}
                    />
                  )}
                  <Field
                    label="Họ và tên"
                    autoComplete="name"
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                    hint={
                      companyRegistration
                        ? "Người đại diện hoặc người phụ trách tuyển dụng."
                        : undefined
                    }
                    required
                    maxLength={80}
                    disabled={busy}
                  />
                </>
              )}{" "}
              {["login", "register", "forgot"].includes(mode) && (
                <Field
                  label="Email"
                  type="email"
                  autoComplete="email"
                  placeholder="ban@example.com"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  required
                />
              )}
              {["login", "register", "reset"].includes(mode) && (
                <Field
                  label="Mật khẩu"
                  type="password"
                  autoComplete={
                    mode === "login" ? "current-password" : "new-password"
                  }
                  placeholder="Nhập mật khẩu"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                  minLength={8}
                />
              )}{" "}
              {["register", "reset"].includes(mode) && (
                <Field
                  label="Nhập lại mật khẩu"
                  type="password"
                  autoComplete="new-password"
                  value={confirm}
                  onChange={(e) => setConfirm(e.target.value)}
                  required
                  minLength={8}
                />
              )}{" "}
              {mode === "verify" && (
                <>
                  <div className="notice-box" style={{ marginBottom: 20 }}>
                    Chưa kết nối email. Nhập mã trải nghiệm{" "}
                    <strong>123456</strong>.
                  </div>
                  <Field
                    label="Mã xác minh"
                    inputMode="numeric"
                    autoComplete="one-time-code"
                    pattern="[0-9]{6}"
                    value={code}
                    onChange={(e) => setCode(e.target.value)}
                    maxLength={6}
                    required
                  />
                </>
              )}
              {mode === "onboarding" && (
                <>
                  <Field
                    label="Chức danh hoặc chuyên môn"
                    value={headline}
                    onChange={(e) => setHeadline(e.target.value)}
                    required
                  />
                  <Field
                    label="Nơi sinh sống"
                    value={location}
                    onChange={(e) => setLocation(e.target.value)}
                    required
                  />
                  <div className="notice-box" style={{ marginBottom: 20 }}>
                    Bạn có thể bổ sung kinh nghiệm và CV bất cứ lúc nào trong hồ
                    sơ.
                  </div>
                </>
              )}
              {mode === "login" && (
                <div className="auth-links">
                  <span className="muted">Chào bạn, cùng bắt đầu nhé.</span>
                  <Link href="/forgot-password">Quên mật khẩu?</Link>
                </div>
              )}
              {mode === "register" && (
                <label className="checkbox-row" style={{ marginBottom: 22 }}>
                  <input
                    type="checkbox"
                    required
                    checked={accepted}
                    onChange={(e) => setAccepted(e.target.checked)}
                  />
                  Tôi hiểu đây là tài khoản trải nghiệm, dữ liệu chỉ lưu trong
                  trình duyệt.
                </label>
              )}
              <Button type="submit" className="full" disabled={busy}>
                {busy
                  ? "Đang xử lý…"
                  : mode === "login"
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
                            ? "Lưu mật khẩu mẫu"
                            : "Bắt đầu khám phá"}
                <ArrowRight size={16} />
              </Button>
            </form>
          )}
          {["login", "register"].includes(mode) && !companyRegistration && (
            <GoogleSignIn
              disabled={mode === "register" && !accepted}
              returnTo={registrationReturnTo}
            />
          )}
          {mode === "login" && (
            <>
              <div className="auth-switch">
                Bạn chưa có tài khoản?{" "}
                <Link href={authHref("/register")}>Đăng ký</Link>
              </div>
              <div className="demo-accounts">
                <p>KHÁM PHÁ VỚI TÀI KHOẢN MẪU</p>
                <div>
                  {[
                    { email: "member", label: "Thành viên" },
                    { email: "company", label: "Doanh nghiệp" },
                    { email: "admin", label: "Quản trị viên" },
                  ].map((x) => (
                    <button
                      key={x.email}
                      onClick={() => {
                        setEmail(`${x.email}@aresa.demo`);
                        setPassword("Aresa123!");
                      }}
                    >
                      {x.label}
                    </button>
                  ))}
                </div>
                <small>
                  Mật khẩu mẫu: Aresa123! · Dữ liệu lưu trên trình duyệt
                </small>
              </div>
            </>
          )}
          {mode !== "login" && (
            <div className="auth-switch">
              <Link href={authHref("/login")}>Quay lại đăng nhập</Link>
            </div>
          )}
          {["login", "register"].includes(mode) && (
            <div className="auth-switch">
              <Link href="/">Khám phá Aresa trước</Link>
            </div>
          )}
        </div>
      </main>
    </div>
  );
}
