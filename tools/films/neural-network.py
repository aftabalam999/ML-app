import math
import warnings

import numpy as np
from sklearn.neural_network import MLPClassifier

from kit import Axes, Film, num

warnings.filterwarnings("ignore")


def sigmoid(z):
    return 1 / (1 + math.exp(-z))


# One neuron, the two students of the example.
W, B = (0.8, -0.6), -1
f = Film("ek-neuron", "Ek neuron ke andar number kaise chalta hai", "Ek neuron ke andar", 2, h=232)
first, second = (4, 1.5), (1, 5)
for i, (name, w) in enumerate(zip(("padhai", "mobile"), W)):
    f.box(f"x{i}", 8, 8 + 34 * i, 92, 26, f"{name} {num(first[i])}", fill="brandSoft", ink="brandDeep")
ax = Axes(f, -5, 5, 0, 1, xlabel="", left=34, right=306, top=126, bottom=208)
for v in (-4, 0, 4):
    ax.tick(f"tx{v}", x=v)
for v in (0, 1):
    ax.tick(f"ty{v}", y=v)
f.text("yl", 40, 126, "chance", ink="soft", size=12, align="left")
f.curve("s", ax.path(sigmoid), color="edge", thick=3)
f.text("sn", 258, 182, "sigmoid", ink="soft", size=12)
f.text("zx", 300, 222, "z", ink="violet", size=13)
f.snap("Ek student: 4 ghante padhai, 1.5 ghante mobile. Dono number neuron mein aate hain.")


def parts(x):
    return [x[0] * W[0], x[1] * W[1], B]


p = parts(first)
for i, w in enumerate(W):
    good = w > 0
    f.text(f"w{i}", 126, 21 + 34 * i, f"x {num(w)}", ink="violet")
    f.box(f"p{i}", 152, 8 + 34 * i, 50, 26, num(p[i]), fill="goodSoft" if good else "missSoft", ink="good" if good else "miss")
f.snap(f"Har input apne weight se guna hota hai. Padhai ne {num(p[0])} diya, mobile ka weight minus hai toh {num(p[1])}.")
f.text("bn", 126, 89, "bias", ink="violet")
f.box("p2", 152, 76, 50, 26, num(B), fill="missSoft", ink="miss")
for i in range(3):
    f.line(f"j{i}", 202, 21 + 34 * i, 250, 55, color="edge")
f.dot("z", 262, 55, 24, fill="violet", text=num(sum(p)), size=14)
f.text("zn", 262, 20, "z", ink="violet", size=13)
f.snap(f"Bias bhi jodo: {num(p[0])} - {num(-p[1])} - 1 = {num(sum(p))}. Yeh total z hai.")
z = sum(p)
f.line("up", ax.px(z), ax.py(0), ax.px(z), ax.py(sigmoid(z)), color="violet", dashed=True)
f.dot("a", *ax.at(z, sigmoid(z)), 7, fill="good")
f.text("at", ax.px(z) + 14, ax.py(sigmoid(z)) + 12, num(sigmoid(z), 3), ink="good", size=14, align="left")
f.snap(f"Sigmoid z ko 0 aur 1 ke beech le aata hai: {num(sigmoid(z), 3)}. Pass hone ka chance lagbhag {num(100 * sigmoid(z), 0)}%.")
p = parts(second)
z = sum(p)
for i, name in enumerate(("padhai", "mobile")):
    f.set(f"x{i}", text=f"{name} {num(second[i])}")
    f.set(f"p{i}", text=num(p[i]))
f.set("z", text=num(z))
f.set("up", x=ax.px(z), w=ax.px(z), h=ax.py(sigmoid(z)))
f.set("a", x=ax.px(z), y=ax.py(sigmoid(z)), fill="miss")
f.set("at", x=ax.px(z) + 2, y=ax.py(sigmoid(z)) - 18, text=num(sigmoid(z), 3), ink="miss")
f.snap(f"Doosra student: padhai 1, mobile 5. Weights wahi hain, par z = {num(z)} aaya. Chance sirf {num(100 * sigmoid(z), 0)}%.")

# The four corners: no line works, then h1 and h2 move them.
f = Film("char-kone", "Hidden layer charon kone kaise alag karti hai", "Hidden layer kaam kaise banati hai", 2, h=214)
CORNERS = [(1, 1), (1, -1), (-1, 1), (-1, -1)]
WANT = [int(a * b < 0) for a, b in CORNERS]
ax = Axes(f, -1.7, 1.7, -1.7, 1.7, left=20, right=206, top=12, bottom=198)
mid = ax.at(0, 0)
f.set("axx", x=20, y=mid[1], w=206, h=mid[1])
f.set("axy", x=mid[0], y=12, w=mid[0], h=198)
f.text("nx", 198, mid[1] + 11, "x1", ink="soft", size=12)
f.text("ny", mid[0] - 12, 18, "x2", ink="soft", size=12)


def coords(i, a, b, x, y):
    f.text(f"t{i}", x, y + 21, f"({a}, {b})", ink="soft", size=11)


for i, ((a, b), want) in enumerate(zip(CORNERS, WANT)):
    f.dot(f"p{i}", *ax.at(a, b), 12, fill="accent" if want else "brand", text=want, size=13)
    coords(i, a, b, *ax.at(a, b))
f.dot("k1", 226, 24, 9, fill="accent", text=1, size=11)
f.text("k1t", 240, 24, "dono alag", size=12, align="left")
f.dot("k0", 226, 50, 9, fill="brand", text=0, size=11)
f.text("k0t", 240, 50, "dono same", size=12, align="left")
f.snap("Char kone. Jahan dono nishaan alag hain wahan jawab 1 chahiye. Kya ek seedhi line 1 aur 0 ko alag kar degi?")


def tries(a, b, c):
    """The line a*x1 + b*x2 = c: how many corners it gets right, with the better side as 1."""
    right = sum((a * x + b * y > c) == bool(w) for (x, y), w in zip(CORNERS, WANT))
    return max(right, 4 - right)


f.line("l", *ax.at(0.3, -1.6), *ax.at(0.3, 1.6), color="miss", thick=3)
f.text("r1", 264, 104, "sahi", ink="soft", size=12)
f.text("r", 264, 128, f"{tries(1, 0, 0.3)} / 4", ink="miss", size=20)
f.snap(f"Khadi line: dono taraf ek 1 aur ek 0 hai. 4 mein se sirf {tries(1, 0, 0.3)} sahi.")
f.set("l", x=ax.px(-0.7), y=ax.py(-1.6), w=ax.px(1.6), h=ax.py(0.7))  # x1 - x2 = 0.9
f.set("r", text=f"{tries(1, -1, 0.9)} / 4")
f.snap(f"Tirchhi line: ek 1 alag ho gaya, par doosra 1 galat taraf reh gaya. {tries(1, -1, 0.9)} se zyada kisi line se nahi banta.")
f.drop("l", "r", "r1")
H = [(max(0, a - b), max(0, b - a)) for a, b in CORNERS]
f.text("h1", 264, 96, "h1 =", ink="violet", size=12)
f.text("h1b", 264, 112, "ReLU(x1 - x2)", ink="violet", size=12)
f.text("h2", 264, 142, "h2 =", ink="violet", size=12)
f.text("h2b", 264, 158, "ReLU(x2 - x1)", ink="violet", size=12)
f.snap("Ab do hidden neurons lagao. Har kone ke liye woh do naye number nikaalte hain: h1 aur h2.")
new = Axes(f, -0.5, 2.7, -0.5, 2.7, left=20, right=206, top=12, bottom=198, id="tmp")
f.drop("tmpx", "tmpy")
o = new.at(0, 0)
f.set("axx", y=o[1], h=o[1])
f.set("axy", x=o[0], w=o[0])
f.set("nx", y=o[1] + 11, text="h1")
f.set("ny", x=o[0] - 14, text="h2")
for i, (h1, h2) in enumerate(H):
    x, y = new.at(h1, h2)
    x += {0: 12, 3: -12}.get(i, 0)
    y += 0
    f.set(f"p{i}", x=x, y=y)
    f.drop(f"t{i}")
f.text("t1", new.px(2), new.py(0) - 21, "(2, 0)", ink="soft", size=11)
f.text("t2", new.px(0) + 34, new.py(2), "(0, 2)", ink="soft", size=11)
f.text("t0", new.px(0) + 14, new.py(0) + 21, "(0, 0)", ink="soft", size=11)
f.snap("Har kone ko uske h1, h2 par rakho. Dono 0 wale ek hi jagah (0, 0) par aa gaye, 1 wale door chale gaye.")
f.line("l2", *new.at(1.4, -0.4), *new.at(-0.4, 1.4), color="good", thick=3)
f.drop("h1", "h1b", "h2", "h2b")
ok = sum((a + b > 1) == bool(w) for (a, b), w in zip(H, WANT))
f.text("r1", 264, 104, "sahi", ink="soft", size=12)
f.text("r", 264, 128, f"{ok} / 4", ink="good", size=20)
f.snap("Ab ek hi seedhi line kaafi hai: h1 + h2 = 1. Hidden layer ne data ko nayi jagah rakhkar sawaal aasaan kar diya.")

# The same kind of data as the lesson's, a real net with 8 neurons, its map while it learns.
rng = np.random.default_rng(4)
X = rng.uniform(-1, 1, (70, 2))
X = X[np.abs(X).min(axis=1) > 0.06]
y = (X[:, 0] * X[:, 1] < 0).astype(int)
net = MLPClassifier((8,), learning_rate_init=0.01, batch_size=len(X), random_state=3)
f = Film("naksha-badla", "8 neurons ka faisla, epoch dar epoch", "Seekhta kaise hai", 1, h=206)
N, S = 12, 16
place = lambda x, y_: (8 + (x + 1) / 2 * N * S, 7 + (1 - y_) / 2 * N * S)
cells = np.array([[-1 + (c + 0.5) * 2 / N, 1 - (r + 0.5) * 2 / N] for r in range(N) for c in range(N)])
done = 0
SAY = {1: "Lesson jaisa data, 8 neurons. Background ka rang network ka faisla hai. Weights abhi random hain, toh usko har jagah group 1 dikhta hai.",
       30: "30 epochs: weights har epoch mein thode badle, aur pehla neela hissa bana.",
       40: "40 epochs: loss {loss}. Seema dots ke hisaab se khisak rahi hai.",
       80: "80 epochs: ab {right} dots apne rang ke background par hain. Ek seedhi line yeh nahi kar sakti thi.",
       1000: "1000 epochs: charon kone saaf alag. Seema kisi ne batayi nahi, network ne data se khud seekhi."}
for upto in SAY:
    while done < upto:
        net.partial_fit(X, y, [0, 1])
        done += 1
    side = net.predict(cells)
    right = (net.predict(X) == y).mean()
    pr = net.predict_proba(X)[np.arange(len(y)), y]
    loss = -np.log(pr).mean()
    if done == 1:
        for i, k in enumerate(side):
            f.box(f"c{i}", 8 + i % N * S, 7 + i // N * S, S, S, fill="none")
        for i, (point, one) in enumerate(zip(X, y)):  # crosses and dots: the colour is not the only sign
            a, b = place(*point)
            if one:
                f.cross(f"p{i}", a, b, 7, color="accent")
            else:
                f.dot(f"p{i}", a, b, 4.5, fill="brand")
        for i, (n, c) in enumerate([("group 0", "brand"), ("group 1", "accent")]):
            f.cross(f"k{i}", 217, 20 + 22 * i, 8, color=c) if i else f.dot(f"k{i}", 217, 20, 5.5, fill=c)
            f.text(f"kt{i}", 230, 20 + 22 * i, n, size=12, align="left")
        for i, n in enumerate(("epoch", "loss", "sahi")):
            f.text(f"n{i}", 212, 78 + 42 * i, n, ink="soft", size=12, align="left")
            f.text(f"v{i}", 212, 95 + 42 * i, "", size=16, align="left")
    for i, k in enumerate(side):
        f.set(f"c{i}", fill="accentSoft" if k else "brandSoft")
    for i, v in enumerate((done, num(loss, 3), f"{100 * right:.0f}%")):
        f.set(f"v{i}", text=v)
    f.snap(SAY[done].format(loss=num(loss), right=f"{100 * right:.0f}%"))
