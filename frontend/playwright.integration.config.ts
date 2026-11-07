import { defineConfig } from "@playwright/test";
import base from "./playwright.config";

export default defineConfig({
  ...base,
  testDir: "./tests/integration-gaps",
  testIgnore: [],
  outputDir: "./test-results/integration-gaps",
  reporter: [
    ["list"],
    [
      "html",
      { outputFolder: "playwright-report/integration-gaps", open: "never" },
    ],
  ],
  metadata: {
    scope: "Production acceptance: các tính năng đang chờ nối backend",
  },
});
