import type { Page } from "@playwright/test";

/** Give feature tests an explicitly approved employer without changing demo defaults. */
export async function approveCompanyFixture(page: Page) {
  await page.evaluate(() => {
    const key = "aresa.frontend.v1";
    const data = JSON.parse(localStorage.getItem(key)!);
    const request = data.requests.find(
      (item: { id: string }) => item.id === "req1",
    );
    if (!request || data.session?.role !== "company") {
      throw new Error(
        "The approved company fixture requires an employer login.",
      );
    }
    data.company.verified = true;
    Object.assign(request, {
      company: data.company.name,
      companySlug: data.company.slug,
      kind: "Xác minh",
      status: "Đã phê duyệt",
      reason: "Hồ sơ doanh nghiệp đã được duyệt trong dữ liệu kiểm thử.",
      reviewedAt: new Date().toISOString(),
      reviewedBy: "admin@aresa.demo",
    });
    localStorage.setItem(key, JSON.stringify(data));
  });
  await page.reload();
}
