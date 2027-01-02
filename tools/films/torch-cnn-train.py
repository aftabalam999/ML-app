import warnings

import numpy as np
from kit import Axes, Film, num

MARK = np.zeros((2, 5, 5))
MARK[0, 2, :] = MARK[0, :, 2] = 1
for i in range(5):
    MARK[1, i, i] = MARK[1, i, 4 - i] = 1

# A filter that looks for a +, on three photos. The filter and the specks are made up; the map is worked out.
f = Film("nishaan-kahin", "Nishaan kahin bhi ho, filter pakad leta hai", "Network ka har hissa kyun hai", 3, h=214)
LOOK = np.where(MARK[0] > 0, 1, -1)
SPECKS = {(0, 7): 0.4, (7, 1): 0.3, (3, 8): 0.3, (8, 5): 0.4}
S = 15


def see(kind, top, left):
    photo = np.zeros((9, 9))
    for (r, c), v in SPECKS.items():
        photo[r, c] = v
    photo[top:top + 5, left:left + 5] += MARK[kind]
    wide = np.pad(photo, 2)
    return photo, np.array([[(wide[r:r + 5, c:c + 5] * LOOK).sum() for c in range(9)] for r in range(9)])


f.box("back", 4, 22, 9 * S + 4, 9 * S + 4, fill="page", edge="edge", thick=1.5)
f.box("mback", 176, 22, 9 * S + 4, 9 * S + 4, fill="page", edge="edge", thick=1.5)
f.text("tp", 74, 10, "photo 9 x 9", ink="soft", size=12)
f.text("tm", 246, 10, "feature map", ink="soft", size=12)
for i, (r, c) in enumerate(SPECKS):
    f.box(f"n{i}", 6 + S * c, 24 + S * r, S - 2, S - 2, fill="edge")


def place(kind, top, left):
    for i, (r, c) in enumerate(zip(*np.nonzero(MARK[kind]))):
        v = dict(x=6 + S * (left + int(c)), y=24 + S * (top + int(r)))
        if f"m{i}" in f.stage:
            f.set(f"m{i}", **v)
        else:
            f.box(f"m{i}", w=S - 2, h=S - 2, fill="brand", **v)


def show(out):
    """The map: a stronger answer is a bigger square."""
    f.drop("o*")
    for r in range(9):
        for c in range(9):
            v = out[r, c]
            if v > 0.05 and v < out.max():
                k = (S - 2) * min(1, (v / 9) ** 0.5)
                f.box(f"o{r}_{c}", 178 + S * c + (S - 2 - k) / 2, 24 + S * r + (S - 2 - k) / 2, k, k, fill="violet", alpha=0.45)
    r, c = np.unravel_index(out.argmax(), out.shape)
    at = dict(x=178 + S * int(c) + 6.5, y=24 + S * int(r) + 6.5)
    f.set("top", **at) if "top" in f.stage else f.dot("top", r=13, text="", fill="good", size=12, **at)
    f.top("top")
    f.set("top", text=num(out.max(), 1))
    return int(r), int(c)


f.text("tl", 74, 190, "filter", ink="violet", size=12)
f.box("fb", 104, 168, 44, 44, fill="violetSoft")
for i, (r, c) in enumerate(zip(*np.nonzero(MARK[0]))):
    f.box(f"fc{i}", 106 + 8 * int(c), 170 + 8 * int(r), 7, 7, fill="violet")
photo, out = see(0, 0, 0)
place(0, 0, 0)
f.snap("Photo mein upar-baayein ek + hai, saath mein thoda shor (grey). Maan lo ek filter + dhoondhna seekh chuka hai.")
r, c = show(out)
f.box("win", 5 + S * (c - 2), 23 + S * (r - 2), 5 * S, 5 * S, fill="none", edge="violet", thick=3)
f.snap(f"Filter poori photo par ghooma. Jahan + se poora mel hua, wahan map ka sabse bada number aaya: {num(out.max(), 1)}.")
f.arrow("dn", 246, 164, 246, 178, color="good")
f.box("pool", 196, 182, 100, 26, f"MaxPool: {num(out.max(), 1)}", fill="good", ink="white", size=13)
f.snap("`MaxPool2d(9)` poore map ka ek hi number rakhta hai. Woh batata hai ki + mila, yeh nahi ki kahan.")
photo, out = see(0, 4, 3)
place(0, 4, 3)
r, c = show(out)
f.set("win", x=5 + S * (c - 2), y=23 + S * (r - 2))
f.set("pool", text=f"MaxPool: {num(out.max(), 1)}")
f.snap(f"Nishaan neeche khisak gaya. Map ka bada number bhi saath khiska, par MaxPool ka jawab lagbhag wahi raha: {num(out.max(), 1)}.")
photo, out = see(1, 4, 3)
place(1, 4, 3)
r, c = show(out)
f.drop("win")
f.set("pool", text=f"MaxPool: {num(out.max(), 1)}", fill="miss")
f.set("top", fill="miss")
f.snap(f"Ab x rakho. + wala filter kahin poora mel nahi khaata, number sirf {num(out.max(), 1)}. Isi farq se Linear layer faisla karti hai.")

# Two filters really trained here: one for +, one for x; the score is the biggest number of each map.
rng = np.random.default_rng(1)


def data(n):
    X, y = rng.random((n, 9, 9)) * 0.4, rng.integers(0, 2, n)
    for k in range(n):
        a, b = rng.integers(0, 5, 2)
        X[k, a:a + 5, b:b + 5] += MARK[y[k]] * 0.6
    return np.stack([X[:, a:a + 5, b:b + 5] for a in range(5) for b in range(5)], 1).reshape(n, 25, 25), y


(A, y), (T, yt) = data(240), data(60)
F = rng.normal(0, 0.2, (2, 25))
kept = {}
for turn in range(201):
    m = A @ F.T
    s, at = m.max(1), m.argmax(1)
    e = np.exp(s - s.max(1, keepdims=True))
    p = e / e.sum(1, keepdims=True)
    kept[turn] = F.copy(), -np.log(p[range(240), y]).mean(), ((T @ F.T).max(1).argmax(1) == yt).mean()
    g = (p - np.eye(2)[y]) / 240
    for c in (0, 1):
        F[c] -= 0.5 * (g[:, c, None] * A[np.arange(240), at[:, c]]).sum(0)
f = Film("filter-seekhe", "Random numbers se + aur x tak", "Training ke chhe kadam, CNN ki nazar se", 3, h=196)
Z = 26
big = np.abs(kept[200][0]).max()
for k in (0, 1):
    f.box(f"b{k}", 14 + 162 * k, 26, 5 * Z + 4, 5 * Z + 4, fill="page", edge="edge", thick=1.5)
    f.text(f"t{k}", 81 + 162 * k, 12, f"filter {k + 1}", ink="soft", size=12)
f.text("leg", 8, 182, "hara: plus   laal: minus", ink="soft", size=12, align="left")
f.text("res", 312, 182, "", size=12, align="right")


def filters(turn, say):
    W, loss, good = kept[turn]
    for k in (0, 1):
        for i, v in enumerate(W[k]):
            side = (Z - 3) * (abs(v) / big) ** 0.5
            at = dict(x=16 + 162 * k + Z * (i % 5) + Z / 2 - side / 2, y=28 + Z * (i // 5) + Z / 2 - side / 2, w=side, h=side, fill="good" if v > 0 else "miss", alpha=1 if v > 0 else 0.55)
            name = f"f{k}_{i}"
            f.set(name, **at) if name in f.stage else f.box(name, **at)
    f.set("res", text=f"loss {num(loss)}   test {num(100 * good, 0)}%")
    f.snap(say)


filters(0, "Humne do filter wala chhota model chalaya. Shuru mein filter ke numbers random hain. Bada nishaan matlab bada number.")
filters(5, "5 chakkar: har galti ne filter ke har number ko thoda khiskaya. Aankh se pattern abhi saaf nahi dikhta, par jawab sahi aane lage.")
filters(20, "20 chakkar: pehle filter mein + ban raha hai, doosre mein x. Humne yeh kahin likha nahi tha.")
filters(200, "200 chakkar: zyadatar nishaan wali jagah plus hai, baaki jagah minus. Filter ne khud seekha ki kya dhoondhna hai.")

# A real small run: 40 noisy points, a network far too big for them.
from sklearn.datasets import make_moons  # noqa: E402
from sklearn.metrics import log_loss  # noqa: E402
from sklearn.neural_network import MLPClassifier  # noqa: E402

warnings.filterwarnings("ignore")
X, y = make_moons(40, noise=0.35, random_state=4)
V, w = make_moons(400, noise=0.35, random_state=104)
net = MLPClassifier((64, 64), learning_rate_init=0.01, batch_size=40, random_state=4, alpha=0)
train, val = [], []
for _ in range(81):
    net.partial_fit(X, y, [0, 1])
    train.append(log_loss(y, net.predict_proba(X)))
    val.append(log_loss(w, net.predict_proba(V)))
best = int(np.argmin(val))
assert 25 < best < 45 and val[80] > val[best] + 0.1
f = Film("kahan-ruko", "Train girta raha, validation mud gaya", "Overfitting pakdo aur roko", 1, h=190)
ax = Axes(f, 0, 80, 0, 0.65, "epoch", "loss", left=24, right=300)
ax.tick("t0", x=0)
ax.tick("t40", x=40)
line = lambda v, end: ax.path(lambda e: float(np.interp(e, range(81), v)), x1=end)
flat = lambda v, end: [c for p in line(v, end) for c in p]
f.curve("v", line(val, 12), color="accent")
f.curve("t", line(train, 12), color="brand")
f.text("nv", ax.px(12) + 6, ax.py(val[12]) - 18, "validation", ink="accent", size=12, align="left")
f.text("nt", ax.px(12) + 6, ax.py(train[12]) + 20, "train", ink="brand", size=12, align="left")
f.snap("Ek chhota network, sirf 40 examples. Shuru mein train aur validation, dono ka loss gira. Chalne do.")


def upto(end):
    f.set("v", path=flat(val, end))
    f.set("t", path=flat(train, end))


upto(best)
f.set("nv", x=ax.px(best) - 6, y=ax.py(val[best]) - 18)
f.set("nt", x=ax.px(best) - 22, y=ax.py(train[best]) + 20)
f.dot("b", *ax.at(best, val[best]), 7, fill="good")
f.snap(f"Epoch {best}: validation loss sabse kam, {num(val[best])}. Par yeh baat tab pata nahi hoti, aage chalkar hi dikhti hai.")
upto(80)
f.set("nv", x=ax.px(80), y=ax.py(val[80]) - 14, align="right")
f.set("nt", x=ax.px(80), y=ax.py(train[80]) - 20, align="right")
f.snap("Aage chale toh train girta raha, par validation ulta badhne laga. Ab model 40 examples ka ratta laga raha hai.")
f.line("s", ax.px(best), ax.top, ax.px(best), ax.bottom, color="good", thick=2.5, dashed=True)
f.text("st", ax.px(best), 12, "yahan ke weights rakho", ink="good", size=13)
f.top("b")
f.snap("Early stopping: jahan validation sabse kam tha, wahin ke weights rakho. Uske baad ka ratta naye examples par kaam nahi aata.")
