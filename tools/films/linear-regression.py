import numpy as np

from kit import Axes, Film, num

SIZE = [500, 700, 850, 1000, 1150, 1300, 1500, 1700, 1900, 2100]
PRICE = [22, 27, 36, 38, 47, 49, 60, 64, 75, 80]
slope, base = np.polyfit(SIZE, PRICE, 1)
ASHA = 1400


def houses(f):
    ax = Axes(f, 300, 2300, 0, 100, "size (sq ft)", "keemat (lakh)")
    for v in (0, 25, 50, 75):
        ax.tick(f"y{v}", y=v)
    for v in (500, 1000):
        ax.tick(f"x{v}", x=v)
    return ax


# A new house is read off the line.
f = Film("line-padhna", "Line se naye ghar ki keemat padhna", "Yeh kis kaam ka hai", 2, h=220)
ax = houses(f)
for i, (x, y) in enumerate(zip(SIZE, PRICE)):
    f.dot(f"p{i}", *ax.at(x, y), 5)
f.snap("10 bike hue ghar. Har dot ek ghar hai: daayein jaao toh size badhta hai, upar jaao toh keemat.")
f.line("v", ax.px(ASHA), ax.bottom, ax.px(ASHA), ax.top + 6, color="accent", dashed=True)
f.text("a", ax.px(ASHA), ax.top - 4, "1400: Asha ka ghar", ink="accent", size=12)
f.snap("Asha ka ghar 1400 sq ft ka hai. Is jagah koi dot hai hi nahi, toh keemat kahan se aaye?")
f.line("l", *ax.at(300, slope * 300 + base), *ax.at(2300, slope * 2300 + base), color="good", thick=3.5)
f.snap("Model dots ke beech se ek seedhi line nikalta hai. Ab har size ke liye ek keemat hai, khaali jagah par bhi.")
guess = slope * ASHA + base
f.set("v", h=ax.py(guess))
f.arrow("h", *ax.at(ASHA, guess), ax.left + 4, ax.py(guess), color="accent")
f.dot("n", *ax.at(ASHA, guess), 7, fill="accent")
f.box("g", ax.left + 8, ax.py(guess) - 26, 74, 21, f"{num(guess, 1)} lakh", fill="accent", ink="white")
f.snap(f"1400 se upar line tak jaao, phir baayein mudo. Andaza mila: {num(guess, 1)} lakh.")
more = slope * 1500 + base
f.line("v2", ax.px(1500), ax.bottom, *ax.at(1500, more), color="violet", dashed=True)
f.dot("n2", *ax.at(1500, more), 7, fill="violet")
f.set("a", text="1400 se 1500", ink="violet")
f.text("d", ax.px(1500) + 12, ax.py(more) + 18, f"+{num(slope * 100, 1)} lakh", ink="violet", align="left")
f.snap(f"100 sq ft aur badhao toh andaza {num(slope * 100, 1)} lakh badhta hai. Line ki yahi chadhai slope hai.")

# The worked example: three lines, their squares.
f = Film("square-chhote", "Kaunsi line jeeti? Square dekho", "Haath se ek line nikalo", 4, h=230)
X, Y = [1, 2, 3], [40, 50, 66]
ax = Axes(f, 0.5, 3.7, 32, 74, "ghante", "marks")
for v in (40, 50, 60, 70):
    ax.tick(f"y{v}", y=v)
for v in X:
    ax.tick(f"x{v}", x=v)
unit = (ax.bottom - ax.top) / 42


def fit(w, b, first=False):
    for i, (x, y) in enumerate(zip(X, Y)):
        side = abs(y - w * x - b) * unit
        px, py = ax.px(x), min(ax.py(y), ax.py(w * x + b))
        at = [(px, py), (px + side, py), (px + side, py + side), (px, py + side), (px, py)]  # a curve: its corners stay sharp when it is small
        f.curve(f"s{i}", at, "miss", 1.5, "missSoft") if first else f.set(f"s{i}", path=[c for p in at for c in p])
    end = [*ax.at(0.5, w * 0.5 + b), *ax.at(3.7, w * 3.7 + b)]
    f.line("l", *end, color="good", thick=3.5) if first else f.set("l", x=end[0], y=end[1], w=end[2], h=end[3])
    mse = sum((y - w * x - b) ** 2 for x, y in zip(X, Y)) / 3
    f.text("e", 306, 12, f"MSE {num(mse, 1)}", ink="miss", size=14, align="right") if first else f.set("e", text=f"MSE {num(mse, 1)}")
    return num(mse, 1)


for i, (x, y) in enumerate(zip(X, Y)):
    f.dot(f"p{i}", *ax.at(x, y), 5)
f.snap("3 students: 1, 2 aur 3 ghante padhai, marks 40, 50 aur 66. Inke beech se kaunsi line sabse achhi hai?")
m = fit(0, 52, True)
f.top("s0", "s1", "s2")
f.snap(f"Pehle ek sapaat line: sabke liye 52. Dot se line tak ki galti ka square banao. Square bade hain, MSE {m}.")
m = fit(10, 30)
f.snap(f"Andaze wali line: 10 x ghante + 30. Do dots ko chhoo rahi hai, par teesre par galti 6 hai. MSE {m}.")
m = fit(13, 26)
f.snap(f"Formula wali line: 13 x ghante + 26. Kisi dot ko nahi chhooti, phir bhi teeno square chhote hain. MSE sirf {m}.")

# One wrong entry tilts the line.
f = Film("galat-entry", "Ek galat entry line ko jhuka deti hai", "Kab chalega, kab nahi", 2, h=220)
ax = houses(f)
f.line("old", *ax.at(300, slope * 300 + base), *ax.at(2300, slope * 2300 + base), color="edge", dashed=True)
f.line("l", *ax.at(300, slope * 300 + base), *ax.at(2300, slope * 2300 + base), color="good", thick=3.5)
for i, (x, y) in enumerate(zip(SIZE, PRICE)):
    f.dot(f"p{i}", *ax.at(x, y), 5)
f.dot("n", *ax.at(ASHA, guess), 7, fill="accent")
f.text("a", ax.px(ASHA) + 10, ax.py(guess) + 16, f"Asha: {num(guess, 1)}", ink="accent", align="left")
f.snap(f"Sahi data. Line dots ke beech se ja rahi hai aur Asha ke ghar ka andaza {num(guess, 1)} lakh hai.")
f.set("p9", y=ax.py(8), fill="miss", w=7)
f.line("gap", *ax.at(2100, 8), *ax.at(2100, slope * 2100 + base), color="miss", thick=2, dashed=True)
f.text("o", ax.px(2100) - 12, ax.py(8), "80 ki jagah 8", ink="miss", size=12, align="right")
f.snap("Kisi ne aakhri ghar ki keemat 80 ki jagah 8 likh di. Line ab is dot se bahut door hai, yaani galti ka square bahut bada.")
s2, b2 = np.polyfit(SIZE, PRICE[:-1] + [8], 1)
f.set("l", y=ax.py(s2 * 300 + b2), h=ax.py(s2 * 2300 + b2))
g2 = s2 * ASHA + b2
f.set("gap", h=ax.py(s2 * 2100 + b2))
f.set("n", y=ax.py(g2))
f.set("a", text=f"Asha: {num(g2, 1)}", y=ax.py(g2) + 17)
f.snap(f"Us bade square ko ghatane ke liye line neeche jhuk gayi. Asha ka andaza {num(g2, 1)} lakh reh gaya. Isliye pehle data dekho.")
