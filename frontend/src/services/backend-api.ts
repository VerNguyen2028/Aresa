export const apiMode = process.env.NEXT_PUBLIC_DATA_SOURCE === "api";

export type ApiService = "org" | "rec" | "search" | "feed" | "pro" | "not" | "msg" | "net" | "gov";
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

export async function apiRequest<T>(
  service: ApiService,
  path: string,
  init: RequestInit = {},
): Promise<T> {
  if (!path.startsWith("/") || path.startsWith("//"))
    throw new Error("Đường dẫn API không hợp lệ.");
  return jsonRequest<T>(`/api/services/${service}${path}`, init);
}

export async function jsonRequest<T>(
  url: string,
  init: RequestInit = {},
): Promise<T> {
  const headers = new Headers(init.headers);
  headers.set("Accept", "application/json");
  if (init.body && !(init.body instanceof FormData) && !headers.has("Content-Type"))
    headers.set("Content-Type", "application/json");
  const response = await fetch(url, {
    ...init,
    headers,
    credentials: "same-origin",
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
      { detail?: string; message?: string; error?: string; title?: string } | undefined;
    const message = problem?.detail || problem?.message || problem?.error || problem?.title;
    throw new ApiError(
      response.status,
      typeof message === "string"
        ? message
        : "Không thể kết nối dịch vụ. Vui lòng thử lại.",
    );
  }
  return body as T;
}
