// Runs every "fix the bug" exercise in the real Python the app uses (Pyodide): the broken code must fail the way its
// `kind` says, the solution must pass, no `traps` (repairs that look right and are not) may pass, and the answer is worked out here, never typed: `--write` stores it.
// Usage, from a folder where `npm i pyodide@<version in codelab.json>` was run: node <repo>/tools/check_bugs.mjs [--write]
import { createRequire } from "module";
import fs from "fs";
import path from "path";
import { fileURLToPath } from "url";
const assets = path.join(path.dirname(fileURLToPath(import.meta.url)), "../app/src/main/assets");
const write = process.argv.includes("--write");
const lab = JSON.parse(fs.readFileSync(assets + "/codelab.json"));
const shipped = new Set(lab.files.map((f) => f.name));
const { loadPyodide, version } = createRequire(process.cwd() + "/")("pyodide");
if (version !== lab.version) throw Error(`pyodide ${version} here, the app uses ${lab.version}`);
const py = await loadPyodide();
let out = "";
const sink = { write: (b) => { out += new TextDecoder().decode(b); return b.length; } };
py.setStdout(sink); py.setStderr(sink);
globalThis.mllabDraw = () => {};
py.FS.writeFile("torch.py", fs.readFileSync(assets + "/runner/torch.py"));
const boot = py.globals.get("dict")();
py.runPython(fs.readFileSync(assets + "/runner/bootstrap.py", "utf8"), { globals: boot });
async function run(code, watch) {
  out = "";
  boot.get("setup")("{}"); // each run starts clean, as a stale `answer` would hide a bug
  await py.loadPackagesFromImports(/\btorch\b/.test(code) ? code + "\nimport numpy" : code, { messageCallback: () => {}, errorCallback: () => {} });
  return { ...JSON.parse(boot.get("run_cell")(code, JSON.stringify([watch]))), out };
}
const slugs = JSON.parse(fs.readFileSync(assets + "/bugs.json")).groups.flatMap((g) => g.bugs);
const lessonIds = new Set(fs.readdirSync(assets + "/lessons").map((f) => JSON.parse(fs.readFileSync(`${assets}/lessons/${f}`)).id));
const problems = [], ids = new Set();
for (const slug of slugs) {
  const file = `${assets}/bugs/${slug}.json`;
  const bug = JSON.parse(fs.readFileSync(file));
  const bad = (m) => problems.push(`${slug}: ${m}`);
  if (ids.has(bug.id) || lessonIds.has(bug.id)) bad(`id ${bug.id} is used twice`);
  ids.add(bug.id);
  if (bug.hints?.length !== 2) bad("needs 2 hints");
  if (!bug.why || !bug.text) bad("needs text and why");
  const old = new Set(bug.code.split("\n"));
  const fresh = bug.solution.split("\n").filter((l) => l.trim() && !old.has(l)).map((l) => l.trim());
  if (!fresh.length) bad("the solution changes nothing");
  if (fresh.every((line) => bug.hints[0].includes(line))) bad("hint 1 gives the whole answer");
  const fixed = await run(bug.solution, bug.watch);
  const answer = fixed.values?.[bug.watch];
  if (!fixed.ok || answer === undefined) { bad(`the solution fails: ${fixed.name || "no value"}: ${fixed.message || ""}`); continue; }
  const broken = await run(bug.code, bug.watch);
  const start = broken.values?.[bug.watch];
  if (bug.kind === "error" && broken.ok) bad("should raise an error, but runs");
  if (bug.kind === "wrong" && !broken.ok) bad(`should run with a wrong answer, but raises ${broken.name}: ${broken.message}`);
  if (bug.kind !== "error" && bug.kind !== "wrong") bad(`kind is ${bug.kind}`);
  if (start !== undefined && Math.abs(start - answer) < bug.tolerance * 4) bad(`the broken code is too close to the answer: ${start} and ${answer}`);
  // A repair that looks right and is not: none of these may pass.
  for (const [i, trap] of (bug.traps ?? []).entries()) {
    const r = await run(trap, bug.watch), got = r.values?.[bug.watch];
    if (got !== undefined && Math.abs(got - answer) < bug.tolerance) bad(`trap ${i + 1} passes with ${got}`);
  }
  if (bug.fix) for (const line of bug.fix.split("\n")) if (!bug.solution.split("\n").includes(line)) bad(`fix has a line the solution does not: ${line}`);
  const rounded = Math.round(answer * 1e6) / 1e6;
  if (write) { bug.answer = rounded; fs.writeFileSync(file, JSON.stringify(bug, null, 2) + "\n"); }
  else if (bug.answer === undefined || Math.abs(bug.answer - rounded) > 1e-6) bad(`answer is ${bug.answer} in the file, Python gives ${rounded}`);
  console.log(`ok - ${slug} (${bug.kind}): broken ${broken.ok ? start : broken.name}, fixed ${rounded}`);
}
const loaded = Object.keys(py.loadedPackages).map((n) => py.lockfile?.packages?.[n]?.file_name).filter(Boolean);
for (const f of loaded) if (!shipped.has(f)) problems.push(`a bug imports ${f}, which the app does not download`);
for (const f of fs.readdirSync(assets + "/bugs")) if (!slugs.includes(f.replace(".json", ""))) problems.push(`${f} is not in bugs.json`);
console.log(problems.length ? "\nPROBLEMS\n" + problems.join("\n") : `\nall ${slugs.length} bugs pass`);
process.exit(problems.length ? 1 : 0);
