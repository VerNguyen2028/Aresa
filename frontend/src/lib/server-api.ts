import "server-only";
import { NextRequest, NextResponse } from "next/server";

export const accessCookie =
  process.env.IAM_AUTH_MODE === "oidc"
    ? process.env.IAM_AUTH_COOKIE_NAME?.trim() || "APP_SESSION"
    : "aresa_api_access";
export const noStore = { "Cache-Control": "no-store" };

export class BodyLimitError extends Error {}

export async function readLimitedText(
  source: Request | Response,
  maxBytes: number,
) {
  if (!source.body) return "";
  const reader = source.body.getReader();
  const decoder = new TextDecoder();
  let bytes = 0;
  let text = "";
  try {
    while (true) {
      const { value, done } = await reader.read();
      if (done) break;
      bytes += value.byteLength;
      if (bytes > maxBytes) {
        await reader.cancel();
        throw new BodyLimitError("Body exceeds size limit");
      }
      text += decoder.decode(value, { stream: true });
    }
    return text + decoder.decode();
  } finally {
    reader.releaseLock();
  }
}

export function apiProblem(status: number, detail: string) {
  return NextResponse.json({ status, detail }, { status, headers: noStore });
}

export function validWriteOrigin(request: NextRequest) {
  const expected = `${request.nextUrl.protocol}//${request.headers.get("host")}`;
  return request.headers.get("origin") === expected;
}

export function upstreamUrl(base: string, path: string) {
  const url = new URL(base);
  if (
    !["http:", "https:"].includes(url.protocol) ||
    url.username ||
    url.password ||
    url.search ||
    url.hash
  )
    throw new Error("Invalid service base URL");
  url.pathname = `${url.pathname.replace(/\/$/, "")}${path}`;
  return url;
}

export async function iamOidcSession(token: string) {
  const base = process.env.IAM_API_URL;
  if (!base) return apiProblem(503, "IAM chưa được cấu hình.");
  const upstream = await fetch(upstreamUrl(base, "/api/session"), {
    headers: { Cookie: `${accessCookie}=${token}`, Accept: "application/json" },
    redirect: "error",
    cache: "no-store",
    signal: AbortSignal.timeout(5000),
  });
  if (!upstream.ok) return upstream;
  let payload: { authenticated?: boolean; locked?: boolean } | undefined;
  try {
    const text = await readLimitedText(upstream, 65536);
    payload = text
      ? (JSON.parse(text) as { authenticated?: boolean; locked?: boolean })
      : undefined;
  } catch {
    return apiProblem(502, "Phản hồi phiên đăng nhập từ IAM không hợp lệ.");
  }
  if (payload?.locked) {
    return apiProblem(403, "Tài khoản đang bị khóa hoặc hạn chế truy cập.");
  }
  if (!payload?.authenticated) {
    return apiProblem(401, "Phiên đăng nhập đã hết hạn.");
  }
  return NextResponse.json(payload, { status: 200, headers: noStore });
}

export async function iamSession(token: string) {
  if (process.env.IAM_AUTH_MODE === "oidc") return iamOidcSession(token);
  const base = process.env.IAM_API_URL;
  if (!base) return apiProblem(503, "IAM chưa được cấu hình.");
  return fetch(upstreamUrl(base, "/api/v1/auth/me"), {
    headers: { Authorization: "Bearer " + token, Accept: "application/json" },
    redirect: "error",
    cache: "no-store",
    signal: AbortSignal.timeout(5000),
  });
}

export async function forwardJson(url: URL, init: RequestInit) {
  const upstream = await fetch(url, {
    ...init,
    redirect: "error",
    cache: "no-store",
    signal: AbortSignal.timeout(15000),
  });
  let text: string;
  try {
    text = await readLimitedText(upstream, 4194304);
  } catch (error) {
    if (error instanceof BodyLimitError)
      return apiProblem(502, "Dữ liệu dịch vụ vượt giới hạn cho phép.");
    throw error;
  }
  let body: unknown;
  try {
    body = text ? JSON.parse(text) : undefined;
  } catch {
    return apiProblem(502, "Dịch vụ trả dữ liệu không hợp lệ.");
  }
  if (!upstream.ok) {
    const problem = body as
      { detail?: string; title?: string; error?: string; message?: string } | undefined;
    const message = problem?.detail || problem?.error || problem?.message || problem?.title;
    return apiProblem(
      upstream.status,
      typeof message === "string"
        ? message.slice(0, 1200)
        : "Yêu cầu chưa thực hiện được.",
    );
  }
  return body === undefined
    ? new NextResponse(null, { status: upstream.status, headers: noStore })
    : NextResponse.json(body, { status: upstream.status, headers: noStore });
}
