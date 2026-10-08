"use client";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useState, type FormEvent } from "react";
import { ArrowRight, CheckCircle2, Briefcase } from "lucide-react";
import { Brand } from "@/components/shell";
import { Avatar, Badge, Button, Field, Select } from "@/components/ui";
import { useApp } from "@/components/provider";
import { service } from "@/services/aresa-service";
import { GoogleSignIn } from "@/components/google-sign-in";
import { safeReturnTo, withReturnTo } from "@/lib/access";

export default function Auth({ mode = "login" }: { mode?: string }) {
  const { data, run, busy, toast } = useApp();
  const router = useRouter();
  const params = useSearchParams();
  const returnTo = safeReturnTo(params.get("next"));
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [confirm, setConfirm] = useState("");
  const [name, setName] = useState("");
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
        router.push(
          returnTo ??
            (role === "admin"
              ? "/admin"
              : role === "company"
                ? "/company/jobs"
                : "/feed"),
        );
      }
    } else if (mode === "register") {
      if (password !== confirm) {
        toast("Mật khẩu xác nhận chưa khớp.", true);
        return;
      }
      if (
        await run(
          service.register(name.trim(), email.trim(), password),
          "Đã tạo hồ sơ trải nghiệm",
        )
      )
        router.push(withReturnTo("/verify-email", returnTo));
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
      router.push(returnTo ?? "/feed");
  };
  return (
    <div className="auth-page">
      <aside className="auth-story">
        <Brand />
        <div className="auth-story-content">
          <span className="eyebrow">KẾT NỐI ĐỂ ĐI XA HƠN</span>
          <h1 className="space-top">
            Cơ hội tốt hơn.
            <br />
            <span>Bắt đầu từ bạn.</span>
          </h1>
          <p>
            Một nơi để chia sẻ, gặp gỡ những người cùng chí hướng và tìm công
            việc bạn yêu thích.
          </p>
          <div className="auth-preview">
            <div className="row">
              <Avatar name="Lumi Technology" square />
              <div>
                <h3>Frontend Developer</h3>
                <p style={{ margin: 0, fontSize: 11 }}>
                  Lumi Technology · Đà Nẵng
                </p>
              </div>
            </div>
            <div className="tag-list">
              <Badge>React</Badge>
              <Badge>Next.js</Badge>
              <Badge tone="green">Hybrid</Badge>
            </div>
            <div className="divider" />
            <div className="between small">
              <span className="muted">Cùng tạo nên điều có ý nghĩa</span>
              <Briefcase size={17} className="blue" />
            </div>
          </div>
        </div>
        <span className="auth-footer">Aresa © 2026 · Kết nối nghề nghiệp</span>
      </aside>
      <main className="auth-form-panel">
        <div className="auth-form">
          <Brand />
          <h1>{titles[mode]?.[0]}</h1>
          <p>
            {mode === "login" && returnTo
              ? "Đăng nhập để tiếp tục, bạn sẽ trở lại trang đang xem."
              : titles[mode]?.[1]}
          </p>
          {sent ? (
            <div className="stack">
              <CheckCircle2 size={40} className="blue" />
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
                <Field
                  label="Họ và tên"
                  autoComplete="name"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  required
                  maxLength={80}
                />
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
                      ? "Tạo tài khoản"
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
          {["login", "register"].includes(mode) && (
            <GoogleSignIn
              disabled={mode === "register" && !accepted}
              returnTo={returnTo}
            />
          )}
          {mode === "login" && (
            <>
              <div className="auth-switch">
                Bạn chưa có tài khoản?{" "}
                <Link href={withReturnTo("/register", returnTo)}>Đăng ký</Link>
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
              <Link href={withReturnTo("/login", returnTo)}>
                Quay lại đăng nhập
              </Link>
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
