import { NextRequest, NextResponse } from "next/server";
import { apiProblem, upstreamUrl } from "@/lib/server-api";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

export function GET(request: NextRequest) {
  if (process.env.IAM_AUTH_MODE !== "oidc")
    return apiProblem(404, "Luồng IAM OIDC chưa được bật.");
  const base = process.env.IAM_API_URL;
  if (!base) return apiProblem(503, "Dịch vụ IAM chưa được cấu hình.");
  try {
    const destination = upstreamUrl(base, "/api/v1/auth/google");
    const entry = request.nextUrl.searchParams.get("entry");
    const localLogin = process.env.NEXT_PUBLIC_IAM_LOGIN_PROVIDER === "keycloak";
    const googleEntry = entry && ["google", "google-register", "google-company-register"].includes(entry);
    const emailEntry = entry === "forgot" || entry === "verify-email";
    if (entry && (googleEntry || emailEntry || (localLogin && ["register", "company", "company-login", "admin"].includes(entry)))) {
      destination.searchParams.set("entry", entry);
    }
    const response = NextResponse.redirect(destination, 307);
    if (localLogin) {
      // Presentation preference for the hosted form. IAM uses its own OIDC transaction for authorization.
      const view = googleEntry || (entry && ["admin", "register", "company", "company-login"].includes(entry))
        ? entry
        : "login";
      response.cookies.set("aresa_auth_view", view, {
        path: "/realms/aresa-iam/",
        sameSite: "lax",
        secure: request.nextUrl.protocol === "https:",
        maxAge: 600,
      });
    }
    return response;
  } catch {
    return apiProblem(503, "Địa chỉ dịch vụ IAM không hợp lệ.");
  }
}
