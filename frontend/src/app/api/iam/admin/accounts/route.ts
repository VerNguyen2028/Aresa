import { NextRequest } from "next/server";
import {
  accessCookie,
  apiProblem,
  BodyLimitError,
  forwardJson,
  readLimitedText,
  upstreamUrl,
  validWriteOrigin,
} from "@/lib/server-api";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

const accountPath = "/api/v1/admin/accounts";
const accountId = /^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i;

async function accounts(request: NextRequest, write: boolean) {
  const base = process.env.IAM_API_URL;
  if (process.env.IAM_AUTH_MODE !== "oidc" || !base)
    return apiProblem(503, "IAM chưa được cấu hình để quản lý tài khoản.");
  if (write && !validWriteOrigin(request))
    return apiProblem(403, "Nguồn yêu cầu không hợp lệ.");
  const token = request.cookies.get(accessCookie)?.value;
  if (!token) return apiProblem(401, "Phiên đăng nhập đã hết hạn.");

  const params = request.nextUrl.searchParams;
  const id = params.get("id");
  const summary = !write && !id && params.get("summary") === "1";
  if ((write || id !== null) && !accountId.test(id ?? ""))
    return apiProblem(400, "Mã tài khoản không hợp lệ.");

  const headers = new Headers({
    Accept: "application/json",
    Cookie: `${accessCookie}=${token}`,
  });
  try {
    const target = upstreamUrl(base, id ? `${accountPath}/${id}` : summary ? `${accountPath}/summary` : accountPath);
    if (!write) {
      if (!id && !summary) {
        for (const key of ["type", "status", "q", "page"]) {
          const value = params.get(key);
          if (value !== null) target.searchParams.set(key, value);
        }
      }
      return await forwardJson(target, { headers });
    }
    if (
      request.headers.get("content-type")?.split(";")[0].trim() !==
      "application/json"
    )
      return apiProblem(415, "Yêu cầu phải gửi dữ liệu JSON.");
    const body = await readLimitedText(request, 8192);
    const csrf = await fetch(upstreamUrl(base, "/api/v1/auth/csrf"), {
      headers,
      redirect: "error",
      cache: "no-store",
      signal: AbortSignal.timeout(5000),
    });
    if (!csrf.ok) return apiProblem(503, "Không thể xác minh yêu cầu với IAM.");
    const value = JSON.parse(await readLimitedText(csrf, 4096)) as {
      headerName?: string;
      token?: string;
    };
    if (
      value.headerName !== "X-XSRF-TOKEN" ||
      typeof value.token !== "string" ||
      !/^[A-Za-z0-9._~-]{1,512}$/.test(value.token)
    )
      return apiProblem(502, "IAM trả dữ liệu xác minh không hợp lệ.");
    headers.set(
      "Cookie",
      `${accessCookie}=${token}; XSRF-TOKEN=${value.token}`,
    );
    headers.set(value.headerName, value.token);
    headers.set("Content-Type", "application/json");
    target.pathname += "/status";
    return await forwardJson(target, { method: "PATCH", body, headers });
  } catch (error) {
    if (error instanceof BodyLimitError)
      return apiProblem(413, "Dữ liệu vượt giới hạn cho phép.");
    return apiProblem(503, "Không thể kết nối dịch vụ IAM.");
  }
}

export const GET = (request: NextRequest) => accounts(request, false);
export const PATCH = (request: NextRequest) => accounts(request, true);
