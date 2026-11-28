import { test } from "@playwright/test";
import { caseTitle, runCase } from "./support/cases";

test(caseTitle("WEB01-07"), async ({ page }, testInfo) => {
  await runCase("WEB01-07", page, testInfo);
});
