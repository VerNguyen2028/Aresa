import { NextRequest, NextResponse } from "next/server";
import { MAX_CV_BYTES } from "@/services/cv-api";
import { MAX_POST_IMAGE_BYTES } from "@/services/feed-api";
import {
  accessCookie,
  apiProblem,
  BodyLimitError,
  forwardJson,
  iamSession,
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
  gov: process.env.GOV_API_URL || "http://127.0.0.1:8089",
  org: process.env.ORG_API_URL || "http://127.0.0.1:8082",
  rec: process.env.REC_API_URL || "http://127.0.0.1:8083",
  not: process.env.NOT_API_URL || "http://127.0.0.1:8088",
  msg: process.env.MSG_API_URL || "http://127.0.0.1:8085",
  net: process.env.NET_API_URL || "http://127.0.0.1:8092",
  search: process.env.JOB_SEARCH_API_URL || "http://127.0.0.1:8080",
});

async function readBinary(request: NextRequest, maxBytes: number): Promise<ArrayBuffer> {
  if (Number(request.headers.get("content-length")) > maxBytes) throw new BodyLimitError();
  const reader = request.body?.getReader();
  const bytes = new Uint8Array(maxBytes);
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
const accountPath = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
const accountPattern = new RegExp(`^${accountPath}$`, "i");
const candidatePath = new RegExp(`^candidate-directory(?:/${accountPath}(?:/(?:portrait|career))?)?$`, "i");
const networkProfilePath = new RegExp(`^network/${accountPath}/(?:stats|relationship)$`, "i");
const followPath = new RegExp(`^follows/USER/${accountPath}$`, "i");

async function proxy(request: NextRequest, context: Context) {
  const { service, path } = await context.params;
  const config = bases();
  if (!Object.hasOwn(config, service))
    return apiProblem(404, "Không tìm thấy dịch vụ.");
  if (!path.length || path.some((part) => !/^[a-zA-Z0-9_-]+$/.test(part)))
    return apiProblem(400, "Đường dẫn API không hợp lệ.");
  if (service === "search" && request.method !== "GET")
    return apiProblem(405, "Tìm kiếm chỉ hỗ trợ đọc dữ liệu.");
  const profileCatalogCollection = service === "pro" &&
    /^me\/(experiences|education|skills)$/.test(path.join("/"));
  const profileCatalogEntry = service === "pro" &&
    new RegExp(`^me/(experiences|education|skills)/${accountPath}$`, "i").test(path.join("/"));
  const ownProfileCatalog = profileCatalogCollection || profileCatalogEntry;
  if (service === "gov") {
    const endpoint = path.join("/");
    const allowed = request.method === "GET"
      ? new RegExp(`^admin/reports(?:/(?:summary|${accountPath}))?$`, "i").test(endpoint)
      : request.method === "POST" && (endpoint === "reports" ||
        new RegExp(`^gov/moderation-cases/${accountPath}/decisions$`, "i").test(endpoint));
    if (!allowed) return apiProblem(404, "Không tìm thấy API báo cáo vi phạm.");
  }
  if (service === "pro") {
    const profile = path.join("/") === "me/profile";
    const directory = candidatePath.test(path.join("/"));
    if (!profile && !directory && !ownProfileCatalog)
      return apiProblem(404, "Không tìm thấy API hồ sơ.");
    const methods = profile ? ["GET", "PATCH"] : directory ? ["GET"]
      : profileCatalogCollection ? ["GET", "POST"]
      : path[1] === "skills" ? ["DELETE"] : ["PUT", "DELETE"];
    if (!methods.includes(request.method))
      return apiProblem(405, "Phương thức không được hỗ trợ.");
  }
  if (service === "net") {
    const batch = path.join("/") === "network/relationships/batch";
    const overview = path.join("/") === "network/overview";
    const follow = followPath.test(path.join("/"));
    const networkProfile = networkProfilePath.test(path.join("/"));
    if (!batch && !follow && !overview && !networkProfile) return apiProblem(404, "Không tìm thấy API mạng lưới.");
    const methods = overview || networkProfile ? ["GET"] : batch ? ["POST"] : ["PUT", "DELETE"];
    if (!methods.includes(request.method))
      return apiProblem(405, "Phương thức không được hỗ trợ.");
  }
  if (service === "not" && !/^me\/notifications(?:\/(?:unread|read-all|[a-f0-9-]{36}(?:\/read)?))?$/i.test(path.join("/")))
    return apiProblem(404, "Không tìm thấy API thông báo.");
  const requestSocketTicket = service === "msg" && path.join("/") === "recruitment/socket-ticket";
  const openDirectoryChat = service === "msg" && path.join("/") === "recruitment/directory-conversations";
  if (openDirectoryChat && request.method !== "POST")
    return apiProblem(405, "Phương thức không được hỗ trợ.");
  if (requestSocketTicket && request.method !== "POST")
    return apiProblem(405, "Phương thức không được hỗ trợ.");
  if (service === "msg" && !requestSocketTicket && !openDirectoryChat) {
    if (!/^recruitment\/conversations(?:\/[a-f0-9-]{36}\/(?:messages|read))?$/i.test(path.join("/")))
      return apiProblem(404, "Không tìm thấy API trò chuyện.");
    if (request.method !== "GET" && request.method !== "POST")
      return apiProblem(405, "Phương thức không được hỗ trợ.");
  }
  const write = request.method !== "GET";
  const candidatePortrait = service === "pro" && path[0] === "candidate-directory" && path[2] === "portrait";
  const recPath = service === "rec" ? path.join("/") : "";
  const requestType = request.headers.get("content-type") ?? "";
  const orgPath = service === "org" ? path.join("/") : "";
  const uploadPostImage = service === "feed" && request.method === "POST" &&
    path.join("/") === "posts" && /^multipart\/form-data;/i.test(requestType);
  const postImage = service === "feed" && !write &&
    new RegExp(`^posts/${accountPath}/image$`, "i").test(path.join("/"));
  const uploadVerification = request.method === "POST" && /^multipart\/form-data;/i.test(requestType) &&
    new RegExp(`^companies/${accountPath}/verification$`, "i").test(orgPath);
  const verificationDocument = !write &&
    new RegExp(`^companies/${accountPath}/verification/documents/${accountPath}$`, "i").test(orgPath);
  const companyLogo = service === "org" && !write && path.length === 3 &&
    path[0] === "companies" && path[1] === "logos" && /^[a-f0-9-]{36}$/i.test(path[2]);
  const uploadCv = request.method === "POST" && recPath === "me/cvs";
  const uploadLetter = request.method === "POST" &&
    /^applications\/[a-f0-9-]{36}\/interview-invitations$/i.test(recPath);
  const downloadLetter = !write && /^me\/interview-invitations\/[a-f0-9-]{36}\/attachment$/i.test(recPath);
  const downloadApplications = !write &&
    /^jobs\/[a-f0-9-]{36}\/applications\/export$/i.test(recPath);
  const downloadCv = request.method === "GET" &&
    (/^me\/cvs\/[a-f0-9-]{36}\/content$/i.test(recPath) ||
     /^applications\/[a-f0-9-]{36}\/cv$/i.test(recPath));
  const contentType = uploadCv ? "application/octet-stream" : uploadLetter || uploadVerification || uploadPostImage ? "multipart/form-data" : "application/json";
  if (
    write &&
    (!validWriteOrigin(request) ||
      requestType.split(";")[0].trim().toLowerCase() !== contentType)
  )
    return apiProblem(403, "Yêu cầu không hợp lệ.");
  const token = request.cookies.get(accessCookie)?.value;
  const jobRead = service === "search" || (service === "rec" && !write && path[0] === "jobs");
  if ((jobRead || write || verificationDocument || service === "gov" || service === "pro" || service === "not" || service === "msg" || service === "net" || downloadCv || downloadLetter || recPath === "me/cvs") && !token)
    return apiProblem(401, "Đăng nhập để tiếp tục thao tác này.");
  const headers = new Headers({ Accept: "application/json" });
  if (requestSocketTicket) headers.set("Origin", request.headers.get("origin")!);
  if (token && service !== "search" && service !== "net") headers.set("Authorization", `Bearer ${token}`);
  let body: string | ArrayBuffer | undefined;
  if (uploadCv) {
    const name = request.headers.get("X-CV-Name");
    if (!name || name.length > 3072) return apiProblem(400, "Tên tệp CV không hợp lệ.");
    try {
      body = await readBinary(request, MAX_CV_BYTES);
    } catch (error) {
      return error instanceof BodyLimitError
        ? apiProblem(413, "Tệp CV vượt quá 5 MB.")
        : apiProblem(400, "Không thể đọc tệp CV.");
    }
    headers.set("Content-Type", contentType);
    headers.set("X-CV-Name", name);
  } else if (uploadPostImage) {
    try {
      body = await readBinary(request, MAX_POST_IMAGE_BYTES + 100_000);
    } catch (error) {
      return error instanceof BodyLimitError
        ? apiProblem(413, "Ảnh vượt quá 5 MB.")
        : apiProblem(400, "Không thể đọc ảnh bài viết.");
    }
    headers.set("Content-Type", requestType);
  } else if (uploadVerification) {
    try {
      body = await readBinary(request, 5 * 1024 * 1024 + 100_000);
    } catch (error) {
      return error instanceof BodyLimitError
        ? apiProblem(413, "Tệp xác minh vượt quá 5 MB.")
        : apiProblem(400, "Không thể đọc tệp xác minh.");
    }
    headers.set("Content-Type", requestType);
  } else if (uploadLetter) {
    const key = request.headers.get("Idempotency-Key");
    if (!key || !/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(key))
      return apiProblem(400, "Mã gửi thư mời không hợp lệ.");
    try {
      body = await readBinary(request, MAX_CV_BYTES + 100_000);
    } catch (error) {
      return error instanceof BodyLimitError
        ? apiProblem(413, "Tệp thư mời vượt quá 5 MB.")
        : apiProblem(400, "Không thể đọc tệp thư mời.");
    }
    headers.set("Content-Type", requestType);
    headers.set("Idempotency-Key", key);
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
    const needsAccountId = service === "net" || ownProfileCatalog;
    if (token && service !== "gov" && (jobRead || service === "msg" || needsAccountId || process.env.IAM_AUTH_MODE === "oidc")) {
      const session = await iamSession(token);
      const account = (needsAccountId || service === "msg") && session.ok
        ? JSON.parse(await readLimitedText(session, 32768))
        : null;
      if (!account && session.body && !session.bodyUsed) await session.body.cancel();
      if (session.status === 401 || session.status === 403)
        return apiProblem(401, "Phiên đăng nhập đã hết hiệu lực.");
      if (!session.ok)
        return apiProblem(503, "Không thể xác minh phiên đăng nhập với IAM.");
      if (needsAccountId) {
        const id = account?.accountId ?? account?.id;
        if (typeof id !== "string" || !accountPattern.test(id))
          return apiProblem(401, "Không xác định được tài khoản.");
        headers.set(ownProfileCatalog ? "X-Account-Id" : "X-User-Id", id);
      }
      if (service === "msg" && Array.isArray(account?.roles) &&
          account.roles.some((role: unknown) => typeof role === "string" &&
            ["company", "employer"].includes(role.toLowerCase()))) {
        const url = upstreamUrl(config.org, "/api/v1/companies/managed/list");
        url.searchParams.set("size", "50");
        for (let page = 0; ; page++) {
          url.searchParams.set("page", String(page));
          const managed = await fetch(url, {
            headers: { Authorization: `Bearer ${token}`, Accept: "application/json" },
            redirect: "error", cache: "no-store", signal: AbortSignal.timeout(5000),
          });
          if (!managed.ok) {
            await managed.body?.cancel();
            return apiProblem(503, "Chưa kiểm tra được quyền doanh nghiệp.");
          }
          const result = JSON.parse(await readLimitedText(managed, 262144));
          if (result.items.some((entry: { company: { canRecruit: boolean } }) => entry.company.canRecruit)) break;
          if (page + 1 >= result.totalPages)
            return apiProblem(403, "Doanh nghiệp cần được phê duyệt trước khi sử dụng hộp thư.");
        }
      }
    }
    const url = upstreamUrl(
      config[service as keyof typeof config],
      `/api/v1/${path.join("/")}`,
    );
    url.search = request.nextUrl.search;
    if (postImage) {
      const result = await fetch(url, {
        headers: { Accept: "image/jpeg, image/png" },
        redirect: "error",
        cache: "no-store",
        signal: AbortSignal.timeout(5000),
      });
      const type = result.headers.get("Content-Type") ?? "";
      if (!result.ok || !["image/jpeg", "image/png"].includes(type)) {
        await result.body?.cancel();
        return apiProblem(result.ok ? 502 : result.status, "Không thể tải ảnh bài viết.");
      }
      return new NextResponse(result.body, {
        headers: { ...noStore, "Content-Type": type, "X-Content-Type-Options": "nosniff" },
      });
    }
    if (companyLogo || candidatePortrait) {
      const imageType = companyLogo ? "image/png" : "image/jpeg";
      const imageHeaders = companyLogo ? new Headers() : headers;
      imageHeaders.set("Accept", imageType);
      const result = await fetch(url, {
        headers: imageHeaders,
        redirect: "error",
        cache: "no-store",
        signal: AbortSignal.timeout(5000),
      });
      if (!result.ok || result.headers.get("Content-Type") !== imageType) {
        if (result.body) await result.body.cancel();
        return apiProblem(result.ok ? 502 : result.status, "Không thể tải hình ảnh.");
      }
      return new NextResponse(result.body, {
        headers: {
          ...noStore,
          "Content-Type": imageType,
          "X-Content-Type-Options": "nosniff",
        },
      });
    }
    if (verificationDocument) {
      headers.set("Accept", "application/pdf, image/png, image/jpeg");
      const result = await fetch(url, {
        headers, redirect: "error", cache: "no-store", signal: AbortSignal.timeout(15000),
      });
      const type = result.headers.get("Content-Type") ?? "";
      if (!result.ok || !["application/pdf", "image/png", "image/jpeg"].includes(type)) {
        await result.body?.cancel();
        return apiProblem(result.ok ? 502 : result.status, "Không thể mở giấy tờ xác minh.");
      }
      return new NextResponse(result.body, {
        headers: {
          ...noStore,
          "Content-Type": type,
          "Content-Disposition": result.headers.get("Content-Disposition") || "inline",
          "X-Content-Type-Options": "nosniff",
          "Content-Security-Policy": "sandbox; default-src 'none'",
        },
      });
    }
    if (downloadCv || downloadLetter || downloadApplications) {
      if (downloadApplications) headers.set("Accept", "text/csv, application/json");
      const result = await fetch(url, {
        headers,
        redirect: "error",
        cache: "no-store",
        signal: AbortSignal.timeout(15000),
      });
      if (!result.ok) {
        if (result.body) await result.body.cancel();
        if (downloadApplications)
          return apiProblem(result.status, result.status === 403
            ? "Bạn không có quyền xuất danh sách ứng viên của tin này."
            : "Không thể xuất danh sách ứng viên. Vui lòng thử lại.");
        return apiProblem(result.status, downloadLetter ? "Không thể tải tệp thư mời." : "Không thể tải tệp CV.");
      }
      if (downloadApplications && result.headers.get("Content-Type")?.split(";")[0] !== "text/csv") {
        if (result.body) await result.body.cancel();
        return apiProblem(502, "Dịch vụ trả tệp danh sách ứng viên không hợp lệ.");
      }
      const attachment = new Headers(noStore);
      attachment.set("Content-Type", downloadApplications ? "text/csv; charset=utf-8" : "application/octet-stream");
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
