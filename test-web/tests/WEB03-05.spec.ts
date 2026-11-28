import { test } from "@playwright/test";
import { caseTitle, runCase } from "./support/cases";

test(caseTitle("WEB03-05"), async ({ page }, testInfo) => {
  await runCase("WEB03-05", page, testInfo);
});
