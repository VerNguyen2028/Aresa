import { defineConfig } from "@playwright/test";
import base from "./playwright.config";

process.env.ARESA_API_TESTS = "1";
export default defineConfig({
  ...base,
  testMatch: "api-*.spec.ts",
  testIgnore: [],
  outputDir: "test-results/api",
  reporter: [
    ["list"],
    ["html", { outputFolder: "playwright-report/api", open: "never" }],
  ],
  use: { ...base.use, baseURL: "http://127.0.0.1:3001" },
  webServer: {
    command: `"${process.execPath}" node_modules/next/dist/bin/next dev --hostname 127.0.0.1 --port 3001`,
    url: "http://127.0.0.1:3001",
    reuseExistingServer: false,
    timeout: 120000,
    env: {
      ARESA_API_TESTS: "1",
      NEXT_PUBLIC_DATA_SOURCE: "api",
      ORG_API_URL: "http://127.0.0.1:9134/org",
      REC_API_URL: "http://127.0.0.1:9134/rec",
      JOB_SEARCH_API_URL: "http://127.0.0.1:9134/search",
      IAM_API_URL: "http://127.0.0.1:9134/iam",
      IAM_AUTH_MODE: "password",
    },
  },
});
