import { chromium } from "@playwright/test";
import { mkdir } from "node:fs/promises";
const out = new URL("../../outputs/aresa-preview/", import.meta.url);
await mkdir(out, { recursive: true });
const browser = await chromium.launch({ channel: "chrome", headless: true });
const page = await browser.newPage({
  viewport: { width: 1440, height: 1100 },
  deviceScaleFactor: 1,
});
await page.goto("http://127.0.0.1:3000/feed");
await page.locator(".post-card").first().waitFor();
await page.evaluate(() => document.fonts.ready);
await page.screenshot({
  path: new URL("01-bang-tin.png", out).pathname.replace(/^\/(\w:)/, "$1"),
  fullPage: true,
});
await page.getByRole("button", { name: "Mở menu tài khoản" }).click();
await page.screenshot({
  path: new URL("02-menu-tai-khoan.png", out).pathname.replace(
    /^\/(\w:)/,
    "$1",
  ),
});
await page.goto("http://127.0.0.1:3000/jobs");
await page.locator(".job-card").first().waitFor();
await page.screenshot({
  path: new URL("03-viec-lam.png", out).pathname.replace(/^\/(\w:)/, "$1"),
  fullPage: true,
});
await page.goto("http://127.0.0.1:3000/login");
await page.locator(".google-note").waitFor();
await page.screenshot({
  path: new URL("05-dang-nhap-google.png", out).pathname.replace(
    /^\/(\w:)/,
    "$1",
  ),
  fullPage: true,
});
await page.setViewportSize({ width: 390, height: 844 });
await page.goto("http://127.0.0.1:3000/feed");
await page.locator(".post-card").first().waitFor();
await page.screenshot({
  path: new URL("04-dien-thoai.png", out).pathname.replace(/^\/(\w:)/, "$1"),
  fullPage: true,
});
const overflow = [];
for (const path of [
  "/login",
  "/register",
  "/feed",
  "/jobs",
  "/jobs/detail?id=j1",
  "/profile",
  "/cv/analysis",
  "/messages?id=m1",
  "/settings",
  "/network",
]) {
  await page.goto("http://127.0.0.1:3000" + path);
  await page.locator("h1:visible").first().waitFor();
  const width = await page.evaluate(() => ({
    page: document.documentElement.scrollWidth,
    window: innerWidth,
  }));
  if (width.page > width.window) overflow.push({ path, ...width });
}
await browser.close();
console.log(JSON.stringify({ screenshots: out.pathname, overflow }));
if (overflow.length) process.exitCode = 1;
