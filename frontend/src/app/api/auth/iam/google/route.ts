import { NextRequest, NextResponse } from "next/server";
import { ENVOY_BASE_URL } from "@/services/backend-api";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

export function GET(request: NextRequest) {
  const envoyBase = ENVOY_BASE_URL || request.nextUrl.origin;
  const destination = new URL("/oauth2/authorization/keycloak", envoyBase);
  const entry = request.nextUrl.searchParams.get("entry");
  if (
    entry &&
    [
      "google",
      "google-register",
      "google-company-register",
      "link-google",
      "register",
      "login",
      "company",
      "company-login",
      "admin",
    ].includes(entry)
  ) {
    destination.searchParams.set("entry", entry);
  }
  const next = request.nextUrl.searchParams.get("next");
  if (next && next.startsWith("/") && !next.startsWith("//")) {
    destination.searchParams.set("next", next);
  }
  return NextResponse.redirect(destination, 307);
}
