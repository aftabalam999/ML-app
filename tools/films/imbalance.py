import numpy as np
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import train_test_split

from kit import Axes, Film, num

# The lesson's 5000 payments (made with random numbers), 100 of them fraud.
rng = np.random.default_rng(0)
y = np.array([1] * 100 + [0] * 4900)
X = rng.normal(size=(5000, 2))
X[:100] += 2
a, b, ya, yb = train_test_split(X, y, test_size=0.3, stratify=y, random_state=0)
plain, heavy = LogisticRegression().fit(a, ya), LogisticRegression(class_weight="balanced").fit(a, ya)

f = Film("line-jhuki", "class_weight line ko kaise khiskata hai", "Kadam 2: class_weight", 3, h=236)
ax = Axes(f, -3.2, 5.2, -3.2, 5.2, left=8, right=312, top=42, bottom=230)
f.drop("axx", "axy")
f.box("bg", 8, 42, 304, 188, fill="page")
fraud, fine = b[yb == 1], b[yb == 0][::12]


def zone(m):
    """Where the model says fraud, as four corners inside the graph."""
    (w1, w2), c = m.coef_[0], m.intercept_[0]
    yr = (-c - w1 * 5.2) / w2
    xt = (-c - w2 * 5.2) / w1
    lo = (5.2, yr) if yr > -3.2 else ((-c + w2 * 3.2) / w1, -3.2)
    pts = [ax.at(xt, 5.2), ax.at(5.2, 5.2), ax.at(5.2, max(yr, -3.2)), ax.at(*lo), ax.at(xt, 5.2)]
    return [v for p in pts for v in p]


def numbers(m):
    g = m.predict(b)
    hit = int(((g == 1) & (yb == 1)).sum())
    return hit, int(g.sum()) - hit, hit / 30, hit / g.sum()


for i, p in enumerate(fine):
    f.dot(f"n{i}", *ax.at(*np.clip(p, -3.1, 5.1)), 2.6, fill="brand")
for i, p in enumerate(fraud):
    f.dot(f"p{i}", *ax.at(*np.clip(p, -3.1, 5.1)), 4, fill="accent", edge="white", thick=1)
f.dot("l0", 12, 10, 3, fill="brand")
f.text("l0t", 20, 10, "theek (12 mein 1 dikhaya)", ink="brand", size=12, align="left")
f.dot("l1", 200, 10, 4.5, fill="accent")
f.text("l1t", 209, 10, "fraud (saare 30)", ink="accent", size=12, align="left")
f.snap("Test ke 1500 payment, sirf 30 fraud (banaya hua data). Dono thode mile hue hain, koi line poora saaf nahi kaat sakti.")
hit, false, rec, pre = numbers(plain)
f.put("z", "curve", path=zone(plain), fill="accentSoft", edge="accent", thick=2)
f.stage = {"bg": f.stage.pop("bg"), "z": f.stage.pop("z"), **f.stage}
f.text("r", 10, 30, f"recall {num(rec)}", size=14, align="left")
f.text("q", 200, 30, f"precision {num(pre)}", size=14, align="left")
f.text("zn", 306, 54, "fraud bola", ink="accent", size=12, align="right")
f.snap(f"Aam model: bheed theek walon ki hai, toh line unse door rahi. {hit} fraud pakde, {30 - hit} chhoot gaye, jhoothe alarm sirf {false}.")
f.set([f"p{i}" for i in range(30)], w=7.5)
f.top(*[f"p{i}" for i in range(30)])
f.snap("`class_weight=\"balanced\"`: seekhte waqt 1 fraud ki galti 49 theek payment ke barabar. Maano har fraud bahut bhaari ho gaya.")
hit, false, rec, pre = numbers(heavy)
f.set("z", path=zone(heavy))
f.set("r", text=f"recall {num(rec)}", ink="good")
f.set("q", text=f"precision {num(pre)}", ink="miss")
f.snap(f"Line theek walon ki taraf khisak gayi. Ab {hit} fraud pakde, par jhoothe alarm {false}. Model ne naya nahi seekha, bas line hili.")

# The cost of both mistakes at five thresholds.
chance = plain.predict_proba(b)[:, 1]
f = Film("kharch-u", "Had neeche laao, kharch dekho", "Kadam 3: had khiskao", 2, h=230)
HAD = [0.5, 0.2, 0.05, 0.02, 0.01]
BOTTOM, TALL = 192, 140
f.box("l0", 8, 5, 12, 12, fill="miss")
f.text("l0t", 25, 11, "chhoote fraud", ink="miss", size=12, align="left")
f.box("l1", 126, 5, 12, 12, fill="accent")
f.text("l1t", 143, 11, "jhoothe alarm", ink="accent", size=12, align="left")
f.line("ax", 8, BOTTOM, 312, BOTTOM, color="edge")
f.text("hn", 160, 221, "had", ink="soft", size=12)
cost = []
for n, had in enumerate(HAD):
    g = chance >= had
    miss, false = int((~g & (yb == 1)).sum()), int((g & (yb == 0)).sum())
    m, j = miss * 5000, false * 100
    cost.append(m + j)
    left, u = 14 + 60 * n, TALL / 76000
    f.box(f"m{n}", left, BOTTOM - m * u, 50, m * u, str(miss), fill="miss", ink="white", size=13)
    f.box(f"j{n}", left, BOTTOM - (m + j) * u, 50, j * u, str(false) if j * u > 15 else "", fill="accent", ink="white", size=13)
    f.text(f"t{n}", left + 25, BOTTOM - (m + j) * u - 10, f"{m + j:,}", size=13)
    f.text(f"h{n}", left + 25, BOTTOM + 13, num(had), size=13)
    for k in range(n):
        f.set([f"m{k}", f"j{k}"], alpha=0.45)
    f.snap([f"Had 0.5: {miss} fraud chhoote, har ek 5000 ka nuksaan. Jhoothe alarm {false}, har ek 100 ka. Kul 75,300 rupaye.",
            f"Had 0.2: {miss} chhoote, {false} jhoothe alarm. Kharch kaafi gira.",
            f"Had 0.05: {false} jhoothe alarm ho gaye, par har ek sasta hai. Kul kharch phir bhi kam.",
            f"Had 0.02: sirf {miss} fraud chhoote, {false} jhoothe alarm. Kharch {m + j:,}.",
            f"Had 0.01: {false} jhoothe alarm, aur bacha sirf ek aur fraud. Kharch phir badhne laga!"][n])
best = cost.index(min(cost))
for k in range(5):
    f.set([f"m{k}", f"j{k}"], alpha=1 if k == best else 0.3)
f.set(f"t{best}", ink="good", size=15)
f.text("fo", 312, 34, "100 / (100 + 5000) = 0.02", ink="good", size=13, align="right")
f.snap("Sabse sasti had 0.02, aur formula bhi yahi kehta hai. 0.5 koi pakka niyam nahi tha.")
