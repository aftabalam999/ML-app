import math

import numpy as np
from sklearn.linear_model import LinearRegression, LogisticRegression

from kit import GROUP, Axes, Film, num

# The ten students of the lesson.
HOURS, PASSED = list(range(1, 11)), [0, 0, 0, 0, 1, 0, 1, 1, 1, 1]


def sig(z):
    return 1 / (1 + math.exp(-z))


def fit(kind, hours, passed):
    m = kind().fit(np.array(hours, float)[:, None], passed)
    return float(np.ravel(m.coef_)[0]), float(np.ravel(m.intercept_)[0])


lw, lb = fit(LinearRegression, HOURS, PASSED)
fw, fb = fit(LinearRegression, HOURS + [40], PASSED + [1])
w, b = fit(LogisticRegression, HOURS, PASSED)
gw, gb = fit(LogisticRegression, HOURS + [40], PASSED + [1])

# A straight line on 0/1 answers, and the S curve in its place.
f = Film("line-se-s", "Seedhi line kahan phisalti hai", "Seedhi line se kaam kyun nahi chalta", 3, h=210)
ax = Axes(f, 0, 11.5, -0.25, 1.25, "ghante", "pass ka chance", left=30, right=312)
for v in (0, 0.5, 1):
    ax.tick(f"y{num(v)}", y=v)
for v in (0, 1):
    f.line(f"g{v}", ax.left, ax.py(v), ax.right, ax.py(v), color="edge", thick=1.5, dashed=True)
for i, (h, p) in enumerate(zip(HOURS, PASSED)):
    f.dot(f"p{i}", *ax.at(h, p), 6, fill=GROUP[p])
f.text("n0", ax.px(8.2), ax.py(0) - 13, "0 = fail", ink="brand", size=12)
f.text("n1", ax.px(2.2), ax.py(1) + 14, "1 = pass", ink="accent", size=12)
f.snap("10 students. Neeche wale fail (0), upar wale pass (1). Pass ka chance in do lakeeron ke beech hi ho sakta hai.")
f.curve("m", ax.path(lambda x: lw * x + lb, x0=0.15, x1=10.85), color="miss")
for k, x in enumerate((1, 10)):
    f.text(f"o{k}", ax.px(x) + (26 if k == 0 else -24), ax.py(lw * x + lb) + (3 if k == 0 else -3), num(lw * x + lb), ink="miss", size=13)
f.snap(f"Seedhi line lagayi. 1 ghante par chance {num(lw + lb)}, 10 ghante par {num(10 * lw + lb)}. Aisa chance hota hi nahi!")
f.drop("o0", "o1")
cut = (0.5 - lb) / lw
f.line("c", ax.px(cut), ax.top, ax.px(cut), ax.bottom, color="text", thick=2, dashed=True)
f.text("cn", ax.px(cut), 11, f"had {num(cut, 1)}", size=13)
f.snap(f"Line jahan 0.5 kaat-ti hai, wahi had hai: {num(cut, 1)} ghante. Yahan tak theek hai.")
cut2 = (0.5 - fb) / fw
f.set("m", path=ax.flat(lambda x: fw * x + fb))
f.set("c", x=ax.px(cut2), w=ax.px(cut2))
f.set("cn", x=ax.px(cut2), text=f"had {num(cut2, 1)}")
f.text("far", 314, 11, "40 ghante →", ink="accent", size=12, align="right")
f.snap(f"Ab 40 ghante padhne wala ek pass student aaya, graph se bahut daayein. Line jhuk gayi, had {num(cut2, 1)} par khisak gayi.")
cut3 = -gb / gw
f.set("m", path=ax.flat(lambda x: sig(gw * x + gb)), edge="good")
f.set("c", x=ax.px(cut3), w=ax.px(cut3))
f.set("cn", x=ax.px(cut3), text=f"had {num(cut3, 1)}")
f.snap(f"Logistic regression ka S curve: 0 aur 1 ke beech hi rehta hai. 40 wala student saath hai, phir bhi had {num(cut3, 1)} par hai.")

# What sigmoid does: the whole number line is pressed into 0..1.
f = Film("sigmoid-dabaye", "Sigmoid har score ko 0 aur 1 ke beech dabata hai", "Sigmoid: S jaisa curve", 2, h=170)
zx = lambda z: 160 + z * 21
p_x = lambda p: 70 + p * 180
f.line("zl", 8, 52, 312, 52, color="edge", thick=3)
f.text("zn", 8, 12, "score z", ink="soft", size=12, align="left")
f.line("pl", p_x(0), 126, p_x(1), 126, color="edge", thick=3)
f.text("pn", 8, 104, "chance p", ink="soft", size=12, align="left")
Z = [-4, -2, 0, 2, 4]
for i, z in enumerate(Z):
    f.dot(f"d{i}", zx(z), 52, 8, fill=GROUP[0] if z < 0 else "soft" if z == 0 else GROUP[1])
    f.text(f"z{i}", zx(z), 32, z, size=13)
for v in (0, 1):
    f.text(f"e{v}", p_x(v) + (-16 if v == 0 else 16), 126, v, size=13, ink="soft")
f.snap("Line se nikle 5 score, barabar doori par. Score kuch bhi ho sakta hai, minus mein bhi.")
for i, z in enumerate(Z):
    f.arrow(f"a{i}", zx(z), 62, p_x(sig(z)), 116, color="edge", thick=1.5)
    f.dot(f"q{i}", p_x(sig(z)), 126, 8, fill=f.stage[f"d{i}"]["fill"])
    f.set(f"d{i}", alpha=0.35)
    if z % 4 == 0:
        f.text(f"p{i}", p_x(sig(z)), 150, num(sig(z), 3), size=13)
f.snap("Sigmoid ne sabko 0 aur 1 ke beech utaar diya. z = 0 theek beech mein gira: p = 0.5.")
f.set(["d0", "d1", "d3", "d4", "q0", "q4", "q2", "a0", "a4", "a2"], alpha=0.2)
f.set(["d1", "d3"], alpha=1)
f.set(["a1", "a3"], edge="violet", thick=2.5)
f.drop("p0", "p4", "p2")
for i in (1, 3):
    f.text(f"p{i}", p_x(sig(Z[i])), 150, num(sig(Z[i]), 3), size=13)
f.snap("Beech mein z ka thoda farq bhi chance ko kaafi hila deta hai: -2 se 2 tak p 0.119 se 0.881.")
f.set(["d1", "d3", "q1", "q3", "a1", "a3"], alpha=0.2)
f.set(["d4", "q4", "a4"], alpha=1)
f.set("a4", edge="violet", thick=2.5)
f.set("z4", text="7", x=zx(7))
f.set("d4", x=zx(7))
f.set("a4", x=zx(7), w=p_x(sig(7)))
f.set("q4", x=p_x(sig(7)))
f.drop("p1", "p3")
f.text("p4", p_x(sig(7)), 150, num(sig(7), 3), size=13)
f.snap(f"Kinare par ulta: z 4 se 7 ho gaya, phir bhi p sirf {num(sig(4), 3)} se {num(sig(7), 3)} hua. 1 ke paar kabhi nahi jaata.")

# Learning: the S curve turns until the misses are small. Steps of gradient descent on the lesson's model.
f = Film("s-seekhe", "S curve apni jagah kaise dhoondhta hai", "Model w aur b kaise seekhta hai", 5, h=210)
ax = Axes(f, 0, 11, 0, 1.12, "ghante", "pass ka chance", left=30, right=312)
for v in (0, 0.5, 1):
    ax.tick(f"y{num(v)}", y=v)


def loss(w, b):
    return sum(-math.log(sig(w * h + b) if p else 1 - sig(w * h + b)) for h, p in zip(HOURS, PASSED)) / 10


tw = tb = 0.0
done = 0
for i, (h, p) in enumerate(zip(HOURS, PASSED)):
    f.line(f"m{i}", *ax.at(h, p), *ax.at(h, sig(tw * h + tb)), color="miss", thick=1.5, alpha=0.6)
f.curve("s", ax.path(lambda x: sig(tw * x + tb)), color="good")
for i, (h, p) in enumerate(zip(HOURS, PASSED)):
    f.dot(f"p{i}", *ax.at(h, p), 6, fill=GROUP[p])
f.text("l", 312, 11, f"loss {num(loss(tw, tb))}", ink="miss", size=14, align="right")
f.snap("Shuruaat w = 0, b = 0: sabko 50% chance. Laal lakeer batati hai ki andaza asli jawab se kitna door hai.")
for upto, say in [(1, "Pehla kadam: curve uthne laga. Jitne zyada ghante, utna zyada chance badha."),
                  (60, "60 kadam: daayein upar, baayein neeche. Laal lakeerein chhoti ho rahi hain."),
                  (20000, "Bahut kadam baad: w = {w}, b = {b}. Yahi lesson wala S curve hai.")]:
    while done < upto:
        miss = [sig(tw * h + tb) - p for h, p in zip(HOURS, PASSED)]
        tw, tb = tw - 0.02 * (sum(m * h for m, h in zip(miss, HOURS)) + tw), tb - 0.02 * sum(miss)
        done += 1
    f.set("s", path=ax.flat(lambda x: sig(tw * x + tb)))
    for i, h in enumerate(HOURS):
        f.set(f"m{i}", h=ax.py(sig(tw * h + tb)))
    f.set("l", text=f"loss {num(loss(tw, tb))}")
    f.snap(say.format(w=num(w, 3), b=num(b, 3)))
assert abs(tw - w) < 0.002 and abs(tb - b) < 0.01
for i, h in enumerate(HOURS):
    if h not in (5, 6):
        f.set(f"m{i}", alpha=0.15)
    else:
        f.set(f"m{i}", thick=3.5, alpha=1)
        f.text(f"t{i}", ax.px(h) + (-20 if h == 5 else 20), ax.py(0.78 if h == 5 else 0.2), f"{h} gh.", size=12)
f.snap("Do student phir bhi ulte hain: 5 ghante wala pass, 6 wala fail. Ek S curve dono ko khush nahi kar sakta.")
