import numpy as np

from kit import Axes, Film, num

X, Y = [1, 2, 3, 4, 5, 6], [32, 41, 48, 62, 69, 81]
w, b = np.polyfit(X, Y, 1)
guess = lambda x: w * x + b

# What goes in, what comes out: the same three boxes change places.
f = Film("adla-badli", "Rule andar jaata hai ya bahar aata hai?", "Normal program aur ML: kya andar, kya bahar", 1, h=170)
f.box("m", 118, 62, 76, 62, "computer", fill="edge", size=13)
f.arrow("i1", 92, 52, 116, 76)
f.arrow("i2", 92, 134, 116, 110)
f.arrow("o", 196, 93, 220, 93)
f.box("rule", 6, 26, 86, 50, "RULE\nkm x 2", fill="violetSoft", ink="violet")
f.box("data", 6, 110, 86, 50, "DATA\n5 km", fill="brandSoft", ink="brandDeep")
f.text("t", 160, 10, "Normal program", size=14)
f.snap("Bus ka kiraya. Rule tumne likha, 2 rupaye har km (namoona), aur data diya 5 km.")
f.box("ans", 224, 68, 90, 50, f"JAWAB\n{5 * 2} rupaye", fill="goodSoft", ink="good")
f.snap("Computer ne rule lagaya aur jawab bahar aaya. Sochna tumne kiya, hisaab usne.")
f.set("t", text="Machine learning")
f.set("rule", x=224, y=68, w=90, text="RULE\n???")
f.set("ans", x=6, y=110, w=86, text=f"JAWAB\n{Y[3]} marks")
f.set("data", y=26, text=f"DATA\n{X[3]} ghante")
f.snap("Ab jagah badlo. Data aur sahi jawab andar: 4 ghante padha, 62 marks aaye. Aise 6 examples hain. Rule kisi ko nahi pata.")
f.set("rule", text=f"RULE\nx {num(w, 1)}, + {num(b, 1)}", size=12, edge="violet")
f.snap(f"Is baar rule bahar aaya: marks = {num(w, 1)} x ghante + {num(b, 1)}. Isi seekhe hue rule ka naam model hai.")
f.set("t", text="Uske baad: andaza")
f.set("rule", x=6, y=26, w=86, edge="none", text=f"MODEL\nx {num(w, 1)}\n+ {num(b, 1)}", size=12)
f.set("data", y=110, text="NAYA DATA\n8 ghante", size=12)
f.drop("ans")
f.box("out", 224, 68, 90, 50, f"ANDAZA\n{num(guess(8), 1)} marks", fill="goodSoft", ink="good")
f.snap(f"Ab model ko rule ki jagah rakho aur naya data do. 8 ghante ka andaza: {num(guess(8), 1)} marks.")

# The six students: a wrong line, the learnt line, a guess inside and a guess far outside.
f = Film("line-seekhi", "6 students se line kaise nikli", "Ek model ko seekhte hue dekho", 2, h=212)
ax = Axes(f, 0, 9, 0, 110, "ghante", "marks", bottom=178)
f.set("axxl", y=204)
for v in (0, 50, 100):
    ax.tick(f"y{v}", y=v)
for v in (2, 4, 6, 8):
    ax.tick(f"x{v}", x=v)
for i, (x, y) in enumerate(zip(X, Y)):
    f.dot(f"p{i}", *ax.at(x, y), 5.5)
f.snap("Har dot ek student hai: kitne ghante padha aur kitne marks aaye. Dots ek seedh mein upar jaa rahe hain.")
mid = sum(Y) / 6


def misses(fn):
    return sum(abs(fn(x) - y) for x, y in zip(X, Y)) / 6


for i, (x, y) in enumerate(zip(X, Y)):
    f.line(f"m{i}", *ax.at(x, y), *ax.at(x, mid), color="miss", thick=2)
f.line("l", *ax.at(0, mid), *ax.at(9, mid), color="good", thick=3.5)
for i in range(6):
    f.top(f"p{i}")
f.text("e", 308, 12, f"average galti {num(misses(lambda x: mid), 1)}", ink="miss", align="right")
f.snap(f"Ek kachchi line: sabko {num(mid, 1)} bol do. Laal lakeer batati hai ki har student par kitni galti hui.")
f.set("l", y=ax.py(guess(0)), h=ax.py(guess(9)))
for i, x in enumerate(X):
    f.set(f"m{i}", h=ax.py(guess(x)))
f.set("e", text=f"average galti {num(misses(guess), 1)}")
f.snap(f"`fit` ne line ghuma kar dots ke beech rakh di: {num(w, 1)} x ghante + {num(b, 1)}. Laal lakeerein lagbhag gayab!")
f.drop("e")
f.line("u", *ax.at(8, 0), *ax.at(8, guess(8)), color="accent", dashed=True)
f.dot("n", *ax.at(8, guess(8)), 7, fill="accent")
f.text("nt", ax.px(8) - 14, ax.py(guess(8)) - 8, num(guess(8), 1), ink="accent", align="right", size=14)
f.snap(f"`predict`: 8 ghante se seedha upar jaao, line par {num(guess(8), 1)} mila. Is student ko model ne kabhi dekha nahi tha.")
f.drop("u", "ax*", "y*", "x*")
ax = Axes(f, 0, 22, 0, 240, "ghante", "marks", bottom=178)
f.set("axxl", y=204)
for v in (0, 100, 200):
    ax.tick(f"y{v}", y=v)
for v in (6, 20):
    ax.tick(f"x{v}", x=v)
for i, (x, y) in enumerate(zip(X, Y)):
    f.set(f"p{i}", x=ax.px(x), y=ax.py(y), w=4)
    f.set(f"m{i}", x=ax.px(x), y=ax.py(y), w=ax.px(x), h=ax.py(guess(x)))
f.set("l", x=ax.px(0), y=ax.py(guess(0)), w=ax.px(22), h=ax.py(guess(22)))
f.line("top", *ax.at(0, 100), *ax.at(22, 100), color="soft", dashed=True)
f.text("topt", 308, ax.py(100) + 11, "marks ki had: 100", ink="soft", align="right", size=12)
f.set("n", x=ax.px(20), y=ax.py(guess(20)), fill="miss")
f.set("nt", x=ax.px(20) - 14, y=ax.py(guess(20)) - 8, text=num(guess(20), 0), ink="miss")
f.top("l", "n")
f.snap(f"Ab door se dekho. 20 ghante par wahi line {num(guess(20), 0)} bolti hai! Jahan data nahi tha, wahan andaze par bharosa mat karo.")
