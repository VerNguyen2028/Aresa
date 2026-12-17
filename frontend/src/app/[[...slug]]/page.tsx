import { cookies } from "next/headers";
import { notFound, redirect } from "next/navigation";
import { Suspense } from "react";
import { canVisitAsGuest, withReturnTo } from "@/lib/access";
import { findScreen } from "@/lib/routes";
import { accessCookie, iamSession } from "@/lib/server-api";
import ScreenRenderer from "@/features/screen-renderer";
import { Skeleton } from "@/components/ui";
type Props = { params: Promise<{ slug?: string[] }> };
export async function generateMetadata({ params }: Props) {
  const { slug } = await params;
  const screen = findScreen("/" + (slug?.join("/") ?? ""));
  return { title: screen?.title ?? "Aresa" };
}
export default async function Page({ params }: Props) {
  const { slug } = await params;
  const screen = findScreen("/" + (slug?.join("/") ?? ""));
  if (!screen) notFound();
  if (process.env.IAM_AUTH_MODE === "oidc" &&
      (screen.path === "/forgot-password" || screen.path === "/reset-password")) {
    redirect("/api/auth/iam/google?entry=forgot");
  }
  if (process.env.NEXT_PUBLIC_DATA_SOURCE === "api" && !canVisitAsGuest(screen.path)) {
    const token = (await cookies()).get(accessCookie)?.value;
    const session = token ? await iamSession(token).catch(() => null) : null;
    if (session?.body) await session.body.cancel();
    if (!session?.ok) {
      const entry = screen.area === "admin" ? "/admin" : "/login";
      const destination = withReturnTo(entry, screen.path);
      const unavailable = token && ![401, 403].includes(session?.status ?? 0);
      const url = new URL(destination, "http://aresa.local");
      if (unavailable) url.searchParams.set("auth_error", "AUTH_SESSION_UNAVAILABLE");
      redirect(url.pathname + url.search);
    }
  }
  return (
    <Suspense fallback={<Skeleton />}>
      <ScreenRenderer screen={screen} />
    </Suspense>
  );
}
