import { defineConfig } from "@playwright/test";
import base from "./playwright.config";

process.env.NEXT_PUBLIC_DATA_SOURCE = "local";
export default defineConfig({
  ...base,
  testMatch: "interview-invitation.spec.ts",
  outputDir: "test-results/interview-invitation",
  reporter: [
    ["list"],
    [
      "html",
      { outputFolder: "playwright-report/interview-invitation", open: "never" },
    ],
  ],
  use: {
    ...base.use,
    baseURL: "http://127.0.0.1:3005",
    timezoneId: "Asia/Ho_Chi_Minh",
  },
  webServer: {
    command: `"${process.execPath}" node_modules/next/dist/bin/next dev --hostname 127.0.0.1 --port 3005`,
    url: "http://127.0.0.1:3005",
    reuseExistingServer: false,
    timeout: 120000,
    env: { NEXT_PUBLIC_DATA_SOURCE: "local", ARESA_API_TESTS: "1" },
  },
});
