import { expect, test } from "@playwright/test";
import type { Page, TestInfo } from "@playwright/test";

type CaseResult = string | { status?: string; actual?: string } | void;
type LegacyCase = {
  id: string;
  description: string;
  run: (page: Page) => Promise<CaseResult>;
};

const candidateCompany = require("../../cases/candidate-company.cjs") as Record<
  string,
  LegacyCase[]
>;
const admin = require("../../cases/admin.cjs") as Record<string, LegacyCase[]>;

const cases = [
  ...Object.values(candidateCompany).flat(),
  ...Object.values(admin).flat(),
];

function findCase(id: string) {
  const item = cases.find((entry) => entry.id === id);
  if (!item) throw new Error(`Không tìm thấy test case ${id}`);
  return item;
}

export function caseTitle(id: string) {
  return `${id} — ${findCase(id).description}`;
}

export async function runCase(id: string, page: Page, testInfo: TestInfo) {
  const item = findCase(id);
  page.setDefaultTimeout(10000);
  page.setDefaultNavigationTimeout(15000);

  await page.goto("/login");
  await expect(page.getByRole("textbox", { name: /^Email/ })).toBeVisible();

  const actual = await item.run(page);

  if (actual && typeof actual === "object" && actual.status === "Pending") {
    await testInfo.attach("pending.json", {
      body: JSON.stringify(actual, null, 2),
      contentType: "application/json",
    });
    test.skip(true, actual.actual || "Chưa đủ điều kiện chạy đầu cuối.");
  }

  await expect(page.locator(".loading-shell")).toHaveCount(0);
}
