import { test } from "@playwright/test";
import { caseTitle, runCase } from "./support/cases";

test(caseTitle("WEB04-12"), async ({ page }, testInfo) => {
  await runCase("WEB04-12", page, testInfo);
});
