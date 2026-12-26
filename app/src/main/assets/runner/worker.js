// Runs Python (Pyodide) away from the page. Every file comes from the phone: /codelab/ is the downloaded folder.
import { loadPyodide } from "/codelab/pyodide.mjs";

const MAX_OUTPUT = 20000;
let py, bootstrap, lesson, runId = null, sent = 0;

const post = (m) => self.postMessage(m);
// A loop can draw thousands of lines a second. The app gets one per screen frame or so, and always the last one:
// more would keep its main thread busy, and Stop would not answer.
const DRAW_GAP_MS = 40;
let lastDraw = -Infinity, heldDraw = null;
function draw(json) {
  heldDraw = json;
  if (performance.now() - lastDraw >= DRAW_GAP_MS) sendDraw();
}
function sendDraw() {
  if (heldDraw === null) return;
  post({ type: "draw", runId, draw: JSON.parse(heldDraw) });
  heldDraw = null;
  lastDraw = performance.now();
}
function out(text) {
  if (runId === null || sent >= MAX_OUTPUT) return;
  let t = text.slice(0, MAX_OUTPUT - sent);
  sent += t.length;
  if (sent >= MAX_OUTPUT) t += "\n... (output bahut lamba tha, yahan rok diya)\n";
  post({ type: "stdout", runId, text: t });
}

async function init() {
  const t0 = performance.now();
  py = await loadPyodide({ indexURL: "/codelab/" });
  // Each keeps its own decoder: a Hindi letter can be split between two writes.
  const writer = () => {
    const decoder = new TextDecoder();
    return { write: (buf) => { out(decoder.decode(buf, { stream: true })); return buf.length; } };
  };
  py.setStdout(writer());
  py.setStderr(writer());
  const src = await (await fetch("/runner/bootstrap.py")).text();
  self.mllabDraw = draw;
  // `import torch` in a lesson finds this small PyTorch; the real one cannot run here.
  py.FS.writeFile("torch.py", await (await fetch("/runner/torch.py")).text());
  bootstrap = py.globals.get("dict")();
  py.runPython(src, { globals: bootstrap });
  bootstrap.get("setup")(JSON.stringify(lesson));
  post({ type: "status", state: "ready", ms: Math.round(performance.now() - t0) });
}

async function run(m) {
  runId = m.runId;
  sent = 0;
  const t0 = performance.now();
  let result;
  try {
    // numpy / scikit-learn load only when a cell imports them: a cheap phone pays only for what it uses.
    await py.loadPackagesFromImports(/\btorch\b/.test(m.code) ? m.code + "\nimport numpy" : m.code, {
      messageCallback: (t) => { if (t.startsWith("Loading")) post({ type: "loading_package", runId }); },
      errorCallback: () => {},
    });
    result = JSON.parse(bootstrap.get("run_cell")(m.code, JSON.stringify(m.watch || [])));
  } catch (e) {
    result = { ok: false, name: e.name || "Error", message: String(e.message || e).slice(-500), line: 0 };
  }
  sendDraw();
  const ms = Math.round(performance.now() - t0);
  const heapMb = Math.round(py._module.HEAP8.length / 1e6);
  const id = runId;
  runId = null;
  post(result.ok
    ? { type: "done", runId: id, ms, heapMb, values: result.values }
    : { type: "error", runId: id, ms, heapMb, name: result.name, message: result.message, line: result.line });
}

self.onmessage = (e) => {
  const m = e.data;
  if (m.type === "lesson" || m.type === "init") lesson = m.lesson;
  // Opening another lesson keeps Python and its libraries, and clears the notebook.
  if (m.type === "lesson" && bootstrap && runId === null) bootstrap.get("setup")(JSON.stringify(lesson));
  if (m.type === "init") init().catch((err) => post({ type: "fatal", message: String(err && err.message || err) }));
  if (m.type === "run") run(m);
};
