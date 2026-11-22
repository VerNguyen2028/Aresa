import { NextRequest, NextResponse } from "next/server";
import {
  accessCookie,
  apiProblem,
  BodyLimitError,
  noStore,
  readLimitedText,
  upstreamUrl,
  validWriteOrigin,
} from "@/lib/server-api";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

type Identity = { id: string; name: string; email: string; roles: string[] };
type OidcSession = {
  accountId: string;
  displayName?: string | null;
  email?: string | null;
  roles?: unknown;
};
const oidcMode = process.env.IAM_AUTH_MODE === "oidc";

function normalizedRole(value: string) {
  switch (value.toUpperCase()) {
    case "ADMIN":
      return "admin";
    case "COMPANY":
    case "EMPLOYER":
      return "company";
    case "USER":
    case "MEMBER":
      return "member";
    default:
      return null;
  }
}

function oidcIdentity(value: unknown): Identity {
  const session = value as OidcSession;
  const roles = Array.isArray(session?.roles)
    ? session.roles
        .filter((role): role is string => typeof role === "string")
        .map(normalizedRole)
        .filter((role) => role !== null)
    : [];
  const email = session?.email?.trim() || "";
  const name = session?.displayName?.trim() || email.split("@")[0] || "Aresa";
  return identity({ id: session?.accountId, name, email, roles });
}
function identity(value: unknown): Identity {
  const user = value as Identity;
  if (
    !user ||
    typeof user.id !== "string" ||
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(
      user.id,
    ) ||
    typeof user.name !== "string" ||
    !user.name.trim() ||
    user.name.length > 200 ||
    typeof user.email !== "string" ||
    !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(user.email) ||
    !Array.isArray(user.roles) ||
    !user.roles.some((role) => ["member", "company", "admin"].includes(role))
  )
    throw new Error("Invalid IAM identity");
  return {
    id: user.id,
    name: user.name,
    email: user.email,
    roles: user.roles.filter((role) =>
      ["member", "company", "admin"].includes(role),
    ),
  };
}
async function iam(path: string, init: RequestInit) {
  const base = process.env.IAM_API_URL;
  if (!base) return apiProblem(503, "Dịch vụ đăng nhập chưa được cấu hình.");
  const response = await fetch(upstreamUrl(base, `/api/v1/auth${path}`), {
    ...init,
    cache: "no-store",
    redirect: "error",
    signal: AbortSignal.timeout(15000),
  });
  return response;
}
async function currentUser(token: string) {
  const response = await iam("/me", {
    headers: { Authorization: `Bearer ${token}`, Accept: "application/json" },
  });
  if (!response.ok) return response;
  return identity(JSON.parse(await readLimitedText(response, 32768)));
}
async function currentOidcUser(token: string) {
  const response = await iam("/session", {
    headers: {
      Cookie: `${accessCookie}=${token}`,
      Accept: "application/json",
    },
  });
  if (!response.ok) return response;
  return oidcIdentity(JSON.parse(await readLimitedText(response, 32768)));
}
export async function GET(request: NextRequest) {
  const token = request.cookies.get(accessCookie)?.value;
  if (!token) return NextResponse.json({ user: null }, { headers: noStore });
  try {
    const user = oidcMode
      ? await currentOidcUser(token)
      : await currentUser(token);
    if (user instanceof Response) {
      if ([401, 403].includes(user.status)) {
        const result = NextResponse.json({ user: null }, { headers: noStore });
        result.cookies.set(accessCookie, "", { path: "/", maxAge: 0 });
        return result;
      }
      return apiProblem(
        503,
        "Không thể xác minh phiên đăng nhập. Vui lòng thử lại.",
      );
    }
    return NextResponse.json({ user }, { headers: noStore });
  } catch {
    return apiProblem(503, "Không thể kết nối dịch vụ đăng nhập.");
  }
}
async function authenticate(request: NextRequest, register: boolean) {
  if (oidcMode)
    return apiProblem(
      405,
      "IAM hiện dùng đăng nhập Google qua Keycloak; hãy chọn nút đăng nhập IAM.",
    );
  if (
    !validWriteOrigin(request) ||
    !request.headers.get("content-type")?.startsWith("application/json")
  )
    return apiProblem(403, "Yêu cầu đăng nhập không hợp lệ.");
  if (!process.env.IAM_API_URL)
    return apiProblem(503, "Dịch vụ đăng nhập chưa được cấu hình.");
  let input: Record<string, unknown>;
  try {
    const parsed: unknown = JSON.parse(await readLimitedText(request, 16384));
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed))
      return apiProblem(400, "Thông tin đăng nhập không hợp lệ.");
    input = parsed as Record<string, unknown>;
  } catch (error) {
    return error instanceof BodyLimitError
      ? apiProblem(413, "Nội dung yêu cầu quá lớn.")
      : apiProblem(400, "Nội dung JSON không hợp lệ.");
  }
  try {
    if (
      typeof input.email !== "string" ||
      !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(input.email) ||
      input.email.length > 254 ||
      typeof input.password !== "string" ||
      !input.password ||
      input.password.length > 1024
    )
      return apiProblem(400, "Email hoặc mật khẩu không hợp lệ.");
    if (input.entry !== undefined && (register || input.entry !== "admin"))
      return apiProblem(400, "Cửa đăng nhập không hợp lệ.");
    if (
      register &&
      (typeof input.name !== "string" ||
        !input.name.trim() ||
        input.name.length > 200 ||
        typeof input.role !== "string" ||
        !["member", "company"].includes(input.role))
    )
      return apiProblem(400, "Thông tin đăng ký không hợp lệ.");
    const response = await iam(register ? "/register" : "/login", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Accept: "application/json",
      },
      body: JSON.stringify(
        register
          ? {
              name: (input.name as string).trim(),
              email: input.email.trim(),
              password: input.password,
              role: input.role,
            }
          : { email: input.email.trim(), password: input.password },
      ),
    });
    if (!response.ok)
      return apiProblem(
        response.status,
        response.status === 401
          ? "Email hoặc mật khẩu chưa đúng."
          : "Chưa thể đăng nhập hoặc đăng ký tài khoản.",
      );
    const result = JSON.parse(await readLimitedText(response, 32768)) as {
      accessToken?: string;
      expiresIn?: number;
    };
    if (!result || typeof result !== "object")
      return apiProblem(502, "Dịch vụ đăng nhập trả phiên không hợp lệ.");
    if (
      typeof result.accessToken !== "string" ||
      !/^[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+$/.test(
        result.accessToken,
      ) ||
      result.accessToken.length > 16000
    )
      return apiProblem(502, "Dịch vụ đăng nhập trả phiên không hợp lệ.");
    const user = await currentUser(result.accessToken);
    if (user instanceof Response)
      return apiProblem(401, "Không thể xác minh tài khoản đăng nhập.");
    if (input.entry === "admin" && !user.roles.includes("admin"))
      return apiProblem(403, "Tài khoản này không có quyền quản trị hệ thống.");
    if (input.entry !== "admin" && user.roles.includes("admin"))
      return apiProblem(
        403,
        "Vui lòng đăng nhập tài khoản quản trị tại /admin.",
      );
    const out = NextResponse.json({ user }, { headers: noStore });
    const maxAge =
      typeof result.expiresIn === "number" && Number.isFinite(result.expiresIn)
        ? Math.min(28800, Math.max(1, Math.floor(result.expiresIn)))
        : 3600;
    out.cookies.set(accessCookie, result.accessToken, {
      httpOnly: true,
      sameSite: "lax",
      secure: request.nextUrl.protocol === "https:",
      path: "/",
      maxAge,
    });
    return out;
  } catch {
    return apiProblem(503, "Không thể kết nối dịch vụ đăng nhập.");
  }
}
export const POST = (request: NextRequest) => authenticate(request, false);
export const PUT = (request: NextRequest) => authenticate(request, true);
export async function DELETE(request: NextRequest) {
  if (!validWriteOrigin(request))
    return apiProblem(403, "Yêu cầu đăng xuất không hợp lệ.");
  const token = request.cookies.get(accessCookie)?.value;
  if (oidcMode && token) {
    try {
      const csrf = await iam("/csrf", {
        headers: {
          Cookie: `${accessCookie}=${token}`,
          Accept: "application/json",
        },
      });
      if (csrf.ok) {
        const value = JSON.parse(await readLimitedText(csrf, 32768)) as {
          headerName?: string;
          token?: string;
        };
        if (
          value.headerName === "X-XSRF-TOKEN" &&
          typeof value.token === "string" &&
          value.token.length <= 512
        ) {
          await iam("/logout", {
            method: "POST",
            headers: {
              Cookie: `${accessCookie}=${token}; XSRF-TOKEN=${value.token}`,
              "X-XSRF-TOKEN": value.token,
              Accept: "application/json",
            },
          });
        }
      }
    } catch {
      // The browser cookie is still cleared so a temporarily unavailable IAM
      // cannot trap the user in a broken local session.
    }
  }
  const out = NextResponse.json({ user: null }, { headers: noStore });
  out.cookies.set(accessCookie, "", {
    httpOnly: true,
    sameSite: "lax",
    secure: request.nextUrl.protocol === "https:",
    path: "/",
    maxAge: 0,
  });
  return out;
}
