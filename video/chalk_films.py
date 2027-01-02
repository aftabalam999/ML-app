"""Shows the app's own films (assets/films/, the moving pictures of the Detail step) as chalk drawings on Ella's board.

The chalk video kit draws writing and small doodles, but no graphs. A scene of a script asks for a frame of a film:

    "film": "kmeans/umar#3"          the film umar of the lesson kmeans, frame 3 (the first is 0)

"film_hide": ["i"] leaves shapes with these ids out. It stays until another frame of a film takes its place, and then everything glides there, as in the app. Keep only one
line of writing (line 0) above it; with no writing at all on the board the drawing is bigger. The numbers on the board are so the same as in the lesson, worked out by tools/films/.
This file changes nothing in the kit: it gives the kit's doodles some more kinds while it runs.
"""
import json
import math
import pathlib

from PIL import Image, ImageDraw

FILMS = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/films"
CENTRE, SIZE, WIDE, HIGH = (455, 336), 180, 780, 392  # where the drawing sits on the board
MOVE = 1.0  # seconds to glide from one frame to the next
#: the app's colours in chalk
COLOUR = {"brand": "blue", "brandSoft": "blue", "brandDeep": "blue", "accent": "orange", "accentSoft": "orange", "miss": "pink", "missSoft": "pink", "good": "green",
          "goodSoft": "green", "pink": "pink", "violet": "violet", "violetSoft": "violet", "text": "white", "soft": "white", "line": "grey", "edge": "grey", "page": "grey", "white": "white"}
MORE_CHALK = {"orange": (250, 182, 110), "violet": (205, 180, 250), "grey": (150, 168, 158)}
NEEDS = {"size": 13, "thick": 2, "alpha": 1}


def mix(a, b, f):
    return a + (b - a) * f


def between(old, new, f):
    """The shapes [f] of the way from frame [old] to frame [new], as Film.kt moves them."""
    was = {s["id"]: s for s in old}
    out = []
    for s in new:
        o = was.get(s["id"])
        s = {**NEEDS, **s}
        if o and o["kind"] == s["kind"]:
            o = {**NEEDS, **o}
            for k in ("x", "y", "w", "h", "size", "thick", "alpha"):
                s[k] = mix(o.get(k, 0), s.get(k, 0), f)
            if len(o.get("path", [])) == len(s.get("path", [])):
                s["path"] = [mix(a, b, f) for a, b in zip(o.get("path", []), s.get("path", []))]
            if f < 0.5:
                for k in ("fill", "edge", "ink", "text"):
                    s.pop(k, None)
                    if k in o:
                        s[k] = o[k]
        elif f < 0.5:
            continue  # chalk does not fade: what is new appears half way
        out.append(s)
    return out


def circle(x, y, r, n=22):
    return [(x + r * math.cos(2 * math.pi * i / n), y + r * math.sin(2 * math.pi * i / n)) for i in range(n + 1)]


def dashes(x, y, x2, y2, on=6, off=5):
    long = math.dist((x, y), (x2, y2))
    at, out = 0, []
    while at < long:
        a, b = at / long, min(1, (at + on) / long)
        out.append([(mix(x, x2, a), mix(y, y2, a)), (mix(x, x2, b), mix(y, y2, b))])
        at += on + off
    return out


class Films:
    def __init__(self, make_video):
        self.mv, self.kit, self.films, self.order, self.latest = make_video, make_video.doodles, {}, {}, -1
        make_video.CHALK.update(MORE_CHALK)
        self.shapes, self.kit_shapes = self._shapes, self.kit.shapes
        self.kit.shapes = self._shapes
        kit_boil = self.kit.boil
        self.kit.boil = lambda strokes, n: strokes if strokes and strokes[0][0] == "film" else kit_boil(strokes, n)
        kit_marks = make_video.doodle_marks
        make_video.doodle_marks = lambda strokes, cx, cy, size, color, fade=1.0: self._marks(strokes[0][1]) if strokes and strokes[0][0] == "film" else kit_marks(strokes, cx, cy, size, color, fade)

    def prepare(self, script):
        """Turns every "film" of the script into a doodle the kit knows."""
        before, lines = None, 0
        for n, scene in enumerate(script["scenes"], 1):
            if scene.get("clear") and "film" not in scene:
                before = None
            scene.setdefault("mood", "homeHappy")  # one surprise does not last for five scenes
            lines = (0 if scene.get("clear") else lines) + len(scene.get("add", []))
            if "film" not in scene:
                continue
            if lines > 1:
                raise SystemExit(f"Scene {n}: a film needs the board: at most one line of writing above it, here are {lines}.")
            path, frame = scene.pop("film").split("#")
            slug, name = path.split("/")
            film = json.loads((FILMS / f"{slug}.json").read_text(encoding="utf-8"))[name]
            hide = scene.pop("film_hide", [])
            shapes = [s for s in film["frames"][int(frame)]["shapes"] if s["id"] not in hide]
            tops = [y for f in film["frames"] for s in f["shapes"] if s["id"] not in hide for y in self._heights(s)]
            kind = f"film {n}"
            glide = before is not None and before[0] == path
            self.films[kind] = ((max(0, min(tops)), max(tops), lines == 0), before[1] if glide else None, shapes)
            self.order[kind] = n
            self.kit.DRAWN[kind] = 0.0
            before = (path, shapes)
            other = scene.get("doodle", [])
            scene["doodle"] = [{"kind": kind, "where": list(CENTRE), "size": SIZE, "keep": True, "at": scene.pop("film_at", None)}] + ([other] if isinstance(other, (str, dict)) else list(other))
        return script

    @staticmethod
    def _heights(s):
        """How far up and down a shape reaches."""
        y, k = s.get("y", 0), s["kind"]
        if k == "curve":
            return [min(s["path"][1::2]), max(s["path"][1::2])]
        if k == "box":
            return [y, y + s["h"]]
        if k in ("line", "arrow"):
            return [y, s["h"]]
        r = s["w"] if k == "dot" else s.get("size", 13) * 0.6 if k == "text" else s["w"] / 2
        return [y - r, y + r]

    def _shapes(self, kind, t):
        if kind not in self.films:
            return self.kit_shapes(kind, t)
        if t > 0:  # the kit first asks with 0, to see that there is such a doodle
            self.latest = max(self.latest, self.order[kind])
        if self.order[kind] < self.latest:
            return []  # a later frame has taken its place
        height, old, new = self.films[kind]
        f = min(t / MOVE, 1)
        f = f * f * (3 - 2 * f)
        return [("film", (height, between(old, new, f) if old is not None else [{**NEEDS, **s} for s in new], f if old is None else 1))]

    def _marks(self, what):
        """Chalk masks of a film, one for each colour."""
        mv = self.mv
        height, shapes, shown = what
        top, bottom, alone = height
        # Beside Ella there is room for a tall drawing; a flat one may be wider and stay above her.
        tall, flat = min(WIDE / 320, (480 if alone else HIGH) / (bottom - top)), min(1090 / 320, (380 if alone else 296) / (bottom - top))
        u = max(tall, flat)
        x0 = 75 if tall >= flat else 90
        y0 = ((290 if alone else CENTRE[1] + 4) if tall >= flat else (242 if alone else 290)) - (top + bottom) * u / 2
        at = lambda x, y: (x0 + x * u, y0 + y * u)
        masks = {}

        def add(colour, draw):
            if colour not in masks:
                masks[colour] = Image.new("L", (mv.W, mv.H), 0)
            draw(ImageDraw.Draw(masks[colour]))

        def cover(draw):
            """A filled shape hides what was drawn before it, as in the app: no line runs through a number."""
            for m in masks.values():
                draw(ImageDraw.Draw(m))
        line = lambda colour, pts, wide: add(colour, lambda d, p=[at(*q) for q in pts], w=max(3, round(wide * u * 0.9)): d.line(p, fill=255, width=w, joint="curve"))
        shapes = shapes[:max(1, math.ceil(len(shapes) * shown))]  # the first frame comes piece by piece

        def words(s, x, y, colour):
            font = mv.doodle_font(max(24, round(s["size"] * u * (1.3 if s["kind"] == "text" else 1.15) / 2) * 2), s["text"])
            lines = s["text"].replace("→", "->").replace("≈", "~").replace("√", "root ").split("\n")  # the chalk font has neither
            wide = max(font.getlength(t) for t in lines)
            px, py = at(x, y)
            px += {"left": wide / 2, "right": -wide / 2}.get(s.get("align"), 0)
            step = font.size * 1.05
            for i, t in enumerate(lines):
                add(colour, lambda d, t=t, p=(px, py + (i - (len(lines) - 1) / 2) * step), f=font: d.text(p, t, font=f, fill=255, anchor="mm"))

        for s in shapes:
            if s["alpha"] < 0.15:
                continue
            k, fill, edge = s["kind"], s.get("fill", "none"), s.get("edge", "none")
            solid = fill not in ("none", "page", "white") and not fill.endswith("Soft")
            # Its group's colour counts: that of the fill if it is strong, else of the outline, but never a white outline.
            body = COLOUR.get(fill if solid or edge in ("none", "white", "page") else edge, "white")
            mark = COLOUR.get(edge) if solid and edge not in ("none", "white", "page", fill) and s["alpha"] >= 0.55 else None  # a ring to notice
            ink = COLOUR.get(s.get("ink", "text"), "white")
            if s["alpha"] < 0.55:
                body = ink = "grey"
            if k == "box":
                x, y, w, h = s["x"], s["y"], s["w"], s["h"]
                if w > 0.5 and h > 0.5 and (fill != "none" or edge != "none"):
                    if fill != "none":
                        cover(lambda d: d.rectangle((*at(x, y), *at(x + w, y + h)), fill=0))
                    line(body, [(x, y), (x + w, y), (x + w, y + h), (x, y + h), (x, y)], max(1.6, min(s["thick"], 5) if edge != "none" else 0))
                    if not s.get("text") and fill not in ("page", "none", "white") and not fill.endswith("Soft"):  # a bar: hatched, as on a board
                        for q in range(1, int((w + h) / 7)):
                            a, b = q * 7, q * 7
                            line(body, [(x + min(a, w), y + max(0, a - w)), (x + max(0, b - h), y + min(b, h))], 0.8)
                if mark:
                    line(mark, [(x - 1, y - 1), (x + w + 1, y - 1), (x + w + 1, y + h + 1), (x - 1, y + h + 1), (x - 1, y - 1)], max(1.5, s["thick"]))
                if s.get("text"):
                    words(s, x + w / 2, y + h / 2, body if ink == "white" and body != "grey" else ink)
            elif k == "dot":
                if fill != "none":
                    (cx, cy), cr = at(s["x"], s["y"]), s["w"] * u
                    cover(lambda d: d.ellipse((cx - cr, cy - cr, cx + cr, cy + cr), fill=0))
                if s.get("text"):
                    line(body, circle(s["x"], s["y"], s["w"]), 1.8)
                    words(s, s["x"], s["y"], body if body != "grey" else "white")
                else:
                    px, py = at(s["x"], s["y"])
                    r = s["w"] * u
                    add(body, lambda d, b=(px - r, py - r, px + r, py + r), full=solid or fill == "edge": d.ellipse(b, fill=255 if full else None, outline=255, width=4))
                if mark:
                    line(mark, circle(s["x"], s["y"], s["w"] + 2), max(1.5, s["thick"]))
            elif k in ("line", "arrow"):
                x, y, x2, y2 = s["x"], s["y"], s["w"], s["h"]
                for p in dashes(x, y, x2, y2) if s.get("dashed") else [[(x, y), (x2, y2)]]:
                    line(body, p, min(s["thick"], 5))
                long = math.dist((x, y), (x2, y2))
                if k == "arrow" and long > 1:
                    ux, uy = (x2 - x) / long, (y2 - y) / long
                    for q in (-0.6, 0.6):
                        line(body, [(x2, y2), (x2 - ux * 8 - uy * 8 * q, y2 - uy * 8 + ux * 8 * q)], min(s["thick"], 5))
            elif k == "curve" and len(s.get("path", [])) >= 4:
                line(body, list(zip(s["path"][::2], s["path"][1::2])), min(s["thick"], 5))
            elif k == "cross":
                r = s["w"] / 2
                line(body, [(s["x"] - r, s["y"] - r), (s["x"] + r, s["y"] + r)], s["thick"])
                line(body, [(s["x"] - r, s["y"] + r), (s["x"] + r, s["y"] - r)], s["thick"])
            elif k == "text" and s.get("text"):
                words(s, s["x"], s["y"], ink)
        return [(mv.finish(m), mv.CHALK[c]) for c, m in masks.items()]
