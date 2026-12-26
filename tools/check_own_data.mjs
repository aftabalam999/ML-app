// Runs the Python that "Apna data" writes for a learner's table in real scikit-learn, and compares it with the app's own numbers.
// First `./gradlew testDirectDebugUnitTest --tests '*OwnDataTest*'`, which writes the cases to app/build/own-data. Then, from a
// folder where `npm i pyodide@<version in codelab.json>` was run: node <repo>/tools/check_own_data.mjs
import { createRequire } from "module";
import fs from "fs";
import path from "path";
import { fileURLToPath } from "url";
const cases = path.join(path.dirname(fileURLToPath(import.meta.url)), "../app/build/own-data");
const { loadPyodide } = createRequire(process.cwd() + "/")("pyodide");
const py = await loadPyodide();
await py.loadPackage("scikit-learn", { messageCallback: () => {} });
let failed = 0;
for (const f of fs.readdirSync(cases).sort()) {
  const want = JSON.parse(fs.readFileSync(path.join(cases, f)));
  const scope = py.globals.get("dict")();
  py.runPython(want.code, { globals: scope });
  const got = { slope: "model.coef_[0]", miss: "galti.mean()", answer: "model.predict([[naya]])[0]" };
  for (const [name, code] of Object.entries(got)) {
    const v = py.runPython(`float(${code})`, { globals: scope });
    if (Math.abs(v - want[name]) > 1e-6 * Math.max(1, Math.abs(v))) { failed++; console.log(`${f}: ${name} is ${v} in Python, ${want[name]} in the app`); }
  }
}
console.log(failed ? `${failed} differences` : `Python agrees with the app on ${fs.readdirSync(cases).length} tables`);
process.exit(failed ? 1 : 0);
