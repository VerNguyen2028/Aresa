"use client";
import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
  type ReactNode,
} from "react";
import { CheckCircle2, X, AlertCircle } from "lucide-react";
import { useRouter } from "next/navigation";
import { initialData } from "@/lib/seed";
import { AuthenticationRequiredError, service } from "@/services/aresa-service";
import { loginHref } from "@/lib/access";
import type { DemoData } from "@/types";
import { apiMode } from "@/services/backend-api";
import { initializeBackend } from "@/services/backend-service";
import { useDeadlineClock } from "./use-deadline-clock";

type Context = {
  data: DemoData;
  ready: boolean;
  busy: boolean;
  requireAuth: (returnTo?: string) => boolean;
  run: (task: Promise<DemoData>, message?: string) => Promise<boolean>;
  toast: (message: string, error?: boolean) => void;
};
const AppContext = createContext<Context | null>(null);
export function Provider({ children }: { children: ReactNode }) {
  const router = useRouter();
  const [data, setData] = useState(initialData);
  const [ready, setReady] = useState(false);
  const deadlineNow = useDeadlineClock(
    apiMode
      ? []
      : data.jobs
          .filter((job) => ["Đang tuyển", "Tạm dừng"].includes(job.status))
          .map((job) => job.deadline),
  );
  useEffect(() => {
    if (!apiMode) setData(service.read());
  }, [deadlineNow]);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState<{
    message: string;
    error: boolean;
  } | null>(null);
  useEffect(() => {
    if (apiMode) {
      let active = true;
      initializeBackend()
        .then((next) => {
          if (active) setData(next);
        })
        .catch((error) => {
          if (active) {
            setData(service.read());
            setNotice({
              message:
                error instanceof Error
                  ? error.message
                  : "Không thể khôi phục phiên đăng nhập.",
              error: true,
            });
          }
        })
        .finally(() => {
          if (active) setReady(true);
        });
      return () => {
        active = false;
      };
    }
    setData(service.read());
    setReady(true);
    const refresh = () => setData(service.read());
    window.addEventListener("storage", refresh);
    return () => window.removeEventListener("storage", refresh);
  }, []);
  useEffect(() => {
    if (!notice) return;
    const timer = setTimeout(() => setNotice(null), 4500);
    return () => clearTimeout(timer);
  }, [notice]);
  const toast = useCallback(
    (message: string, error = false) => setNotice({ message, error }),
    [],
  );
  const requestLogin = useCallback(
    (returnTo?: string) => {
      router.push(
        loginHref(
          returnTo ?? window.location.pathname + window.location.search,
        ),
      );
    },
    [router],
  );
  const requireAuth = useCallback(
    (returnTo?: string) => {
      if (service.read().session) return true;
      requestLogin(returnTo);
      return false;
    },
    [requestLogin],
  );
  const run = useCallback(
    async (task: Promise<DemoData>, message?: string) => {
      setBusy(true);
      try {
        setData(await task);
        if (message) toast(message);
        return true;
      } catch (e) {
        if (e instanceof AuthenticationRequiredError) {
          setData(service.read());
          requestLogin();
          return false;
        }
        toast(
          e instanceof Error ? e.message : "Chưa thể lưu. Vui lòng thử lại.",
          true,
        );
        return false;
      } finally {
        setBusy(false);
      }
    },
    [toast, requestLogin],
  );
  return (
    <AppContext.Provider value={{ data, ready, busy, run, toast, requireAuth }}>
      {children}
      {notice && (
        <div
          className={`toast ${notice.error ? "toast-error" : ""}`}
          role={notice.error ? "alert" : "status"}
        >
          {notice.error ? (
            <AlertCircle size={20} />
          ) : (
            <CheckCircle2 size={20} />
          )}
          <span>{notice.message}</span>
          <button aria-label="Đóng thông báo" onClick={() => setNotice(null)}>
            <X size={17} />
          </button>
        </div>
      )}
    </AppContext.Provider>
  );
}
export function useApp() {
  const context = useContext(AppContext);
  if (!context) throw new Error("App provider is missing");
  return context;
}
