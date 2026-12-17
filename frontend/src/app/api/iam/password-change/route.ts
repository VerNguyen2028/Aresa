import { NextRequest } from "next/server";
import {
  accessCookie, apiProblem, BodyLimitError, jsonResponse, iamWriteHeaders,
  readLimitedText, upstreamUrl, validWriteOrigin,
} from "@/lib/server-api";

export async function POST(request: NextRequest) {
  const base = process.env.IAM_API_URL;
  if (process.env.IAM_AUTH_MODE !== "oidc" || !base)
    return apiProblem(503, "Chưa cấu hình dịch vụ đổi mật khẩu.");
  if (!validWriteOrigin(request)) return apiProblem(403, "Nguồn yêu cầu không hợp lệ.");
  const token = request.cookies.get(accessCookie)?.value;
  if (!token) return apiProblem(401, "Vui lòng đăng nhập lại.");
  const step = request.nextUrl.searchParams.get("step");
  if (step !== "email" && step !== "otp")
    return apiProblem(400, "Bước xác minh không hợp lệ.");
  if (request.headers.get("content-type")?.split(";")[0].trim() !== "application/json")
    return apiProblem(415, "Yêu cầu phải gửi dữ liệu JSON.");
  try {
    const body = await readLimitedText(request, 4096);
    const headers = await iamWriteHeaders(base, token, new Headers({
      Accept: "application/json", Cookie: `${accessCookie}=${token}`,
    }));
    if (headers instanceof Response) return headers;
    const upstream = await fetch(upstreamUrl(base, "/api/v1/me/password-change/" + step), {
      method: "POST", body, headers, cache: "no-store", redirect: "error", signal: AbortSignal.timeout(14000),
    });
    if (upstream.status === 401) return apiProblem(401, "Phiên đã hết hạn. Vui lòng đăng nhập lại.");
    const result = await jsonResponse(upstream);
    if (result.ok && step === "otp") {
      const binding = upstream.headers.getSetCookie().find(value => value.startsWith(accessCookie + "_TX_"));
      if (!binding) return apiProblem(502, "Không thể mở phiên đổi mật khẩu. Vui lòng yêu cầu mã mới.");
      result.headers.append("Set-Cookie", binding);
    }
    return result;
  } catch (error) {
    if (error instanceof BodyLimitError) return apiProblem(413, "Dữ liệu vượt giới hạn cho phép.");
    return apiProblem(503, "Không thể kết nối dịch vụ đổi mật khẩu.");
  }
}
