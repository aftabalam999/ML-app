import numpy as np
from sklearn.linear_model import LinearRegression
from sklearn.model_selection import KFold, StratifiedKFold, cross_val_score

from kit import Film, num

rng = np.random.default_rng(5)
X = rng.uniform(500, 2200, size=(30, 1))
y = 0.04 * X[:, 0] + 2 + rng.normal(scale=5, size=30)
scores = cross_val_score(LinearRegression(), X, y, cv=5)

f = Film("paanch-baari", "5 baari, har hissa ek baar test", "K-fold kaise chalta hai", 1, h=226)
LEFT, WIDE, GAP = 58, 36, 4
fx = lambda k: LEFT + k * (WIDE + GAP)
ry = lambda r: 30 + 32 * r
for k in range(5):
    f.box(f"c0_{k}", fx(k), ry(0), WIDE, 24, "6", fill="brandSoft")
    f.text(f"n{k}", fx(k) + WIDE / 2, 16, f"fold {k + 1}", ink="soft", size=11)
f.snap("30 ghar, 5 barabar hisse. Har fold mein 6 ghar.")
ORD = ["Pehli", "Doosri", "Teesri", "Chauthi", "Paanchvi"]
for r in range(5):
    for k in range(5):
        if r:
            f.box(f"c{r}_{k}", fx(k), ry(r), WIDE, 24, "6", fill="brandSoft")
    f.text(f"b{r}", 8, ry(r) + 12, f"baari {r + 1}", size=12, align="left")
    f.set(f"c{r}_{r}", fill="accent", ink="white", text="test", size=12)
    f.text(f"s{r}", 312, ry(r) + 12, num(scores[r], 3), align="right", size=14)
    if r == 0:
        f.text("sl", 312, 16, "R2", ink="soft", size=11, align="right")
        f.snap(f"Pehli baari: fold 1 test, baaki 4 fold ke 24 ghar se naya model seekha. Score {num(scores[0], 3)}.")
    elif r == 1:
        f.snap(f"Doosri baari: ab fold 2 test hai. Purana model hata do, 4 fold se phir naya model. Score {num(scores[1], 3)}.")
    elif r == 2:
        f.snap(f"Teesri baari: test ek kadam aage khiska. Score {num(scores[2], 3)}, yaani is baar ke 6 ghar mushkil nikle.")
    elif r == 4:
        f.snap("Paanchon baari poori. Narangi khaane dekho: har ghar theek ek baar test bana aur 4 baar train.")
f.box("avg", 58, 192, 254, 28, f"average {num(scores.mean(), 3)}, bikhraav {num(scores.std(), 3)}", fill="good", ink="white", size=14)
f.snap(f"Paanchon score ka average {num(scores.mean(), 3)}. Ek batware par nahi, poore data par tika hua number.")

# Twenty rows in order, four folds: with and without stratify.
f = Film("barabar-hissa", "Har fold mein dono class: StratifiedKFold", "Kis data par kaunsa fold", 2, h=170)
cls = np.array([0] * 10 + [1] * 10)
for i in range(20):
    f.dot(f"d{i}", 17 + 15 * i, 40, 7, fill="accent" if cls[i] else "brand", text=cls[i], size=11)
f.text("t0", 84, 64, "10 fail (0)", ink="brand")
f.text("t1", 234, 64, "10 pass (1)", ink="accent")
f.snap("20 students. File mein pehle saare fail, phir saare pass.")


def folds(cv):
    for k, (_, test) in enumerate(cv.split(np.zeros((20, 1)), cls)):
        for n, i in enumerate(sorted(test)):
            f.set(f"d{i}", x=10 + 77 * k + (19 if n < 3 else 27) + 16 * (n % 3), y=(58 if n < 3 else 78))


f.drop("t0", "t1")
for k in range(4):
    f.box(f"f{k}", 8 + 77 * k, 40, 73, 56, fill="page", edge="edge")
    f.text(f"fn{k}", 44 + 77 * k, 28, f"fold {k + 1}", ink="soft", size=12)
f.top(*[f"d{i}" for i in range(20)])
f.text("name", 160, 120, "KFold, bina phente", size=14)
folds(KFold(4))
f.snap("KFold seedha kaat deta hai: pehle 5, phir agle 5. Fold 1 mein saare fail aa gaye.")
f.set("f0", edge="miss", thick=3)
f.text("w", 160, 144, "test mein koi pass hai hi nahi", ink="miss")
f.snap("Fold 1 test bana toh kabhi pata nahi chalega ki model pass ko pehchanta hai ya nahi.")
folds(StratifiedKFold(4))
f.set("f0", edge="edge", thick=2)
f.set("name", text="StratifiedKFold")
f.set("w", text="har fold mein dono class", ink="good")
f.snap("StratifiedKFold har class ko alag-alag baantta hai. Ab har fold mein fail bhi hain aur pass bhi, lagbhag barabar.")
