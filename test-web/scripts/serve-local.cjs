const { spawn, spawnSync } = require("node:child_process");
const path = require("node:path");

const frontend = path.resolve(__dirname, "../../frontend");
const next = path.join(frontend, "node_modules/next/dist/bin/next");
const env = {
  ...process.env,
  NEXT_PUBLIC_DATA_SOURCE: "local",
  ARESA_API_TESTS: "",
};

const build = spawnSync(process.execPath, [next, "build"], {
  cwd: frontend,
  env,
  stdio: "inherit",
  windowsHide: true,
});

if (build.status !== 0) process.exit(build.status ?? 1);

const server = spawn(
  process.execPath,
  [next, "start", "--hostname", "127.0.0.1", "--port", "3002"],
  { cwd: frontend, env, stdio: "inherit", windowsHide: true },
);

const stop = () => {
  if (server.exitCode === null) server.kill();
};

process.on("SIGINT", stop);
process.on("SIGTERM", stop);
process.on("exit", stop);
server.on("error", () => process.exit(1));
server.on("exit", (code) => process.exit(code ?? 0));
