"use client";

import Script from "next/script";
import { useCallback, useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import { useApp } from "@/components/provider";
import { service } from "@/services/aresa-service";
import { apiMode, envoyUrl } from "@/services/backend-api";
import { signedInDestination } from "@/lib/access";

type GoogleIdentity = {
  initialize: (options: {
    client_id: string;
    nonce: string;
    auto_select: boolean;
    callback: (response: { credential: string }) => void;
  }) => void;
  renderButton: (
    element: HTMLElement,
    options: {
      type: string;
      theme: string;
      size: string;
      text: string;
      shape: string;
      width: number;
      locale: string;
    },
  ) => void;
};
declare global {
  interface Window {
    google?: { accounts: { id: GoogleIdentity } };
  }
}
type Config = { clientId: string | null; nonce?: string };

export function GoogleSignIn({
  disabled = false,
  returnTo,
  mode = "login",
  companyAccount = false,
}: {
  disabled?: boolean;
  returnTo?: string | null;
  mode?: string;
  companyAccount?: boolean;
}) {
  if (apiMode) {
    const entry =
      mode === "register" && companyAccount
        ? "google-company-register"
        : companyAccount
          ? "company-login"
          : mode === "register"
            ? "google-register"
            : "google";
    const query = new URLSearchParams({ entry });
    if (returnTo) query.set("next", returnTo);
    const oauthUrl = envoyUrl(`/oauth2/authorization/keycloak?${query.toString()}`);

    return (
      <div className="google-sign-in">
        <div className="auth-divider">
          <span>hoặc</span>
        </div>
        <button
          type="button"
          className="btn google-placeholder full"
          disabled={disabled}
          aria-describedby="google-sign-in-note"
          onClick={() => window.location.assign(oauthUrl)}
        >
          <span className="google-letter" aria-hidden="true">
            G
          </span>{" "}
          Tiếp tục với Google
        </button>
        <p id="google-sign-in-note" className="google-note" role="status">
          {mode === "register"
            ? companyAccount
              ? "Đăng ký nhanh tài khoản doanh nghiệp bằng Google hoặc Gmail."
              : "Đăng ký nhanh tài khoản bằng Google hoặc Gmail của bạn."
            : "Sử dụng tài khoản Google hoặc Gmail của bạn."}
        </p>
      </div>
    );
  }
  return <LocalGoogleSignIn disabled={disabled} returnTo={returnTo} />;
}

function LocalGoogleSignIn({
  disabled = false,
  returnTo,
}: {
  disabled?: boolean;
  returnTo?: string | null;
}) {
  const { run, busy } = useApp();
  const router = useRouter();
  const target = useRef<HTMLDivElement>(null);
  const inFlight = useRef(false);
  const mounted = useRef(false);
  const [config, setConfig] = useState<Config | null>(null);
  const [loaded, setLoaded] = useState(false);
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    mounted.current = true;
    const controller = new AbortController();
    setConfig(null);
    fetch("/api/auth/google", { cache: "no-store", signal: controller.signal })
      .then(async (response) => {
        if (!response.ok) throw new Error();
        const next = (await response.json()) as Config;
        if (!controller.signal.aborted) setConfig(next);
      })
      .catch(() => {
        if (!controller.signal.aborted)
          setError("Không thể kết nối Google. Vui lòng tải lại trang.");
      });
    return () => {
      mounted.current = false;
      controller.abort();
    };
  }, [attempt]);

  const signIn = useCallback(
    async ({ credential }: { credential: string }) => {
      if (!mounted.current || inFlight.current || disabled || busy) return;
      inFlight.current = true;
      setPending(true);
      setError("");
      try {
        if (
          await run(
            service.loginWithGoogle(credential),
            "Đã đăng nhập bằng Google",
          )
        ) {
          router.push(
            signedInDestination(
              service.read().session?.role ?? "member",
              returnTo,
            ),
          );
        } else {
          // Request a fresh nonce after an expired, rejected or consumed credential.
          setAttempt((value) => value + 1);
        }
      } finally {
        inFlight.current = false;
        if (mounted.current) setPending(false);
      }
    },
    [busy, disabled, router, run, returnTo],
  );

  useEffect(() => {
    const google = window.google?.accounts.id;
    const element = target.current;
    if (!loaded || !config?.clientId || !config.nonce || !google || !element)
      return;
    google.initialize({
      client_id: config.clientId,
      nonce: config.nonce,
      auto_select: false,
      callback: signIn,
    });
    const render = () => {
      element.replaceChildren();
      google.renderButton(element, {
        type: "standard",
        theme: "outline",
        size: "large",
        text: "continue_with",
        shape: "rectangular",
        width: Math.min(400, Math.floor(element.clientWidth)),
        locale: "vi",
      });
    };
    render();
    let width = element.clientWidth;
    const observer = new ResizeObserver(() => {
      if (element.clientWidth !== width) {
        width = element.clientWidth;
        render();
      }
    });
    observer.observe(element);
    return () => {
      observer.disconnect();
      element.replaceChildren();
    };
  }, [config, loaded, signIn]);

  const unavailable = config?.clientId === null;
  return (
    <div className="google-sign-in">
      <div className="auth-divider">
        <span>hoặc</span>
      </div>
      {config?.clientId && (
        <Script
          src="https://accounts.google.com/gsi/client?hl=vi"
          strategy="afterInteractive"
          onReady={() => setLoaded(true)}
          onError={() =>
            setError(
              "Không tải được Google. Kiểm tra kết nối và tải lại trang.",
            )
          }
        />
      )}
      {config?.clientId && loaded && !error ? (
        <div
          className="google-button-host"
          ref={target}
          inert={disabled || pending || busy}
          aria-busy={pending}
        />
      ) : (
        <button
          type="button"
          className="btn google-placeholder full"
          disabled
          aria-describedby="google-sign-in-note"
        >
          <span className="google-letter" aria-hidden="true">
            G
          </span>{" "}
          Tiếp tục với Google
        </button>
      )}
      <p
        id="google-sign-in-note"
        className="google-note"
        role={error ? "alert" : "status"}
      >
        {error ||
          (unavailable
            ? "Đăng nhập Google sẽ khả dụng sau khi kết nối ứng dụng."
            : pending
              ? "Đang xác minh tài khoản Google…"
              : disabled
                ? "Vui lòng xác nhận đồng ý tạo tài khoản ở trên để tiếp tục."
                : !config || !loaded
                  ? "Đang kết nối Google…"
                  : "Sử dụng tài khoản Google hoặc Gmail của bạn.")}
      </p>
      {error && (
        <button
          type="button"
          className="btn btn-ghost full"
          onClick={() => window.location.reload()}
        >
          Tải lại trang
        </button>
      )}
    </div>
  );
}
