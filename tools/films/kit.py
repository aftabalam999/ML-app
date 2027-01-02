"""Draws the films of the Detail step (Film.kt shows them). One file per lesson in this folder; tools/make_films.py runs them.

A film is 320 wide and h high, y goes down. Put shapes on the stage, `snap` a frame with its words, change the stage, `snap` again.
What keeps its id glides to its new place, size and colour; what is new fades in; what is dropped fades out.
Later shapes lie on top. Numbers in a film are worked out in Python, never typed from memory.
"""
import math

FILMS = []
COLORS = "brand brandSoft brandDeep accent accentSoft miss missSoft good goodSoft pink violet violetSoft text soft line edge page white none".split()
#: The colour of group 0, 1, 2 ..., and its pale version for a background
GROUP = ["brand", "accent", "good", "violet", "pink"]
PALE = {"brand": "brandSoft", "accent": "accentSoft", "good": "goodSoft", "violet": "violetSoft", "miss": "missSoft"}


def num(v, digits=2):
    """A number as the app writes it: no useless zeros."""
    s = f"{v:.{digits}f}"
    s = s.rstrip("0").rstrip(".") if "." in s else s
    return "0" if s == "-0" else s


class Film:
    def __init__(self, name, title, part, at, h=200):
        """part: the title of the part of the explanation it belongs to. at: before which block of that part (0 is the first; films do not count)."""
        self.name, self.title, self.part, self.at, self.h = name, title, part, at, h
        self.stage, self.frames = {}, []
        FILMS.append(self)

    def put(self, id, kind, **v):
        assert id not in self.stage, f"{self.name}: {id} is there already; use set()"
        self.stage[id] = {"kind": kind, **v}
        return id

    def box(self, id, x, y, w, h, text="", fill="brandSoft", edge="none", ink="text", size=13, **v):
        return self.put(id, "box", x=x, y=y, w=w, h=h, text=str(text), fill=fill, edge=edge, ink=ink, size=size, **v)

    def dot(self, id, x, y, r=6, fill="brand", text="", edge="none", ink="white", size=12, **v):
        return self.put(id, "dot", x=x, y=y, w=r, fill=fill, text=str(text), edge=edge, ink=ink, size=size, **v)

    def line(self, id, x, y, x2, y2, color="soft", thick=2, **v):
        return self.put(id, "line", x=x, y=y, w=x2, h=y2, edge=color, thick=thick, **v)

    def arrow(self, id, x, y, x2, y2, color="soft", thick=2, **v):
        return self.put(id, "arrow", x=x, y=y, w=x2, h=y2, edge=color, thick=thick, **v)

    def text(self, id, x, y, text, ink="text", size=13, align="center", **v):
        return self.put(id, "text", x=x, y=y, text=str(text), ink=ink, size=size, align=align, **v)

    def curve(self, id, points, color="brand", thick=3, fill="none", **v):
        return self.put(id, "curve", path=[c for p in points for c in p], edge=color, thick=thick, fill=fill, **v)

    def cross(self, id, x, y, size=14, color="miss", thick=3, **v):
        return self.put(id, "cross", x=x, y=y, w=size, edge=color, thick=thick, **v)

    def icon(self, id, x, y, name, size=28, ink="brand", **v):
        """name: one from Icons.kt"""
        return self.put(id, "icon", x=x, y=y, w=size, text=name, ink=ink, **v)

    def set(self, id, **v):
        """Change shapes that are there: one id or a list. Names as in the JSON: x y w h fill edge ink text size thick alpha path."""
        for i in [id] if isinstance(id, str) else id:
            self.stage[i].update({k: str(x) if k == "text" else x for k, x in v.items()})

    def drop(self, *ids):
        """Take shapes away. "a*" takes all whose id starts with a."""
        for i in ids:
            for k in [k for k in self.stage if k.startswith(i[:-1])] if i.endswith("*") else [i]:
                del self.stage[k]

    def top(self, *ids):
        """Lay shapes on top of all others."""
        for i in ids:
            self.stage[i] = self.stage.pop(i)

    def snap(self, say):
        """Keep the stage as a frame. say: 1 or 2 short Hinglish sentences under it."""
        self.frames.append((say, [{"id": i, **v} for i, v in self.stage.items()]))

    # ready-made pieces

    def row(self, id, texts, x, y, w, h=26, gap=4, **v):
        """Boxes side by side: id0, id1 ... Gives back their ids."""
        return [self.box(f"{id}{i}", x + i * (w + gap), y, w, h, t, **v) for i, t in enumerate(texts)]

    def grid(self, id, rows, x, y, w, h=24, gap=2, **v):
        """A matrix of boxes: id0_0, id0_1 ... (row, column)."""
        return [self.box(f"{id}{r}_{c}", x + c * (w + gap), y + r * (h + gap), w, h, t, **v) for r, line in enumerate(rows) for c, t in enumerate(line)]

    def bars(self, id, values, labels, x, bottom, w, height, top=None, gap=10, digits=2, colors=None, show=True):
        """Upright bars: box id0, its label id0l below and its value id0v above. Move them with set_bar."""
        self._bars = getattr(self, "_bars", {})
        self._bars[id] = (bottom, height, top or max(values), digits)
        for i, v in enumerate(values):
            left = x + i * (w + gap)
            high = height * v / self._bars[id][2]
            self.box(f"{id}{i}", left, bottom - high, w, high, fill=(colors or ["brand"] * len(values))[i])
            self.text(f"{id}{i}l", left + w / 2, bottom + 10, labels[i], size=12, ink="soft")
            if show:
                self.text(f"{id}{i}v", left + w / 2, bottom - high - 9, num(v, digits), size=12)

    def set_bar(self, id, i, value, **v):
        bottom, height, top, digits = self._bars[id]
        high = height * value / top
        self.set(f"{id}{i}", y=bottom - high, h=high, **v)
        if f"{id}{i}v" in self.stage:
            self.set(f"{id}{i}v", y=bottom - high - 9, text=num(value, digits))

    def net(self, id, layers, x0=40, x1=280, y0=20, y1=180, r=11, fills=None):
        """Neurons and their joins: dots id{layer}_{n}, lines id{layer}_{from}_{to} into the next layer. Gives back {(layer, n): (x, y)}."""
        at = {}
        for l, n in enumerate(layers):
            x = x0 + (x1 - x0) * l / max(1, len(layers) - 1)
            for i in range(n):
                at[l, i] = (x, y0 + (y1 - y0) * (i + 0.5) / n)
        for l in range(len(layers) - 1):
            for a in range(layers[l]):
                for b in range(layers[l + 1]):
                    self.line(f"{id}{l}_{a}_{b}", *at[l, a], *at[l + 1, b], color="edge", thick=1.5)
        for (l, i), (x, y) in at.items():
            self.dot(f"{id}{l}_{i}", x, y, r, fill=(fills or GROUP)[l % len(fills or GROUP)])
        return at


class Axes:
    """A graph on the stage. px and py turn its numbers into places on it."""

    def __init__(self, film, x0, x1, y0, y1, xlabel="", ylabel="", left=34, right=310, top=22, bottom=None, id="ax"):
        self.f, self.x0, self.x1, self.y0, self.y1 = film, x0, x1, y0, y1
        self.left, self.right, self.top, self.bottom = left, right, top, bottom or film.h - 24
        film.line(f"{id}x", left, self.bottom, right, self.bottom, color="edge")
        film.line(f"{id}y", left, top, left, self.bottom, color="edge")
        if xlabel:
            film.text(f"{id}xl", right, self.bottom + 12, xlabel, ink="soft", size=12, align="right")
        if ylabel:
            film.text(f"{id}yl", 6, top - 12, ylabel, ink="soft", size=12, align="left")

    def px(self, x):
        return self.left + (x - self.x0) / (self.x1 - self.x0) * (self.right - self.left)

    def py(self, y):
        return self.bottom - (y - self.y0) / (self.y1 - self.y0) * (self.bottom - self.top)

    def at(self, x, y):
        return self.px(x), self.py(y)

    def path(self, fn, n=40, x0=None, x1=None):
        """Points of a curve, for Film.curve; where it leaves the graph it stays on its edge. Same n: one curve can glide into another."""
        a, b = self.x0 if x0 is None else x0, self.x1 if x1 is None else x1
        xs = [a + (b - a) * i / n for i in range(n + 1)]
        return [self.at(x, min(max(fn(x), self.y0), self.y1)) for x in xs]

    def flat(self, fn, **v):
        """The same as path, as set(id, path=...) takes it."""
        return [c for p in self.path(fn, **v) for c in p]

    def tick(self, id, x=None, y=None, text=None):
        """A number on an axis."""
        if x is not None:
            self.f.text(id, self.px(x), self.bottom + 10, text or num(x), ink="soft", size=11)
        else:
            self.f.text(id, self.left - 4, self.py(y), text or num(y), ink="soft", size=11, align="right")
