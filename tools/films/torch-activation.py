import math
from itertools import combinations

import numpy as np
from kit import Axes, Film, num

# Lines stay a line; every ReLU adds a bend.
f = Film("mod-jodo", "Line par line phir line, ReLU se mod", "Activation ke bina kya hota hai", 3, h=200)
ax = Axes(f, 0, 1, 0, 7.4, "x", "", top=30)
want = lambda x: 3.5 + 2.6 * math.sin(2 * math.pi * x)


def bent(k):
    """The best sum of a line and k ReLUs. Up to 3, the places of the bends are searched; above, they are at even distances."""
    spots = [i / 20 for i in range(1, 20)]
    return min((fit(t) for t in (combinations(spots, k) if k < 4 else [[(i + 1) / (k + 1) for i in range(k)]])), key=lambda a: a[2])


def fit(knots):
    xs = np.linspace(0, 1, 101)
    see = lambda x: np.stack([np.ones_like(x), x] + [np.maximum(0, x - t) for t in knots], 1)
    c = np.linalg.lstsq(see(xs), np.array([want(x) for x in xs]), rcond=None)[0]
    fn = lambda x: float((see(np.array([x])) @ c)[0])
    return fn, knots, float(((see(xs) @ c - np.array([want(x) for x in xs])) ** 2).sum())


N = 60
f.curve("w", ax.path(want, n=N), color="edge", thick=6, alpha=0)
f.curve("l", ax.path(lambda x: 2 * x + 1, n=N), color="brand")
f.text("t", 172, 12, "y = 2x + 1", size=14, ink="brand")
f.snap("Ek Linear layer sirf guna aur jod karti hai. Graph seedhi line banta hai.")
f.set("l", path=ax.flat(lambda x: 3 * (2 * x + 1) - 2, n=N))
f.set("t", text="z = 3(2x + 1) - 2 = 6x + 1")
f.snap("Uske upar doosri Linear layer lagayi. Dhalaan badal gayi, par line phir bhi line hi rahi.")
f.set("w", alpha=1)
f.set("l", path=ax.flat(bent(0)[0], n=N))
f.set("t", text="seekhna hai: grey pattern")
f.snap("Seekhna yeh grey tedha pattern hai. Seedhi line se isse zyada paas nahi aa sakte.")
for k, say in ((1, "Ab beech mein ek ReLU neuron lagao. Line mein ek mod aa gaya."), (3, "Teen neuron, teen mod. Line ab pattern ke saath mudne lagi."),
               (8, "Aath mod, aur line pattern par lagbhag baith gayi. Isiliye hidden layer ke baad activation chahiye.")):
    fn, knots, _ = bent(k)
    f.set("l", path=ax.flat(fn, n=N), edge="good")
    f.set("t", text=f"{k} ReLU neuron, {k} mod", ink="good")
    f.drop("k*")
    for i, x in enumerate(knots):
        f.dot(f"k{i}", *ax.at(x, fn(x)), 5, fill="good")
    f.snap(say)

# The slope a neuron learns from.
sig = lambda z: 1 / (1 + math.exp(-z))
f = Film("dhalaan", "Jahan graph flat, wahan seekhna band", "ReLU aur uske bhai", 2, h=190)
ax = Axes(f, -6, 6, -0.1, 1.1, "z", "", left=14, right=306, top=36, bottom=160)
for v in (-3, 0, 5):
    ax.tick(f"x{v}", x=v)
big = Axes.__new__(Axes)
big.__dict__.update(ax.__dict__)
big.y0, big.y1 = -0.6, 6.6


def at(a, fn, slope, z, reach=1.0):
    """Put the ball at z and the tangent through it."""
    x, y = a.at(z, fn(z))
    dx = a.px(1) - a.px(0)
    dy = (a.py(0) - a.py(1)) * slope
    k = reach * dx / math.hypot(dx, dy)
    f.set("b", x=x, y=y)
    f.set("s", x=x - dx * k, y=y + dy * k, w=x + dx * k, h=y - dy * k)
    f.set("d", text=f"bahar {num(fn(z), 3)}   dhalaan {num(slope, 4)}", ink="miss" if slope < 0.05 else "good")


f.curve("c", ax.path(sig, n=60), color="brand")
f.line("s", 0, 0, 1, 1, color="accent", thick=4)
f.dot("b", 0, 0, 7, fill="accent")
f.text("n", 14, 12, "Sigmoid", ink="brand", size=14, align="left")
f.text("d", 306, 12, "", size=13, align="right")
ds = lambda z: sig(z) * (1 - sig(z))
at(ax, sig, ds(0), 0)
f.snap("Orange lakeer dhalaan dikhati hai. Sigmoid mein z = 0 par dhalaan sabse zyada hai, phir bhi sirf 0.25.")
at(ax, sig, ds(5), 5)
f.snap("z = 5 par graph flat hai. Dhalaan lagbhag 0, toh weight almost hilta hi nahi. Yahi saturation hai.")
relu = lambda z: max(0, z)
f.set("c", path=big.flat(relu, n=60))
f.set("n", text="ReLU")
at(big, relu, 1, 5)
f.snap("Ab ReLU lagao. Usi z = 5 par dhalaan poori 1 hai. Plus wale hisse mein gradient chhota nahi hota.")
at(big, relu, 0, -3)
f.snap("Par minus wale hisse mein dhalaan 0 hai. Har input par z minus aaye, toh neuron chup ho jaata hai: dying ReLU.")
leaky = lambda z: z if z > 0 else 0.01 * z
f.set("c", path=big.flat(leaky, n=60))
f.set("n", text="Leaky ReLU")
at(big, leaky, 0.01, -3)
f.set("d", ink="good")
f.snap("Leaky ReLU wahan 0.01 ki dhalaan rakhta hai. Itni kam ki aankh se nahi dikhti, par neuron dheere-dheere wapas aa sakta hai.")

# The gradient on its way back.
f = Film("gradient-ghate", "Gradient peeche jaate-jaate kaise ghatta hai", "Vanishing gradient, numbers se", 2, h=190)
L = 5
left = lambda i: 10 + 50 * i
for i in range(L):
    f.box(f"g{i}", left(i) + 7, 128, 28, 0, fill="brand")
    f.text(f"v{i}", left(i) + 21, 119, "", size=12)
    f.box(f"l{i}", left(i), 134, 42, 24, f"L{i + 1}", fill="brandSoft", size=12)
f.box("loss", 264, 134, 48, 24, "loss", fill="missSoft", ink="miss", size=12)
f.box("g5", 274, 38, 28, 90, fill="miss")
f.text("v5", 288, 29, "1", size=12)
f.arrow("dir", 306, 174, 14, 174, color="soft")
f.text("t", 10, 12, "Sigmoid, dhalaan 0.25", size=13, ink="soft", align="left")
f.snap("Galti loss se nikalti hai aur peeche ki taraf chalti hai. Maan lo shuru mein gradient 1 hai, aur saare weights bhi 1.")
g = 1.0


def show(i, g, digits):
    f.set(f"g{i}", y=128 - 90 * g, h=90 * g)
    f.set(f"v{i}", y=119 - 90 * g, text=num(g, digits))


for i, d, say in ((4, 2, "Aakhri layer par sigmoid ki dhalaan se guna hua. Sabse achhi haalat mein bhi 0.25 hi bacha."), (3, 2, "Ek aur layer: 0.25 x 0.25 = 0.06. Har layer chaar guna ghata rahi hai.")):
    g *= 0.25
    show(i, g, d)
    f.snap(say)
for i in (2, 1, 0):
    g *= 0.25
    show(i, g, 3)
assert round(g, 3) == 0.001
f.set("l0", fill="missSoft", ink="miss", edge="miss")
f.snap("Pehli layer tak sirf 0.001 pahuncha. Uske weights almost hilte nahi. Yahi vanishing gradient hai.")
for i in range(L):
    show(i, 1, 0)
    f.set(f"g{i}", fill="good")
f.set("l0", fill="goodSoft", ink="text", edge="none")
f.set("t", text="ReLU, z plus: dhalaan 1")
f.snap("ReLU mein z plus ho toh dhalaan 1 hai, kuch nahi ghata. Asli network mein weights bhi guna hote hain, isliye thoda farak aata hai.")
