import numpy as np
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import cross_val_predict, train_test_split
from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import StandardScaler

from kit import Axes, Film, num

# The same students as in the code of the lesson.
rng = np.random.default_rng(7)
hours = rng.uniform(0, 10, size=60)
att = rng.uniform(40, 100, size=60)
sleep = rng.uniform(4, 9, size=60)
score = 6 * hours + 0.4 * att + 2 * sleep + rng.normal(scale=6, size=60)
X = np.column_stack([hours, att, sleep])
y = (score > 65).astype(int)  # 1 = pass
X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.25, random_state=0)
COLOR = ["accent", "brand"]
FAILS = int((y_train == 0).sum())

# Five neighbours before and after scaling, with two features so that it can be drawn.
two = X_train[:, :2]
mean, std = two.mean(0), two.std(0)


def near(points, q):
    return np.argsort(((points - q) ** 2).sum(1))[:5]


best = None
for i in range(len(X_test)):
    q = X_test[i, :2]
    a, b = near(two, q), near((two - mean) / std, (q - mean) / std)
    va, vb = y_train[a].sum(), y_train[b].sum()
    if (va >= 3) != y_test[i] and (vb >= 3) == y_test[i]:
        gain = abs(vb - va), len(set(a) - set(b))
        if best is None or gain > best[0]:
            best = gain, i, a, b
_, who, raw, scaled = best
q = X_test[who, :2]
LABEL = ["fail", "pass"]
f = Film("padosi", "Scaling ke bina KNN galat padosi chunta hai", "Teen models, ek muqabla", 2, h=250)
B, K = 222, 3.1  # raw: one hour is as wide as one percent of attendance is high
M = 30
mx = lambda h: M + 16 + K * h
my = lambda a: B - K * (a - 38)
f.line("ax", M, B, 310, B, color="edge")
f.line("ay", M, 30, M, B, color="edge")
f.text("yl", 6, 10, "attendance", ink="soft", size=12, align="left")
f.text("xl", 310, 236, "ghante", ink="soft", size=12, align="right")
for i, (h, a) in enumerate(two):
    f.dot(f"p{i}", mx(h), my(a), 3.5, fill=COLOR[y_train[i]])
f.dot("k1", 100, 10, 5, fill="brand")
f.text("k1t", 110, 10, "pass", ink="brand", size=12, align="left")
f.dot("k0", 154, 10, 5, fill="accent")
f.text("k0t", 164, 10, "fail", ink="accent", size=12, align="left")
f.text("n", 190, 60, "dono ek hi naap par:\nghante 0 se 10,\nattendance 40 se 100", ink="soft", size=12)
f.snap("KNN doori naapta hai. Ghante 10 tak, attendance 100 tak: uske liye sab ek patli patti mein hain. (Neend yahan chhod di hai.)")
f.dot("q", mx(q[0]), my(q[1]), 7, fill="violet", text="?", size=11)
f.set("n", text=f"naya student:\n{num(q[0], 1)} ghante, attendance {q[1]:.0f}", ink="violet", x=200)
f.snap("Yeh naya student hai. KNN uske 5 sabse paas wale dhoondega aur unka vote lega.")


def join(ids, px, py):
    f.drop("j*") if any(k.startswith("j") for k in f.stage) else None
    for n, i in enumerate(ids):
        f.line(f"j{n}", px(q[0]), py(q[1]), px(two[i][0]), py(two[i][1]), color="violet", thick=2)
    f.top(*[f"p{i}" for i in ids], "q")


def vote(ids):
    return f"{int((y_train[ids] == 1).sum())} pass, {int((y_train[ids] == 0).sum())} fail"


join(raw, mx, my)
for i in raw:
    f.set(f"p{i}", w=5.5, edge="text", thick=2)
far = max(abs(two[raw][:, 0] - q[0]))
f.text("v", 200, 110, f"vote: {vote(raw)}\njawab: {LABEL[int(y_train[raw].sum() >= 3)]}", ink="miss", size=15)
f.snap(f"5 padosi (kaale ghere) lagbhag isi attendance wale hain. Par ek ke ghante {far:.0f} zyada hain, aur KNN ko farq hi nahi pada!")
f.drop("j*", "v", "n")
for i in raw:
    f.set(f"p{i}", w=3.5, edge="none")
sy = lambda a: 126 - 43 * (a - mean[1]) / std[1]
U = 43
sx = lambda h: 170 + U * (h - mean[0]) / std[0]
for i, (h, a) in enumerate(two):
    f.set(f"p{i}", x=sx(h), y=sy(a), w=4.5)
f.set("q", x=sx(q[0]), y=sy(q[1]))
f.snap("Scaler ne dono features ko ek barabar naap par la diya. Patti khul gayi, ab ghante bhi doori mein ginte hain.")
join(scaled, sx, sy)
for i in scaled:
    f.set(f"p{i}", w=5.5, edge="text", thick=2)
f.text("v", 310, 10, f"{vote(scaled)}", ink="good", size=14, align="right")
f.snap(f"Ab asli milte-julte 5 padosi: {vote(scaled)}, jawab {LABEL[int(y_train[scaled].sum() >= 3)]}. Sach mein bhi yeh student {LABEL[y_test[who]]} tha.")

# The border for "pass" moves: more fails are caught, more false alarms too.
model = make_pipeline(StandardScaler(), LogisticRegression())
p = cross_val_predict(model, X_train, y_train, cv=5, method="predict_proba")[:, 1]
f = Film("seema", "Seema khiskao: pakad badhi, jhoothi chinta bhi", "Test par jaancho", 4, h=215)
ax = Axes(f, 0, 1, 0, 1, left=16, right=304, top=150, bottom=150)
f.drop("axy")
for v in (0, 0.5, 1):
    ax.tick(f"x{v}", x=v)
f.text("xl", 160, 178, "model ke hisaab se pass hone ka chance", ink="soft", size=12)
LANE = {0: 84, 1: 138}
taken = {0: [], 1: []}
for i in np.argsort(p):
    k = int(y_train[i])
    x0, level = ax.px(p[i]), 0
    while any(abs(x0 - a) < 9.5 and level == b for a, b in taken[k]):
        level += 1
    taken[k].append((x0, level))
    f.dot(f"p{i}", x0, LANE[k] - 9.5 * level, 4.5, fill=COLOR[k])
f.stage = {"z": {"kind": "box", "x": 8, "y": 24, "w": 0, "h": 126, "fill": "violetSoft", "alpha": 0.0}, **f.stage}
f.text("f", 16, 36, "sach mein fail", ink="accent", size=12, align="left")
f.text("q", 16, 108, "sach mein pass", ink="brand", size=12, align="left")
f.snap(f"Train ke {len(y_train)} students, jaanch CV se. Upar woh jo sach mein fail hue, neeche woh jo pass hue.")
SAY = {0.5: "Seema 0.5: baayein wale sabko \"fail\" bola. {a} fail pakde, par {m} fail daayein reh gaye. Un tak madad nahi pahunchegi.",
       0.7: "Seema 0.7 par khiskayi. Ab {a} pakde gaye. Par {b} pass wale bhi baayein aa gaye: jhoothi chinta.",
       0.8: "Seema 0.8: saare {a} fail pakde, aur {b} pass wale bhi. Kitni extra class de sakte ho, seema wahi tay karega."}
f.line("s", ax.px(0), 24, ax.px(0), 156, color="violet", thick=3)
f.text("st", 60, 12, "", ink="violet")
f.text("r1", 84, 202, "", ink="accent", size=14)
f.text("r2", 238, 202, "", ink="brand", size=14)
for t in (0.5, 0.7, 0.8):
    a, b = int(((p <= t) & (y_train == 0)).sum()), int(((p <= t) & (y_train == 1)).sum())
    f.set("s", x=ax.px(t), w=ax.px(t))
    f.set("z", w=ax.px(t) - 8, alpha=1)
    f.set("st", x=ax.px(t), text=f"seema {num(t)}")
    f.set("r1", text=f"fail pakde {a} / {FAILS}")
    f.set("r2", text=f"jhoothi chinta {b}")
    f.snap(SAY[t].format(a=a, b=b, m=FAILS - a))
