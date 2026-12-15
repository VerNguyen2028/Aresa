export const apiMode = process.env.NEXT_PUBLIC_DATA_SOURCE === "api";

export const ENVOY_BASE_URL = (
  process.env.NEXT_PUBLIC_API_BASE_URL ?? "https://aresa.tech"
).replace(/\/+$/, "");

export type ApiService =
  | "org"
  | "rec"
  | "search"
  | "feed"
  | "fe"
  | "pro"
  | "net"
  | "msg"
  | "not"
  | "gov"
  | "med"
  | "iam"
  | "export"
  | "ai";

export type ApiPage<T> = {
  items: T[];
  total: number;
  page: number;
  size: number;
  totalPages: number;
};

export class ApiError extends Error {
  constructor(
    public status: number,
    message: string,
  ) {
    super(message);
    this.name = "ApiError";
  }
}

let currentAccountId = "";
let cachedCsrfToken = "";

export function getCurrentAccountId(): string {
  return currentAccountId;
}

export function setCurrentAccountId(id: string | null | undefined): void {
  currentAccountId = id ? id.trim() : "";
}

export function setCachedCsrfToken(token: string | null | undefined): void {
  cachedCsrfToken = token ? token.trim() : "";
}

export function envoyUrl(path: string): string {
  if (/^https?:\/\//i.test(path)) return path;
  const normalized = path.startsWith("/") ? path : `/${path}`;
  return ENVOY_BASE_URL ? `${ENVOY_BASE_URL}${normalized}` : normalized;
}

export function readCookie(name: string): string | null {
  if (typeof document === "undefined") return null;
  const prefix = `${name}=`;
  for (const part of document.cookie.split("; ")) {
    if (part.startsWith(prefix)) {
      const value = part.slice(prefix.length);
      return value ? decodeURIComponent(value) : null;
    }
  }
  return null;
}

const SAFE_METHODS = new Set(["GET", "HEAD", "OPTIONS"]);

export async function ensureXsrfToken(): Promise<string> {
  const fromCookie = readCookie("XSRF-TOKEN");
  if (fromCookie) {
    cachedCsrfToken = fromCookie;
    return fromCookie;
  }
  if (cachedCsrfToken) return cachedCsrfToken;
  try {
    const res = await fetch(envoyUrl("/api/session"), {
      method: "GET",
      headers: { Accept: "application/json" },
      credentials: "include",
      cache: "no-store",
      signal: AbortSignal.timeout(5000),
    });
    const refreshed = readCookie("XSRF-TOKEN");
    if (refreshed) {
      cachedCsrfToken = refreshed;
      return refreshed;
    }
    if (res.ok) {
      const data = (await res.json()) as { csrfToken?: string | null };
      if (data?.csrfToken) {
        cachedCsrfToken = data.csrfToken;
        return data.csrfToken;
      }
    }
  } catch {
    // Ignore transient CSRF prefetch errors and let the request surface server feedback.
  }
  return cachedCsrfToken;
}

export async function apiRequest<T>(
  service: ApiService,
  path: string,
  init: RequestInit = {},
): Promise<T> {
  if (!path.startsWith("/") || path.startsWith("//"))
    throw new Error("Đường dẫn API không hợp lệ.");
  const envoyService = service === "feed" ? "fe" : service;
  return jsonRequest<T>(`/svc/${envoyService}/api/v1${path}`, init);
}

export async function jsonRequest<T>(
  url: string,
  init: RequestInit = {},
): Promise<T> {
  const headers = new Headers(init.headers);
  headers.set("Accept", "application/json");
  if (init.body && !(init.body instanceof FormData) && !headers.has("Content-Type"))
    headers.set("Content-Type", "application/json");

  const method = (init.method || "GET").toUpperCase();
  if (!SAFE_METHODS.has(method)) {
    const xsrf = await ensureXsrfToken();
    if (xsrf && !headers.has("X-XSRF-TOKEN")) {
      headers.set("X-XSRF-TOKEN", xsrf);
    }
  }

  const response = await fetch(envoyUrl(url), {
    ...init,
    headers,
    credentials: "include",
    cache: "no-store",
    signal: init.signal ?? AbortSignal.timeout(15000),
  });
  const text = await response.text();
  let body: unknown;
  try {
    body = text ? JSON.parse(text) : undefined;
  } catch {
    throw new ApiError(
      response.status || 502,
      "Dịch vụ trả dữ liệu không hợp lệ.",
    );
  }
  if (!response.ok) {
    const problem = body as
      | { detail?: string; message?: string; error?: string; title?: string }
      | undefined;
    const message =
      problem?.detail || problem?.message || problem?.error || problem?.title;
    throw new ApiError(
      response.status,
      typeof message === "string"
        ? message
        : "Không thể kết nối dịch vụ. Vui lòng thử lại.",
    );
  }
  return body as T;
}
