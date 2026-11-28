import { test } from "@playwright/test";
import { caseTitle, runCase } from "./support/cases";

test(caseTitle("WEB02-03"), async ({ page }, testInfo) => {
  await runCase("WEB02-03", page, testInfo);
});
