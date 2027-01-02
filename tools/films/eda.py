import csv
import io
import json
from pathlib import Path

import numpy as np

from kit import Axes, Film, num

# The table of the lesson itself.
TABLE = json.loads((Path(__file__).parents[2] / "app/src/main/assets/lessons/eda.json").read_text())["files"]["kiraya.csv"]
ROWS = [(r["ilaaka"].capitalize(), float(r["size"]), float(r["kiraya"])) for r in csv.DictReader(io.StringIO(TABLE))]
RENT = sorted(r[2] for r in ROWS)

money = lambda v: f"{v:,.1f}".removesuffix(".0")

# Rents fall into bins; what one big value does to mean and median.
f = Film("dabbe", "16 kiraye dabbon mein girte hain", "Kadam 3: values kaise phaili hain?", 1, h=205)
ax = Axes(f, 0, 50000, 0, 1, left=14, right=306, top=158, bottom=158)
f.drop("axy")
for v in range(0, 50001, 10000):
    ax.tick(f"t{v}", x=v, text=f"{v // 1000}k" if v else "0")
f.text("xl", 306, 184, "kiraya (rupaye)", ink="soft", size=12, align="right")
STEP = 2500
for i, r in enumerate(RENT):
    f.dot(f"p{i}", ax.px(r), 148, 5.5)
f.snap("Har dot ek ghar ka kiraya hai. Sab ek doosre par chadhe hain, isliye shakal dikhti nahi.")
count = {}
for i, r in enumerate(RENT):
    k = int(r // STEP)
    count[k] = count.get(k, 0) + 1
    f.set(f"p{i}", x=ax.px((k + 0.5) * STEP), y=158 - 13 * count[k] + 6)
for k in range(0, 21):
    f.line(f"b{k}", ax.px(k * STEP), 154, ax.px(k * STEP), 162, color="edge", thick=1.5)
f.snap("Barabar chaude dabbe banao, 2,500 ka ek. Dots apne dabbe mein ek ke upar ek baith gaye: yahi histogram hai.")
f.set("p15", fill="miss")
f.arrow("tail", ax.px(18000), 128, ax.px(44000), 128, color="soft")
f.text("tt", ax.px(31000), 114, "lambi poonch", ink="soft")
f.snap("15 ghar 15,000 tak hain, aur ek 48,000 par akela. Daayin taraf lambi poonch: right-skewed.")
f.drop("tail", "tt")


def flag(id, v, y, name, color):
    at = ax.px(v)
    if id not in f.stage:
        f.line(id, at, y + 11, at, 158, color=color, thick=2.5)
        f.box(id + "b", at - 2, y - 10, 112, 21, "", fill=color, ink="white", size=12)
    f.set(id, x=at, w=at)
    f.set(id + "b", x=at - 2, text=f"{name} {money(v)}")


flag("md", np.median(RENT), 16, "median", "good")
flag("me", np.mean(RENT), 44, "mean", "accent")
f.snap(f"Median {money(np.median(RENT))} beech wale ghar par hai. Mean {money(np.mean(RENT))}, kyunki 48,000 ne usko apni taraf kheencha.")
f.set("p15", alpha=0.25)
flag("md", np.median(RENT[:-1]), 16, "median", "good")
flag("me", np.mean(RENT[:-1]), 44, "mean", "accent")
f.snap(f"Sirf dekhne ke liye usko alag rakho. Mean {money(np.mean(RENT[:-1]))} par gir gaya, median thoda sa hi hila. Dono ab paas hain.")
f.set("p15", alpha=1)
f.drop("md", "mdb", "me", "meb")
q1, q3 = np.percentile(RENT, [25, 75])
fence = q3 + 1.5 * (q3 - q1)
f.box("iqr", ax.px(q1), 62, ax.px(q3) - ax.px(q1), 96, "", fill="goodSoft", alpha=0.6)
f.stage = {"iqr": f.stage.pop("iqr"), **f.stage}
f.text("iq", ax.px(q1) - 10, 50, "beech ke aadhe ghar", ink="good", size=12, align="left")
f.line("fe", ax.px(fence), 66, ax.px(fence), 158, color="miss", dashed=True)
f.text("fet", ax.px(fence) + 6, 72, f"had {fence:,.0f}", ink="miss", size=12, align="left")
f.snap(f"Upar ki had {fence:,.0f} hai, 48,000 usse bahut bahar: outlier. Par row dekho, bada naya ghar hai. Hatana nahi.")

# One relation that looks strong, then weak, then is three.
ok = [r for r in ROWS if r[1] > 0]
near = [r for r in ok if r[2] < 40000]
corr = lambda rows: np.corrcoef([r[1] for r in rows], [r[2] for r in rows])[0, 1]
AREA = {"Gaon": ("good", "goodSoft"), "Bazaar": ("accent", "accentSoft"), "Station": ("violet", "violetSoft")}
f = Film("chhupa-rishta", "Size aur kiraye ka chhupa hua rishta", "Kadam 5: group bana kar dekho", 3, h=225)


def axes(x1, y1, xt, yt):
    a = Axes(f, -x1 / 22, x1, 0, y1, "", "kiraya", left=38, bottom=188)
    f.text("xl", 310, 214, "size (sq ft)", ink="soft", size=12, align="right")
    for v in xt:
        a.tick(f"x{v}", x=v)
    for v in yt:
        a.tick(f"y{v}", y=v, text=f"{v // 1000}k")
    return a


ax = axes(2600, 52000, (500, 1000, 1500, 2000, 2500), (10000, 30000, 50000))
for i, (_, s, r) in enumerate(ROWS):
    f.dot(f"p{i}", *ax.at(s, r), 5.5)
f.text("r", 306, 12, f"r = {num(corr(ROWS))}", size=16, align="right")
zero = next(i for i, r in enumerate(ROWS) if r[1] == 0)
big = next(i for i, r in enumerate(ROWS) if r[2] > 40000)
f.snap(f"16 ghar: daayein bada size, upar zyada kiraya. Correlation r = {num(corr(ROWS))}. Par dhyaan se dekho.")
f.set(f"p{zero}", fill="miss", w=7)
f.text("z", ax.px(0), ax.py(21000), "0 sq ft ka ghar?", ink="miss", size=12, align="left")
f.snap("Yeh ghar 0 sq ft ka hai. Aisa ghar hota nahi, size likhna reh gaya tha.")
f.drop("z", f"p{zero}")
f.set("r", text=f"r = {num(corr(ok))}", ink="good")
f.snap(f"Woh row hatayi toh r {num(corr(ROWS))} se {num(corr(ok))} ho gaya. Ek galat value rishte ko chhupa rahi thi.")
f.set(f"p{big}", fill="miss")
f.text("z", ax.px(ROWS[big][1]) - 12, ax.py(ROWS[big][2]), "48,000 wala", ink="miss", size=12, align="right")
f.snap("Ab yeh ek bada ghar dekho. Akela hi line ko upar kheench raha hai. Isko alag rakh kar baaki ghar paas se dekhte hain.")
f.drop("z", f"p{big}", "ax*", "x*", "y*")
ax = axes(1200, 16000, (300, 600, 900), (5000, 10000, 15000))
for i, (_, s, r) in enumerate(ROWS):
    if f"p{i}" in f.stage:
        f.set(f"p{i}", x=ax.px(s), y=ax.py(r))
f.set("r", text=f"r = {num(corr(near))}", ink="miss")
f.snap(f"Paas se dekha toh dots bikhre hue hain. r sirf {num(corr(near))}. Kya size kaam ka hi nahi?")
for i, (a, _, _) in enumerate(ROWS):
    if f"p{i}" in f.stage:
        f.set(f"p{i}", fill=AREA[a][0])
ends = {}
for a, (color, _) in AREA.items():
    rows = [r for r in near if r[0] == a]
    w, b = np.polyfit([r[1] for r in rows], [r[2] for r in rows], 1)
    ends[a] = (min(r[1] for r in rows), max(r[1] for r in rows), w, b, corr(rows))
NAME = {"Gaon": (ax.px(1100), ax.py(8500) + 32, "right"), "Bazaar": (310, ax.py(10900), "right"), "Station": (ax.px(900) - 14, ax.py(14000) - 6, "right")}
for a, (x, y, side) in NAME.items():
    f.text(f"n{a}", x, y, a, ink=AREA[a][0], align=side)
f.set("r", ink="soft")
f.snap("Ab har ilaake ko uska rang do. Kuch dikha? Har rang apni seedhi line mein chal raha hai.")
for a, (x0, x1, w, b, r) in ends.items():
    f.line(f"l{a}", *ax.at(x0, w * x0 + b), *ax.at(x1, w * x1 + b), color=AREA[a][0], thick=3)
    f.set(f"n{a}", text=f"{a} {num(r)}")
f.drop("r")
f.snap(f"Ilaake ke andar r {num(min(e[4] for e in ends.values()))} se {num(max(e[4] for e in ends.values()))} hai! Size kaam ka hai, bas har ilaake ka apna bhaav hai. Model ko dono do.")
