import { NextRequest } from "next/server";
import {
  accessCookie,
  apiProblem,
  BodyLimitError,
  forwardJson,
  iamOidcSession,
  readLimitedText,
  upstreamUrl,
  validWriteOrigin,
} from "@/lib/server-api";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

const bases = () => ({
  org: process.env.ORG_API_URL || "http://127.0.0.1:8082",
  rec: process.env.REC_API_URL || "http://127.0.0.1:8083",
  search: process.env.JOB_SEARCH_API_URL || "http://127.0.0.1:8080",
});

type Context = { params: Promise<{ service: string; path: string[] }> };
async function proxy(request: NextRequest, context: Context) {
  const { service, path } = await context.params;
  const config = bases();
  if (!Object.hasOwn(config, service))
    return apiProblem(404, "Không tìm thấy dịch vụ.");
  if (!path.length || path.some((part) => !/^[a-zA-Z0-9_-]+$/.test(part)))
    return apiProblem(400, "Đường dẫn API không hợp lệ.");
  if (service === "search" && request.method !== "GET")
    return apiProblem(405, "Tìm kiếm chỉ hỗ trợ đọc dữ liệu.");
  const write = request.method !== "GET";
  if (
    write &&
    (!validWriteOrigin(request) ||
      !request.headers.get("content-type")?.startsWith("application/json"))
  )
    return apiProblem(403, "Yêu cầu không hợp lệ.");
  const token = request.cookies.get(accessCookie)?.value;
  if (write && !token)
    return apiProblem(401, "Đăng nhập để tiếp tục thao tác này.");
  const headers = new Headers({ Accept: "application/json" });
  if (token) headers.set("Authorization", `Bearer ${token}`);
  let body: string | undefined;
  if (write) {
    try {
      body = await readLimitedText(request, 1048576);
      JSON.parse(body);
    } catch (error) {
      return error instanceof BodyLimitError
        ? apiProblem(413, "Nội dung yêu cầu quá lớn.")
        : apiProblem(400, "Nội dung JSON không hợp lệ.");
    }
    headers.set("Content-Type", "application/json");
    const key = request.headers.get("Idempotency-Key");
    if (key) headers.set("Idempotency-Key", key);
  }
  try {
    if (token && process.env.IAM_AUTH_MODE === "oidc" && service !== "search") {
      const session = await iamOidcSession(token);
      if (session.body) await session.body.cancel();
      if (session.status === 401 || session.status === 403)
        return apiProblem(401, "Phiên đăng nhập đã hết hiệu lực.");
      if (!session.ok)
        return apiProblem(503, "Không thể xác minh phiên đăng nhập với IAM.");
    }
    const url = upstreamUrl(
      config[service as keyof typeof config],
      `/api/v1/${path.join("/")}`,
    );
    url.search = request.nextUrl.search;
    return await forwardJson(url, { method: request.method, headers, body });
  } catch {
    return apiProblem(
      503,
      "Chưa kết nối được dịch vụ. Hãy kiểm tra cấu hình và trạng thái backend.",
    );
  }
}
export const GET = proxy;
export const POST = proxy;
export const PUT = proxy;
export const PATCH = proxy;
export const DELETE = proxy;
