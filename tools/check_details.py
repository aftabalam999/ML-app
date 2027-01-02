"""Checks the long explanations in app/src/main/assets/details/ (the Detail step of a lesson).

Usage: python3 tools/check_details.py [slug ...]     (all when no slug is given)
It checks their form, that code is real Python, and that they are long enough to deserve the name. Facts need a reader.
"""
import ast
import json
import re
import sys
from pathlib import Path

assets = Path(__file__).parent.parent / "app/src/main/assets"
slugs = sys.argv[1:] or sorted(p.stem for p in (assets / "details").glob("*.json"))
KINDS = {"film", "formula", "example", "steps", "points", "code", "table", "mistake", "asked"}
problems, total = [], 0


def words_of(x):
    return [x] if isinstance(x, str) else [w for v in (x.values() if isinstance(x, dict) else x) for w in words_of(v)]


for slug in slugs:
    bad = lambda m: problems.append(f"{slug}: {m}")
    if not (assets / f"lessons/{slug}.json").exists():
        bad("has no lesson")
    try:
        parts = json.loads((assets / f"details/{slug}.json").read_text())["parts"]
    except Exception as e:
        bad(f"cannot be read: {e}")
        continue
    if not 5 <= len(parts) <= 10:
        bad(f"{len(parts)} parts, not 5 to 10")
    seen, count, named = set(), 0, []
    films = assets / f"films/{slug}.json"
    films = json.loads(films.read_text()) if films.exists() else {}
    for p in parts:
        if not p.get("title") or not p.get("blocks"):
            bad("a part without a title or blocks")
            continue
        for b in p["blocks"]:
            texts = words_of(b)
            if any(re.search("[\u0900-\u097f]", t) for t in texts):
                bad(f"{p['title']}: Devanagari letters")
            if any(t.count("`") % 2 for t in texts):
                bad(f"{p['title']}: an open backtick")
            if any("**" in t and "`" not in t and not (isinstance(b, dict) and ({"code", "formula"} & b.keys())) for t in texts):
                bad(f"{p['title']}: ** is not shown as bold")
            if isinstance(b, str):
                seen.add("words")
                count += len(b.split())
                if len(b.split()) > 90:
                    bad(f"{p['title']}: a paragraph of {len(b.split())} words; cut it in two")
                continue
            kind = [k for k in b if k != "where"]
            if len(kind) != 1 or kind[0] not in KINDS or ("where" in b and kind[0] != "formula"):
                bad(f"{p['title']}: odd block {list(b)}")
                continue
            kind = kind[0]
            seen.add(kind)
            if kind == "film":  # tools/make_films.py makes and checks them
                named.append(b[kind])
                continue
            if kind == "code":
                try:
                    ast.parse(b[kind])
                except SyntaxError as e:
                    bad(f"{p['title']}: code: {e}")
            else:
                count += sum(len(t.split()) for t in texts)
            if kind == "asked" and len(b[kind]) != 2 or any(len(w) != 2 for w in b.get("where", [])):
                bad(f"{p['title']}: needs pairs")
            if kind == "table" and (len(b[kind]["headers"]) > 4 or any(len(r) != len(b[kind]["headers"]) for r in b[kind]["rows"])):
                bad(f"{p['title']}: a table has at most 4 columns, and rows as long as its head")
    for need in ("words", "film", "example", "mistake", "asked"):
        if need not in seen:
            bad(f"no {need}")
    if sorted(named) != sorted(films):
        bad(f"names the films {sorted(named)}, but assets/films has {sorted(films)}")
    if not 600 <= count <= 1600:
        bad(f"{count} words, not 600 to 1600")
    total += count
print("PROBLEMS\n" + "\n".join(problems) if problems else f"{len(slugs)} explanations pass, {total // max(1, len(slugs))} words on average")
sys.exit(bool(problems))
