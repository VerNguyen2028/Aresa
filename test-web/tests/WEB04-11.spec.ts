import { test } from "@playwright/test";
import { caseTitle, runCase } from "./support/cases";

test(caseTitle("WEB04-11"), async ({ page }, testInfo) => {
  await runCase("WEB04-11", page, testInfo);
});
