import { test } from "@playwright/test";
import { caseTitle, runCase } from "./support/cases";

test(caseTitle("WEB03-03"), async ({ page }, testInfo) => {
  await runCase("WEB03-03", page, testInfo);
});
