import type { Page } from "@playwright/test";

export async function fillApplicationInfo(page: Page) {
  await page.getByLabel("Số điện thoại").fill("0901234567");
  await page.getByLabel("Địa điểm làm việc ưa thích").selectOption("Đà Nẵng");
  await page.getByLabel("Kinh nghiệm chuyên môn").selectOption("3–5 năm");
  await page
    .getByRole("checkbox", { name: "Không có ngoại ngữ nào", exact: true })
    .check();
  await page
    .getByLabel("Thư xin việc")
    .fill("Tôi muốn đóng góp kinh nghiệm phát triển sản phẩm cho đội ngũ.");
}
