import random

import numpy as np
from kit import GROUP, PALE, Axes, Film, num
from sklearn.cluster import KMeans
from sklearn.metrics import silhouette_score

# The 18 customers of the lesson: visits in a month, money spent (x100 rupees).
C = np.array([[2, 3], [3, 4], [2, 5], [4, 3], [3, 2], [4, 5], [14, 4], [15, 6], [16, 3], [17, 5], [15, 2], [18, 4], [3, 18], [4, 20], [2, 17], [5, 19], [4, 16], [3, 21]])
g = KMeans(3, n_init=10, random_state=0).fit_predict(C)
order = [g[0], g[6], g[12]]  # colours in the order of the list
g = np.array([order.index(k) for k in g])
mean = [C[g == k].mean(axis=0) for k in range(3)]

f = Film("label-nahi", "Jawab ke bina group kaise milte hain", "Supervised se farq", 2, h=222)
ax = Axes(f, 0, 21, 0, 23, "mahine mein kitni baar aaye", "kharcha (x100 rupaye)", left=24, bottom=190)
f.set("axxl", y=212)
for v in (5, 10, 15, 20):
    ax.tick(f"y{v}", y=v)
for k in range(3):
    far = max(np.hypot(ax.px(x) - ax.px(mean[k][0]), ax.py(y) - ax.py(mean[k][1])) for x, y in C[g == k])
    f.dot(f"r{k}", *ax.at(*mean[k]), far + 8, fill="white", edge="line", alpha=0)
for i, (x, y) in enumerate(C):
    f.dot(f"p{i}", *ax.at(x, y), 5, fill=GROUP[g[i]])
tag = [(134, 166, "kabhi-kabhi"), (234, 106, "roz aane wale"), (150, 50, "kam baar,\nbada kharcha")]
for k, (x, y, t) in enumerate(tag):
    f.text(f"t{k}", x, y, t, ink=GROUP[k], size=12)
f.snap("Supervised mein har grahak ke saath jawab pehle se likha hota hai. Yahan har rang ek jawab hai.")
f.drop("t*")
f.set([f"p{i}" for i in range(18)], fill="soft")
f.snap("Asli dukaan ke bills par koi jawab nahi hota. Sirf `X` hai: kitni baar aaye, kitna kharcha kiya.")
f.set([f"r{k}" for k in range(3)], alpha=1)
f.snap("Phir bhi kuch points paas-paas baithe hain. Algorithm yahi doori naap kar pattern pakadta hai.")
for k in range(3):
    f.set(f"r{k}", fill=PALE[GROUP[k]], edge=GROUP[k])
    f.text(f"t{k}", *tag[k][:2], f"group {k}", ink=GROUP[k], size=13)
for i in range(18):
    f.set(f"p{i}", fill=GROUP[g[i]])
f.snap("K-Means se 3 group maange, usne 3 bana diye. 0, 1, 2 sirf number hain, inka apna koi matlab nahi.")
for k in range(3):
    f.set(f"t{k}", text=f"{num(mean[k][0], 1)} baar\n{num(mean[k][1] * 100, 0)} rupaye", size=12)
f.snap("Ab har group ka average nikaalo: kitni baar aate hain, kitna kharcha karte hain.")
for k in range(3):
    f.set(f"t{k}", text=tag[k][2])
f.snap("Average dekh kar naam tum dete ho. Model ne group dhoonde, matlab insaan ne samjha.")

# 100 bills: 40 with tea, 30 with biscuits, 20 with both.
N, TEA, BIS, BOTH = 100, 40, 30, 20
f = Film("chai-biscuit", "100 bill: chai ke saath biscuit", "Chaar bade kaam", 2, h=170)
kind = ["both"] * BOTH + ["tea"] * (TEA - BOTH) + ["bis"] * (BIS - BOTH) + ["no"] * (N - TEA - BIS + BOTH)
mixed = list(range(N))
random.Random(4).shuffle(mixed)
S = 13


def spot(n, x0=11, rows=5):
    return x0 + (n // rows) * 15, 34 + (n % rows) * 15


for i, k in enumerate(kind):
    x, y = spot(mixed[i])
    f.box(f"b{i}", x, y, S, S, fill="edge")
for i, k in enumerate(kind):
    if k in ("both", "bis"):
        x, y = spot(mixed[i])
        f.dot(f"d{i}", x + S / 2, y + S / 2, 4, fill="accent", alpha=0)
f.text("h", 160, 14, "100 bill", size=13)
f.snap("Maano dukaan ke 100 bill. Har gol ek bill hai. Yeh number samjhane ke liye banaye hain.")
for i, k in enumerate(kind):
    if k in ("both", "tea"):
        f.set(f"b{i}", fill="brand")
    if k in ("both", "bis"):
        f.set(f"d{i}", alpha=1)
f.set("h", text="neela = chai     naarangi nishaan = biscuit")
f.snap(f"Neele {TEA} bill mein chai hai. Naarangi nishaan wale {BIS} mein biscuit hai. Mile-jule mein rishta nahi dikhta.")
for i, k in enumerate(kind):
    x, y = spot(i, 5) if i < TEA else spot(i, 15)
    f.set(f"b{i}", x=x, y=y)
    if f"d{i}" in f.stage:
        f.set(f"d{i}", x=x + S / 2, y=y + S / 2)
f.set("h", x=64, text=f"{TEA} chai wale")
f.text("h2", 224, 14, f"{N - TEA} bina chai ke", ink="soft")
f.snap("Ab chai wale bill ek taraf kar do. Inmein se aadhe par biscuit ka nishaan hai.")
a, b = 100 * BOTH / TEA, 100 * BIS / N
f.text("l1", 8, 126, f"chai wale bill: {BOTH}/{TEA}", size=12, align="left")
f.box("m1", 150, 117, 2.2 * a, 18, f"{num(a)}%", fill="brand", ink="white", size=12)
f.snap(f"Chai wale {TEA} mein se {BOTH} ne biscuit bhi liya. Yaani {num(a)}%.")
f.text("l2", 8, 152, f"saare bill: {BIS}/{N}", size=12, align="left")
f.box("m2", 150, 143, 2.2 * b, 18, f"{num(b)}%", fill="accent", ink="white", size=12)
f.snap(f"Saare 100 bill mein biscuit sirf {num(b)}% par hai. Pehli patti lambi hai, yaani chai aur biscuit saath chalte hain.")
f.text("x", 312, 139, f"{num(a / b)}x", ink="good", size=15, align="right")
f.snap(f"{num(a)} / {num(b)} = {num(a / b)}. Chai lene wale ke biscuit lene ka chance aam grahak se {num(a / b)} guna hai.")

# K-Means makes groups out of anything.
R = np.random.default_rng(3).uniform([1, 1], [20, 22], size=(36, 2))
f = Film("bikhra", "Group toh bikhre data mein bhi ban jaate hain", "Sahi hai ya nahi, kaise pata chale", 3, h=170)

fits = {k: KMeans(k, n_init=10, random_state=0).fit_predict(R) for k in (3, 5)}
ax = Axes(f, 0, 21, 0, 23, left=10, right=310, top=26, bottom=162)
f.drop("axx", "axy")
for i, (x, y) in enumerate(R):
    f.dot(f"p{i}", *ax.at(x, y), 5.5, fill="soft")
f.text("h", 160, 11, "36 points, bilkul random")
f.snap("Yeh points humne random bikhere hain. Inmein koi asli group hai hi nahi.")


def ask(k):
    for i in range(36):
        f.set(f"p{i}", fill=GROUP[fits[k][i]])
    f.set("h", text=f"K-Means, K = {k}")


ask(3)
f.snap("K-Means se 3 group maange, toh usne 3 bana diye. Dekhne mein ekdum theek lagta hai!")
ask(5)
f.snap("5 maange toh 5 mil gaye. Woh kabhi nahi kehta ki yahan group hai hi nahi.")
ask(3)
score = silhouette_score(R, fits[3])
real = silhouette_score(C, g)
f.set("h", text=f"silhouette: yahan {num(score)}, 18 grahak par {num(real)}")
f.snap(f"Score bhi yahi kehta hai: yahan {num(score)}, upar ke 18 grahakon par {num(real)}. Group ban jaana proof nahi hai.")
