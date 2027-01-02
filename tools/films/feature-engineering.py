import csv
import io
import json
import math
from pathlib import Path

import numpy as np

from kit import Axes, Film, num

TABLE = json.loads((Path(__file__).parents[2] / "app/src/main/assets/lessons/feature-engineering.json").read_text())["files"]["udhaar.csv"]
ROWS = [(float(r["kamai"]) / 1000, float(r["emi"]) / 1000, int(r["der"])) for r in csv.DictReader(io.StringIO(TABLE))]
late = np.array([r[2] for r in ROWS])
corr = lambda v: np.corrcoef(v, late)[0, 1]
COLOR = ["brand", "accent"]

# Income alone says nothing, with EMI it says nearly all.
f = Film("bojh", "Do column milkar ek saaf had banate hain", "Ratio: do column se ek kaam ki baat", 2, h=225)
f.dot("k0", 14, 10, 5, fill="brand")
f.text("k0t", 24, 10, "time par", ink="brand", size=12, align="left")
f.dot("k1", 92, 10, 5, fill="accent")
f.text("k1t", 102, 10, "der hui", ink="accent", size=12, align="left")
X1 = max(r[0] for r in ROWS) + 3
Y1 = max(r[1] for r in ROWS) + 3
ax = Axes(f, 0, X1, 0, Y1, left=34, top=26, bottom=190)
f.drop("axy")
f.text("xl", 310, 216, "kamai (hazaar)", ink="soft", size=12, align="right")
for v in range(20, int(X1), 20):
    ax.tick(f"x{v}", x=v)
lane = lambda d: 82 if d else 140  # two lanes, so that the colours can be compared
for i, (k, e, d) in enumerate(ROWS):
    f.dot(f"p{i}", ax.px(k), lane(d) + (i % 5 - 2) * 7, 4.5, fill=COLOR[d], alpha=0.85)
f.text("c", 310, 10, f"r = {num(corr([r[0] for r in ROWS]))}", size=15, align="right")
f.snap("60 log (namoona), sirf kamai se dekho. Dono rang har jagah mile hue hain. Kamai akeli kuch nahi batati, r lagbhag 0.")
f.line("axy", ax.left, ax.top, ax.left, ax.bottom, color="edge")
for v in (10, 20, 30):
    if v < Y1:
        ax.tick(f"y{v}", y=v)
f.text("yl", 168, 10, "upar: EMI", ink="soft", size=12, align="left")
f.set("c", text="")
for i, (k, e, d) in enumerate(ROWS):
    f.set(f"p{i}", x=ax.px(k), y=ax.py(e))
f.snap("Ab EMI bhi jodo, upar ki taraf. Har dot apni jagah gaya, aur rang alag-alag ilaake mein dikhne lage.")
two = [next(i for i, r in enumerate(ROWS) if r[0] == k and r[1] == 20) for k in (58, 35)]
for n, i in enumerate(two):
    f.set(f"p{i}", w=8, edge="text", alpha=1)
    f.top(f"p{i}")
f.line("same", ax.px(0), ax.py(20), ax.px(X1), ax.py(20), color="soft", dashed=True, thick=1.5)
f.snap("In do ko dekho: EMI dono ki 20,000. Kamai 58,000 wale ne time par di, 35,000 wale se der hui.")
f.drop("same")
HAD = 0.4
x = min(X1, Y1 / HAD)
f.line("h", *ax.at(0, 0), *ax.at(x, HAD * x), color="good", thick=3)
f.snap("Yeh hari line wahan hai jahan EMI kamai ka 0.4 hissa hai. Line ke upar matlab bojh zyada.")
f.drop("axy", "y*", "x*")
b = [e / k for k, e, _ in ROWS]
bx = Axes(f, 0, max(b) + 0.05, 0, 1, left=14, top=26, bottom=190, id="bx")
f.drop("bxy", "axx")
f.text("xl", 310, 216, "bojh = emi / kamai", ink="soft", size=12, align="right")
for v in (0.2, 0.4, 0.6):
    bx.tick(f"x{v}", x=v)
for i, (k, e, d) in enumerate(ROWS):
    f.set(f"p{i}", x=bx.px(b[i]), y=lane(d) + (i % 5 - 2) * 7)
f.set("h", x=bx.px(HAD), y=190, w=bx.px(HAD), h=40)
f.set("c", text=f"r = {num(corr(b))}", ink="good")
right = sum((v > HAD) == d for v, d in zip(b, late))
f.snap(f"Ab sirf ek naya column: bojh. Ek had 0.4 par rakho aur 60 mein se {right} log sahi taraf. r = {num(corr(b))}.")

# Names as numbers make a false order; in one-hot all are equally far.
f = Film("jhootha-order", "0, 1, 2 likhne se kya jhooth ban jaata hai", "Text ko number: do tareeke", 2, h=200)
NAMES = ["kheti", "dukaan", "naukri"]
INKS = ["good", "accent", "brand"]
for i, n in enumerate(NAMES):
    f.box(f"b{i}", 32 + 90 * i, 84, 76, 30, n, fill=INKS[i], ink="white", size=14)
f.snap("Teen kaam: kheti, dukaan, naukri. Inme koi chhota-bada nahi. Model ko naam nahi, number chahiye.")
f.line("ax", 20, 120, 300, 120, color="edge")
at = [60, 160, 260]
for i in range(3):
    f.set(f"b{i}", x=at[i] - 38, y=74)
    f.text(f"n{i}", at[i], 136, i, size=18)
f.snap("Label encoding: kheti 0, dukaan 1, naukri 2. Sab ek line par baith gaye.")
f.line("d01", 64, 58, 156, 58, color="soft", thick=3)
f.text("t01", 110, 45, "doori 1", ink="soft")
f.line("d12", 164, 58, 256, 58, color="soft", thick=3)
f.text("t12", 210, 45, "doori 1", ink="soft")
f.line("d02", 64, 24, 256, 24, color="miss", thick=3)
f.text("t02", 160, 11, "doori 2", ink="miss")
f.snap("Ab model ko lagta hai ki naukri kheti se dugni door hai. Yeh jhootha order humne anjaane mein bana diya.")
f.drop("n*", "ax")
P = [(70, 156), (160, 34), (250, 156)]
for i, (x, y) in enumerate(P):
    f.set(f"b{i}", x=x - 46, y=y - 20, w=92, h=40, text=f"{NAMES[i]}\n{' '.join('1' if j == i else '0' for j in range(3))}", size=13)
root = num(math.sqrt(2))
f.set("d01", x=82, y=132, w=142, h=58)
f.set("d12", x=178, y=58, w=238, h=132)
f.set("d02", x=120, y=156, w=200, h=156, edge="soft")
f.set("t01", x=74, y=92, text=root)
f.set("t12", x=246, y=92, text=root)
f.set("t02", x=160, y=172, text=root, ink="soft")
f.snap(f"One-hot: har naam ka apna 0/1 column. Ab har jodi ke beech doori {root}, sab barabar. Koi aage-peeche nahi.")
f.text("m", 160, 192, "order sach mein ho (10th, 12th, graduate) toh 0, 1, 2 theek", ink="violet", size=11)
f.snap("Yaad rakho: order asli ho, jaise padhai, tab 0, 1, 2 hi sahi hai. Order na ho toh one-hot.")

