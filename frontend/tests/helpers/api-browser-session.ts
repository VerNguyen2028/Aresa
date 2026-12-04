import { test as base } from "@playwright/test";
import { createServer } from "node:http";

const testToken = "api-browser-fixture-session";

// Browser routing mocks the client-side identity. This server verifies the
// test cookie for Next.js requests that run before the browser renders.
export const test = base.extend<{}, { mockIam: void }>({
  mockIam: [async ({}, use) => {
    const server = createServer((request, response) => {
      const valid = request.url === "/iam/api/v1/auth/me" &&
        request.headers.authorization === `Bearer ${testToken}`;
      response.writeHead(valid ? 200 : 401, { "Content-Type": "application/json" });
      response.end(JSON.stringify(valid ? {
        id: "540a9252-67bd-4df8-84be-4f008315c932",
        name: "Tài khoản kiểm thử",
        email: "candidate@aresa.test",
        roles: ["member"],
      } : { detail: "Invalid session" }));
    });
    await new Promise<void>((resolve, reject) => {
      server.once("error", reject);
      server.listen(9134, "127.0.0.1", resolve);
    });
    try {
      await use();
    } finally {
      await new Promise<void>((resolve, reject) =>
        server.close((error) => (error ? reject(error) : resolve())),
      );
    }
  }, { scope: "worker" }],
  page: async ({ page, baseURL, mockIam: _mockIam }, use) => {
    await page.context().addCookies([{
      name: "aresa_api_access",
      value: testToken,
      url: baseURL!,
      httpOnly: true,
    }]);
    await use(page);
  },
});
