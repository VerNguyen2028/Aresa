import { test } from "@playwright/test";
import { caseTitle, runCase } from "./support/cases";

test(caseTitle("WEB03-11"), async ({ page }, testInfo) => {
  await runCase("WEB03-11", page, testInfo);
});
