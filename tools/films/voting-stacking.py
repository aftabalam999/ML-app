import numpy as np
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import cross_val_predict, train_test_split
from sklearn.neighbors import KNeighborsClassifier
from sklearn.tree import DecisionTreeClassifier

from kit import Film, num

NAMES, CHANCE = ["line", "padosi", "ped"], [0.90, 0.40, 0.45]
f = Film("hard-soft", "Wahi teen model, do alag jawab", "Soft voting aur wazan", 3, h=210)
BOTTOM, TALL = 158, 130
top = lambda v: BOTTOM - TALL * v
W = 46
left = [14, 14 + W + 12, 14 + 2 * W + 24]
for i, (n, c) in enumerate(zip(NAMES, CHANCE)):
    f.box(f"b{i}", left[i], top(c), W, TALL * c, fill="brand")
    f.text(f"v{i}", left[i] + W / 2, BOTTOM - 14, num(c), ink="white", size=14)
    f.text(f"n{i}", left[i] + W / 2, BOTTOM + 12, n, ink="soft", size=12)
f.line("h", 8, top(0.5), 224, top(0.5), color="text", thick=1.5, dashed=True)
f.text("hn", 228, top(0.5), "had 0.5", size=12, align="left")
f.snap("Grahak dobara aayega? Teen models ka chance: line bahut pakka hai, baaki do 0.5 se bas thoda neeche.")
for i, c in enumerate(CHANCE):
    f.box(f"c{i}", left[i], BOTTOM + 24, W, 22, "haan" if c > 0.5 else "nahi", fill="good" if c > 0.5 else "miss", ink="white", size=12)
f.text("m", 272, 112, "Hard vote", ink="soft", size=12)
f.box("j", 232, 122, 80, 30, "nahi", fill="miss", ink="white", size=15)
f.snap("Hard voting: sirf haath gino. 1 haan, 2 nahi. Jawab nahi. Line kitna pakka tha, yeh kisi ne nahi dekha.")


def level(avg, say):
    f.drop("v*")
    for i in range(3):
        f.set(f"b{i}", y=top(avg), h=TALL * avg, fill="violet")
    f.text("v0", 272, 30, num(avg), ink="violet", size=20)
    f.set("m", text="Soft vote")
    f.set("j", text="haan" if avg > 0.5 else "nahi", fill="good" if avg > 0.5 else "miss")
    f.snap(say)


f.drop("c*")
soft = sum(CHANCE) / 3
level(soft, f"Soft voting: teeno bar ko barabar kar do, yahi average hai: {num(soft)}. 0.5 se upar, toh jawab haan!")
WEIGHT = [2, 1, 1]
left = [14, 14 + 2 * W + 8, 14 + 3 * W + 16]
for i, c in enumerate(CHANCE):
    f.set(f"b{i}", x=left[i], w=W * WEIGHT[i], y=top(c), h=TALL * c, fill="brand")
    f.set(f"n{i}", x=left[i] + W * WEIGHT[i] / 2, text=f"{NAMES[i]} x{WEIGHT[i]}")
f.drop("v0", "m", "j")
for i, c in enumerate(CHANCE):
    f.text(f"v{i}", left[i] + W * WEIGHT[i] / 2, BOTTOM - 14, num(c), ink="white", size=14)
f.snap("Ab wazan 2, 1, 1. Line par zyada bharosa, toh uska bar do guna chauda.")
both = sum(w * c for w, c in zip(WEIGHT, CHANCE)) / 4
f.text("m", 272, 112, "", ink="soft", size=12)
f.box("j", 232, 122, 80, 30, "", ink="white", size=15)
level(both, f"Phir se barabar karo: average {num(both)}. Chaude bar ne sabko aur upar kheench liya.")

# Out-of-fold predictions: 1000 rows, five folds.
f = Film("chhoota-hissa", "Sarpanch ke liye sachche andaze kaise bante hain", "Stacking: sarpanch bhi seekhta hai", 4, h=236)
X = lambda k: 62 + 51 * k
f.text("t", 4, 27, "train", ink="soft", size=12, align="left")
for k in range(5):
    f.box(f"f{k}", X(k), 12, 47, 30, 200, fill="brandSoft", size=13)
f.snap("1000 train rows ke 5 hisse, har ek mein 200. Sarpanch yaani meta model ko andaze chahiye, par sachche wale.")


def turn(k):
    for j in range(5):
        f.set(f"f{j}", fill="accent" if j == k else "brand", ink="white", text="chhoota" if j == k else "seekho", size=11)
    f.set("a", x=X(k) + 23.5, w=X(k) + 23.5)
    f.set("b", x=X(k) + 23.5, w=X(k) + 23.5)
    f.set("m", x=X(k))


f.arrow("a", 0, 44, 0, 60, color="accent")
f.box("m", 0, 62, 47, 26, "ped", fill="good", ink="white", size=13)
f.arrow("b", 0, 90, 0, 104, color="good")
f.text("o", 4, 121, "andaze", ink="soft", size=12, align="left")
for k in range(5):
    f.box(f"o2{k}", X(k), 108, 47, 26, "", fill="none", edge="edge", size=12)
for k in range(2):
    turn(k)
    f.set(f"o2{k}", fill="goodSoft", edge="good", text=200)
    f.snap(["Baari 1: ped ne 4 neele hisson se seekha, phir chhoote hue hisse par andaza diya. Woh rows usne dekhi hi nahi thi.",
            "Baari 2: ab doosra hissa chhoota. Ped naye sire se seekha aur us hisse ka andaza diya."][k])
turn(4)
for k in range(5):
    f.set(f"o2{k}", fill="goodSoft", edge="good", text=200)
f.snap("5 baari baad poore 1000 andaze bhar gaye. Har ek us ped se aaya jisne woh row nahi dekhi.")
f.drop("a", "b", "m", "o")
f.set([f"f{k}" for k in range(5)], fill="brandSoft", ink="text", text="200", size=13)
for r, n in enumerate(["line", "padosi", "ped"]):
    y = 62 + 32 * r
    f.text(f"r{r}", 4, y + 13, n, size=12, align="left")
    for k in range(5):
        if r == 2:
            f.set(f"o2{k}", y=y)
        else:
            f.box(f"o{r}{k}", X(k), y, 47, 26, 200, fill=["brandSoft", "accentSoft"][r], edge=["brand", "accent"][r], size=12)
f.snap("Yahi kaam line aur padosi ke saath bhi. Ab 3 models ke 1000-1000 andaze hain: meta table 1000 x 3.")
f.arrow("z", 187, 156, 187, 180, color="violet", thick=3)
f.box("s", 92, 184, 190, 38, "sarpanch (meta model)", fill="violet", ink="white", size=14)
f.snap("Sarpanch is table aur asli jawab se seekhta hai ki kiski baat kitni maanni hai.")

# What happens with and without them, on the lesson's data and a tree without a stop.
rng = np.random.default_rng(1)
D = rng.normal(size=(1300, 4))
score = 1.2 * D[:, 0] + D[:, 1] + 1.5 * (D[:, 2] > 0.5) - 1.2 * np.abs(D[:, 3]) + 0.3 + rng.normal(scale=0.7, size=1300)
d1, d2, y1, y2 = train_test_split(D, (score > 0).astype(int), train_size=300, random_state=0)
panch = [LogisticRegression(), KNeighborsClassifier(), DecisionTreeClassifier(random_state=0)]
own = np.column_stack([m.fit(d1, y1).predict_proba(d1)[:, 1] for m in panch])
new = np.column_stack([m.predict_proba(d2)[:, 1] for m in panch])
fair = np.column_stack([cross_val_predict(m, d1, y1, cv=5, method="predict_proba")[:, 1] for m in panch])
bad, good = LogisticRegression().fit(own, y1), LogisticRegression().fit(fair, y1)
f = Film("rattu-ped", "Dhokha khaya sarpanch, aur sahi wala", "Dhokhe wala tareeka chala kar dekha", 2, h=200)
f.text("h", 8, 12, "sarpanch ka diya wazan", ink="soft", size=12, align="left")
f.bars("b", list(bad.coef_[0]), NAMES, 20, 172, 46, 124, top=5.5, gap=16, colors=["brand", "accent", "miss"])
f.text("s1", 262, 62, "test score", ink="soft", size=12)
f.text("s2", 262, 86, num(bad.score(new, y2), 3), size=20, ink="miss")
f.text("s3", 262, 124, f"akela ped {num(panch[2].score(d2, y2), 3)}", size=12, ink="soft")
f.snap(f"Ped ne train data rat liya tha, wahan woh 100% sahi dikha. Sarpanch ne aankh band karke usko {num(bad.coef_[0][2])} wazan de diya.")
for i, v in enumerate(good.coef_[0]):
    f.set_bar("b", i, v)
f.set("s2", text="?", ink="soft")
f.snap(f"Ab out-of-fold andaze dikhaye. Ped ki pol khul gayi: wazan {num(good.coef_[0][2])}. Line aur padosi aage aa gaye.")
f.set("s2", text=num(good.score(new, y2), 3), ink="good")
f.snap(f"Test score {num(bad.score(new, y2), 3)} se {num(good.score(new, y2), 3)}. Data wahi, models wahi, bas sarpanch ko sachchi copy dikhi.")
