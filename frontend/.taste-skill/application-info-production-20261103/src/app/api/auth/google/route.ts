import { randomBytes, timingSafeEqual } from "node:crypto";
import { OAuth2Client } from "google-auth-library";
import { NextRequest, NextResponse } from "next/server";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";
const verifier = new OAuth2Client();
const cookieName = "aresa_google_nonce";
const clientId = () => process.env.GOOGLE_CLIENT_ID?.trim();
const noStore = { "Cache-Control": "no-store" };

export async function GET(request: NextRequest) {
  const id = clientId();
  if (!id) return NextResponse.json({ clientId: null }, { headers: noStore });
  const nonce = randomBytes(32).toString("base64url");
  const response = NextResponse.json(
    { clientId: id, nonce },
    { headers: noStore },
  );
  response.cookies.set(cookieName, nonce, {
    httpOnly: true,
    sameSite: "strict",
    secure: request.nextUrl.protocol === "https:",
    path: "/api/auth/google",
    maxAge: 600,
  });
  return response;
}

// Identity verification only. Application sessions and authorization remain demo-only
// until the backend replaces the localStorage adapter.
export async function POST(request: NextRequest) {
  // Next.js normalizes loopback names in nextUrl. Use the actual Host, including
  // port, to support localhost and 127.0.0.1 without allowing cross-origin calls.
  const origin = `${request.nextUrl.protocol}//${request.headers.get("host")}`;
  if (
    request.headers.get("origin") !== origin ||
    !request.headers.get("content-type")?.startsWith("application/json")
  ) {
    return NextResponse.json(
      { error: "Yêu cầu đăng nhập không hợp lệ." },
      { status: 403, headers: noStore },
    );
  }
  const id = clientId();
  if (!id) {
    return NextResponse.json(
      { error: "Đăng nhập Google chưa được cấu hình." },
      { status: 503, headers: noStore },
    );
  }
  try {
    const body = await request.text();
    if (body.length > 16000) throw new Error("Oversized credential");
    const { credential } = JSON.parse(body);
    const nonce = request.cookies.get(cookieName)?.value;
    if (typeof credential !== "string" || !credential || !nonce)
      throw new Error("Missing credential");
    const ticket = await verifier.verifyIdToken({
      idToken: credential,
      audience: id,
    });
    const payload = ticket.getPayload();
    const tokenNonce =
      payload && "nonce" in payload ? payload.nonce : undefined;
    if (
      !payload?.sub ||
      !payload.email ||
      !payload.email_verified ||
      typeof tokenNonce !== "string" ||
      Buffer.byteLength(tokenNonce) !== Buffer.byteLength(nonce) ||
      !timingSafeEqual(Buffer.from(tokenNonce), Buffer.from(nonce))
    )
      throw new Error("Invalid identity");
    const response = NextResponse.json(
      {
        user: {
          sub: payload.sub,
          email: payload.email,
          name: payload.name || payload.email.split("@")[0],
        },
      },
      { headers: noStore },
    );
    response.cookies.set(cookieName, "", {
      path: "/api/auth/google",
      maxAge: 0,
    });
    return response;
  } catch {
    return NextResponse.json(
      { error: "Không thể xác minh tài khoản Google. Vui lòng thử lại." },
      { status: 401, headers: noStore },
    );
  }
}
