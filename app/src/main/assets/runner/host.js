// Page side: owns the Python worker. Learner code never runs here, so Stop always works.
// Only this page can reach the app bridge (window.Host); the worker cannot.
"use strict";
const RUN_LIMIT_MS = 60000;
// The first import of scikit-learn can alone take over a minute on a cheap phone.
const LOAD_LIMIT_MS = 300000;
const FROM_WORKER = ["status", "loading_package", "stdout", "draw", "done", "error", "fatal"];
let worker = null, timer = null, running = null;

// A loop can print thousands of lines at once. The app gets them together, a few times a second: one message for each
// would keep a cheap phone busy long after the code is done. Held here and not in the worker, where a stuck loop would keep them.
const PRINT_GAP_MS = 50;
let held = null, heldTimer = null;
const send = (m) => window.Host.onMessage(JSON.stringify(m));
function sendHeld() {
  clearTimeout(heldTimer);
  heldTimer = null;
  const m = held;
  held = null;
  if (m) send(m);
}
function hold(m) {
  if (held && held.runId !== m.runId) sendHeld();
  if (held) held.text += m.text; else held = { type: "stdout", runId: m.runId, text: String(m.text) };
  if (heldTimer === null) heldTimer = setTimeout(sendHeld, PRINT_GAP_MS);
}
const tell = (m) => { sendHeld(); send(m); };

function dispose() {
  clearTimeout(timer);
  running = null;
  if (worker) { worker.onmessage = worker.onerror = null; worker.terminate(); worker = null; }
}

window.runner = {
  start(lesson) {
    dispose();
    this.lesson = lesson;
    tell({ type: "status", state: "loading" });
    worker = new Worker("/runner/worker.js", { type: "module" });
    worker.onmessage = (e) => {
      const m = e.data;
      // Learner code can post messages too, so only pass on known shapes for the current run.
      if (!m || !FROM_WORKER.includes(m.type)) return;
      if (m.type === "stdout") return hold(m);
      if (m.type === "loading_package" && m.runId === running) {
        clearTimeout(timer);
        timer = setTimeout(() => this.stop("timeout"), LOAD_LIMIT_MS);
      }
      if (m.type === "done" || m.type === "error") {
        if (m.runId !== running) return;
        clearTimeout(timer);
        running = null;
      }
      tell(m);
    };
    worker.onerror = (e) => { dispose(); tell({ type: "fatal", message: String(e.message || "worker error") }); };
    worker.postMessage({ type: "init", lesson });
  },
  setLesson(lesson) {
    this.lesson = lesson;
    if (worker) worker.postMessage({ type: "lesson", lesson });
  },
  run(runId, code, watch) {
    if (!worker || running !== null) return tell({ type: "error", runId, name: "Busy", message: "", line: 0 });
    running = runId;
    timer = setTimeout(() => this.stop("timeout"), RUN_LIMIT_MS);
    worker.postMessage({ type: "run", runId, code, watch });
  },
  stop(reason) {
    const runId = running;
    dispose();
    tell({ type: "stopped", runId, reason: reason || "user" });
    this.start(this.lesson);
  },
  dispose,
};
tell({ type: "page_ready" });
