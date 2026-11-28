import { test } from "@playwright/test";
import { caseTitle, runCase } from "./support/cases";

test(caseTitle("WEB02-07"), async ({ page }, testInfo) => {
  await runCase("WEB02-07", page, testInfo);
});
