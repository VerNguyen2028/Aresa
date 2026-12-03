import { NextRequest, NextResponse } from "next/server";
import { MAX_CV_BYTES } from "@/services/cv-api";
import {
  accessCookie,
  apiProblem,
  BodyLimitError,
  forwardJson,
  iamOidcSession,
  noStore,
  readLimitedText,
  upstreamUrl,
  validWriteOrigin,
} from "@/lib/server-api";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

const bases = () => ({
  feed: process.env.FEED_API_URL || "http://127.0.0.1:8084",
  pro: process.env.PRO_API_URL || "http://127.0.0.1:8081",
  org: process.env.ORG_API_URL || "http://127.0.0.1:8082",
  rec: process.env.REC_API_URL || "http://127.0.0.1:8083",
  search: process.env.JOB_SEARCH_API_URL || "http://127.0.0.1:8080",
});

async function readCv(request: NextRequest): Promise<ArrayBuffer> {
  if (Number(request.headers.get("content-length")) > MAX_CV_BYTES) throw new BodyLimitError();
  const reader = request.body?.getReader();
  const bytes = new Uint8Array(MAX_CV_BYTES);
  let offset = 0;
  if (reader) {
    try {
      while (true) {
        const chunk = await reader.read();
        if (chunk.done) break;
        if (offset + chunk.value.byteLength > bytes.length) {
          await reader.cancel();
          throw new BodyLimitError();
        }
        bytes.set(chunk.value, offset);
        offset += chunk.value.byteLength;
      }
    } finally {
      reader.releaseLock();
    }
  }
  return bytes.buffer.slice(0, offset);
}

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
  if (service === "pro") {
    if (path.join("/") !== "me/profile")
      return apiProblem(404, "Không tìm thấy API hồ sơ.");
    if (request.method !== "GET" && request.method !== "PATCH")
      return apiProblem(405, "Phương thức không được hỗ trợ.");
  }
  const write = request.method !== "GET";
  const recPath = service === "rec" ? path.join("/") : "";
  const uploadCv = request.method === "POST" && recPath === "me/cvs";
  const downloadCv = request.method === "GET" &&
    (/^me\/cvs\/[a-f0-9-]{36}\/content$/i.test(recPath) ||
     /^applications\/[a-f0-9-]{36}\/cv$/i.test(recPath));
  const contentType = uploadCv ? "application/octet-stream" : "application/json";
  if (
    write &&
    (!validWriteOrigin(request) ||
      request.headers.get("content-type")?.split(";")[0].trim().toLowerCase() !== contentType)
  )
    return apiProblem(403, "Yêu cầu không hợp lệ.");
  const token = request.cookies.get(accessCookie)?.value;
  if ((write || service === "pro" || downloadCv || recPath === "me/cvs") && !token)
    return apiProblem(401, "Đăng nhập để tiếp tục thao tác này.");
  const headers = new Headers({ Accept: "application/json" });
  if (token) headers.set("Authorization", `Bearer ${token}`);
  let body: string | ArrayBuffer | undefined;
  if (uploadCv) {
    const name = request.headers.get("X-CV-Name");
    if (!name || name.length > 3072) return apiProblem(400, "Tên tệp CV không hợp lệ.");
    try {
      body = await readCv(request);
    } catch (error) {
      return error instanceof BodyLimitError
        ? apiProblem(413, "Tệp CV vượt quá 5 MB.")
        : apiProblem(400, "Không thể đọc tệp CV.");
    }
    headers.set("Content-Type", contentType);
    headers.set("X-CV-Name", name);
  } else if (write) {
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
    if (downloadCv) {
      const result = await fetch(url, {
        headers,
        redirect: "error",
        cache: "no-store",
        signal: AbortSignal.timeout(15000),
      });
      if (!result.ok) {
        if (result.body) await result.body.cancel();
        return apiProblem(result.status, "Không thể tải tệp CV.");
      }
      const attachment = new Headers(noStore);
      attachment.set("Content-Type", "application/octet-stream");
      attachment.set("X-Content-Type-Options", "nosniff");
      attachment.set("Content-Disposition", result.headers.get("Content-Disposition") || "attachment");
      return new NextResponse(result.body, { headers: attachment });
    }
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
