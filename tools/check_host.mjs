// What the page in the hidden WebView (runner/host.js) tells the app: printed lines together, all of them, and before the end.
import { readFileSync } from "node:fs";
import assert from "node:assert";

const told = [];
let worker;
globalThis.window = { Host: { onMessage: (json) => told.push(JSON.parse(json)) } };
globalThis.Worker = class { constructor() { worker = this; } postMessage() {} terminate() {} };
(0, eval)(readFileSync(new URL("../app/src/main/assets/runner/host.js", import.meta.url), "utf8"));
const say = (m) => worker.onmessage({ data: m });
const wait = (ms) => new Promise((done) => setTimeout(done, ms));
const { runner } = window;

runner.start({});
runner.run(1, "", []);
told.length = 0;
for (let i = 0; i < 9000; i++) say({ type: "stdout", runId: 1, text: `${i}\n` });
say({ type: "done", runId: 1, ms: 1, heapMb: 1, values: {} });
assert.deepEqual(told.map((m) => m.type), ["stdout", "done"], "printed lines come together, and before the end of the run");
assert.equal(told[0].text.split("\n").length, 9001, "no line is lost");

// A loop without an end: what it printed is seen while it runs, and is not lost by Stop.
runner.run(2, "", []);
told.length = 0;
say({ type: "stdout", runId: 2, text: "a" });
await wait(80);
assert.deepEqual(told, [{ type: "stdout", runId: 2, text: "a" }]);
say({ type: "stdout", runId: 2, text: "b" });
runner.stop();
assert.deepEqual(told.slice(1, 3).map((m) => m.text ?? m.type), ["b", "stopped"]);
await wait(80);
assert.equal(told.filter((m) => m.type === "stdout").length, 2, "nothing is told twice");
console.log("printed output reaches the app: pass");
process.exit(0);
