import numpy as np
from sklearn.linear_model import LinearRegression
from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import PolynomialFeatures

from kit import Axes, Film, num


def data(n, seed=3):
    """The lesson's data: every second row is for the test."""
    rng = np.random.default_rng(seed)
    x = np.sort(rng.uniform(0, 4, size=2 * n))
    y = x ** 2 + rng.normal(size=2 * n)
    return x[::2], y[::2], x[1::2], y[1::2]


def fit(d, x, y):
    m = make_pipeline(PolynomialFeatures(d), LinearRegression()).fit(x[:, None], y)
    return lambda v: m.predict(np.atleast_1d(v).astype(float)[:, None])


def graph(f):
    ax = Axes(f, -0.2, 4, -6, 20, "x", "y", top=26)
    for v in (0, 10, 20):
        ax.tick(f"y{v}", y=v)
    return ax


def draw(f, ax, fn, color):
    """The curve, without the parts above or below the graph: "l" up to where it leaves, "l2" where it comes back."""
    vs = np.linspace(0, 3.95, 8000)
    inside = (fn(vs) >= ax.y0) & (fn(vs) <= ax.y1)
    runs = np.split(vs, np.flatnonzero(np.diff(inside.astype(int))) + 1)
    runs = [r for r in runs if ax.y0 <= fn(r[0])[0] <= ax.y1 and len(r) > 1][:2]
    for id, r in zip(("l", "l2"), runs):
        p = ax.path(lambda v: float(fn(v)[0]), n=160, x0=r[0], x1=r[-1])
        f.set(id, path=[c for q in p for c in q], edge=color) if id in f.stage else f.curve(id, p, color=color)
    if len(runs) < 2 and "l2" in f.stage:
        f.drop("l2")


x, y, xt, yt = data(12)
f = Film("teen-model", "Aalsi, samajhdaar aur rattu model", "Numbers mein pehchano", 3, h=230)
ax = graph(f)
models = {d: fit(d, x, y) for d in (1, 2, 9)}
err = {d: (((y - m(x)) ** 2).mean(), ((yt - m(xt)) ** 2).mean()) for d, m in models.items()}
for i in range(12):
    f.dot(f"p{i}", *ax.at(x[i], y[i]), 5)
f.snap("12 train dots. Asli rule mudta hua hai, upar se thoda shor mila hai. Ab teen model isko seekhenge.")
draw(f, ax, models[1], "good")
f.top(*[f"p{i}" for i in range(12)])
f.text("d", 44, 24, "degree 1", size=15, align="left")
f.text("a", 44, 44, f"train galti {num(err[1][0])}", ink="brand", align="left")
f.snap(f"Degree 1, aalsi: seedhi line mud hi nahi sakti. Train par bhi galti {num(err[1][0])}. Yeh underfitting hai.")
for d, say in [(2, "Degree 2: line ek baar mudi aur pattern pakad liya. Chhote-mote shor ko chhod diya."),
               (9, "Degree 9: curve lagbhag har dot tak kheench gaya. Train galti sirf {}. Sabse achha? Ruko, curve graph se bahar tak jhool raha hai.")]:
    draw(f, ax, models[d], "good" if d == 2 else "miss")
    f.set("d", text=f"degree {d}")
    f.set("a", text=f"train galti {num(err[d][0])}")
    f.snap(say.format(num(err[d][0])))
for i in range(12):
    f.dot(f"t{i}", *ax.at(xt[i], yt[i]), 5, fill="white", edge="accent")
far = int(np.argmax(abs(yt - models[9](xt))))
guess = models[9](xt)[far]
f.arrow("far", *ax.at(xt[far], yt[far]), ax.px(xt[far]), ax.bottom + 2, color="accent")
f.top(f"t{far}")
f.text("b", 44, 62, f"test galti {num(err[9][1], 0)}", ink="accent", align="left")
f.snap(f"Naye test dots aaye (khaali gol). Ek ka asli y {num(yt[far], 0)} hai, curve ne {num(guess, 0)} bola! Test galti {num(err[9][1], 0)}.")
f.drop("far")
draw(f, ax, models[2], "good")
f.set("d", text="degree 2")
f.set("a", text=f"train galti {num(err[2][0])}")
f.set("b", text=f"test galti {num(err[2][1])}")
f.snap(f"Wahi test dots, degree 2: train {num(err[2][0])}, test {num(err[2][1])}. Dono chhote aur paas-paas. Yahi model lo.")

# Bias and variance: twelve new data sets, seed 0 to 11, as in the text's measurement.
f = Film("bias-variance", "12 baar naya data, har baar naya andaza", "Bias aur variance", 3, h=236)
LEFT, RIGHT, LOW, HIGH = 76, 310, 1.9, 12.4
px = lambda v: LEFT + (v - LOW) / (HIGH - LOW) * (RIGHT - LEFT)
guesses = {d: [] for d in (1, 2, 9)}
for seed in range(12):
    rng = np.random.default_rng(seed)
    a = rng.uniform(0, 4, 12)
    b = a ** 2 + rng.normal(size=12)
    for d in guesses:
        guesses[d].append(float(fit(d, a, b)(2)[0]))
f.line("true", px(4), 24, px(4), 206, color="good", thick=2.5)
f.text("tt", px(4), 14, "sach 4", ink="good")
for k, d in enumerate(guesses):
    yy = 58 + 62 * k
    f.line(f"r{d}", LEFT, yy, RIGHT, yy, color="edge", thick=1.5)
    f.text(f"n{d}", 8, yy, f"degree {d}", align="left")
for v in (4, 6, 8, 10):
    f.text(f"x{v}", px(v), 220, v, ink="soft", size=11)
f.text("xl", RIGHT, 220, "andaza", ink="soft", size=12, align="right")
f.snap("x = 2 par sach 4 hai. Har degree ko 12 baar naya data denge aur har baar ka andaza dot bana denge.")
for k, (d, color, say) in enumerate([(1, "brand", "Degree 1: saare dots paas-paas, par sach se daayein. Ek hi taraf ki galti. Yeh bias hai."),
                                     (2, "brand", "Degree 2: dots sach ke aas-paas hi hain. Bias bhi kam, variance bhi kam."),
                                     (9, "miss", "")]):
    placed = []
    for i, g in enumerate(guesses[d]):
        lift = next(q for q in (0, -9, 9, -18, 18, -27, 27) if all(abs(px(g) - a) > 8 or abs(q - b) > 8 for a, b in placed))
        placed.append((px(g), lift))
        f.dot(f"d{d}_{i}", px(g), 58 + 62 * k + lift, 4, fill=color)
    f.snap(say or f"Degree 9: kabhi {num(min(guesses[9]), 1)}, kabhi {num(max(guesses[9]), 1)}. Data zara badla aur andaza door tak bikhar gaya. Yeh variance hai.")

# More rows calm the same curve.
f = Film("zyada-rows", "Degree 9 wahi, bas rows badhao", "Overfitting ka ilaaj", 1, h=220)
ax = graph(f)
for n, say in [(12, "Degree 9, sirf 12 rows. Dots ke beech khaali jagah hai, curve wahan jhoolta hai. Test galti {}."),
               (30, "30 rows. Jahan dot aa gaye wahan curve ko jhoolne ki jagah nahi mili. Test galti {}."),
               (100, "100 rows. Wahi degree 9, par curve ab lagbhag asli pattern par hai. Test galti {}, jitni shor ki apni hai.")]:
    a, b, at, bt = data(n)
    m = fit(9, a, b)
    e = num(((bt - m(at)) ** 2).mean(), 0 if n == 12 else 2)
    if n == 12:
        f.text("n", 44, 24, "", size=15, align="left")
        f.text("e", 44, 44, "", ink="accent", align="left")
    draw(f, ax, m, "miss" if n == 12 else "good")
    f.drop("p*") if n > 12 else None
    for i in range(n):
        f.dot(f"p{i}", *ax.at(a[i], max(-6, min(20, b[i]))), 5 if n == 12 else 4 if n == 30 else 2.5)
    f.top("l")
    f.set("n", text=f"{n} rows")
    f.set("e", text=f"test galti {e}")
    f.snap(say.format(e))
