import { defineConfig } from "@playwright/test";
import base from "./playwright.config";

process.env.NEXT_PUBLIC_DATA_SOURCE = "local";
export default defineConfig({
  ...base,
  testMatch: "job-lifecycle.spec.ts",
  outputDir: "test-results/job-lifecycle",
  reporter: [
    ["list"],
    [
      "html",
      { outputFolder: "playwright-report/job-lifecycle", open: "never" },
    ],
  ],
  use: {
    ...base.use,
    baseURL: "http://127.0.0.1:3004",
    timezoneId: "Asia/Ho_Chi_Minh",
  },
  webServer: {
    command: `"${process.execPath}" node_modules/next/dist/bin/next dev --hostname 127.0.0.1 --port 3004`,
    url: "http://127.0.0.1:3004",
    reuseExistingServer: false,
    timeout: 120000,
    env: { NEXT_PUBLIC_DATA_SOURCE: "local", ARESA_API_TESTS: "1" },
  },
});
