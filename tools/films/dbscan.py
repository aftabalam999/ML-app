import numpy as np
from kit import GROUP, PALE, Axes, Film, num
from sklearn.cluster import DBSCAN, KMeans
from sklearn.datasets import make_moons

# The lesson's two moons and three lonely points.
M, _ = make_moons(n_samples=60, noise=0.05, random_state=0)
M = np.vstack([M, [[-0.9, -0.8], [2.0, 1.2], [0.5, 1.6]]])
far = np.linalg.norm(M[:, None] - M[None], axis=2)
U = 74
at = lambda p: (122 + p[0] * U, 130 - p[1] * U)


def moons(f):
    for i, p in enumerate(M):
        f.dot(f"p{i}", *at(p), 5, fill="soft")


f = Film("do-chaand", "Centre dekho ya bheed dekho", "Jahan K-Means haar jaata hai", 1, h=200)
km = KMeans(2, n_init=10, random_state=0).fit(M)
moons(f)
f.snap("Do chaand jaise jhund aur teen akele points. Tum aankh se turant alag kar loge. Algorithm karega?")
for i in range(63):
    f.set(f"p{i}", fill=GROUP[km.labels_[i]])
for k, c in enumerate(km.cluster_centers_):
    f.dot(f"c{k}", *at(c), 9, fill=GROUP[k], edge="text", thick=2.5)
f.snap("K-Means ne dono chaand beech se kaat diye. Woh sirf yeh dekhta hai ki kaunsa centre (bada gol) paas hai.")
f.drop("c*")
db = DBSCAN(eps=0.3, min_samples=4).fit(M)
core = set(db.core_sample_indices_)
ends = [min(core, key=lambda i: M[i][0]), max(core, key=lambda i: M[i][0])]
wave = []
seen, edge = set(ends), set(ends)
while edge:
    wave.append(set(seen))
    edge = {int(j) for i in edge if i in core for j in np.flatnonzero(far[i] <= 0.3)} - seen
    seen |= edge


def paint(now):
    for i in range(63):
        f.set(f"p{i}", fill=GROUP[0 if db.labels_[i] == db.labels_[ends[0]] else 1] if i in now else "soft")


paint(wave[1])
for k, e in enumerate(ends):
    f.dot(f"e{k}", *at(M[e]), 0.3 * U, fill="none", edge=GROUP[k], thick=2)
f.snap("DBSCAN har jhund mein kisi ek point se shuru karta hai. eps ke ghere mein jo padosi hain, unko jodta hai.")
f.drop("e*")
paint(wave[len(wave) // 2])
f.snap("Un padosiyon ke padosi bhi jude, phir unke bhi. Group bheed ke saath-saath mudta jaata hai.")
paint(wave[-1])
for i in np.flatnonzero(db.labels_ == -1):
    f.set(f"p{i}", fill="none", edge="soft")
    f.cross(f"x{i}", *at(M[i]), 8, color="miss", thick=2.5)
f.snap("Beech ki khaali jagah par zanjeer ruk gayi. Do chaand, do group. Akele points (cross) kisi group mein nahi.")

# Eight shops on a road.
KM = [1, 2, 3, 4, 8, 9, 10, 20]
f = Film("sadak", "Core, border aur noise kaise bante hain", "Haath se: 8 dukaanein ek sadak par", 1, h=124)
ax = Axes(f, 0, 21, 0, 1, xlabel="kilometre", left=6, right=314, bottom=96, top=96)
f.drop("axy")
step = ax.px(1) - ax.px(0)
f.box("e", ax.px(1) - step - 7, 50, 2 * step + 14, 46, fill="page", alpha=0)
for k in KM:
    f.dot(f"p{k}", ax.px(k), 78, 6, fill="edge", edge="soft")
    f.text(f"n{k}", ax.px(k), 62, k, size=11)
f.text("h", 160, 14, "eps = 1, min_samples = 3", size=13)
f.text("s", 160, 36, "", size=13)
f.snap("8 dukaanein. Upar likha number uska kilometre hai. Haath ki lambai eps = 1. Core ke liye ghere mein 3 points chahiye.")
SAY = {1: "Dukaan 1 ka ghera: andar 1 aur 2, yaani {n}. 3 se kam, toh core nahi. Abhi ke liye noise.",
       2: "Dukaan 2: andar 1, 2, 3, yaani {n}. Yeh core hai! Group A shuru, 1 bhi border ban kar andar aa gaya.",
       3: "Dukaan 3 bhi core hai, toh zanjeer aage badhi. 4 bhi A mein aa gaya.",
       4: "Dukaan 4 ke paas sirf {n} hain. Yeh border hai: group mein hai, par aage nahi badhata. Zanjeer ruki.",
       9: "Dukaan 9 core hai. 8 aur 10 uske border bane. Nayi bheed, naya group B.",
       20: "Dukaan 20 akeli hai. Na core, na kisi core ke paas. Yeh noise hai, label -1."}
label = {}
for k, say in SAY.items():
    near = [q for q in KM if abs(q - k) <= 1]
    color = GROUP[0 if k < 5 else 1]
    isCore = len(near) >= 3
    f.set("e", x=ax.px(k) - step - 7, alpha=1, edge="violet")
    f.set("s", text=f"ghere mein {len(near)}: " + ("core" if isCore else "noise" if k == 20 else "core nahi" if k == 1 else "border"), ink="good" if isCore else "miss" if k in (1, 20) else "soft")
    if isCore:
        for q in near:
            if label.get(q) != "core":
                f.set(f"p{q}", fill=PALE[color], edge=color)
        f.set(f"p{k}", fill=color, edge=color, w=8)
        label[k] = "core"
        name = "AB"[k > 5]
        if f"g{name}" not in f.stage:
            f.text(f"g{name}", ax.px(2.5 if name == "A" else 9), 112, f"group {name}", ink=color, size=12)
    if k == 20:
        f.cross("x", ax.px(20), 78, 12)
    f.snap(say.format(n=len(near)))
f.set("h", text="eps = 4, min_samples = 3", ink="miss")
f.drop("e")
for k in KM[:-1]:
    f.set(f"p{k}", fill="brand", edge="brand", w=8 if sum(abs(q - k) <= 4 for q in KM) >= 3 else 6)
f.drop("gB")
f.set("gA", x=ax.px(5.5))
f.set("s", text="4 aur 8 ab padosi hain", ink="text")
assert len(set(DBSCAN(eps=4, min_samples=3).fit_predict(np.array(KM)[:, None]))) == 2
f.snap("Ab eps = 4 karo: 4 aur 8 ek doosre ke ghere mein aa gaye. Dono group jud kar ek. Setting se jawab badal gaya.")

# eps grows.
f = Film("eps", "eps badhao aur groups dekho", "eps aur min_samples kaise chunein", 2, h=206)
COL = GROUP + ["brandDeep", "text"]
moons(f)
mid = int(np.argmin(np.linalg.norm(M - [0, 1], axis=1)))
f.dot("e", *at(M[mid]), 0.1 * U, fill="none", edge="text", thick=2)
f.text("h", 316, 158, "", size=14, align="right")
f.text("h2", 316, 184, "", ink="soft", size=13, align="right")
SAY = {0.1: "eps = {e}: ghera itna chhota ki kisi ke paas 4 points nahi. Sab noise, khaali gol.",
       0.18: "eps = {e}: kahin-kahin bheed mili. Chaand {g} tukdon mein toot gaye, {n} points noise.",
       0.3: "eps = {e}: dono chaand poore, sirf {n} akele points bahar. Yahi chahiye tha.",
       0.5: "eps = {e}: ghera ab doosre chaand tak pahunch gaya. Dono jud kar {g} group ban gaye.",
       0.8: "eps = {e}: akele points bhi andar aa gaye. Sab ek group, kuch pata nahi chala."}
for e, say in SAY.items():
    l = DBSCAN(eps=e, min_samples=4).fit_predict(M)
    for i in range(63):
        f.set(f"p{i}", fill="none" if l[i] < 0 else COL[l[i]], edge="soft" if l[i] < 0 else "none")
    g, n = len(set(l) - {-1}), (l == -1).sum()
    f.set("e", w=e * U)
    f.set("h", text=f"eps {num(e)}", ink="good" if e == 0.3 else "text")
    f.set("h2", text=f"group {g}\nnoise {n}")
    f.snap(say.format(e=num(e), g=g, n=n))
