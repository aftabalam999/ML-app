import numpy as np
from sklearn.metrics import r2_score

from kit import Axes, Film, num

# The same MAE, a very different RMSE: every miss becomes a square.
f = Film("do-model", "MAE barabar, phir bhi ek model khatarnaak", "Ek badi galti kya karti hai", 1, h=196)
UNIT = 4.6
MISS = {"P": [4, 4, 4, 4, 4], "Q": [1, 1, 1, 1, 16]}
BASE = {"P": 62, "Q": 168}


def block(m, i, wide):
    """A bar or a square as a curve: a small box would be round."""
    a, b, c, d = 92 + 37 * i, BASE[m] - MISS[m][i] * UNIT, 92 + 37 * i + wide, BASE[m]
    return [(a, b), (c, b), (c, d), (a, d), (a, b)]


for m, color in (("P", "brand"), ("Q", "accent")):
    f.text(f"{m}n", 8, BASE[m] - 44, f"Model {m}", ink=color, align="left", size=14)
    f.line(f"{m}z", 90, BASE[m], 314, BASE[m], color="edge")
    for i, v in enumerate(MISS[m]):
        f.curve(f"{m}{i}", block(m, i, 10), color, 1, fill=color)
        f.text(f"{m}{i}t", 97 + 37 * i, BASE[m] + 11, v, size=12, ink="soft")
f.snap("Do model, 5-5 andaze. Har bar ek galti hai. P har baar 4 se chooka, Q chaar baar 1 se aur ek baar 16 se.")
for m in MISS:
    f.text(f"{m}a", 8, BASE[m] - 24, f"MAE {num(np.mean(MISS[m]))}", align="left")
f.snap("Galtiyon ka average: dono ka MAE 4. MAE ke hisaab se dono ek jaise hain.")
for m in MISS:
    for i, v in enumerate(MISS[m]):
        f.set(f"{m}{i}", path=[c for p in block(m, i, v * UNIT) for c in p])
        f.set(f"{m}{i}t", x=92 + 37 * i + max(10, v * UNIT) / 2, text=v * v)
f.snap("Ab har galti ka square banao. 4 ka square 16 hai, par 16 ka square 256! Ek hi galti sab par bhaari pad gayi.")
rmse = {m: np.sqrt(np.mean(np.square(MISS[m]))) for m in MISS}
for m in MISS:
    f.text(f"{m}r", 8, BASE[m] - 5, f"RMSE {num(rmse[m], 1)}", align="left", ink="miss" if m == "Q" else "text")
f.snap(f"RMSE: P ka {num(rmse['P'], 1)}, Q ka {num(rmse['Q'], 1)}. Badi galti mehngi ho toh RMSE dekho, woh isko chhupne nahi deta.")

# R2: our squares against those of the average.
REAL = np.array([30, 45, 52, 61, 80])
GUESS = np.array([33, 44, 49, 66, 74])
BAD = np.array([60, 60, 60, 60, 40])
mean = REAL.mean()
f = Film("aalsi-se-muqabla", "R2: aalsi model se kitna behtar?", "R2: aalsi model se muqabla", 3, h=220)
ax = Axes(f, 0.4, 5.6, 20, 90, "5 ghar", "keemat (lakh)", right=196)
for v in (30, 50, 70):
    ax.tick(f"y{v}", y=v)
for i, v in enumerate(REAL):
    f.dot(f"p{i}", *ax.at(i + 1, v), 5)
f.snap("5 gharon ki asli keemat. Pehle sabse aalsi model dekhte hain: har ghar ke liye bas average bol do.")
total = ((REAL - mean) ** 2).sum()
SCALE = 140 / ((REAL - BAD) ** 2).sum()
BOTTOM = 196


def lines(guess, color):
    for i, (v, g) in enumerate(zip(REAL, guess)):
        x = ax.px(i + 1)
        if f"g{i}" in f.stage:
            f.set(f"m{i}", h=ax.py(g))
            f.set(f"g{i}", y=ax.py(g), h=ax.py(g), edge=color)
        else:
            f.line(f"m{i}", x, ax.py(v), x, ax.py(g), color="miss", thick=2.5)
            f.line(f"g{i}", x - 15, ax.py(g), x + 15, ax.py(g), color=color, thick=4)
        f.top(f"p{i}")


lines([mean] * 5, "soft")
f.box("tot", 214, BOTTOM - total * SCALE, 40, total * SCALE, fill="soft")
f.text("totv", 234, BOTTOM - total * SCALE - 10, num(total, 0))
f.text("totl", 234, BOTTOM + 12, "aalsi", ink="soft")
f.snap(f"Har ghar par average {num(mean, 1)}. Laal lakeerein uski galtiyan hain. Unke square ka total {num(total, 0)}, daayein wala bar.")
for guess, color, say in [(GUESS, "good", "Ab tumhara model. Hari patti asli dot ke paas hai, galtiyan chhoti. Square ka total sirf {ss}. R2 = 1 - {ss} / {tot} = {r}."),
                          (BAD, "miss", "Ek kharab model: 60, 60, 60, 60, 40. Uski galti aalsi se bhi zyada hai, isliye R2 minus mein, {r}.")]:
    ss = ((REAL - guess) ** 2).sum()
    r = num(r2_score(REAL, guess), 3 if guess is GUESS else 2)
    lines(guess, color)
    high = ss * SCALE
    if "res" not in f.stage:
        f.box("res", 266, BOTTOM - high, 40, high, fill=color)
        f.text("resv", 286, 0, "")
        f.text("resl", 286, BOTTOM + 12, "")
        f.text("r", 314, 14, "", size=15, align="right")
    f.set("res", y=BOTTOM - high, h=high, fill=color)
    f.set("resv", y=BOTTOM - high - 10, text=num(ss, 0))
    f.set("resl", text="tumhara" if guess is GUESS else "kharab", ink=color)
    f.set("r", text=f"R2 = {r}", ink=color)
    f.snap(say.format(ss=num(ss, 0), tot=num(total, 0), r=r))
