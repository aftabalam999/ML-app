import math

import numpy as np
from kit import Axes, Film, num
from sklearn.model_selection import GridSearchCV, train_test_split
from sklearn.neighbors import KNeighborsClassifier
from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import StandardScaler

# Five neighbours, K = 3 and K = 5.
WHO = ["haan", "na", "haan", "na", "na"]
AT = [(28, 200), (50, 80), (57, 320), (76, 145), (82, 20)]  # distance, angle
f = Film("k-badla", "K badla, jawab palat gaya", "Ek setting jawab kaise palat deti hai", 1, h=196)
CX, CY = 104, 98
f.dot("ring", CX, CY, 12, fill="page", edge="none")
f.dot("new", CX, CY, 11, fill="text", text="?", size=14)
for i, (w, (r, a)) in enumerate(zip(WHO, AT)):
    a = math.radians(a)
    f.dot(f"p{i}", CX + r * math.cos(a), CY + r * math.sin(a), 15, fill="good" if w == "haan" else "miss", text=w, size=11)
for k, (w, c) in enumerate((("haan", "good"), ("na", "miss"))):
    f.text(f"l{k}", 228 + 56 * k, 176, w, ink=c, size=14)
f.line("base", 200, 164, 312, 164, color="edge")
f.text("k", 256, 14, "", size=15)
f.snap("Naya dot beech mein hai. Aas-paas 5 padosi: 2 haan wale (hare), 3 na wale (laal). Jawab kya hoga?")
for k in range(2):
    f.box(f"v{k}", 210 + 56 * k, 164, 36, 0, "", fill=("good", "miss")[k], ink="white", size=16)


def vote(k):
    n = [WHO[:k].count("haan"), WHO[:k].count("na")]
    f.set("ring", w={1: 38, 3: 66, 5: 97}[k], edge="violet", thick=2.5)
    for i, c in enumerate(n):
        f.set(f"v{i}", y=164 - 32 * c, h=32 * c, text=c or "")
    for i in range(5):
        f.set(f"p{i}", alpha=1 if i < k else 0.35)
    win = "haan" if n[0] > n[1] else "na"
    f.set("k", text=f"K = {k} → {win}", ink="good" if win == "haan" else "miss")
    f.set("new", fill="good" if win == "haan" else "miss")
    return n, win


vote(1)
f.snap("K = 1: sirf sabse paas wala padosi bolta hai. Woh haan hai, toh jawab haan.")
n, win = vote(3)
f.snap(f"K = 3: ghera bada hua. {n[0]} haan, {n[1]} na. Jawab ab bhi {win}.")
n, win = vote(5)
f.snap(f"K = 5: do aur na wale andar aa gaye. {n[0]} haan, {n[1]} na. Jawab palat kar {win} ho gaya!")

# The grid of the code, with its real scores.
rng = np.random.default_rng(7)
h, at, sl = rng.uniform(0, 10, 60), rng.uniform(40, 100, 60), rng.uniform(4, 9, 60)
marks = 6 * h + 0.4 * at + 2 * sl + rng.normal(scale=6, size=60)
X, y = np.column_stack([h, at, sl]), (marks > 65).astype(int)
Xa, Xb, ya, yb = train_test_split(X, y, test_size=0.25, random_state=0, stratify=y)
KS, WS = [1, 3, 5, 9, 15], ["uniform", "distance"]
S = GridSearchCV(make_pipeline(StandardScaler(), KNeighborsClassifier()), {"kneighborsclassifier__n_neighbors": KS, "kneighborsclassifier__weights": WS}, cv=5).fit(Xa, ya)
R = S.cv_results_
score = lambda i, j: R["mean_test_score"][i * 2 + j]
f = Film("grid", "Grid search: har dabbe ko score do", "Teen tareeke", 3, h=212)
f.text("kl", 8, 12, "K", ink="soft", size=13, align="left")
for i, k in enumerate(KS):
    f.text(f"k{i}", 97 + i * 48.5, 12, k, size=13)
for j, w in enumerate(WS):
    f.text(f"w{j}", 6, 41 + j * 40, w, ink="soft", size=12, align="left")
    for i in range(5):
        f.box(f"c{i}_{j}", 74 + i * 48.5, 24 + j * 40, 46, 34, "", fill="page", edge="edge", size=13)
f.box("test", 232, 168, 82, 34, "test: 15", fill="missSoft", edge="miss", size=12)
f.icon("lock", 218, 185, "lock", size=20, ink="miss")
f.box("train", 8, 168, 196, 34, "train: 45 students", fill="brandSoft", edge="brand", size=12)
f.snap("K ki 5 values, weights ki 2. Kul 10 dabbe, har dabba ek setting. 15 students ka test set taale mein hai.")
f.drop("train")
for n in range(5):
    f.box(f"f{n}", 8 + n * 40, 168, 36, 34, "", fill="brandSoft", edge="brand", size=12)
f.set("c0_0", edge="accent", thick=3)
f.text("ft", 8, 148, "train ke 5 tukde, har baar ek se jaanch", ink="soft", size=12, align="left")
for n in range(5):
    f.set(f"f{n}", text=num(R[f"split{n}_test_score"][0]))
f.set("c0_0", text=num(score(0, 0), 3), fill="accentSoft")
f.snap(f"Pehla dabba, K = 1. Train ke 5 tukdon par 5 score aaye, unka average {num(score(0, 0), 3)}. Ek dabbe mein 5 model.")
f.set("c0_0", edge="edge", thick=2)
f.drop("f*")
f.box("train", 8, 168, 196, 34, "train: 45 students", fill="brandSoft", edge="brand", size=12)
for i in range(5):
    for j in range(2):
        f.set(f"c{i}_{j}", text=num(score(i, j), 3), fill="accentSoft")
f.text("ft", 8, 148, "10 dabbe x 5 = 50 model", size=13, align="left")
f.snap("Baaki 9 dabbe bhi aise hi bhare. 10 setting, har ek par 5 model, yaani 50 model. Ab sabse bada number dhoondo.")
bi = KS.index(S.best_params_["kneighborsclassifier__n_neighbors"])
bj = WS.index(S.best_params_["kneighborsclassifier__weights"])
f.set([f"c{i}_{j}" for i in range(5) for j in range(2)], fill="page", ink="soft")
f.set(f"c{bi}_{bj}", fill="good", ink="white", edge="good")
f.set("ft", text=f"sabse achha: K = {KS[bi]}, {WS[bj]}", ink="good")
f.snap(f"K = {KS[bi]} aur {WS[bj]} jeeta, {num(S.best_score_, 3)}. Dhyaan do, test set ko abhi tak kisi ne chhua nahi.")
f.set("train", fill="good", ink="white", edge="good", text="poore 45 par dobara fit")
f.set("ft", text="51va model")
f.snap("Is setting se poore train data par ek aakhri model sikhao. Yeh 51va model hai.")
right = int((S.predict(Xb) == yb).sum())
f.drop("lock")
f.arrow("go", 205, 185, 229, 185, color="good", thick=3)
f.set("test", fill="goodSoft", edge="good", text=f"{right}/15 sahi")
f.set("ft", text=f"test score: {num(right / 15, 3)}")
f.snap(f"Ab taala kholo, sirf ek baar. 15 mein se {right} sahi, {num(right / 15, 3)}. Report mein yahi number do.")

# Nine tries on a grid, nine at random.
f = Film("random", "9 koshish: grid ya random", "Grid search ka hisaab", 3, h=236)
L, Rr, T, B = 72, 306, 100, 212
ax = Axes(f, 0, 1, 0, 1, left=L, right=Rr, top=20, bottom=78, id="u")
f.drop("uy")
good = lambda v: 0.12 + 0.82 * math.exp(-((v - 0.66) / 0.13) ** 2)
f.curve("hill", ax.path(good, n=48), color="good")
f.text("hl", 8, 10, "score (maana hua)", ink="good", size=12, align="left")
f.box("sq", L, T, Rr - L, B - T, fill="page", edge="edge")
f.text("x", (L + Rr) / 2, 225, "setting 1: bahut asar", ink="soft", size=12)
f.text("y", 36, (T + B) / 2, "setting 2:\nkam\nasar", ink="soft", size=11)
P = lambda a, b: (ax.px(a), B - b * (B - T))
grid = [(a, b) for a in (0.15, 0.5, 0.85) for b in (0.18, 0.5, 0.82)]
r = np.random.default_rng(11)
cells = r.permutation(9)
rand = [((i + r.uniform(0.15, 0.85)) / 9, (cells[i] + r.uniform(0.15, 0.85)) / 9) for i in range(9)]


def put(points, new):
    for i, (a, b) in enumerate(points):
        x, y = P(a, b)
        if new:
            f.line(f"l{i}", x, y, x, ax.py(good(a)), color="edge", thick=1.5, dashed=True)
        else:
            f.set(f"l{i}", x=x, y=y, w=x, h=ax.py(good(a)))
    for i, (a, b) in enumerate(points):
        x, y = P(a, b)
        if new:
            f.dot(f"d{i}", x, y, 6, fill="brand")
            f.dot(f"s{i}", x, ax.py(good(a)), 5, fill="accent")
        else:
            f.set(f"d{i}", x=x, y=y)
            f.set(f"s{i}", x=x, y=ax.py(good(a)))


f.snap("Maano do settings hain. Setting 1 se score bahut badalta hai (hari line), setting 2 se lagbhag nahi.")
put(grid, True)
f.snap("Grid search, 3 x 3 = 9 koshish. Par setting 1 ki sirf 3 alag values dekhi. Choti beech mein chhoot gayi.")
put(rand, False)
f.snap("Random search, wahi 9 koshish. Ab setting 1 ki 9 alag values dekh li, ek choti ke bahut paas nikli.")
best = max(range(9), key=lambda i: good(rand[i][0]))
f.set(f"d{best}", fill="good", w=9)
f.set(f"s{best}", fill="good", w=8)
f.set([f"l{i}" for i in range(9) if i != best], alpha=0.3)
f.snap("Isliye bahut settings hon toh random aksar jaldi achhi value pakadta hai. Par sabse achhi milegi, iski guarantee nahi.")
