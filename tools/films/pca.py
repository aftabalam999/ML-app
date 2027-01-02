import math

import numpy as np
from kit import Axes, Film, num

P = np.array([(1, 2), (2, 1), (3, 3), (4, 5), (5, 4)], float)
Z = P - P.mean(0)
val, vec = np.linalg.eigh(np.cov(Z.T))
L2, L1 = val

# A line turns until the shadows on it are spread the most.
f = Film("ghoomti-line", "Sabse zyada phailaav wali line dhoondo", "Mila do, par samajh kar", 2, h=216)
U = 31
at = lambda p: (104 + p[0] * U, 108 - p[1] * U)
for i in range(5):
    f.line(f"d{i}", *at(Z[i]), *at(Z[i]), color="miss", thick=1.5, dashed=True, alpha=0)
f.line("l", *at((0, 0)), *at((0, 0)), color="edge", thick=3)
for i in range(5):
    f.dot(f"s{i}", *at(Z[i]), 6, fill="accent", alpha=0)
for i in range(5):
    f.dot(f"p{i}", *at(Z[i]), 7, fill="brand")
f.snap("5 points, 2 columns. Hume ek hi line chahiye jis par inko giraayein aur farq phir bhi dikhe.")
f.text("h", 264, 30, "chhaya ka\nphailaav", ink="soft", size=12)
f.line("b0", 236, 190, 292, 190, color="edge")
f.box("b", 244, 190, 40, 0, fill="accent")
f.text("v", 264, 180, "", size=14)


def turn(deg):
    u = np.array([math.cos(math.radians(deg)), math.sin(math.radians(deg))])
    t = Z @ u
    a, b = at(u * -3.1), at(u * 3.1)
    f.set("l", x=a[0], y=a[1], w=b[0], h=b[1])
    for i in range(5):
        x, y = at(u * t[i])
        f.set(f"s{i}", x=x, y=y, alpha=1)
        f.set(f"d{i}", w=x, h=y, alpha=0.8)
    v = t.var(ddof=1)
    f.set("b", y=190 - v * 26, h=v * 26)
    f.set("v", y=178 - v * 26, text=num(v))
    return v


v = turn(135)
f.snap(f"Yeh line lo aur har point ko us par giraao. Naarangi chhaya sab paas-paas hain. Phailaav sirf {num(v)}.")
v = turn(90)
f.snap(f"Line ghumao. Chhaya thodi phaili, phailaav {num(v)}.")
v = turn(45)
f.set("l", edge="good", thick=4)
f.set("b", fill="good")
f.text("n", 186, 12, "PC1", ink="good", size=14)
f.snap(f"Yahan chhaya sabse zyada phaili hai: {num(v)}. Isse upar koi line nahi jaati. Yahi PC1 hai.")
a, b = at(np.array([-1, 1]) * 1.6), at(np.array([1, -1]) * 1.6)
f.line("l2", *a, *b, color="violet", thick=4)
f.text("n2", 166, 166, "PC2", ink="violet", size=14)
f.set([f"d{i}" for i in range(5)], alpha=0)
f.set([f"s{i}" for i in range(5)], alpha=0)
f.snap(f"PC2 uske 90 degree par hoti hai. Uske hisse mein bacha hua chhota phailaav aata hai, {num(L2)}.")

# From two numbers to one.
f = Film("giraana", "Do number se ek number kaise bana", "Haath se: 5 points", 1, h=216)
U = 30
at = lambda p: (110 + p[0] * U, 196 - p[1] * U)
f.line("ax", *at((0, 0)), *at((6.2, 0)), color="edge")
f.line("ay", *at((0, 0)), *at((0, 6.2)), color="edge")
f.line("l", *at((3, 3)), *at((3, 3)), color="good", thick=3)
for i in range(5):
    f.line(f"d{i}", *at(P[i]), *at(P[i]), color="miss", thick=2, dashed=True, alpha=0)
for i, p in enumerate(P):
    f.dot(f"p{i}", *at(p), 7, fill="brand")
    f.text(f"t{i}", at(p)[0] + 11, at(p)[1] + (13 if i in (1, 2, 4) else -12), f"({num(p[0])},{num(p[1])})", ink="soft", size=12)
f.cross("m", *at((3, 3)), 12, color="text")
f.stage["m"] = f.stage.pop("m")
f.snap("5 points, har ek ke 2 number. Cross unka average hai: (3, 3). Beech wala point wahin baitha hai.")
C = (160, 104)
at = lambda p: (C[0] + p[0] * U, C[1] - p[1] * U)
f.set("ax", x=at((-3.1, 0))[0], y=C[1], w=at((3.1, 0))[0], h=C[1])
f.set("ay", x=C[0], y=at((0, -3.1))[1], w=C[0], h=at((0, 3.1))[1])
for i, p in enumerate(Z):
    f.set(f"p{i}", x=at(p)[0], y=at(p)[1])
    f.set(f"t{i}", x=at(p)[0] + (12 if i != 2 else 24), y=at(p)[1] + (14 if i in (1, 2, 4) else -12), text=f"({num(p[0])},{num(p[1])})")
    f.set(f"d{i}", x=at(p)[0], y=at(p)[1], w=at(p)[0], h=at(p)[1])
f.set("m", x=C[0], y=C[1])
f.snap("Kadam 1: average ghatao. Poora data khisak kar (0, 0) ke aas-paas aa gaya. Shakal wahi rahi.")
u = np.array([1, 1]) / math.sqrt(2)
f.drop("m")
f.set("l", x=at(u * -3.6)[0], y=at(u * -3.6)[1], w=at(u * 3.6)[0], h=at(u * 3.6)[1])
f.text("n", *at((3.1, 2.3)), "PC1", ink="good", size=14)
f.snap(f"PC1 nikaali: (0.71, 0.71). Is disha ka phailaav {num(L1)} hai, kul {num(L1 + L2)} mein se.")
t = Z @ u
for i in range(5):
    x, y = at(u * t[i])
    f.set(f"d{i}", w=x, h=y, alpha=1)
    f.set(f"p{i}", x=x, y=y)
f.drop("t*")
f.snap("Har point seedha PC1 par gira. Laal lakeer woh chhota farq hai jo kho gaya.")
f.drop("ax", "ay", "d*", "n")
f.set("l", x=C[0] - 3.6 * U, y=C[1], w=C[0] + 3.6 * U, h=C[1])
for i in range(5):
    f.set(f"p{i}", x=C[0] + t[i] * U, y=C[1])
for i, (v, who) in enumerate([(t[0], "(1,2) aur (2,1)"), (t[2], "(3,3)"), (t[4], "(4,5) aur (5,4)")]):
    f.text(f"v{i}", C[0] + v * U * 1.25, C[1] - 22, num(v, 1), ink="good", size=15)
    f.text(f"w{i}", C[0] + v * U * 1.25, C[1] + 22, who, ink="soft", size=12)
f.snap(f"Line seedhi kar do. Ab har point ek hi number hai, aur {num(100 * L1 / (L1 + L2), 0)}% phailaav bach gaya. Par (4,5) aur (5,4) ab ek jaise dikhte hain.")
