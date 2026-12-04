import { expect, test, type APIRequestContext } from "@playwright/test";
import { createServer, type Server } from "node:http";

test.skip(
  process.env.ARESA_API_TESTS !== "1",
  "Requires the explicitly enabled API-mode Next server and isolated mock backends.",
);
test.describe.configure({ mode: "serial" });

const user = {
  id: "540a9252-67bd-4df8-84be-4f008315c932",
  name: "Ứng viên kiểm thử API",
  email: "candidate@aresa.test",
  roles: ["member"],
};
const adminUser = {
  ...user,
  id: "740a9252-67bd-4df8-84be-4f008315c932",
  name: "Quản trị viên API",
  email: "admin@aresa.test",
  roles: ["admin"],
};
const applicationId = "640a9252-67bd-4df8-84be-4f008315c932";
const fixtureToken = (identity: typeof user) =>
  [
    Buffer.from(JSON.stringify({ alg: "RS256", kid: "test-only" })).toString(
      "base64url",
    ),
    Buffer.from(
      JSON.stringify({
        sub: identity.id,
        roles: identity.roles,
        exp: 4102444800,
      }),
    ).toString("base64url"),
    Buffer.from("test-fixture-signature").toString("base64url"),
  ].join(".");
const token = fixtureToken(user);
const adminToken = fixtureToken(adminUser);
type RecordedRequest = {
  method: string;
  path: string;
  authorization?: string;
  key?: string;
  body: string;
};
let server: Server;
let requests: RecordedRequest[] = [];
let revoked = false;

test.beforeAll(async () => {
  // This IAM mock checks a fixture by equality; it does not verify JWT signatures.
  server = createServer(async (request, response) => {
    const chunks: Buffer[] = [];
    for await (const chunk of request) chunks.push(Buffer.from(chunk));
    const body = Buffer.concat(chunks).toString("utf8");
    const path = request.url ?? "/";
    const authorization = request.headers.authorization;
    requests.push({
      method: request.method ?? "",
      path,
      authorization,
      key: request.headers["idempotency-key"] as string | undefined,
      body,
    });
    const send = (status: number, value: unknown) => {
      response.writeHead(status, { "Content-Type": "application/json" });
      response.end(JSON.stringify(value));
    };

    if (
      path === "/iam/api/v1/auth/login" ||
      path === "/iam/api/v1/auth/register"
    ) {
      const input = JSON.parse(body) as { email?: string };
      if (input.email === "denied@aresa.test")
        return send(401, { detail: "Internal IAM denial" });
      return send(200, {
        accessToken: input.email === adminUser.email ? adminToken : token,
        expiresIn: 3600,
      });
    }
    if (path === "/iam/api/v1/auth/me") {
      if (!revoked && authorization === `Bearer ${token}`)
        return send(200, user);
      if (!revoked && authorization === `Bearer ${adminToken}`)
        return send(200, adminUser);
      return send(401, { detail: "Invalid or expired access token" });
    }
    if (path === "/rec/api/v1/error-400") {
      return send(400, {
        title: "Bad Request",
        detail: "Trường title không hợp lệ.",
        stack: "private-sql-trace",
      });
    }
    if (path === "/rec/api/v1/error-409")
      return send(409, { title: "Dữ liệu đã thay đổi." });
    if (path === "/search/api/v1/malformed") {
      response.writeHead(200, { "Content-Type": "application/json" });
      return response.end("private-invalid-json");
    }
    if (path === "/search/api/v1/oversized")
      return send(200, { content: "x".repeat(4194305) });
    if (path === "/search/api/v1/redirect") {
      response.writeHead(302, {
        Location: "http://127.0.0.1:9134/unexpected-target",
      });
      return response.end();
    }
    if (
      path.startsWith("/org/api/v1/") ||
      path.startsWith("/rec/api/v1/") ||
      path.startsWith("/search/api/v1/")
    ) {
      return send(200, { ok: true });
    }
    return send(404, { detail: "Unknown mock endpoint" });
  });
  await new Promise<void>((resolve, reject) => {
    server.once("error", reject);
    server.listen(9134, "127.0.0.1", resolve);
  });
});

test.afterAll(async () => {
  if (!server?.listening) return;
  server.closeIdleConnections();
  await new Promise<void>((resolve, reject) =>
    server.close((error) => (error ? reject(error) : resolve())),
  );
});

test.beforeEach(() => {
  requests = [];
  revoked = false;
});

function origin() {
  return new URL(test.info().project.use.baseURL ?? "http://127.0.0.1:3001")
    .origin;
}

async function login(
  request: APIRequestContext,
  additions: Record<string, unknown> = {},
) {
  const response = await request.post("/api/auth/backend", {
    headers: { Origin: origin() },
    data: { email: user.email, password: "Valid-test-password!", ...additions },
  });
  expect(response.status()).toBe(200);
  return response;
}

test("proxy rejects unknown services and encoded traversal before upstream access", async ({
  request,
}) => {
  for (const path of [
    "/api/services/unknown/jobs",
    "/api/services/rec/jobs%2F..%2Fadmin",
    "/api/services/rec/%252e%252e/health",
  ]) {
    const response = await request.get(path, { maxRedirects: 0 });
    expect(response.status()).toBeGreaterThanOrEqual(400);
    expect(response.status()).toBeLessThan(500);
  }
  expect(requests).toEqual([]);
});

test("proxy rejects cross-origin writes, non-JSON bodies and unauthenticated writes", async ({
  request,
}) => {
  const foreign = await request.post("/api/services/rec/jobs", {
    headers: { Origin: "https://untrusted.example" },
    data: { title: "Forbidden" },
  });
  expect(foreign.status()).toBe(403);
  const nonJson = await request.post("/api/services/rec/jobs", {
    headers: { Origin: origin(), "Content-Type": "text/plain" },
    data: "{}",
  });
  expect(nonJson.status()).toBe(403);
  const forged = await request.post("/api/services/rec/jobs", {
    headers: { Origin: origin(), Authorization: "Bearer browser-forged-token" },
    data: { title: "Forbidden" },
  });
  expect(forged.status()).toBe(401);
  expect(requests).toEqual([]);
});

test("private pages and job APIs require a verified session", async ({ request }) => {
  for (const path of ["/jobs", "/profile/edit"]) {
    const response = await request.get(path, { maxRedirects: 0 });
    expect(response.status()).toBe(307);
    expect(response.headers().location).toContain("/login?");
  }
  for (const path of ["/api/services/rec/jobs", "/api/services/search/jobs"]) {
    expect((await request.get(path)).status()).toBe(401);
  }
  expect(requests).toEqual([]);

  await login(request);
  for (const path of ["/jobs", "/profile/edit"]) {
    expect((await request.get(path, { maxRedirects: 0 })).status()).toBe(200);
  }
  revoked = true;
  expect((await request.get("/jobs", { maxRedirects: 0 })).status()).toBe(307);
  expect((await request.get("/api/services/search/jobs")).status()).toBe(401);
});

test("authenticated search retains query parameters without forwarding credentials", async ({ request }) => {
  await login(request);
  requests = [];
  const response = await request.get(
    "/api/services/search/jobs?q=java&mode=Hybrid&size=10",
    { headers: { Authorization: "Bearer browser-forged-token" } },
  );
  expect(response.status()).toBe(200);
  expect(requests).toHaveLength(2);
  expect(requests[0].authorization).toBe(`Bearer ${token}`);
  expect(requests[1].authorization).toBeUndefined();
  const url = new URL(requests[1].path, "http://127.0.0.1:9134");
  expect(url.pathname).toBe("/search/api/v1/jobs");
  expect(Object.fromEntries(url.searchParams)).toEqual({
    q: "java",
    mode: "Hybrid",
    size: "10",
  });
});

test("IAM login uses verified me identity and stores only an HttpOnly access cookie", async ({
  request,
}) => {
  const response = await login(request, { role: "admin", id: applicationId });
  const result = await response.json();
  expect(result).toEqual({ user });
  expect(JSON.stringify(result)).not.toContain(token);
  expect(requests.map((entry) => entry.path)).toEqual([
    "/iam/api/v1/auth/login",
    "/iam/api/v1/auth/me",
  ]);
  expect(JSON.parse(requests[0].body)).toEqual({
    email: user.email,
    password: "Valid-test-password!",
  });
  expect(requests[1].authorization).toBe(`Bearer ${token}`);
  const cookie = (await request.storageState()).cookies.find(
    (item) => item.name === "aresa_api_access",
  );
  expect(cookie).toMatchObject({ httpOnly: true, sameSite: "Lax", path: "/" });
  expect(cookie?.value).toBe(token);
  const session = await request.get("/api/auth/backend");
  expect(session.status()).toBe(200);
  expect(await session.json()).toEqual({ user });
  expect(session.headers()["cache-control"]).toContain("no-store");
});

test("REC writes forward cookie bearer, idempotency key and PATCH JSON body", async ({
  request,
}) => {
  await login(request);
  requests = [];
  const applyBody = { answers: { introduction: "Kinh nghiệm Java" } };
  const apply = await request.post(
    `/api/services/rec/jobs/${applicationId}/applications`,
    {
      headers: { Origin: origin(), "Idempotency-Key": "application-intent-1" },
      data: applyBody,
    },
  );
  expect(apply.status()).toBe(200);
  const patchBody = { version: 3, status: "REVIEWING" };
  const patch = await request.patch(
    `/api/services/rec/applications/${applicationId}/status`,
    {
      headers: {
        Origin: origin(),
        Authorization: "Bearer browser-forged-token",
      },
      data: patchBody,
    },
  );
  expect(patch.status()).toBe(200);
  expect(requests).toHaveLength(2);
  expect(requests[0]).toMatchObject({
    method: "POST",
    authorization: `Bearer ${token}`,
    key: "application-intent-1",
  });
  expect(JSON.parse(requests[0].body)).toEqual(applyBody);
  expect(requests[1]).toMatchObject({
    method: "PATCH",
    authorization: `Bearer ${token}`,
  });
  expect(JSON.parse(requests[1].body)).toEqual(patchBody);
});

test("upstream errors normalize details and malformed JSON does not leak", async ({
  request,
}) => {
  const invalid = await request.get("/api/services/rec/error-400");
  expect(invalid.status()).toBe(400);
  expect(await invalid.json()).toEqual({
    status: 400,
    detail: "Trường title không hợp lệ.",
  });
  expect(await invalid.text()).not.toContain("private-sql-trace");
  const conflict = await request.get("/api/services/rec/error-409");
  expect(conflict.status()).toBe(409);
  expect(await conflict.json()).toEqual({
    status: 409,
    detail: "Dữ liệu đã thay đổi.",
  });
  await login(request);
  const malformed = await request.get("/api/services/search/malformed");
  expect(malformed.status()).toBeGreaterThanOrEqual(500);
  expect(await malformed.text()).not.toContain("private-invalid-json");
});

test("search rejects mutations and the proxy enforces bounded JSON bodies", async ({
  request,
}) => {
  const searchWrite = await request.post("/api/services/search/jobs", {
    headers: { Origin: origin() },
    data: {},
  });
  expect(searchWrite.status()).toBe(405);
  expect(requests).toEqual([]);
  await login(request);
  requests = [];
  const oversized = await request.post("/api/services/rec/jobs", {
    headers: { Origin: origin() },
    data: { description: "x".repeat(1048577) },
  });
  expect(oversized.status()).toBe(413);
  expect(requests).toEqual([]);
});

test("proxy accepts valid multibyte REC content larger than 256 KiB", async ({
  request,
}) => {
  await login(request);
  requests = [];
  const content = {
    title: "Kỹ sư phần mềm",
    description: "ấ".repeat(50000),
    requirements: "ệ".repeat(50000),
    skills: ["Java"],
    screeningQuestions: [],
  };
  expect(Buffer.byteLength(JSON.stringify(content))).toBeGreaterThan(262144);
  const response = await request.post("/api/services/rec/jobs", {
    headers: { Origin: origin() },
    data: content,
  });
  expect(response.status()).toBe(200);
  expect(requests).toHaveLength(1);
  expect(JSON.parse(requests[0].body)).toEqual(content);
});

test("admin sign-in is isolated and IAM identity decides admission", async ({
  request,
}) => {
  const credentials = {
    email: adminUser.email,
    password: "Valid-test-password!",
  };
  const ordinary = await request.post("/api/auth/backend", {
    headers: { Origin: origin() },
    data: credentials,
  });
  expect(ordinary.status()).toBe(403);
  expect(
    (await request.storageState()).cookies.some(
      (item) => item.name === "aresa_api_access",
    ),
  ).toBe(false);
  const memberAtAdmin = await request.post("/api/auth/backend", {
    headers: { Origin: origin() },
    data: { email: user.email, password: credentials.password, entry: "admin" },
  });
  expect(memberAtAdmin.status()).toBe(403);
  expect(
    (await request.storageState()).cookies.some(
      (item) => item.name === "aresa_api_access",
    ),
  ).toBe(false);
  const adminAtAdmin = await request.post("/api/auth/backend", {
    headers: { Origin: origin() },
    data: { ...credentials, entry: "admin" },
  });
  expect(adminAtAdmin.status()).toBe(200);
  expect(await adminAtAdmin.json()).toEqual({ user: adminUser });
  expect(
    (await request.storageState()).cookies.find(
      (item) => item.name === "aresa_api_access",
    ),
  ).toMatchObject({ httpOnly: true, value: adminToken });
  expect(requests.filter((item) => item.path.endsWith("/me"))).toHaveLength(3);
});

test("logout and revoked IAM sessions clear cookies and prevent subsequent writes", async ({
  request,
}) => {
  await login(request);
  revoked = true;
  const expired = await request.get("/api/auth/backend");
  expect(await expired.json()).toEqual({ user: null });
  expect(
    (await request.storageState()).cookies.some(
      (cookie) => cookie.name === "aresa_api_access",
    ),
  ).toBe(false);
  revoked = false;
  await login(request);
  const logout = await request.delete("/api/auth/backend", {
    headers: { Origin: origin() },
  });
  expect(logout.status()).toBe(200);
  expect(await logout.json()).toEqual({ user: null });
  requests = [];
  const after = await request.post("/api/services/rec/jobs", {
    headers: { Origin: origin() },
    data: {},
  });
  expect(after.status()).toBe(401);
  expect(requests).toEqual([]);
});

test("proxy does not follow backend redirects or allow self-assigned admin registration", async ({
  request,
}) => {
  await login(request);
  requests = [];
  const redirected = await request.get("/api/services/search/redirect");
  expect(redirected.status()).toBeGreaterThanOrEqual(500);
  expect(requests.map((entry) => entry.path)).toEqual([
    "/iam/api/v1/auth/me",
    "/search/api/v1/redirect",
  ]);
  requests = [];
  const admin = await request.put("/api/auth/backend", {
    headers: { Origin: origin() },
    data: {
      name: user.name,
      email: user.email,
      password: "Valid-test-password!",
      role: "admin",
    },
  });
  expect(admin.status()).toBe(400);
  expect(requests).toEqual([]);
});

test("auth rejects malformed, oversized and non-object JSON before calling IAM", async ({
  request,
}) => {
  for (const body of ["{", "null", "[]"]) {
    const response = await request.post("/api/auth/backend", {
      headers: { Origin: origin(), "Content-Type": "application/json" },
      data: Buffer.from(body),
    });
    expect(response.status()).toBe(400);
  }
  const oversized = await request.post("/api/auth/backend", {
    headers: { Origin: origin() },
    data: { email: user.email, password: "x".repeat(16385) },
  });
  expect(oversized.status()).toBe(413);
  const roleArray = await request.put("/api/auth/backend", {
    headers: { Origin: origin() },
    data: {
      name: user.name,
      email: user.email,
      password: "test-password",
      role: ["company"],
    },
  });
  expect(roleArray.status()).toBe(400);
  expect(requests).toEqual([]);
});

test("proxy rejects malformed write JSON and oversized upstream responses", async ({
  request,
}) => {
  await login(request);
  requests = [];
  const invalid = await request.post("/api/services/rec/jobs", {
    headers: { Origin: origin(), "Content-Type": "application/json" },
    data: Buffer.from("{"),
  });
  expect(invalid.status()).toBe(400);
  expect(requests).toEqual([]);
  const largeResponse = await request.get("/api/services/search/oversized");
  expect(largeResponse.status()).toBeGreaterThanOrEqual(500);
  expect((await largeResponse.text()).length).toBeLessThan(2000);
});
