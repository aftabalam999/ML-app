import numpy as np
from kit import Axes, Film, num
from sklearn.datasets import load_digits
from sklearn.decomposition import PCA
from sklearn.model_selection import cross_val_score
from sklearn.neighbors import KNeighborsClassifier
from sklearn.pipeline import make_pipeline

X, y = load_digits(return_X_y=True)
full = PCA().fit(X)
ratio = full.explained_variance_ratio_ * 100
total = np.cumsum(ratio)
need = lambda p: int(np.argmax(total >= p)) + 1

# How many components for how much of the spread.
f = Film("kitne", "Kitna bachana hai, utne component", "Teen tareeke se ruko", 3, h=216)
ax = Axes(f, 0, 64, 0, 104, "component", "% phailaav bacha", left=34, right=310, bottom=190)
for v in (0, 25, 50, 75, 100):
    ax.tick(f"y{v}", y=v)
for v in (20, 40):
    ax.tick(f"x{v}", x=v)
f.curve("c", [ax.at(k, 0 if k == 0 else total[k - 1]) for k in range(4)] + [ax.at(3, total[2])] * 61, color="brand")
for k in range(1, 4):
    f.dot(f"d{k}", *ax.at(k, total[k - 1]), 4, fill="brand")
    f.text(f"t{k}", ax.px(k) + 9, ax.py(total[k - 1]) + 2, f"{k} component: {num(total[k - 1], 1)}%", size=12, align="left")
f.snap(f"Digits ki 64 pixel wali photo. Pehla component {num(ratio[0], 1)}% phailaav rakhta hai. Har agla apna hissa jodta jaata hai.")
f.drop("d*", "t*")
f.set("c", path=[c for k in range(65) for c in ax.at(k, 0 if k == 0 else total[k - 1])])
f.snap("Saare 64 jodo toh 100%. Dekho, line pehle tez chadhti hai, phir lagbhag seedhi ho jaati hai.")
n = need(80)
f.line("h", ax.left, ax.py(80), ax.px(n), ax.py(80), color="good", dashed=True)
f.line("v", ax.px(n), ax.py(80), ax.px(n), ax.bottom, color="good", dashed=True)
f.dot("p", *ax.at(n, 80), 6, fill="good")
f.text("s", 0, 130, "", ink="good", size=14, align="left")


def mark(p):
    n = need(p)
    f.set("h", y=ax.py(p), w=ax.px(n), h=ax.py(p))
    f.set("v", x=ax.px(n), y=ax.py(p), w=ax.px(n))
    f.set("p", x=ax.px(n), y=ax.py(p))
    f.set("s", x=ax.px(n) + 10, text=f"{p}% → {n}")
    return n


n = mark(80)
f.snap(f"80% bachana hai? Baayein 80 se seedha line tak jao, phir neeche. {n} component kaafi hain.")
n = mark(95)
f.snap(f"95% chahiye toh {n}. 64 ki jagah {n} columns, yaani aadhe se bhi kam.")
m = mark(99)
f.snap(f"99% chahiye toh {m}. Sirf 4% zyada ke liye {m - n} aur component! Aakhri jaankari sabse mehngi hai.")
K = [2, 5, 10, 21, 29, 64]
acc = [cross_val_score(make_pipeline(PCA(k, random_state=0), KNeighborsClassifier()), X, y, cv=5).mean() * 100 for k in K]
f.drop("h", "v", "p", "s")
f.set("c", edge="edge")
f.curve("a", [ax.at(k, a) for k, a in zip(K, acc)], color="accent")
for k, a in zip(K, acc):
    f.dot(f"k{k}", *ax.at(k, a), 5, fill="accent")
f.text("ka", ax.px(13), 116, f"naarangi: KNN ki accuracy\n10 component → {num(acc[2], 0)}%\n64 component → {num(acc[5], 0)}%", ink="accent", size=13, align="left")
f.snap(f"Ab kaam dekho. KNN {K[2]} component par hi {num(acc[2], 0)}% sahi hai, jabki phailaav {num(total[9], 0)}% bacha hai. Phailaav aur accuracy alag cheezein hain.")

# One photo, opened again from few numbers.
PHOTO = 3
f = Film("photo-kholo", "Kam number se photo wapas banao", "Wapas kholo, shor dekho", 1, h=172)
S = 15


def photo(id, v, x0, new=True):
    for i, p in enumerate(np.clip(v, 0, 16) / 16):
        if new:
            f.box(f"{id}{i}", x0 + i % 8 * S, 24 + i // 8 * S, S + 0.5, S + 0.5, fill="brandDeep", alpha=round(float(p), 2))
        else:
            f.set(f"{id}{i}", alpha=round(float(p), 2))


for n, x in (("fa", 22), ("fb", 178)):
    f.box(n, x - 2, 22, 124, 124, fill="page", edge="edge")
photo("a", X[PHOTO], 22)
f.text("ta", 82, 11, "asli: 64 number", size=12)
photo("b", full.mean_, 178)
f.text("tb", 238, 11, "0 component", ink="brand", size=12)
f.text("e", 238, 161, "", size=12)
f.snap(f"Baayein haath se likha {y[PHOTO]} hai. Daayein abhi koi component nahi, sirf saari photos ka average hai. Dhundhla sa dhabba.")
SAY = {2: "2 component jode. Phailaav sirf {t}% hai. {d} ka aakaar abhi saaf nahi dikhta.",
       5: "5 component. Aakaar banne laga hai. Galti ghat kar {e} hui.",
       10: "10 component. Sirf 10 number se bani photo, phir bhi {d} pehchaan mein aa jaata hai.",
       29: "29 component, {t}% phailaav. Ab asli jaisi hi dikhti hai. Aadhe se kam number mein kaam ho gaya.",
       64: "Saare 64 rakho toh photo bilkul wahi, galti 0. Par tab kuch chhota bhi nahi hua."}
for k, say in SAY.items():
    p = PCA(k, random_state=0).fit(X)
    back = p.inverse_transform(p.transform(X))
    err = ((back - X) ** 2).mean()
    photo("b", back[PHOTO], 178, new=False)
    f.set("tb", text=f"{k} component")
    f.set("e", text=f"saari photos ki galti {num(err)}", ink="good" if k > 20 else "miss")
    f.snap(say.format(t=num(total[k - 1], 1), d=y[PHOTO], e=num(err)))
