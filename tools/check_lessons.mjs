// Runs every lesson in the real Python the app uses (Pyodide) and checks each challenge.
// Answers are worked out here, never typed: `--write` stores them in the lesson files.
// Usage, from a folder where `npm i pyodide@<version in codelab.json>` was run:
//   node <repo>/tools/check_lessons.mjs [--write] [--show] [--part=1/4] [--only=slug,slug]   (--show prints what each cell prints;
//   --only checks these lessons, also when courses.json does not name them yet;
//   --part checks every 4th lesson, so four of them side by side check all)
import { createRequire } from "module";
import fs from "fs";
import path from "path";
import { fileURLToPath } from "url";
const assets = path.join(path.dirname(fileURLToPath(import.meta.url)), "../app/src/main/assets");
const write = process.argv.includes("--write");
const lab = JSON.parse(fs.readFileSync(assets + "/codelab.json"));
const shipped = new Set(lab.files.map((f) => f.name));
const require = createRequire(process.cwd() + "/");
const { loadPyodide, version } = require("pyodide");
if (version !== lab.version) throw Error(`pyodide ${version} here, the app uses ${lab.version}`);

const py = await loadPyodide();
let out = "";
const sink = { write: (b) => { out += new TextDecoder().decode(b); return b.length; } };
py.setStdout(sink); py.setStderr(sink);
globalThis.mllabDraw = () => {};
py.FS.writeFile("torch.py", fs.readFileSync(assets + "/runner/torch.py"));
const boot = py.globals.get("dict")();
py.runPython(fs.readFileSync(assets + "/runner/bootstrap.py", "utf8"), { globals: boot });

async function run(code, watch = []) {
  out = "";
  await py.loadPackagesFromImports(/\btorch\b/.test(code) ? code + "\nimport numpy" : code, { messageCallback: () => {}, errorCallback: () => {} });
  return { ...JSON.parse(boot.get("run_cell")(code, JSON.stringify(watch))), out };
}

const catalog = JSON.parse(fs.readFileSync(assets + "/courses.json"));
const only = process.argv.find((a) => a.startsWith("--only="))?.slice(7).split(",");
const slugs = only ?? catalog.tracks.flatMap((t) => t.sections.flatMap((s) => s.lessons));
const problems = [], ids = new Set();
const [part, parts] = (process.argv.find((a) => a.startsWith("--part="))?.slice(7) ?? "1/1").split("/").map(Number);
let checked = 0;
for (const [at, slug] of slugs.entries()) {
  const file = `${assets}/lessons/${slug}.json`;
  const lesson = JSON.parse(fs.readFileSync(file));
  const bad = (m) => problems.push(`${slug}: ${m}`);
  if (ids.has(lesson.id)) bad(`id ${lesson.id} is used twice`);
  ids.add(lesson.id);
  if (at % parts !== part - 1) continue;
  boot.get("setup")(JSON.stringify(lesson));
  for (const cell of lesson.cells) {
    const r = await run(cell.code);
    if (!r.ok) bad(`cell ${cell.id}: ${r.name}: ${r.message} (line ${r.line})`);
    else if (!r.out.trim()) bad(`cell ${cell.id} prints nothing`);
    if (process.argv.includes("--show")) console.log(`--- ${slug} ${cell.id}\n${r.out.trimEnd()}`);
  }
  // Code explained line by line on a card must at least be real Python.
  for (const card of lesson.cards ?? []) if (card.figure?.type === "code") {
    const r = await run(`compile(${JSON.stringify(card.figure.rows.map((x) => x[0]).join("\n"))}, "card", "exec")\nNone`);
    if (!r.ok) bad(`card "${card.title}": ${r.name}: ${r.message}`);
  }
  // Quiz: the right option comes first; where a question has `check`, Python must print exactly that option.
  if (lesson.quiz?.length !== 4) bad(`has ${lesson.quiz?.length ?? 0} quiz questions, not 4`);
  for (const [i, q] of (lesson.quiz ?? []).entries()) {
    if (q.options.length < 3 || new Set(q.options).size !== q.options.length) bad(`quiz ${i + 1}: needs 3 different options`);
    if (!q.why) bad(`quiz ${i + 1}: has no why`);
    if (!q.check) continue;
    const r = await run(`print(${q.check})`);
    if (r.out.trim() !== q.options[0]) bad(`quiz ${i + 1}: Python gives "${r.out.trim() || r.message}", the right option says "${q.options[0]}"`);
    checked++;
  }
  const c = lesson.challenge, tolerance = c.tolerance ?? 0.5;
  // Hints lead up to the answer; only the last help, the app's "Poora jawab", gives it.
  const old = new Set(c.code.split("\n"));
  const fresh = c.solution.split("\n").filter((l) => l.trim() && !old.has(l)).map((l) => l.trim());
  if (c.hints?.length !== 2) bad(`has ${c.hints?.length ?? 0} hints, not 2`);
  for (const [i, h] of (c.hints ?? []).entries())
    if (fresh.every((line) => h.includes(line.replace("answer = ", "")))) bad(`hint ${i + 1} gives the whole answer`);
  let r = await run(c.code, [c.watch]);
  if (!r.ok) bad(`the challenge's starting code fails: ${r.name}: ${r.message}`);
  const start = r.values?.[c.watch];
  r = await run(c.solution, [c.watch]);
  const answer = r.values?.[c.watch];
  if (!r.ok || answer === undefined) { bad(`the solution fails: ${r.name || "no value"}: ${r.message || ""}`); continue; }
  if (start !== undefined && Math.abs(start - answer) < tolerance) bad("the starting code already passes");
  const rounded = Math.round(answer * 1e6) / 1e6;
  if (write) { if (c.answer !== rounded) { c.answer = rounded; fs.writeFileSync(file, JSON.stringify(lesson, null, 2) + "\n"); } }
  else if (c.answer === undefined || Math.abs(c.answer - rounded) > 1e-6) bad(`answer is ${c.answer} in the file, Python gives ${rounded}`);
  console.log(`ok - ${slug}: ${rounded}`);
}
const loaded = Object.keys(py.loadedPackages).map((n) => py.lockfile?.packages?.[n]?.file_name).filter(Boolean);
for (const f of loaded) if (!shipped.has(f)) problems.push(`a lesson imports ${f}, which the app does not download`);
if (!only) for (const f of fs.readdirSync(assets + "/lessons")) if (!slugs.includes(f.replace(".json", ""))) problems.push(`${f} is not in courses.json`);
console.log(problems.length ? "\nPROBLEMS\n" + problems.join("\n") : `\n${parts > 1 ? `part ${part} of ${parts}` : `all ${slugs.length} lessons`} pass (${checked} quiz answers worked out by Python)`);
process.exit(problems.length ? 1 : 0);
