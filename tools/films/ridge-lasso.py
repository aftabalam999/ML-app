import numpy as np
from sklearn.linear_model import Lasso, LinearRegression, Ridge

from kit import Axes, Film, num

# One coefficient, dots (1,1), (2,2), (3,3): worked out with scikit-learn.
x, y = np.array([[1], [2], [3]]), np.array([1, 2, 3])
ridge = lambda a: float(Ridge(alpha=a, fit_intercept=False).fit(x, y).coef_[0]) if a else 1.0
lasso = lambda a: float(Lasso(alpha=a, fit_intercept=False).fit(x, y).coef_[0]) if a else 1.0

f = Film("zero-tak", "Saza badhao: ridge ruk jaata hai, lasso 0 tak jaata hai", "Haath se dekho", 2, h=220)
ax = Axes(f, -0.6, 14.6, -0.08, 1.1, "", "w")
f.text("xl", 215, ax.bottom + 12, "alpha, yaani saza", ink="soft", size=12)
for v in (0, 0.5, 1):
    ax.tick(f"y{v}", y=v)
f.curve("rc", ax.path(ridge, n=70, x0=0, x1=0.01), color="brand")
f.curve("lc", ax.path(lasso, n=70, x0=0, x1=0.01), color="accent")
f.dot("l", *ax.at(0, 1), 10, fill="accent")
f.dot("r", *ax.at(0, 1), 6)
f.text("rt", 306, 14, "ridge w = 1", ink="brand", align="right", size=14)
f.text("lt", 306, 34, "lasso w = 1", ink="accent", align="right", size=14)
f.snap("Saza 0 hai, toh dono mein w = 1. Ab alpha badhate hain aur dekhte hain w ka kya hota hai.")
for a, say in [(1, "Alpha 1. Dono thode neeche aaye: ridge {r}, lasso {l}."),
               (4, "Alpha 4. Lasso har kadam par barabar ghat raha hai. Ridge ki chaal dheemi pad rahi hai."),
               (5, "Alpha 5. Lasso seedha 0 par. Matlab yeh feature model se bahar. Ridge abhi {r} par hai."),
               (14, "Alpha 14. Ridge aadha ho gaya, par 0 nahi hua. Aur badhao toh bhi bas 0 ke paas jaayega.")]:
    f.set("rc", path=ax.flat(ridge, n=70, x0=0, x1=a))
    f.set("lc", path=ax.flat(lasso, n=70, x0=0, x1=a))
    for id, fn, name in (("r", ridge, "ridge"), ("l", lasso, "lasso")):
        f.set(id, x=ax.px(a), y=ax.py(fn(a)), w=7)
        f.set(id + "t", text=f"{name} w = {num(fn(a), 3)}")
    ax.tick(f"a{a}", x=a)
    f.snap(say.format(r=num(ridge(a), 2), l=num(lasso(a), 2)))

# The lesson's six features.
rng = np.random.default_rng(1)
X = rng.normal(size=(12, 6))
Y = 5 * X[:, 0] + rng.normal(size=12)
Xn = rng.normal(size=(1000, 6))
Yn = 5 * Xn[:, 0] + rng.normal(size=1000)
f = Film("chhe-wazan", "6 features ke wazan par lagaam", "Chaaron ko saath dekho", 2, h=220)
MID, UNIT = 138, 20
f.line("zero", 14, MID, 306, MID, color="edge")
f.text("name", 306, 16, "", size=15, align="right")
f.text("mse", 306, 36, "", ink="miss", align="right")


def show(model, name, first=False):
    model.fit(X, Y)
    for i, w in enumerate(model.coef_):
        zero = w == 0
        at = dict(x=22 + 48 * i, y=MID - max(0, w) * UNIT, w=34, h=abs(w) * UNIT, fill="good" if i == 0 else "miss")
        label = dict(x=39 + 48 * i, y=(MID - w * UNIT - 9) if w >= 0 else MID - 9, text=num(w, 2), ink="soft" if zero else "text")
        if first:
            f.put(f"b{i}", "box", **at)
            f.text(f"v{i}", size=12, **label)
            f.text(f"n{i}", 39 + 48 * i, 172, f"f{i + 1}", ink="good" if i == 0 else "soft")
        else:
            f.set(f"b{i}", **at)
            f.set(f"v{i}", **label)
    new = ((Yn - model.predict(Xn)) ** 2).mean()
    f.set("name", text=name)
    f.set("mse", text=f"naye data par galti {num(new, 2)}")
    return num(new, 2)


show(LinearRegression(), "aam model", True)
f.text("k", 39, 192, "kaam ka", ink="good", size=12)
f.text("s", 184, 192, "paanchon shor", ink="miss", size=12)
m = show(LinearRegression(), "aam model")
f.snap(f"Sach mein sirf f1 kaam ka hai, asli wazan 5. Par aam model ne shor ko bhi wazan de diya. Naye data par galti {m}.")
m = show(Ridge(1), "ridge, alpha 1")
f.snap(f"Ridge: zyadatar wazan dab gaye, par poora 0 koi nahi hua. Naye data par galti {m}, thodi behtar.")
m = show(Lasso(0.5), "lasso, alpha 0.5")
f.snap(f"Lasso: shor wale paanchon features seedhe 0. Sirf f1 bacha. Galti {m}, yahan sabse kam.")
m = show(Lasso(5), "lasso, alpha 5")
f.snap(f"Saza bahut badha di toh f1 bhi dab gaya. Ab model kuch seekh hi nahi paata: galti {m}. Yeh underfitting hai.")
