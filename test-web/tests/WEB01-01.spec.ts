import { test } from "@playwright/test";
import { caseTitle, runCase } from "./support/cases";

test(caseTitle("WEB01-01"), async ({ page }, testInfo) => {
  await runCase("WEB01-01", page, testInfo);
});
