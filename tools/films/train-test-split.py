import numpy as np
from sklearn.linear_model import LinearRegression
from sklearn.model_selection import train_test_split

from kit import Axes, Film, num

rng = np.random.default_rng(0)
sizes = rng.integers(500, 2200, size=20)
price = 0.04 * sizes + 2 + rng.normal(scale=4, size=20)


def split(seed):
    tr, te = train_test_split(np.arange(20), test_size=0.25, random_state=seed)
    m = LinearRegression().fit(sizes[tr, None], price[tr])
    return tr, te, m, m.score(sizes[te, None], price[te])


# The lesson's twenty houses as bars: as high as the house is big.
f = Film("phento-baanto", "Phento, baanto, sikhao, jaancho", "Kadam dar kadam", 1, h=216)
STEP, WIDE, BASE = 14.6, 11, 112
high = lambda i: 84 * sizes[i] / sizes.max()
place = lambda n: 11 + STEP * n + (8 if n >= 15 else 0)
order = np.argsort(sizes)
for n, i in enumerate(order):
    f.box(f"h{i}", place(n), BASE - high(i), WIDE, high(i), fill="brand")
f.text("t", 11, 12, "20 ghar, bar jitna ooncha ghar utna bada", ink="soft", size=12, align="left")
f.snap("File mein 20 ghar size ke kram se lage hain, chhote se bade.")
for i in order[15:]:
    f.set(f"h{i}", fill="accent")
f.text("tr", place(7) + 5, BASE + 13, "train 15", ink="brand")
f.text("te", place(17) + 5, BASE + 13, "test 5", ink="accent")
f.cross("no", 300, 14, 14)
f.snap("Seedha aakhri 5 kaat doge toh test mein sirf sabse bade ghar aayenge. Aise ghar model ne train mein dekhe hi nahi.")
tr, te, model, score = split(0)
f.drop("no", "tr", "te")
for n, i in enumerate([*tr, *te]):
    f.set(f"h{i}", x=place(n), fill="brand")
f.snap("Isliye pehle phento. Ab chhote-bade sab mil gaye.")
for i in te:
    f.set(f"h{i}", fill="accent")
f.text("tr", place(7) + 5, BASE + 13, "train 15", ink="brand")
f.text("te", place(17) + 5, BASE + 13, "test 5", ink="accent")
f.snap("Ab kaato: 15 train, 5 test. Dono taraf alag-alag size ke ghar hain. Test wale chhupa do.")
f.box("m", 70, 168, 96, 32, "model", fill="good", ink="white", size=14)
f.arrow("a1", place(7) + 5, BASE + 24, place(7) + 5, 165, color="brand", thick=3)
f.set([f"h{i}" for i in te], alpha=0.3)
f.snap("Model sirf train ke 15 ghar aur unki keemat se seekhta hai.")
f.set([f"h{i}" for i in te], alpha=1)
f.set([f"h{i}" for i in tr], alpha=0.3)
f.drop("a1")
f.curve("a2", [(place(17) + 5, BASE + 24), (place(17) + 5, 148), (118, 148), (118, 160)], color="accent", thick=3)
f.arrow("a3", 118, 150, 118, 166, color="accent", thick=3)
f.arrow("a4", 168, 184, 196, 184, color="good", thick=3)
f.box("s", 198, 168, 112, 32, f"R2 {num(score, 3)}", fill="accentSoft", size=14)
f.snap(f"Ab test ke 5 ghar do, bina keemat ke. Andaze ko asli keemat se milao: R2 {num(score, 3)}. Yeh naye gharon wala score hai.")

# The same model, the same houses, other splits.
f = Film("batware-ki-kismat", "Batwara badla, score badla", "Ek batware ki kismat", 2, h=244)
ax = Axes(f, 400, 2300, 10, 100, "size", "keemat (lakh)", bottom=152)
LINE = 210
p = lambda s: 24 + (s - 0.8) / 0.2 * 272
runs = [split(s) for s in range(10)]
scores = [r[3] for r in runs]
for i in range(20):
    f.dot(f"p{i}", *ax.at(sizes[i], price[i]), 5)
f.line("l", 0, 0, 0, 0, color="good", thick=3)
f.line("r", 14, LINE, 306, LINE, color="edge")
for v in (0.8, 0.9, 1):
    f.text(f"r{v}", p(v), LINE + 20, num(v), ink="soft", size=11)
f.text("rl", 14, LINE - 26, "test ka R2", ink="soft", size=12, align="left")
f.text("now", 310, 12, "", align="right", size=14)
best, worst = int(np.argmax(scores)), int(np.argmin(scores))
assert set(np.argsort(sizes)[:4]) <= set(runs[worst][1])
for seed, say in [(0, "random_state 0. Narangi 5 ghar test hain, neele 15 se line bani. Score {}."), (best, "Sirf batwara badla: random_state {s}. Is baar test ke ghar line ke paas nikle. Score {}."),
                                 (worst, "random_state {s}. Sabse chhote 4 ghar test mein chale gaye, model ne waise ghar dekhe hi nahi. Score {}.")]:
    tr, te, m, sc = runs[seed]
    for i in range(20):
        f.set(f"p{i}", fill="accent" if i in te else "brand", w=6.5 if i in te else 4)
    a, b = m.predict([[400], [2300]])
    f.set("l", x=ax.px(400), y=ax.py(a), w=ax.px(2300), h=ax.py(b))
    f.set("now", text=f"R2 {num(sc, 3)}")
    f.dot(f"s{seed}", p(sc), LINE, 6, fill="accent")
    f.snap(say.format(num(sc, 3), s=seed))
for seed, sc in enumerate(scores):
    if f"s{seed}" not in f.stage:
        f.dot(f"s{seed}", p(sc), LINE, 6, fill="accent", alpha=0.6)
f.set("now", text=f"{num(min(scores), 3)} se {num(max(scores), 3)}")
f.snap("10 alag batware, 10 alag score. Test mein sirf 5 ghar hain, isliye kismat ka hissa bada hai. Ek score ko aakhiri sach mat maano.")
