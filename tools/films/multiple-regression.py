import numpy as np
from sklearn.linear_model import LinearRegression
from sklearn.preprocessing import StandardScaler

from kit import Film, num

X = np.array([[800, 2, 10], [1000, 2, 4], [1200, 3, 5], [1400, 3, 12], [1500, 3, 2], [1700, 4, 6], [2000, 4, 8], [2200, 5, 1]])
y = np.array([29, 39, 47, 48, 62, 68, 76, 92])
model = LinearRegression().fit(X, y)
W, B = model.coef_, model.intercept_

# The prediction is a pile of parts.
f = Film("hisse-judte", "Andaza kaise judta hai", "Formula aur haath se hisaab", 3, h=220)
LEFT, UNIT = 14, 290 / 62
f.text("t", 14, 14, "1300 sq ft, 3 kamre, 1 saal purana", align="left")
f.line("zero", LEFT, 30, LEFT, 200, color="edge")
parts = [("b", "intercept", B, "soft"), ("s", "size: 0.0341 x 1300", W[0] * 1300, "brand"), ("k", "kamre: 2.859 x 3", W[1] * 3, "accent"), ("u", "umar: -0.896 x 1", W[2], "miss")]
says = ["Shuruaat intercept se. Yeh har ghar mein ek hi baar judta hai.",
        "Size ka hissa wahan se shuru hota hai jahan intercept khatam hua. Sabse lamba hissa yahi hai.",
        "3 kamron ka hissa aage juda.",
        "Umar ka coefficient minus hai, isliye woh peeche kheenchti hai. 1 saal mein sirf 0.9 lakh."]
total, row = 0, 0
for (id, name, v, color), say in zip(parts, says):
    a, b = sorted((total, total + v))
    yy = 32 + 34 * row
    if row:
        f.line(f"{id}j", LEFT + total * UNIT, yy - 14, LEFT + total * UNIT, yy + 20, color="edge", dashed=True, thick=1.5)
    f.box(id, LEFT + a * UNIT, yy, (b - a) * UNIT, 20, fill=color)
    text = f"{name} = {num(v, 1)}"
    if id == "s":
        f.set(id, text=text, ink="white", size=12)
    elif id == "b":
        f.text("bt", LEFT + b * UNIT + 6, yy + 10, text, ink=color, size=12, align="left")
    else:
        f.text(f"{id}t", LEFT + a * UNIT - 8, yy + 10, text, ink=color, size=12, align="right")
    total += v
    row += 1
    f.snap(say)
f.box("sum", LEFT, 176, total * UNIT, 26, f"andaza = {num(total, 1)} lakh", fill="good", ink="white", size=14)
f.snap(f"Sab jod kar {num(total, 1)} lakh. Yahi model ka andaza hai.")
old = total + 14 * W[2]
f.set("t", text="1300 sq ft, 3 kamre, 15 saal purana")
f.set("u", x=LEFT + (total - W[2] + 15 * W[2]) * UNIT, w=-15 * W[2] * UNIT)
f.set("ut", x=LEFT + old * UNIT - 8, text=f"umar: -0.896 x 15 = {num(15 * W[2], 1)}")
f.set("sum", w=old * UNIT, text=f"andaza = {num(old, 1)} lakh")
f.snap(f"Wahi ghar 15 saal purana ho toh sirf umar ka hissa badalta hai. Andaza {num(old, 1)} lakh reh gaya.")

# Rooms take the credit of size when they are alone.
f = Film("credit", "Kamre ne size ka credit kaise le liya", "Coefficient ko sahi padhna", 2, h=212)
alone = LinearRegression().fit(X[:, 1:2], y).coef_[0]
gap = X[7] - X[0]
for i, (x0, high, wide) in enumerate([(14, 40, 90), (196, 66, 110)]):
    f.box(f"h{i}", x0, 78 - high, wide, high, f"{[29, 92][i]} lakh", fill="page", edge="soft", size=14)
    f.text(f"n{i}", x0 + wide / 2, 90, f"{X[7 * i][0]} sq ft, {X[7 * i][1]} kamre", size=12)
f.arrow("go", 112, 58, 188, 58)
f.text("d", 150, 44, "+63 lakh")
f.snap("Data ke do ghar. Doosre mein 3 kamre zyada hain, par woh 1400 sq ft bada bhi hai aur 9 saal kam purana bhi.")
UNIT = 292 / 66
f.text("m", 14, 116, "Model ko sirf kamre dikhaye:", align="left")
f.box("k", 14, 128, alone * 3 * UNIT, 30, f"3 kamre = {num(alone * 3, 1)} lakh", fill="accent", ink="white", size=13)
f.text("c", 14, 180, f"ek kamre ka coefficient {num(alone, 1)}", ink="accent", align="left", size=14)
f.snap(f"Model ko sirf kamre do toh saara credit kamron ko milta hai: har kamre ka {num(alone, 1)} lakh.")
share = gap * W
f.set("m", text="Model ko size aur umar bhi di:")
x = 14
for id, v, name, color in [("s", share[0], f"size {num(share[0], 1)}", "brand"), ("k", share[1], num(share[1], 1), "accent"), ("u", share[2], num(share[2], 1), "violet")]:
    if id == "k":
        f.set("k", x=x, w=v * UNIT - 2, text=name)
    else:
        f.box(id, x, 128, v * UNIT - 2, 30, name, fill=color, ink="white")
    if id != "s":
        f.text(id + "n", x + v * UNIT / 2, 168, {"k": "kamre", "u": "umar"}[id], ink=color, size=12)
    x += v * UNIT
f.top("k")
f.set("c", y=194, text=f"ek kamre ka coefficient {num(W[1], 2)}")
f.snap(f"Ab asli hissedaar saamne aaya: {num(share[0], 1)} lakh size ka tha. Kamre ka coefficient {num(alone, 1)} se {num(W[1], 2)} ho gaya.")

# Raw coefficients against scaled ones.
f = Film("barabar-naap", "Scale karte hi asli bhaari feature dikhta hai", "Kaunsa feature zyada zaroori hai", 1, h=180)
std = LinearRegression().fit(StandardScaler().fit_transform(X), y).coef_
UNIT = 190 / 16
f.text("t", 14, 14, "seedhe coefficients", ink="soft", align="left")
for i, (name, v) in enumerate(zip(["size", "kamre", "umar"], W)):
    yy = 34 + 44 * i
    f.text(f"n{i}", 14, yy + 14, name, align="left", size=14)
    f.box(f"b{i}", 66, yy, max(1.5, abs(v) * UNIT), 28, fill=["brand", "accent", "violet"][i])
    f.text(f"v{i}", 72 + max(1.5, abs(v) * UNIT), yy + 14, num(v, 3), align="left", size=14)
f.snap("Bar jitna lamba, coefficient utna bada. Yahan kamre sabse aage hain aur size dikhta bhi nahi.")
f.set("t", text="size: 1 sq ft ka asar.  kamre: 1 kamre ka asar.")
f.snap("Par muqabla barabar ka nahi: 1 sq ft zara si cheez hai, 1 kamra badi. Unit hi alag hain.")
f.set("t", text="scaling ke baad: sab ek jaisi naap par")
for i, v in enumerate(std):
    f.set(f"b{i}", w=abs(v) * UNIT)
    f.set(f"v{i}", x=72 + abs(v) * UNIT, text=num(v, 2))
f.snap(f"Sabko ek jaisi naap par laao. Ab size {num(std[0], 1)} par hai, yaani is data mein sabse zyada asar usi ka hai.")
