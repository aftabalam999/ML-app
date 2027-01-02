"""Makes the films of the Detail step: runs tools/films/<slug>.py, writes app/src/main/assets/films/<slug>.json and names each
film in the explanation (app/src/main/assets/details/<slug>.json) at its place.

Usage: python3 tools/make_films.py [slug ...] [--look FOLDER]      (all when no slug is given)
--look also draws the frames of each film into FOLDER/<slug>-<film>.png, much as the app shows them. Needs NumPy, scikit-learn and Pillow.
It refuses a film whose words do not fit, run off the stage or are too long to read.
"""
import importlib.util
import json
import re
import sys
from pathlib import Path

root = Path(__file__).parent.parent
assets = root / "app/src/main/assets"
sys.path.insert(0, str(root / "tools/films"))
import kit  # noqa: E402
from PIL import Image, ImageDraw, ImageFont  # noqa: E402

ICONS = set(re.findall(r'"(\w+)" to [A-Z]', (root / "app/src/main/kotlin/org/navgurukul/mllab/Icons.kt").read_text()))
INK = dict(re.findall(r"val (\w+) = Color\(0xFF(\w{6})\)", (root / "app/src/main/kotlin/org/navgurukul/mllab/Theme.kt").read_text())) | {"white": "FFFFFF"}
FONT = next(f for f in ("/System/Library/Fonts/Supplemental/Arial Bold.ttf", "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf") if Path(f).exists())
Z = 2
DEFAULT = {"text": "", "fill": "none", "edge": "none", "ink": "text", "size": 13, "thick": 2, "alpha": 1, "align": "center", "dashed": False}
fonts = {}


def font(size):
    return fonts.setdefault(size, ImageFont.truetype(FONT, max(1, round(size * Z))))


def measure(s):
    lines = s["text"].split("\n")
    return max(font(s["size"]).getlength(t) for t in lines) / Z, len(lines) * s["size"] * 1.2


def check(film, slug):
    bad = []
    say_ = lambda m: bad.append(f"{slug}/{film.name}: {m}")
    if not 3 <= len(film.frames) <= 10:
        say_(f"{len(film.frames)} frames, not 3 to 10")
    if not 90 <= film.h <= 300:
        say_(f"height {film.h}, not 90 to 300")
    for n, (say, shapes) in enumerate(film.frames, 1):
        if not 3 <= len(say.split()) <= 34:
            say_(f"frame {n}: {len(say.split())} words, not 3 to 34")
        if say.count("`") % 2 or re.search("[\u0900-\u097f]", say):
            say_(f"frame {n}: open backtick or Devanagari")
        places = []
        for raw in shapes:
            s = {**DEFAULT, **raw}
            odd = set(raw) - {"id", "kind", "x", "y", "w", "h", "path", *DEFAULT}
            if odd:
                say_(f"frame {n}: {s['id']}: no such setting: {odd}")
            for c in ("fill", "edge", "ink"):
                if s[c] not in kit.COLORS:
                    say_(f"frame {n}: {s['id']}: no colour {s[c]}")
            if s["kind"] == "icon":
                if s["text"] not in ICONS:
                    say_(f"frame {n}: {s['id']}: no icon {s['text']}")
                continue
            flat = s.get("path") or ([s["x"], s["y"], s["w"], s["h"]] if s["kind"] in ("line", "arrow") else [s["x"], s["y"]] + ([s["x"] + s["w"], s["y"] + s["h"]] if s["kind"] == "box" else []))
            if any(not -3 <= v <= (323, film.h + 3)[i % 2] for i, v in enumerate(flat)):
                say_(f"frame {n}: {s['id']} leaves the stage: {[round(v) for v in flat[:4]]}")
            if s["kind"] == "box" and min(s["w"], s["h"]) < 0:
                say_(f"frame {n}: {s['id']} has a size below 0")
            if s["text"] and s["alpha"] > 0:
                w, h = measure(s)
                if s["size"] < 11:
                    say_(f"frame {n}: {s['id']}: size {s['size']} is too small to read; 11 or more")
                if s["kind"] == "box":
                    if w > s["w"] - 2 or h > s["h"] + 3:
                        say_(f"frame {n}: '{s['text']}' ({w:.0f} x {h:.0f}) does not fit its box ({s['w']:.0f} x {s['h']:.0f})")
                elif s["kind"] == "dot":
                    if w > s["w"] * 2 + 1:
                        say_(f"frame {n}: '{s['text']}' does not fit its dot")
                else:
                    x = s["x"] - {"left": 0, "right": w}.get(s["align"], w / 2)
                    if x < 1 or x + w > 319 or s["y"] - h / 2 < -1 or s["y"] + h / 2 > film.h + 1:
                        say_(f"frame {n}: '{s['text']}' runs off the stage")
                    places.append((s["text"], x, s["y"] - h * 0.38, x + w, s["y"] + h * 0.38))
        for i, a in enumerate(places):
            for b in places[:i]:
                if min(a[3], b[3]) - max(a[1], b[1]) > 2 and min(a[4], b[4]) - max(a[2], b[2]) > 2:
                    say_(f"frame {n}: '{a[0]}' lies over '{b[0]}'")
    return bad


def draw(film, path):
    wide, high = 320 * Z, round(film.h * Z)
    word = 34 * Z
    cols = 2 if len(film.frames) <= 4 else 3
    rows = -(-len(film.frames) // cols)
    sheet = Image.new("RGB", (cols * (wide + 12), rows * (high + word * 2 + 12)), "#C9D3E6")
    for n, (say, shapes) in enumerate(film.frames):
        im = Image.new("RGB", (wide, high + word * 2), "white")
        for raw in shapes:
            s = {**DEFAULT, **raw}
            layer = Image.new("RGBA", im.size, (0, 0, 0, 0))
            d = ImageDraw.Draw(layer)
            col = lambda c: None if s[c] == "none" else "#" + INK[s[c]]
            t = round(s["thick"] * Z)
            x, y = s.get("x", 0) * Z, s.get("y", 0) * Z
            k = s["kind"]
            mid = (x, y)
            if k == "box":
                w, h = s["w"] * Z, s["h"] * Z
                if w >= 1 and h >= 1:
                    d.rounded_rectangle((x, y, x + w, y + h), min(6 * Z, w / 4, h / 4), col("fill"), col("edge"), t)
                mid = (x + w / 2, y + h / 2)
            elif k == "dot":
                r = s["w"] * Z
                d.ellipse((x - r, y - r, x + r, y + r), col("fill"), col("edge"), t)
            elif k in ("line", "arrow"):
                x2, y2 = s["w"] * Z, s["h"] * Z
                long = ((x2 - x) ** 2 + (y2 - y) ** 2) ** 0.5
                if s["dashed"]:
                    for i in range(0, int(long), 9 * Z):
                        a, b = i / long, min(1, (i + 5 * Z) / long)
                        d.line((x + (x2 - x) * a, y + (y2 - y) * a, x + (x2 - x) * b, y + (y2 - y) * b), col("edge"), t)
                else:
                    d.line((x, y, x2, y2), col("edge"), t)
                if k == "arrow" and long > 1:
                    ux, uy, head = (x2 - x) / long, (y2 - y) / long, 4 * Z + t * 1.5
                    for q in (-0.6, 0.6):
                        d.line((x2, y2, x2 - ux * head - uy * head * q, y2 - uy * head + ux * head * q), col("edge"), t)
            elif k == "curve":
                p = [(s["path"][i] * Z, s["path"][i + 1] * Z) for i in range(0, len(s["path"]), 2)]
                if col("fill"):
                    d.polygon(p, col("fill"))
                if col("edge"):
                    d.line(p, col("edge"), t, "curve")
            elif k == "cross":
                r = s["w"] / 2 * Z
                d.line((x - r, y - r, x + r, y + r), col("edge"), t)
                d.line((x - r, y + r, x + r, y - r), col("edge"), t)
            elif k == "icon":
                r = s["w"] / 2 * Z
                d.rounded_rectangle((x - r, y - r, x + r, y + r), 5 * Z, None, col("ink"), Z)
                d.text(mid, s["text"], col("ink"), font(8), "mm")
            if s["text"] and k != "icon":
                left = {"left": mid[0], "right": mid[0] - measure(s)[0] * Z}.get(s["align"], mid[0] - measure(s)[0] * Z / 2)
                lines = s["text"].split("\n")
                for i, line in enumerate(lines):
                    ly = mid[1] + (i - (len(lines) - 1) / 2) * s["size"] * 1.2 * Z
                    lx = left if len(lines) == 1 else left + (measure(s)[0] * Z - font(s["size"]).getlength(line)) / 2
                    d.text((lx, ly), line, col("ink"), font(s["size"]), "lm")
            if s["alpha"] < 1:
                layer.putalpha(layer.getchannel("A").point(lambda v: int(v * max(0, s["alpha"]))))
            im.paste(layer, (0, 0), layer)
        d = ImageDraw.Draw(im)
        line, y = "", high + 4
        for w in f"{n + 1}. {say}".split() + [None]:
            if w is None or font(12).getlength(line + " " + w) > wide - 12:
                d.text((6, y), line, "#242428", font(12))
                line, y = w or "", y + 14 * Z
            else:
                line = (line + " " + w).strip()
        sheet.paste(im, (n % cols * (wide + 12) + 6, n // cols * (high + word * 2 + 12) + 6))
    path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(path)


def tidy(shape):
    """Without what Film.kt takes anyway, and with short numbers."""
    short = lambda v: int(v) if v == int(v) else round(float(v), 1) if abs(v) >= 1 else round(float(v), 2)
    out = {}
    for k, v in shape.items():
        v = [short(x) for x in v] if k == "path" else bool(v) if k == "dashed" else short(v) if isinstance(v, (int, float)) or hasattr(v, "item") else v
        if k not in DEFAULT or DEFAULT[k] != v:
            out[k] = v
    return out


def main():
    args = sys.argv[1:]
    look = Path(args.pop(args.index("--look") + 1)) if "--look" in args else None
    slugs = [a for a in args if a != "--look"] or sorted(p.stem for p in (root / "tools/films").glob("*.py") if p.stem != "kit")
    problems, count = [], 0
    for slug in slugs:
        kit.FILMS.clear()
        spec = importlib.util.spec_from_file_location("film_" + slug.replace("-", "_"), root / f"tools/films/{slug}.py")
        spec.loader.exec_module(importlib.util.module_from_spec(spec))
        films = list(kit.FILMS)
        place = assets / f"details/{slug}.json"
        detail = json.loads(place.read_text())
        for p in detail["parts"]:
            p["blocks"] = [b for b in p["blocks"] if not (isinstance(b, dict) and "film" in b)]
        bad = []
        if len({f.name for f in films}) != len(films):
            bad.append(f"{slug}: two films with one name")
        for f in films:
            if look:
                draw(f, look / f"{slug}-{f.name}.png")
            bad += check(f, slug)
            part = next((p for p in detail["parts"] if p["title"] == f.part), None)
            if part is None:
                bad.append(f"{slug}/{f.name}: no part '{f.part}'; there are {[p['title'] for p in detail['parts']]}")
            elif not 0 <= f.at <= len(part["blocks"]):
                bad.append(f"{slug}/{f.name}: at {f.at}, but the part has {len(part['blocks'])} blocks")
        problems += bad
        if bad:
            continue
        for f in sorted(films, key=lambda f: -f.at):  # from the end, so that places stay true
            next(p for p in detail["parts"] if p["title"] == f.part)["blocks"].insert(f.at, {"film": f.name})
        place.write_text(json.dumps(detail, indent=1, ensure_ascii=False) + "\n")
        out = {f.name: {"title": f.title, "height": f.h, "frames": [{"say": say, "shapes": [tidy(s) for s in shapes]} for say, shapes in f.frames]} for f in films}
        (assets / "films").mkdir(exist_ok=True)
        (assets / f"films/{slug}.json").write_text(json.dumps(out, ensure_ascii=False, separators=(",", ":")) + "\n")
        count += len(films)
    print("PROBLEMS\n" + "\n".join(problems) if problems else f"{count} films made for {len(slugs)} lessons")
    return bool(problems)


if __name__ == "__main__":
    sys.exit(main())
