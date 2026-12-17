"use client";

import { useEffect, useState, type FormEvent } from "react";
import { KeyRound, Mail } from "lucide-react";
import { Button, Field, FormActions } from "@/components/ui";
import { jsonRequest } from "@/services/backend-api";

export function PasswordChange({ email }: { email: string }) {
  const [step, setStep] = useState<"closed" | "email" | "otp">("closed");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [wait, setWait] = useState(0);

  useEffect(() => {
    if (!wait) return;
    const timer = window.setTimeout(() => setWait(wait - 1), 1000);
    return () => window.clearTimeout(timer);
  }, [wait]);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) return;
    const data = new FormData(event.currentTarget);
    const resend = (event.nativeEvent as SubmitEvent).submitter?.getAttribute("name") === "resend";
    const action = resend ? "email" : step;
    const input = String(data.get("email") ?? "").trim();
    if (action === "email" && !resend && input.toLowerCase() !== email.toLowerCase())
      return setError("Hãy nhập đúng email của tài khoản đang đăng nhập.");
    setBusy(true);
    setError("");
    try {
      const body = action === "email" ? { email: resend ? email : input } : { code: data.get("code") };
      const result = await jsonRequest<{ location: string }>("/api/iam/password-change?step=" + action, {
        method: "POST", body: JSON.stringify(body),
      });
      if (action === "email") {
        setWait(60);
        setStep("otp");
        if (resend) (event.target as HTMLFormElement).reset();
      } else {
        const target = new URL(result.location);
        if (!["https:", "http:"].includes(target.protocol) || target.searchParams.get("kc_action") !== "UPDATE_PASSWORD")
          throw new Error("Không thể mở trang đổi mật khẩu.");
        window.location.assign(target.href);
      }
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Chưa thực hiện được. Vui lòng thử lại.");
    } finally {
      setBusy(false);
    }
  }

  if (step === "closed") return (
    <Button variant="secondary" onClick={() => setStep("email")}><KeyRound size={17} /> Đổi mật khẩu</Button>
  );
  return (
    <form key={step} onSubmit={submit} className="stack" aria-busy={busy}>
      <h3>Đổi mật khẩu</h3>
      {step === "email" && (
        <Field label="Email đăng nhập" type="email" name="email" required autoFocus
          autoComplete="email" placeholder="Nhập email của tài khoản này" maxLength={320} />
      )}
      {step === "otp" && (
        <>
          <p role="status">Đã gửi mã gồm 6 chữ số đến <strong>{email}</strong>. Mã có hiệu lực trong 5 phút.</p>
          <Field label="Mã OTP" name="code" inputMode="numeric" pattern="[0-9]{6}" required
            maxLength={6} autoComplete="one-time-code" autoFocus placeholder="Nhập mã OTP" />
        </>
      )}
      <p className="muted small">Sau khi xác nhận OTP, bạn sẽ đặt mật khẩu mới trên trang bảo mật của Aresa.</p>
      {error && <p role="alert">{error}</p>}
      <FormActions>
        <Button variant="secondary" type="button" disabled={busy}
          onClick={() => { setStep("closed"); setError(""); }}>Hủy</Button>
        <Button type="submit" disabled={busy || (step === "email" && wait > 0)}>
          {busy ? "Đang xử lý…" : step === "email" ? <><Mail size={17} /> {wait ? "Gửi lại sau " + wait + " giây" : "Gửi mã OTP"}</>
            : "Xác nhận OTP"}
        </Button>
      </FormActions>
      {step === "otp" && (
        <Button variant="ghost" name="resend" type="submit" formNoValidate disabled={busy || wait > 0}>
          {wait > 0 ? "Gửi lại mã sau " + wait + " giây" : "Gửi lại mã OTP"}
        </Button>
      )}
    </form>
  );
}
