const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const vm = require("node:vm");
const ts = require("typescript");

// Exercise the real state updaters without mounting a native renderer.
function evaluate(file, imports, extra = "") {
  const output = ts.transpileModule(
    fs.readFileSync(path.join(__dirname, "..", file), "utf8") + extra,
    {
      compilerOptions: {
        module: ts.ModuleKind.CommonJS,
        jsx: ts.JsxEmit.React,
        esModuleInterop: true,
      },
    },
  ).outputText;
  const result = { exports: {} };
  vm.runInNewContext(output, {
    module: result,
    exports: result.exports,
    require: imports,
    setTimeout,
    clearTimeout,
    console,
  });
  return result.exports;
}

const seed = evaluate("src/data/demo.ts", (file) => file);
const cells = [];
let cursor = 0;
const react = {
  createContext: () => ({}),
  useCallback: (callback) => callback,
  useEffect: () => {},
  useState: (initial) => {
    const index = cursor++;
    if (!(index in cells)) cells[index] = initial;
    return [
      cells[index],
      (update) => {
        cells[index] =
          typeof update === "function" ? update(cells[index]) : update;
      },
    ];
  },
};
const { useDemoState } = evaluate(
  "src/state/DemoProvider.tsx",
  (file) => {
    if (file === "react") return react;
    if (file === "react-native")
      return { StyleSheet: { create: (style) => style } };
    if (file === "../data/demo") return seed;
    if (file === "../theme") return { colors: {} };
    throw new Error(`Unexpected import: ${file}`);
  },
  "\nexport { useDemoState };",
);
function render() {
  cursor = 0;
  return useDemoState();
}

let state = render();
assert.equal(state.isSignedIn, false, "Fresh launches must require sign-in");
const original = state.threads.find((thread) => thread.personId === "u3");
assert.equal(original.id, "t1");
state.markThreadRead("u3");
state = render();
assert.equal(state.threads.find((thread) => thread.id === "t1").unread, 0);
const readThreads = state.threads;
state.markThreadRead("t1");
assert.equal(
  render().threads,
  readThreads,
  "Already-read threads must not update state",
);
const threadCount = state.threads.length;
state.sendMessage("u3", "Chào từ hồ sơ");
state = render();
state.sendMessage("t1", "Chào từ tin nhắn");
state = render();
assert.equal(state.threads.length, threadCount);
assert.equal(
  state.threads.find((thread) => thread.id === "t1").messages.length,
  original.messages.length + 2,
);
state.sendMessage("u4", "Chào kết nối mới");
state = render();
assert.equal(state.threads.find((thread) => thread.id === "u4").personId, "u4");
state.sendMessage("unknown-person", "Không tạo luồng thiếu người nhận");
assert.equal(render().threads.length, threadCount + 1);

assert.equal(state.enterAs, undefined, "Mobile must not expose a role switch");
assert.equal(
  state.setVerification,
  undefined,
  "Mobile must not expose company approval",
);
assert.equal(
  state.updateCompany,
  undefined,
  "Mobile must not expose company management",
);
const companyPost = state.posts.find((post) => post.company);
assert.ok(companyPost, "Candidates can still read company posts");
state.enterCandidate("  Ứng viên kiểm thử  ");
state = render();
assert.equal(
  state.posts.find((post) => post.id === companyPost.id),
  companyPost,
  "Company posts must remain readable in the candidate feed",
);
state.addPost("Bài của ứng viên");
state = render();
assert.equal(state.posts[0].authorId, state.profile.id);
assert.equal(state.posts[0].author, "Ứng viên kiểm thử");
assert.equal(state.posts[0].company, false);
state.enterCandidate("   ");
assert.equal(render().profile.name, "Ứng viên kiểm thử");
assert.equal(render().isSignedIn, true);
render().signOut();
state = render();
assert.equal(state.isSignedIn, false);
assert.equal(state.profile.name, seed.demoProfile.name);
assert.equal(state.posts, seed.demoPosts, "Sign-out must clear local activity");
console.log(
  "PASS: read state, conversation identity and candidate-only mobile state",
);
