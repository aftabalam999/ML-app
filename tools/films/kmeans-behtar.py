import numpy as np
from kit import GROUP, Axes, Film, num
from sklearn.cluster import KMeans, kmeans_plusplus
from sklearn.datasets import make_blobs
from sklearn.preprocessing import StandardScaler

# The five heaps of the lesson.
X, heap = make_blobs(n_samples=150, centers=[[0, 0], [6, 0], [0, 6], [6, 6], [12, 3]], cluster_std=0.6, random_state=1)


def run(c):
    """Every turn of K-Means: groups, new centres, inertia."""
    out = []
    while True:
        g = ((X[:, None] - c[None]) ** 2).sum(2).argmin(1)
        c = np.array([X[g == k].mean(0) if (g == k).any() else c[k] for k in range(len(c))])
        out.append((g, c, ((X - c[g]) ** 2).sum()))
        if len(out) > 1 and (out[-2][0] == g).all():
            return out


# a random start that gets stuck where the lesson's bad one does (639), and takes some turns for it
for s in range(500):
    bad = X[np.random.default_rng(s).permutation(150)[:5]]
    turns = run(bad)
    heaps = sorted(np.bincount(heap[np.random.default_rng(s).permutation(150)[:5]], minlength=5).tolist())
    if round(turns[-1][2]) == 639 and len(turns) >= 3 and heaps == [0, 1, 1, 1, 2]:
        break
good = kmeans_plusplus(X, 5, random_state=0)[0]
fine = run(good)

f = Film("atka", "Kharab shuruaat se K-Means kaise atakta hai", "K-Means kahan atakta hai", 2, h=196)
U = 18
at = lambda p: (40 + p[0] * U, 150 - p[1] * U)
for i, p in enumerate(X):
    f.dot(f"{i}", *at(p), 2.5, fill="soft")
f.text("i", 312, 14, "", align="right", ink="soft", size=14)
f.snap("150 points, 5 saaf jhund. Toh K = 5. Har jhund ko apna ek centre milna chahiye.")
for k, c in enumerate(bad):
    f.dot(f"c{k}", *at(c), 8, fill=GROUP[k], edge="text", thick=2)
f.snap("Random shuruaat: bade gol 5 centre hain. Ek jhund mein do centre aa gaye, aur ek mein ek bhi nahi.")


def show(turn):
    g, c, inertia = turn
    for i in range(150):
        f.set(f"{i}", fill=GROUP[g[i]])
    for k in range(5):
        f.set(f"c{k}", x=at(c[k])[0], y=at(c[k])[1])
    f.set("i", text=f"inertia {num(inertia, 0)}", ink="miss" if inertia > 200 else "good")


show(turns[0])
f.snap("Points paas wale centre se jude, phir centre apne group ke average par khisak gaye.")
show(turns[-1])
f.snap("Ab koi point group nahi badalta, toh K-Means ruk gaya. Ek jhund mein do centre, aur ek centre do jhund ke beech.")
for i in range(150):
    f.set(f"{i}", fill="soft")
for k in range(5):
    f.set(f"c{k}", x=at(good[k])[0], y=at(good[k])[1])
f.set("i", text="")
f.snap("Dobara shuru karo, is baar k-means++ se. Centre door-door rakhe, har jhund mein ek.")
show(fine[-1])
f.snap(f"Wahi data, wahi K. Inertia {num(turns[-1][2], 0)} ki jagah {num(fine[-1][2], 0)}. Farq sirf shuruaat ka tha.")

# k-means++ on the six ages.
AGES = [20, 25, 30, 60, 65, 70]
d = [a - AGES[0] for a in AGES]
total = sum(v * v for v in d)
chance = [100 * v * v / total for v in d]
f = Film("plus-plus", "Doosra centre kaise chuna jaata hai", "k-means++: shuruaat door-door se", 3, h=190)
ax = Axes(f, 16, 74, 0, 45, xlabel="umar", left=8, right=312, top=30, bottom=150)
f.drop("axy")
f.set("axxl", x=160, y=172, align="center")
for i, a in enumerate(AGES):
    f.box(f"b{i}", ax.px(a) - 11, 150, 22, 0, fill="violet")
for i, a in enumerate(AGES):
    f.dot(f"p{i}", ax.px(a), 150, 10, fill="edge", text=a, ink="text", size=11)
f.set("p0", fill="brand", ink="white")
f.text("c", ax.px(20), 172, "centre 1", ink="brand", size=12)
f.snap("6 umar. Pehla centre random chuna: 20. Ab doosra kahan rakhein?")
for i in range(1, 6):
    f.text(f"v{i}", ax.px(AGES[i]), 130, d[i], size=12)
f.text("h", 160, 12, "D = centre 1 se doori", ink="soft")
f.snap("Har umar ki centre 1 se doori D nikaalo. 25 sirf 5 door hai, 70 poore 50 door.")
for i in range(6):
    top = ax.py(chance[i])
    f.set(f"b{i}", y=top, h=150 - top)
    if i:
        f.set(f"v{i}", y=min(130, top - 9), text=f"{num(chance[i], 1)}%", size=11)
f.set("h", text=f"chance = D² / {total}")
f.snap("D ka square karo. Ab door wale aur bhi bade ho gaye. Jitna bada D², chune jaane ka utna zyada chance.")
f.set([f"b{i}" for i in (1, 2)], alpha=0.4)
f.set("h", text=f"60, 65, 70 milakar {num(sum(chance[3:]), 0)}%", ink="violet")
f.snap(f"Doosra centre {num(sum(chance[3:]), 0)}% chance se doosre jhund mein girega. Par 25 ya 30 ka chance bhi bilkul zero nahi hai.")
f.set("p4", fill="accent", ink="white")
f.text("c2", ax.px(65), 172, "centre 2", ink="accent", size=12)
f.snap("Maano 65 chuna gaya. Dono jhund ko apna centre mil gaya, ab aam K-Means chalao.")

# Houses: size and rooms, on one ruler, then scaled.
H = np.array([[1000, 1], [1300, 1], [1100, 1], [1400, 1], [1200, 1], [1350, 1], [1050, 6], [1250, 6], [1400, 6], [1150, 6]])
Z = StandardScaler().fit_transform(H)
raw, neat = (KMeans(2, n_init=10, random_state=0).fit_predict(v) for v in (H, Z))
raw, neat = raw != raw[0], neat != neat[0]
A, B, D = 0, 2, 6
far = lambda v, a, b: float(np.linalg.norm(v[a] - v[b]))
f = Film("scaling", "Scaling ke baad 6 kamre dikhne lagte hain", "Scaling: sabko barabar mauka", 2, h=196)
P = 290 / 420  # the same number of points for 1 sq ft and for 1 room
one = [(22 + (x - 990) * P, 96 - (y - 1) * P) for x, y in H]
two = [(160 + x * 64, 102 - y * 64) for x, y in Z]
f.line("ab", *one[A], *one[B], color="none")
f.line("ac", *one[A], *one[D], color="none")
for i, (x, y) in enumerate(one):
    f.dot(f"p{i}", x, y, 9 if i in (A, B, D) else 6, fill="soft", text={A: "A", B: "B", D: "C"}.get(i, ""), size=12)
f.text("xl", 312, 184, "size (sq ft)", ink="soft", size=12, align="right")
f.text("yl", 8, 12, "kamre", ink="soft", size=12, align="left")
f.snap("10 ghar, dono taraf ek hi naap. Size ka farq 400 tak hai, kamron ka sirf 5. Isliye sab ek line mein dikhte hain.")
f.set("ab", edge="soft")
f.set("ac", edge="miss", thick=4)
f.text("d1", *((one[A][0] + 2, 126)), f"A se C: {num(far(H, A, D), 1)}", ink="miss", size=13, align="left")
f.text("d2", *((one[A][0] + 2, 146)), f"A se B: {num(far(H, A, B), 1)}", ink="soft", size=13, align="left")
f.snap("A mein 1 kamra hai, C mein 6. Phir bhi C zyada paas nikla, kyunki doori mein kamre dab gaye.")
for i in range(10):
    f.set(f"p{i}", fill=GROUP[int(raw[i])])
f.snap("K = 2 ke group bhi sirf size se bane: chhote ghar ek taraf, bade ek taraf. Kamre kisi ne nahi dekhe.")
for i, (x, y) in enumerate(two):
    f.set(f"p{i}", x=x, y=y, fill="soft")
for n, b in (("ab", B), ("ac", D)):
    f.set(n, x=two[A][0], y=two[A][1], w=two[b][0], h=two[b][1])
f.set("ab", edge="good", thick=4)
f.set("ac", edge="soft", thick=2)
f.set("d1", x=8, y=184, text=f"A se C: {num(far(Z, A, D))}", ink="soft")
f.set("d2", x=112, y=184, text=f"A se B: {num(far(Z, A, B))}", ink="good")
f.set("xl", text="size")
f.snap("`StandardScaler` ke baad dono columns barabar phail gaye. Ab B paas hai aur C door.")
for i in range(10):
    f.set(f"p{i}", fill=GROUP[int(neat[i])])
f.snap("Ab groups kamron se bane: 1 kamre wale neeche, 6 kamre wale upar.")
