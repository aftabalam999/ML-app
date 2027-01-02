import numpy as np

from kit import Axes, Film, num

X = np.arange(10, 90, 10)
Y = np.array([3, 8, 16, 26, 40, 56, 75, 97])
fits = {d: np.poly1d(np.polyfit(X, Y, d)) for d in (1, 2, 3, 5, 6)}

# The line bends when x squared joins.
f = Film("line-mudi", "x ka square jodo, line mud jaati hai", "Idea: naya column banao", 2, h=226)
ax = Axes(f, 0, 90, -15, 110, "", "rukne ki doori (metre)")
f.text("xl", 310, ax.bottom + 12, "speed (km/h)", ink="soft", size=12, align="right")
for v in (0, 50, 100):
    ax.tick(f"y{v}", y=v)
for v in (10, 40):
    ax.tick(f"x{v}", x=v)
f.line("zero", *ax.at(0, 0), *ax.at(90, 0), color="edge", thick=1, dashed=True)
for i, (x, y) in enumerate(zip(X, Y)):
    f.dot(f"p{i}", *ax.at(x, y), 4)
f.snap("Gaadi ki speed aur rukne ki doori. Dots upar ki taraf mud rahe hain.")
line = fits[1]
f.curve("l", ax.path(line, x0=4, x1=85), color="good")
for i, (x, y) in enumerate(zip(X, Y)):
    f.line(f"r{i}", *ax.at(x, y), *ax.at(x, line(x)), color="miss" if y > line(x) else "violet", thick=3)
f.top(*[f"p{i}" for i in range(8)])
f.text("plus", ax.px(10) + 2, ax.py(22), "plus", ink="miss", size=12)
f.text("minus", ax.px(46), ax.py(18), "minus", ink="violet", size=12)
f.text("plus2", ax.px(80) - 24, ax.py(97), "plus", ink="miss", size=12)
f.snap("Seedhi line: kinaron par dot line se upar, beech mein sab neeche. Galti mein pattern hai, yaani shape galat hai.")
c, b, a = fits[2].coefficients
f.drop("plus", "minus", "plus2")
f.set("l", path=ax.flat(fits[2], x0=4, x1=85))
for i, x in enumerate(X):
    f.set(f"r{i}", h=ax.py(fits[2](x)))
f.text("col", 46, 30, "columns: speed, speed²", ink="good", align="left")
f.snap("Ab model ko ek naya column bhi do: speed ka square. Wahi linear regression, par line mud kar dots par baith gayi.")
f.line("v", ax.px(40), ax.py(0), *ax.at(40, fits[2](40)), color="accent", thick=4)
f.text("h", 46, 50, f"40 par: {num(a, 1)} + {num(b * 40, 1)} + {num(c * 1600, 1)} = {num(fits[2](40), 1)} m", ink="accent", align="left")
f.top("p3")
f.snap(f"40 km/h par {num(fits[2](40), 1)} metre, asli 26 tha. Isme se {num(c * 1600, 1)} metre sirf square wale hisse ne diye.")

# Outside the data.
f = Film("data-ke-bahar", "Degree badhao, phir data ke bahar dekho", "Degree kaise chunein", 4, h=236)
ax = Axes(f, 0, 125, -20, 300, "", "doori (metre)", right=314, top=28)
f.text("xl", 314, ax.bottom + 12, "speed", ink="soft", size=12, align="right")
for v in (0, 100, 200, 300):
    ax.tick(f"y{v}", y=v)
for v in (80,):
    ax.tick(f"x{v}", x=v)
f.box("out", ax.px(80), ax.top, ax.px(125) - ax.px(80), ax.bottom - ax.top, fill="page")
f.text("ot", ax.px(102), ax.bottom - 12, "data yahan nahi", ink="soft", size=12)
f.top("axx")
for i, (x, y) in enumerate(zip(X, Y)):
    f.dot(f"p{i}", *ax.at(x, y), 4.5)


def upto(fn):
    """Where the curve leaves the graph, or 120."""
    return next((v for v in np.arange(81, 120, 0.1) if fn(v) > 300), 120)


f.curve("l", ax.path(fits[1], x1=120), color="good")
f.dot("e", *ax.at(120, fits[1](120)), 6, fill="accent")
f.text("d", 42, 34, "degree 1", size=15, align="left")
f.text("g", 42, 54, f"120 par {num(fits[1](120), 0)} m", ink="accent", align="left")
f.top(*[f"p{i}" for i in range(8)])
f.snap("Data 80 km/h tak hai. Degree 1 dots ke beech se seedhi nikal jaati hai, mod pakad hi nahi paati.")
says = {2: "Degree 2: dots par theek baithi aur bahar bhi usi raaste par aage badhi. 120 par {} metre.",
        5: "Degree 5: dots par toh waisi hi dikhti hai, par 80 ke baad curve upar bhaagne laga. 120 par {} metre.",
        6: "Degree 6: train score sabse upar, par 120 par {} metre, yaani aadha kilometre! Curve graph se bahar nikal gaya."}
for d, say in says.items():
    end = upto(fits[d])
    f.set("l", path=ax.flat(fits[d], x1=end), edge="miss" if d == 6 else "good")
    f.set("e", x=ax.px(end), y=ax.py(min(300, fits[d](end))), fill="miss" if d == 6 else "accent")
    f.set("d", text=f"degree {d}")
    f.set("g", text=f"120 par {num(fits[d](120), 0)} m", ink="miss" if d == 6 else "accent")
    if d == 6:  # it goes on above the stage
        f.drop("e")
        f.arrow("up", *ax.at(end - 0.4, fits[6](end - 0.4)), *ax.at(end + 0.6, fits[6](end + 0.6)), color="miss", thick=3)
    f.snap(say.format(num(fits[d](120), 0)))
