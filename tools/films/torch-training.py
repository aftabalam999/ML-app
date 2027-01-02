import math
import warnings

import numpy as np
from sklearn.neural_network import MLPRegressor

from kit import Axes, Film, num

warnings.filterwarnings("ignore")

# The loop with real numbers: the price per kilo of the autograd lesson.
KG, DAAM, LR = [1, 2, 3], [40, 70, 100], 0.05
w, b = 20.0, 5.0
f = Film("ek-chakkar", "Training ka ek poora chakkar, asli number ke saath", "Poora chakkar ek nazar mein", 2, h=226)
STEPS = ["zero_grad()", "out = model(X)", "loss", "backward()", "step()"]
for i, t in enumerate(STEPS):
    f.box(f"s{i}", 24, 8 + 42 * i, 116, 28, t, fill="page", size=13)
    if i:
        f.arrow(f"a{i}", 82, 8 + 42 * i - 13, 82, 8 + 42 * i - 1, color="edge")
f.curve("back", [(22, 190), (10, 190), (10, 22), (17, 22)], color="edge", thick=2)
f.curve("head", [(13, 17), (20, 22), (13, 27)], color="edge", thick=2)
f.line("mid", 156, 8, 156, 218, color="line", thick=1.5)


def show(id, y, name, text, ink="text"):
    if f"{id}n" not in f.stage:
        f.text(f"{id}n", 168, y, name, ink="soft", size=12, align="left")
        f.text(f"{id}v", 168, y + 18, "", size=14, align="left")
    f.set(f"{id}v", text=text, ink=ink)


def on(i):
    for k in range(5):
        f.set(f"s{k}", fill="brand" if k == i else "page", ink="white" if k == i else "text")


def rows(hot):
    guess = [w * k + b for k in KG]
    err = [g - d for g, d in zip(guess, DAAM)]
    return guess, sum(e * e for e in err) / 3, 2 * sum(e * k for e, k in zip(err, KG)) / 3, 2 * sum(err) / 3


def weights(ink="text"):
    show("w", 18, "weights", f"w {num(w)},  b {num(b)}", ink)


show("w", 18, "", ""), show("o", 66, "", ""), show("l", 118, "", ""), show("g", 168, "", "")
for id, name in (("w", "weights"), ("o", "andaza (sahi 40, 70, 100)"), ("l", "loss"), ("g", "gradient")):
    f.set(f"{id}n", text=name)
weights()
show("o", 0, "", "-"), show("l", 0, "", "-"), show("g", 0, "", "khaali", "brand")
on(0)
f.snap("1, 2 aur 3 kilo ke daam seekhne hain. Pehla kaam: pichhla gradient saaf.")
guess, loss, gw, gb = rows(0)
show("g", 0, "", "khaali")
on(1)
show("o", 0, "", ", ".join(num(v) for v in guess), "brand")
f.snap("Andaza, yaani forward pass. Model ne 25, 45, 65 bola. Sahi daam isse kaafi zyada hain.")
on(2)
show("o", 0, "", ", ".join(num(v) for v in guess))
show("l", 0, "", num(loss), "miss")
f.snap(f"Loss teeno galtiyon ko ek number bana deta hai: {num(loss)}. Abhi koi weight nahi badla.")
on(3)
show("l", 0, "", num(loss))
show("g", 0, "", f"w {num(gw)},  b {num(gb)}", "miss")
f.snap("`backward()` ne har weight ka gradient nikaala. Dono minus hain, yaani dono ko badhana hai. Weights abhi bhi wahi hain.")
on(4)
w, b = w - LR * gw, b - LR * gb
show("g", 0, "", f"w {num(gw)},  b {num(gb)}")
weights("good")
f.snap(f"`step()` ne asli badlaav kiya: w 20 se {num(w)}, b 5 se {num(b)}. Ek chakkar poora.")
before = loss
guess, loss, gw, gb = rows(0)
on(2)
weights()
f.set(["back", "head"], edge="brand", thick=3)
show("o", 0, "", ", ".join(num(v, 1) for v in guess), "brand")
show("l", 0, "", num(loss), "good")
show("g", 0, "", "khaali")
f.snap(f"Phir upar se: saaf, andaza, loss. Loss {num(before)} se {num(loss)} par aa gaya. Yahi chakkar baar-baar chalta hai.")

# The table of the lesson as two curves.
TABLE = [(1, 2.412, 1.367), (25, 0.339, 0.403), (100, 0.178, 0.289), (500, 0.151, 0.308), (2000, 0.084, 0.420)]
BEST = (73, 0.288)
f = Film("kab-rukein", "Do loss ek saath: kab rukna tha", "Loss ki kahani padhna", 2, h=206)
ax = Axes(f, math.log(18), math.log(2300), 0, 0.5, "epoch", "loss", left=34, right=306, top=26, bottom=170)
f.set("axxl", y=197)
for v in (25, 100, 500, 2000):
    ax.tick(f"x{v}", x=math.log(v), text=str(v))
for v in (0, 0.2, 0.4):
    ax.tick(f"y{v}", y=v)
train = [(math.log(e), t) for e, t, _ in TABLE[1:]]
val = sorted([(math.log(e), v) for e, _, v in TABLE[1:]] + [(math.log(BEST[0]), BEST[1])])
f.text("tn", 250, 12, "train", ink="brand", size=13)
f.text("vn", 150, 12, "validation", ink="accent", size=13)


def upto(points, x, n=24):
    """The line through the points as far as x; always the same number of points, so that it can grow."""
    xs = [points[0][0] + (x - points[0][0]) * i / n for i in range(n + 1)]
    return [ax.at(a, float(np.interp(a, *zip(*points)))) for a in xs]


f.curve("t", upto(train, train[0][0]), color="brand")
f.curve("v", upto(val, val[0][0]), color="accent")
for id, points, color in (("t", train, "brand"), ("v", val, "accent")):
    f.dot(f"{id}0", *ax.at(*points[0]), 5, fill=color)
    f.text(f"{id}t", 0, 0, "", ink=color, size=13)


def to(epoch, t, v, say):
    x = math.log(epoch)
    for id, points, value in (("t", train, t), ("v", val, v)):
        f.set(id, path=[c for p in upto(points, x) for c in p])
        px, py = ax.at(x, value)
        f.set(f"{id}0", x=px, y=py)
        f.set(f"{id}t", x=min(px + 6, 288), y=py + (-16 if id == "v" else 17), text=num(value, 3))
    f.snap(say)


to(25, 0.339, 0.403, "Epoch 1 mein loss 2.412 aur 1.367 tha, is graph se bahut upar. Epoch 25 tak dono tezi se gire.")
to(100, 0.178, 0.289, "Epoch 100: dono neeche aaye. Par validation ab lagbhag ruk gaya hai.")
to(500, 0.151, 0.308, "Epoch 500: train gir raha hai, par validation thoda upar mud gaya. Yahin se shak karo.")
to(2000, 0.084, 0.420, "Epoch 2000: train sabse kam, par validation upar jaata ja raha hai. Yeh overfitting hai.")
x, y = ax.at(math.log(BEST[0]), BEST[1])
f.line("stop", x, 30, x, 170, color="good", dashed=True)
f.dot("best", x, y, 7, fill="good")
f.text("bt", x + 8, 42, "epoch 73: 0.288", ink="good", size=13, align="left")
f.set(["t", "t0", "tt", "v0", "vt"], alpha=0.4)
f.snap("Validation epoch 73 par sabse kam tha. Early stopping inhi weights ko yaad rakhta hai. Graph table ke points jodkar bana hai.")

# The line itself, from a run of the same kind: 24 dots on a wave, 64-64 neurons.
rng = np.random.default_rng(2)
wave = lambda v: np.sin(1.5 * v)
X = np.sort(rng.uniform(-3, 3, 24))[:, None]
Y = wave(X[:, 0]) + rng.normal(0, 0.35, 24)
XV = rng.uniform(-3, 3, 200)[:, None]
YV = wave(XV[:, 0]) + rng.normal(0, 0.35, 200)
net = MLPRegressor((64, 64), learning_rate_init=0.005, alpha=0, batch_size=24, random_state=2)
f = Film("lehar-ya-ratna", "Model lehar seekhta hai, phir dots ratta hai", "Loss ki kahani padhna", 4, h=206)
ax = Axes(f, -3, 3, -2.1, 2.1, left=8, right=312, top=6, bottom=170)
f.drop("axx", "axy")
f.curve("w", ax.path(lambda v: float(wave(v)), n=60), color="edge", thick=6)
for i in range(24):
    f.dot(f"p{i}", *ax.at(X[i, 0], min(2, max(-2, Y[i]))), 4, fill="accent")
f.text("e", 10, 190, "moti grey line: asli lehar", ink="soft", size=13, align="left")
f.snap("24 dots, lehar ke aas-paas thode hile hue. Yeh data humne alag se banaya hai, isliye number table se alag honge.")
runs, done, scores = {}, 0, []
for n in range(1, 2001):
    net.partial_fit(X, Y)
    scores.append(((net.predict(XV) - YV) ** 2).mean())
    if n in (1, int(np.argmin(scores)) + 1, 2000):
        fit = net.predict(np.linspace(-3, 3, 91)[:, None])
        runs[n] = [ax.at(a, min(2.1, max(-2.1, v))) for a, v in zip(np.linspace(-3, 3, 91), fit)], ((net.predict(X) - Y) ** 2).mean(), scores[-1]
best = int(np.argmin(scores)) + 1
for n, say in ((1, "Epoch 1: model ki line lagbhag seedhi hai. Usne abhi kuch nahi seekha."),
               (best, f"Epoch {best}: line lehar ke saath chal rahi hai. Kuch dots se door hai, aur yeh theek hai. Naye data par yahan sabse achhi."),
               (2000, "Epoch 2000: line har dot ko chhoone ke liye tedhi-medhi ho gayi. Train loss lagbhag 0, par naye data par galti badh gayi.")):
    path, t, v = runs[n]
    if "m" in f.stage:
        f.set("m", path=[c for p in path for c in p], edge="miss" if n == 2000 else "good")
    else:
        f.curve("m", path, color="brand")
        f.top(*[f"p{i}" for i in range(24)])
    f.set("e", text=f"train {num(t, 3)}     naya data {num(v, 3)}", ink="text", size=14)
    f.snap(say)
