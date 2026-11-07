import type { Page } from "@playwright/test";

export async function fillTestCredentials(
  page: Page,
  roleLabel = "Thành viên",
) {
  const accounts: Record<string, string> = {
    "Thành viên": "member",
    member: "member",
    "Doanh nghiệp": "company",
    company: "company",
    "Quản trị viên": "admin",
    admin: "admin",
  };
  const account = accounts[roleLabel];
  if (!account) throw new Error(`Unknown test account role: ${roleLabel}`);
  if (account === "admin" && new URL(page.url()).pathname !== "/admin")
    await page.goto("/admin");
  await page
    .getByRole("textbox", { name: /^Email/ })
    .fill(`${account}@aresa.demo`);
  await page.getByLabel(/^Mật khẩu/).fill("Aresa123!");
}
