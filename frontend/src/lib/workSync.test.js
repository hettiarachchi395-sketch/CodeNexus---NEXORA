// Run from the frontend folder:  node --test src/lib/workSync.test.js
import test from "node:test";
import assert from "node:assert/strict";
import { createWorkSync, joinTasks } from "./workSync.js";

const memory = () => {
  const items = new Map();
  return {
    getItem: (key) => items.get(key) ?? null,
    setItem: (key, value) => items.set(key, value),
    removeItem: (key) => items.delete(key),
  };
};

// A page with one kind of work and a pretend server.
function setup({ mine, theirs = null, kind = "python", merge, storage = memory() }) {
  const page = { work: mine, server: theirs, sent: [], status: null, off: false };
  const api = {
    load: async () => {
      if (page.off) throw new Error("");
      return { [kind]: page.server };
    },
    save: async (name, work) => {
      if (page.off) throw new Error("");
      page.sent.push(work);
      page.server = work;
    },
  };
  page.sync = createWorkSync({
    kinds: { [kind]: { read: () => page.work, apply: (work) => (page.work = work), merge } },
    api,
    storage,
    onStatus: (status) => (page.status = status.state),
    delay: 5,
  });
  return page;
}

test("the server copy is put on the page", async () => {
  const page = setup({ mine: { code: "old" }, theirs: { code: "from server" } });
  await page.sync.load();
  assert.deepEqual(page.work, { code: "from server" });
  assert.deepEqual(page.sent, []);
  assert.equal(page.status, "saved");
});

test("the browser copy is sent when the server has nothing", async () => {
  const page = setup({ mine: { code: "mine" } });
  await page.sync.load();
  assert.deepEqual(page.sent, [{ code: "mine" }]);
});

test("a change is saved after a short wait", async () => {
  const page = setup({ mine: { code: "a" }, theirs: { code: "a" } });
  await page.sync.load();
  page.work = { code: "ab" };
  page.sync.touch("python");
  assert.equal(page.status, "saving");
  await new Promise((done) => setTimeout(done, 30));
  assert.deepEqual(page.sent, [{ code: "ab" }]);
  assert.equal(page.status, "saved");
});

test("work done while the backend was off is sent later, not replaced", async () => {
  const storage = memory();
  const first = setup({ mine: { code: "old" }, storage });
  first.off = true;
  await first.sync.load();
  first.work = { code: "offline work" };
  first.sync.touch("python");
  await first.sync.flush();
  assert.equal(first.status, "local");

  const later = setup({ mine: first.work, theirs: { code: "old" }, storage });
  await later.sync.load();
  assert.deepEqual(later.work, { code: "offline work" });
  assert.deepEqual(later.server, { code: "offline work" });
});

test("when the backend comes back, the server copy is seen before saving", async () => {
  const page = setup({ mine: { done: [] }, theirs: { done: ["a"] }, kind: "tasks", merge: joinTasks });
  page.off = true;
  await page.sync.load();
  page.off = false;
  page.work = { done: ["b"] };
  page.sync.touch("tasks");
  await page.sync.flush();
  assert.deepEqual(page.server, { done: ["a", "b"] });
  assert.deepEqual(page.work, { done: ["a", "b"] });
});

// React starts a page twice while developing, so two savers can run together.
test("the status says saved when another saver sent the change first", async () => {
  const storage = memory();
  const first = setup({ mine: { code: "mine" }, storage });
  const second = setup({ mine: { code: "mine" }, storage });
  await Promise.all([first.sync.load(), second.sync.load()]);
  assert.equal(second.status, "saved");
});
