// Whatever the code of one lesson did to Python, the next lesson starts fresh: print works, and its files are there.
// Usage: as check_lessons.mjs, without options.
import { createRequire } from "module";
import fs from "fs";
import path from "path";
import assert from "assert";
import { fileURLToPath } from "url";
const runner = path.join(path.dirname(fileURLToPath(import.meta.url)), "../app/src/main/assets/runner");
const { loadPyodide } = createRequire(process.cwd() + "/")("pyodide");
const py = await loadPyodide();
let out = "";
const sink = { write: (b) => { out += new TextDecoder().decode(b); return b.length; } };
py.setStdout(sink); py.setStderr(sink);
globalThis.mllabDraw = () => {};
const boot = py.globals.get("dict")();
py.runPython(fs.readFileSync(runner + "/bootstrap.py", "utf8"), { globals: boot });
const open = () => boot.get("setup")(JSON.stringify({ data: {}, files: { "a.csv": "x\n1\n" } }));
const run = (code) => { out = ""; return JSON.parse(boot.get("run_cell")(code, "[]")); };
for (const [what, code] of Object.entries({
  "print was sent elsewhere": "import io, sys\nsys.stdout = sys.stderr = io.StringIO()",
  "another folder was opened": "import os\nos.makedirs('/tmp/x', exist_ok=True)\nos.chdir('/tmp/x')",
  "the file became a folder": "import os\nos.remove('a.csv')\nos.makedirs('a.csv/in')",
  "the file is gone": "import os\nos.remove('a.csv')",
  "a name was taken": "print = 5",
})) {
  open();
  const r = run(code);
  assert.ok(r.ok, `${what}: ${r.message}`);
  open();
  run("print(open('a.csv').read())");
  assert.equal(out, "x\n1\n\n", what);
}
console.log("the next lesson starts fresh: pass");
process.exit(0);
