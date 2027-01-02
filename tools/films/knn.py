import math

import numpy as np

from kit import GROUP, Film, num

# The ten fruits of the lesson: weight, roughness; 0 = seb, 1 = santra.
X = np.array([[150, 2], [170, 3], [140, 1], [160, 2], [130, 3], [120, 7], [140, 8], [110, 6], [150, 9], [130, 7]], float)
Y = [0] * 5 + [1] * 5
MEAN, STD = X.mean(0), X.std(0)
NAME = ["seb", "santra"]


def near(p, scaled):
    d = np.sqrt((((X - p) / (STD if scaled else 1)) ** 2).sum(1))
    return d, list(np.argsort(d, kind="stable"))


def legend(f, y=10):
    for k in (0, 1):
        f.dot(f"lg{k}", 12 + 52 * k, y, 5, fill=GROUP[k])
        f.text(f"ln{k}", 21 + 52 * k, y, NAME[k], ink=GROUP[k], size=12, align="left")


# How K neighbours vote. Places are scaled, so a circle is a true distance.
NEW = np.array([120, 4], float)
f = Film("padosi-vote", "Naya phal apne padosiyon se poochhta hai", "Kadam dar kadam", 1, h=230)
U = 50
at = lambda p: (150 + U * (p[0] - MEAN[0]) / STD[0], 122 - U * (p[1] - MEAN[1]) / STD[1])
legend(f)
f.text("ax", 314, 220, "wazan →", ink="soft", size=12, align="right")
f.text("ay", 6, 30, "khurdurapan ↑", ink="soft", size=12, align="left")
for i, p in enumerate(X):
    f.dot(f"p{i}", *at(p), 8, fill=GROUP[Y[i]])
f.dot("n", *at(NEW), 11, fill="text", text="?", size=14)
f.snap("10 purane phal, rang se group pata hai. Kaala gola naya phal hai: 120 gram, khurdurapan 4. Yeh kya hai?")
d, order = near(NEW, True)
for i in range(10):
    f.line(f"l{i}", *at(NEW), *at(X[i]), color="edge", thick=1.5)
f.top(*[f"p{i}" for i in range(10)], "n")
f.snap("Ek-ek purane phal tak ki doori naapo. Yahan dono feature scale kiye hue hain.")
f.dot("c", *at(NEW), 12, fill="none", edge="soft", thick=2)
for K, say in [(1, "K = 1: sirf sabse paas wala bolta hai. Woh seb hai, toh jawab seb. Ek hi padosi par poora bharosa!"),
               (3, "K = 3: ghera bada hua. Ab 2 santra aur 1 seb. Jawab palat kar santra ho gaya."),
               (5, "K = 5: 3 santra, 2 seb. Jawab ab bhi santra, yaani yeh faisla zyada tika hua hai.")]:
    for r, i in enumerate(order):
        f.set(f"l{i}", edge=GROUP[Y[i]] if r < K else "edge", thick=3 if r < K else 1, alpha=1 if r < K else 0.4)
        f.set(f"p{i}", alpha=1 if r < K else 0.35)
    f.set("c", w=U * (d[order[K - 1]] + d[order[K]]) / 2)
    ones = sum(Y[i] for i in order[:K])
    win = int(ones * 2 > K)
    f.set("n", fill=GROUP[win])
    if K == 1:
        f.box("v", 196, 2, 120, 22, "", size=13)
    f.set("v", text=f"K={K}: {NAME[win]}", fill=GROUP[win], ink="white")
    f.snap(say)

# The same fruit with and without scaling; here one unit is drawn equally long both ways.
NEW = np.array([155, 6], float)
f = Film("scaling-palte", "Scaling se padosi kaise badalte hain", "Scaling na ho toh jawab badal jaata hai", 2, h=210)
raw = lambda p: (160 + 4.3 * (p[0] - 140), 110 - 4.3 * (p[1] - 5))
sca = lambda p: (150 + 54 * (p[0] - MEAN[0]) / STD[0], 110 - 54 * (p[1] - MEAN[1]) / STD[1])
legend(f)
f.text("ax", 314, 200, "wazan →", ink="soft", size=12, align="right")
f.text("ay", 6, 30, "khurdurapan ↑", ink="soft", size=12, align="left")
f.dot("c", *raw(NEW), 8, fill="none", edge="soft", thick=2)
for i, p in enumerate(X):
    f.dot(f"p{i}", *raw(p), 6, fill=GROUP[Y[i]])
f.dot("n", *raw(NEW), 8, fill="text", text="?", size=12)
f.snap("Bina scaling: 1 gram aur khurdurapan ka 1, dono barabar lambe. Wazan phaila hai, khurdurapan patli patti mein dab gaya.")


def choose(place, unit, scaled, tag):
    d, order = near(NEW, scaled)
    f.set("c", x=place(NEW)[0], y=place(NEW)[1], w=unit * (d[order[2]] + d[order[3]]) / 2)
    for r, i in enumerate(order[:3]):
        f.line(f"{tag}{r}", *place(NEW), *place(X[i]), color=GROUP[Y[i]], thick=3)
    f.top(*[f"p{i}" for i in range(10)], "n")
    win = int(sum(Y[i] for i in order[:3]) >= 2)
    f.set("n", fill=GROUP[win])
    f.box("v", 4, 184, 120, 22, f"K=3: {NAME[win]}", fill=GROUP[win], ink="white", size=13)
    return ", ".join(f"{NAME[Y[i]]} {num(d[i])}" for i in order[:3])


got = choose(raw, 4.3, False, "a")
f.snap(f"3 sabse paas: {got}. Do seb, ek santra. Jawab seb.")
f.drop("a*", "v")
for i, p in enumerate(X):
    f.set(f"p{i}", x=sca(p)[0], y=sca(p)[1])
f.set("n", x=sca(NEW)[0], y=sca(NEW)[1], fill="text")
f.set("c", x=sca(NEW)[0], y=sca(NEW)[1], w=8)
f.snap("Ab scaling ki. Khurdurapan khul kar phail gaya, dono feature ki baat barabar sunai degi.")
got = choose(sca, 54, True, "b")
f.snap(f"Ab 3 sabse paas: {got}. Do santra, ek seb. Jawab santra. Phal wahi, K wahi, jawab palat gaya.")
