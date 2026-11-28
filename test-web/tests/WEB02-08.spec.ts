import { test } from "@playwright/test";
import { caseTitle, runCase } from "./support/cases";

test(caseTitle("WEB02-08"), async ({ page }, testInfo) => {
  await runCase("WEB02-08", page, testInfo);
});
