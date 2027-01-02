import numpy as np
from sklearn.dummy import DummyRegressor
from sklearn.ensemble import RandomForestRegressor
from sklearn.linear_model import LinearRegression
from sklearn.model_selection import cross_val_score, train_test_split
from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import StandardScaler

from kit import Axes, Film, num

# The same houses as in the code of the lesson.
rng = np.random.default_rng(11)
size = rng.uniform(500, 2500, size=80)
rooms = np.round(size / 500 + rng.uniform(0, 1.5, size=80))
age = rng.uniform(0, 30, size=80)
y = 0.035 * size + 4 * rooms - 0.5 * age + rng.normal(scale=4, size=80)
X = np.column_stack([size, rooms, age])
index = np.arange(80)
X_train, X_test, y_train, y_test, i_train, i_test = train_test_split(X, y, index, test_size=0.25, random_state=0)
MODELS = {"Average": DummyRegressor(), "Linear": make_pipeline(StandardScaler(), LinearRegression()), "Forest": RandomForestRegressor(n_estimators=30, random_state=0)}
train, folds, test = {}, {}, {}
for name, m in MODELS.items():
    folds[name] = -cross_val_score(m, X_train, y_train, cv=5, scoring="neg_mean_absolute_error")
    m.fit(X_train, y_train)
    train[name] = np.abs(m.predict(X_train) - y_train).mean()
    test[name] = np.abs(m.predict(X_test) - y_test).mean()

# 80 houses: 20 locked away, the other 60 take turns.
f = Film("bantwara", "80 ghar ka bantwara aur 5 baari", "Baanto, aur ek aalsi andaza rakho", 2, h=205)
for i in range(80):
    f.dot(f"h{i}", 34 + 13.2 * (i % 20), 60 + 16 * (i // 20), 5, fill="brand")
f.snap("80 ghar, sabki keemat pata hai. Agar sab train mein daal diye toh imtihaan kis par loge?")
cell = lambda n: (20 + 11.5 * (n % 12), 38 + 24 * (n // 12))  # the five folds are the five rows
for n, i in enumerate(i_train):
    a, b = cell(n)
    f.set(f"h{i}", x=a, y=b)
for n, i in enumerate(i_test):
    f.set(f"h{i}", x=236 + 16 * (n % 5), y=62 + 16 * (n // 5), fill="soft")
f.box("lock", 222, 42, 92, 88, "", edge="soft", fill="none")
f.text("lt", 268, 144, "test: 20, band", ink="soft", size=12)
f.text("tt", 84, 14, "train: 60", ink="brand")
f.snap("20 ghar mila-jula kar alag rakh diye. Yeh test hai, aakhri din tak band. Baaki 60 par saara kaam hoga.")
SAY = {0: "60 ke 5 hisse karo. Pehli baari: upar wala hissa imtihaan ({v} lakh ki galti), baaki 4 se model ne seekha.", 1: "Doosri baari: ab doosra hissa imtihaan. Model phir se naya seekha. Galti {v} lakh.",
       4: "Aise paanchon hisse ek-ek baar imtihaan bane. Har ghar par andaza tab hua jab model ne usko dekha nahi tha."}
for k in range(5):
    for n, i in enumerate(i_train):
        f.set(f"h{i}", fill="accent" if n // 12 == k else "brand")
    f.text(f"v{k}", 158, 38 + 24 * k, num(folds["Linear"][k]), ink="accent", align="left")
    if k in SAY:
        f.snap(SAY[k].format(v=num(folds["Linear"][k])))
for i in i_train:
    f.set(f"h{i}", fill="brand")
f.text("avg", 96, 164, f"CV average {num(folds['Linear'].mean())} lakh", ink="accent", size=14)
f.snap(f"Paanchon galtiyon ka average {num(folds['Linear'].mean())} lakh. Isi number se models ka muqabla hoga, test se nahi.")
for i in i_test:
    f.set(f"h{i}", fill="good")
f.set("lock", edge="good")
f.set("lt", text="test: khula", ink="good")
f.text("te", 268, 166, f"{num(test['Linear'])} lakh", ink="good", size=15)
f.snap(f"Sabse aakhir mein test ek hi baar khola: {num(test['Linear'])} lakh. CV ke paas hi aaya, toh bharosa badha.")

# Train error alone picks the wrong model.
f = Film("kaun-jeeta", "Train score par bharosa kiya toh?", "Pipeline aur muqabla", 2, h=200)
BOTTOM, HIGH = 168, 24
NAMES = ["Linear", "Forest"]
up = lambda v: BOTTOM - HIGH * v
f.line("g", 14, BOTTOM, 306, BOTTOM, color="edge")
f.line("five", 14, up(5), 306, up(5), color="soft", dashed=True)
f.text("fivet", 306, up(5) - 10, "dost ki had: 5 lakh", ink="soft", size=12, align="right")
f.text("yl", 14, 12, "average galti (lakh)", ink="soft", size=12, align="left")
for k, n in enumerate(NAMES):
    f.text(f"n{k}", 88 + 144 * k, BOTTOM + 20, n, size=14)


def bar(id, k, side, v, color):
    x = 88 + 144 * k + (-52 if side == 0 else 4)
    f.box(id, x, up(v), 48, BOTTOM - up(v), f"{v:.1f}", fill=color, ink="white", size=14)


for k, n in enumerate(NAMES):
    bar(f"t{k}", k, 0, train[n], "brand")
f.box("kt", 156, 6, 14, 12, "", fill="brand")
f.text("ktt", 175, 12, "train", ink="brand", size=12, align="left")
f.snap(f"Jo ghar model ne dekhe the unpar naapo. Forest ki galti sirf {num(train['Forest'], 1)}, linear ki {train['Linear']:.1f}. Forest jeet gaya?")
f.box("kc", 212, 6, 14, 12, "", fill="accent")
f.text("kct", 231, 12, "CV: anjaane", ink="accent", size=12, align="left")
bar("c0", 0, 1, folds["Linear"].mean(), "accent")
f.snap(f"Ab CV, yaani anjaane ghar. Linear {train['Linear']:.1f} se {num(folds['Linear'].mean(), 1)}: lagbhag wahi. Usne rata nahi.")
bar("c1", 1, 1, folds["Forest"].mean(), "accent")
f.snap(f"Forest {num(train['Forest'], 1)} se seedha {num(folds['Forest'].mean(), 1)} par uchhal gaya. Dekhe hue ghar usne kaafi had tak rat liye the.")
f.set("c0", fill="good")
f.set(["t0", "t1"], alpha=0.3)
f.set("n0", ink="good", text="Linear chuna")
f.snap("Chunaav CV wali bar se karo, train wali se nahi. Chhoti bar linear ki hai, toh linear chuna.")

# Guess against truth for the 20 test houses.
guess = MODELS["Linear"].predict(X_test)
err = np.abs(guess - y_test)
worst = int(err.argmax())
f = Film("badi-galti", "Average ke peeche chhupi ek badi galti", "Tune karo aur jaancho", 2, h=222)
TOP = 110
ax = Axes(f, 0, TOP, 0, TOP, "", "andaza (lakh)", left=34, right=306, top=24, bottom=188)
f.text("xl", 306, 212, "asli keemat (lakh)", ink="soft", size=12, align="right")
for v in (50, 100):
    ax.tick(f"x{v}", x=v)
    ax.tick(f"y{v}", y=v)
f.line("d", *ax.at(0, 0), *ax.at(TOP, TOP), color="good", thick=2.5)
for i, a in enumerate(y_test):
    f.line(f"e{i}", *ax.at(a, a), *ax.at(a, a), color="miss", thick=2)
for i, a in enumerate(y_test):
    f.dot(f"p{i}", *ax.at(a, a), 4.5)
f.text("s", 170, 160, "hari line: andaza = asli", ink="good", size=12, align="left")
f.snap("20 test ghar. Agar model bilkul sahi hota toh har dot hari line par baithta, aise.")
for i, g in enumerate(guess):
    f.set([f"p{i}", f"e{i}"], y=ax.py(g))
f.snap("Model ke asli andaze yeh hain. Sab line ke paas hain. Par door se chhoti-badi galti theek se dikhti nahi.")
f.drop("axy", "axyl", "y*")
ax2 = Axes(f, 0, TOP, -18, 10, "", "galti (lakh)", left=34, right=306, top=24, bottom=188, id="b")
f.drop("bx")
for v in (5, 0, -5, -15):
    ax2.tick(f"y{v}", y=v)
f.box("band", ax2.px(0), ax2.py(5), ax2.px(TOP) - ax2.px(0), ax2.py(-5) - ax2.py(5), "", fill="goodSoft")
f.stage = {"band": f.stage.pop("band"), **f.stage}
f.set("d", y=ax2.py(0), h=ax2.py(0))
for i, (a, g) in enumerate(zip(y_test, guess)):
    f.set(f"p{i}", y=ax2.py(g - a))
    f.set(f"e{i}", y=ax2.py(g - a), h=ax2.py(0))
f.set("s", x=306, y=34, align="right", text="hari patti: 5 lakh tak ki galti")
f.snap(f"Line ko lita do aur paas se dekho. Laal lakeer galti hai. {(err <= 5).sum()} ghar 5 lakh ki patti mein hain, average galti {num(err.mean())}.")
f.set(f"p{worst}", fill="miss", w=8)
f.set(f"e{worst}", thick=4)
f.top(f"p{worst}")
f.text("w", ax2.px(y_test[worst]) + 18, ax2.py(-13.5), f"{X_test[worst][0]:.0f} sq ft, {X_test[worst][2]:.0f} saal purana\nasli {num(y_test[worst], 1)}, andaza {num(guess[worst], 1)}", ink="miss", size=12, align="left")
f.snap(f"Par is chhote purane ghar par model {err[worst]:.0f} lakh chook gaya! Average yeh nahi dikhata. Report mein yeh bhi likho.")
