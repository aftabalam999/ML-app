import math

import numpy as np
from sklearn.svm import SVC

from kit import GROUP, Axes, Film, num

X = np.array([[150, 2], [170, 3], [140, 1], [160, 2], [130, 3], [120, 7], [140, 8], [110, 6], [150, 9], [130, 7]], float)
Y = [0] * 5 + [1] * 5
m = SVC(kernel="linear").fit(X, Y)
(w1, w2), b = m.coef_[0], float(m.intercept_[0])
wide = 2 / math.hypot(w1, w2)

f = Film("sadak", "Sabse chaudi sadak dhoondho", "Sadak ke hisse", 1, h=220)
ax = Axes(f, 105, 175, 0, 10, "wazan", "khurdurapan", left=14, right=312)


def road(half):
    """The strip |f(x)| <= half, as corners."""
    y = lambda x, s: (s * half - b - w1 * x) / w2
    return [ax.at(105, y(105, 1)), ax.at(175, y(175, 1)), ax.at(175, y(175, -1)), ax.at(105, y(105, -1)), ax.at(105, y(105, 1))]


flat = lambda pts: [c for p in pts for c in p]
LINES = [(0.0, 3.3), (0.1, -7.5), (w1 / -w2, -b / w2)]
for a, c in LINES:  # all of them keep the groups apart
    assert all((y > a * x + c) == bool(t) for (x, y), t in zip(X, Y))
for k, (a, c) in enumerate(LINES):
    f.line(f"l{k}", *ax.at(105, max(0, a * 105 + c)), *ax.at(175, a * 175 + c), color="soft", thick=2)
for i, p in enumerate(X):
    f.dot(f"p{i}", *ax.at(*p), 7, fill=GROUP[Y[i]])
f.text("t0", ax.px(170), ax.py(1.1), "seb", ink="brand", align="right")
f.text("t1", ax.px(108), ax.py(8.6), "santra", ink="accent", align="left")
f.snap("Teen line, teeno seb aur santra ko poora sahi alag karti hain. Toh kaunsi lein?")
f.set(["l1", "l2"], alpha=0.15)
f.set("l0", edge="miss", thick=3)
new = (165, 3.9)
f.dot("n", *ax.at(*new), 9, fill="text", text="?", size=13)
f.snap("Yeh line sebon se chipki hai. Naya phal seb jaisa hi hai, par zara upar hote hi santra wali taraf gir gaya.")
f.drop("l0", "l1")
f.put("r", "curve", path=flat(road(0.08)), edge="good", thick=1.5, fill="goodSoft")
f.stage = {"r": f.stage.pop("r"), **f.stage}
f.set("l2", edge="good", thick=3, alpha=1)
f.snap("Ab beech wali line lo aur usko dono taraf barabar chauda karo, jaise sadak bana rahe ho.")
f.set("r", path=flat(road(1)))
f.text("w", ax.px(162), ax.py(w1 / -w2 * 162 - b / w2) - 14, f"chaudai {num(wide, 1)}", ink="good", size=13)
f.snap("Sadak tab tak phailti hai jab tak kisi phal se na takraye. Sabse chaudi sadak wali line jeet gayi. Naya phal ab seb ki taraf hai.")
sup = [i for i, p in enumerate(X) if any((p == s).all() for s in m.support_vectors_)]
for i in sup:
    f.set(f"p{i}", edge="text", thick=3, w=9)
for i in range(10):
    if i not in sup:
        f.set(f"p{i}", alpha=0.35)
f.snap(f"Kinaare ko chhoone wale {len(sup)} phal support vectors hain. Sadak inhi par tiki hai.")
keep = SVC(kernel="linear").fit(X[sup], [Y[i] for i in sup])
assert np.allclose(keep.coef_, m.coef_, atol=1e-3)
f.drop(*[f"p{i}" for i in range(10) if i not in sup])
f.snap("Baaki sab phal hata do, phir se seekho: sadak bilkul wahi. Door walon se koi farq nahi padta.")

# The kernel idea: a new feature z = x*x + y*y lifts the outer ring.
rng = np.random.default_rng(2)
P = rng.uniform(-2, 2, size=(80, 2))  # the lesson's points
inside = (P ** 2).sum(1) < 1.5
pick = [i for i in range(80) if abs((P[i] ** 2).sum() - 1.5) > 0.3][:44]
f = Film("kernel-uthao", "Gol ghera, seedhi line: naya feature kaam aaya", "Kernel trick: jab seedhi line fail ho", 2, h=220)
S = 48
up = lambda p: (160 + S * p[0], 112 - S * p[1])
side = lambda p: (160 + S * p[0], 200 - 23 * (p ** 2).sum())
f.box("s", 160 - 2.05 * S, 112 - 2.05 * S, 4.1 * S, 4.1 * S, fill="none", edge="edge")
for i in pick:
    f.dot(f"p{i}", *up(P[i]), 5, fill=GROUP[int(inside[i])])
f.text("a", 4, 12, "upar se", ink="soft", size=12, align="left")
f.snap("Ek group beech mein, doosra uske charon taraf. Yeh upar se dikh raha hai: ek taraf x, doosri taraf y.")
f.line("l", 62, 60, 258, 150, color="miss", thick=3)
f.snap("Koi bhi seedhi line kheencho, beech wale ke saath bahar wale bhi aa jaate hain. Line fail.")
f.drop("l", "s")
f.line("g", 50, 204, 270, 204, color="edge")
f.arrow("zu", 40, 204, 40, 20, color="soft")
f.text("zn", 36, 12, "z = x² + y²", ink="violet", size=13, align="left")
f.drop("a")
f.text("b", 314, 12, "side se", ink="soft", size=12, align="right")
for i in pick:
    f.set(f"p{i}", x=side(P[i])[0], y=side(P[i])[1])
f.snap("Naya feature z jodo: beech se doori ka square. Ab side se dekho. Jo beech se door the, woh upar uth gaye.")
f.line("l", 50, 200 - 23 * 1.5, 270, 200 - 23 * 1.5, color="good", thick=3)
f.text("ln", 274, 200 - 23 * 1.5, "z = 1.5", ink="good", size=12, align="left")
f.snap("Ab z = 1.5 par ek seedhi line kaafi hai: andar wale neeche, bahar wale upar.")
f.drop("l", "ln", "g", "zu", "zn", "b")
f.box("s", 160 - 2.05 * S, 112 - 2.05 * S, 4.1 * S, 4.1 * S, fill="none", edge="edge")
f.text("a", 4, 12, "upar se", ink="soft", size=12, align="left")
for i in pick:
    f.set(f"p{i}", x=up(P[i])[0], y=up(P[i])[1])
f.dot("c", 160, 112, S * math.sqrt(1.5), fill="none", edge="good", thick=3)
f.snap("Wapas upar se dekho: wahi seedhi had yahan gol ghera ban gayi. Kernel yahi kaam naye feature banaye bina karta hai.")
