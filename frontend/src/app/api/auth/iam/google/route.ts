import { NextResponse } from "next/server";
import { apiProblem, upstreamUrl } from "@/lib/server-api";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

export function GET() {
  if (process.env.IAM_AUTH_MODE !== "oidc")
    return apiProblem(404, "Luồng IAM OIDC chưa được bật.");
  const base = process.env.IAM_API_URL;
  if (!base) return apiProblem(503, "Dịch vụ IAM chưa được cấu hình.");
  try {
    return NextResponse.redirect(upstreamUrl(base, "/api/v1/auth/google"), 307);
  } catch {
    return apiProblem(503, "Địa chỉ dịch vụ IAM không hợp lệ.");
  }
}
