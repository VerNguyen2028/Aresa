import { test } from "@playwright/test";
import { caseTitle, runCase } from "./support/cases";

test(caseTitle("WEB03-10"), async ({ page }, testInfo) => {
  await runCase("WEB03-10", page, testInfo);
});
