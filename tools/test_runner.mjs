// Runs the real Python runner in Chromium with the same address, headers and file rules as the app.
// Usage: node tools/test_runner.mjs <folder with the Code Lab files>
import { createRequire } from "module";
import fs from "fs";
import path from "path";
import { fileURLToPath } from "url";
import assert from "assert";
const { chromium } = createRequire(process.cwd() + "/")("playwright");
const root = path.join(path.dirname(fileURLToPath(import.meta.url)), "../app/src/main/assets");
const lab = process.argv[2];
const lesson = JSON.parse(fs.readFileSync(root + "/lessons/linear-regression.json"));
const cfg = JSON.parse(fs.readFileSync(root + "/runner/headers.json"));
const allowed = new Set(JSON.parse(fs.readFileSync(root + "/codelab.json")).files.map((f) => f.name));

const b = await chromium.launch();
const ctx = await b.newContext({ serviceWorkers: "block" });
const refused = [];
await ctx.route("**/*", (r) => {
  const u = new URL(r.request().url());
  const name = path.basename(u.pathname);
  const file = u.host !== "appassets.androidplatform.net" ? null
    : u.pathname.startsWith("/runner/") ? `${root}/runner/${name}`
    : u.pathname.startsWith("/codelab/") && allowed.has(name) ? `${lab}/${name}` : null;
  if (!file || !fs.existsSync(file)) { refused.push(u.href); return r.fulfill({ status: 404, body: "" }); }
  r.fulfill({ status: 200, body: fs.readFileSync(file), headers: { ...cfg.headers, "content-type": cfg.mime[path.extname(name)] || "application/octet-stream" } });
});
const page = await ctx.newPage();
const msgs = [];
page.on("console", (m) => m.type() === "error" && console.log("console:", m.text()));
await page.exposeFunction("__msg", (s) => msgs.push(JSON.parse(s)));
await page.addInitScript(() => { window.Host = { onMessage: (s) => window.__msg(s) }; });
const until = async (f, ms = 45000) => {
  const end = Date.now() + ms;
  for (;;) { const i = msgs.findIndex(f); if (i >= 0) return msgs.splice(0, i + 1); if (Date.now() > end) throw Error("timeout; got " + JSON.stringify(msgs).slice(0, 800)); await new Promise((r) => setTimeout(r, 30)); }
};
await page.goto("https://appassets.androidplatform.net/runner/index.html");
await until((m) => m.type === "page_ready");
const start = () => page.evaluate((l) => window.runner.start(l), lesson);
let n = 0;
const run = async (code, watch = []) => {
  const id = ++n;
  await page.evaluate(([i, c, w]) => window.runner.run(i, c, w), [id, code, watch]);
  const all = await until((m) => (m.type === "done" || m.type === "error") && m.runId === id);
  return { all, end: all.at(-1), out: all.filter((m) => m.type === "stdout").map((m) => m.text).join(""), draw: all.find((m) => m.type === "draw")?.draw };
};
const ok = (name) => console.log("ok -", name);
await start();
const ready = (await until((m) => m.type === "status" && m.state === "ready")).at(-1); ok("python starts, ms " + ready.ms);
let r = await run(lesson.cells[0].code); assert.equal(r.end.type, "done", JSON.stringify(r)); assert.match(r.out, /MSE/); assert.equal(r.draw.slope, 0.02); ok("cell 1 draws a line: " + r.out.trim());
r = await run(lesson.cells[1].code); assert.equal(r.end.type, "done", JSON.stringify(r)); ok(`cell 2 trains scikit-learn, ms ${r.end.ms}, heap ${r.end.heapMb} MB: ${r.out.trim().replace("\n", ", ")}`);
r = await run("answer = model.predict([[1600]])", ["answer"]);
const xs = lesson.data.sizes, ys = lesson.data.prices, mx = xs.reduce((a, c) => a + c) / xs.length, my = ys.reduce((a, c) => a + c) / ys.length;
const s = xs.reduce((a, x, i) => a + (x - mx) * (ys[i] - my), 0) / xs.reduce((a, x) => a + (x - mx) ** 2, 0);
assert.ok(Math.abs(r.end.values.answer - (s * 1600 + my - s * mx)) < 1e-6); ok("challenge answer read from an array: " + r.end.values.answer.toFixed(3));
r = await run("import mllab\nfor i in range(20001): mllab.show_line(i / 1e6, 1)"); { const d = r.all.filter((m) => m.type === "draw"); assert.ok(d.length < 200, d.length + " draws"); assert.equal(d.at(-1).draw.slope, 0.02); ok(`a loop that draws 20001 lines sends ${d.length}, the last one included`); }
r = await run("2 + 3"); assert.equal(r.out.trim(), "5"); ok("last value is shown, as in Jupyter");
r = await run("a = 1\nprint(b)"); assert.deepEqual([r.end.name, r.end.line], ["NameError", 2]); ok("NameError with its line");
r = await run("a = 1\nif a == 1\n  print(a)"); assert.deepEqual([r.end.name, r.end.line], ["SyntaxError", 2]); ok("SyntaxError with its line");
r = await run("raise SystemExit"); assert.equal(r.end.name, "SystemExit"); r = await run("1"); assert.equal(r.out.trim(), "1"); ok("exit() does not kill the runner");
r = await run("input('x')"); assert.equal(r.end.name, "RuntimeError"); ok("input() explains itself");
r = await run("for i in range(200000): print('x' * 50)"); assert.ok(r.out.length < 21000); ok("huge output is cut");
r = await run("import js\ntry:\n  js.Host\nexcept AttributeError:\n  print('no bridge')"); assert.equal(r.out.trim(), "no bridge"); ok("learner code cannot reach the app bridge");
r = await run("from pyodide.http import pyfetch\nimport asyncio\nfrom js import XMLHttpRequest\nx = XMLHttpRequest.new()\nx.open('GET', 'https://example.com/', False)\nx.send()"); assert.equal(r.end.type, "error"); assert.ok(!refused.some((u) => u.includes("example.com")), "request left the page"); ok("internet is blocked by CSP");
r = await run("print('नमस्ते' * 1500)"); assert.equal(r.out, "नमस्ते".repeat(1500) + "\n"); ok("long Hindi output is not broken");
r = await run("import js\njs.postMessage(js.Array.new())\njs.postMessage(js.JSON.parse('{\"type\":\"stopped\"}'))\nprint('ok')"); assert.equal(r.out.trim(), "ok"); assert.ok(!msgs.concat(r.all).some((m) => Array.isArray(m) || m.type === "stopped")); ok("odd messages from learner code are dropped");
await page.evaluate(() => window.runner.run(999, "while True: pass", []));
await new Promise((r) => setTimeout(r, 700)); const t = Date.now();
await page.evaluate(() => window.runner.stop()); await until((m) => m.type === "stopped" && m.runId === 999); const stopMs = Date.now() - t;
await until((m) => m.type === "status" && m.state === "ready"); r = await run("'model' in globals()"); assert.equal(r.out.trim(), "False"); ok(`infinite loop stopped in ${stopMs} ms, fresh Python after ${Date.now() - t} ms`);
console.log("refused requests:", refused);
await b.close();
