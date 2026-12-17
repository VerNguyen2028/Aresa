import { findScreen } from "./routes";
import type { Screen } from "./routes";
import type { Role } from "@/types";

const guestPaths = new Set([
  "/",
  "/login",
  "/register",
  "/forgot-password",
  "/reset-password",
  "/admin",
]);

export const isPublicFeedPost = (path: string) =>
  process.env.NEXT_PUBLIC_DATA_SOURCE === "api" && path === "/posts/detail";

export const canVisitAsGuest = (path: string) =>
  guestPaths.has(path) || isPublicFeedPost(path);

export function safeReturnTo(value: string | null | undefined): string | null {
  if (
    !value?.startsWith("/") ||
    value.startsWith("//") ||
    /[\\\u0000-\u001f\u007f]/.test(value)
  )
    return null;
  try {
    const url = new URL(value, "https://aresa.local");
    const screen = findScreen(url.pathname);
    if (
      url.origin !== "https://aresa.local" ||
      !screen ||
      screen.area === "auth" ||
      screen.area === "public"
    )
      return null;
    return url.pathname + url.search + url.hash;
  } catch {
    return null;
  }
}

export function withReturnTo(path: string, value: string | null | undefined) {
  const next = safeReturnTo(value);
  return next ? `${path}?next=${encodeURIComponent(next)}` : path;
}

export const loginHref = (returnTo: string) => withReturnTo("/login", returnTo);

export const landingHref = (returnTo: string) => withReturnTo("/", returnTo);

export const signedInHome = (role: "member" | "company" | "admin") =>
  role === "admin" ? "/admin" : role === "company" ? "/company/jobs" : "/feed";

export const canAccessScreen = (role: Role, screen: Screen) =>
  isPublicFeedPost(screen.path) ||
  (role === "admin" && process.env.NEXT_PUBLIC_DATA_SOURCE === "api" && screen.path === "/companies/lumi") ||
  screen.area === role ||
  (screen.area === "auth" &&
    (role === "member" ||
      (process.env.NEXT_PUBLIC_DATA_SOURCE === "api" && screen.mode === "verify") ||
      !["verify", "onboarding"].includes(screen.mode ?? "")));

export function signedInDestination(role: Role, value?: string | null) {
  const destination = safeReturnTo(value);
  const screen = destination
    ? findScreen(new URL(destination, "https://aresa.local").pathname)
    : undefined;
  return screen && canAccessScreen(role, screen)
    ? destination!
    : signedInHome(role);
}
