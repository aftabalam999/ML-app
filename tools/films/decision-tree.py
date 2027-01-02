import numpy as np
from sklearn.model_selection import train_test_split
from sklearn.tree import DecisionTreeClassifier

from kit import GROUP, PALE, Axes, Film, num


def gini(ys):
    return 1 - sum((ys.count(v) / len(ys)) ** 2 for v in set(ys)) if ys else 0


# Ten days of a tea seller: (rain, weekend, good day). Counts as in the lesson.
DAYS = [(1, 0, 1), (1, 1, 0), (1, 1, 0), (1, 0, 0), (0, 1, 1), (0, 1, 1), (0, 1, 1), (0, 0, 1), (0, 0, 1), (0, 0, 0)]
f = Film("pehla-sawaal", "Baarish ya weekend: pehle kya poochein?", "Haath se: pehla sawaal chuno", 1, h=166)
start = gini([d[2] for d in DAYS])
f.box("root", 50, 4, 220, 32, fill="page")
f.text("lg", 160, 154, "+ stall khoob chala     – nahi chala", ink="soft", size=12)


def pile(days, left, y):
    for n, i in enumerate(sorted(days, key=lambda i: -DAYS[i][2])):
        yield i, left + 21 * n, y


order = sorted(range(10), key=lambda i: -DAYS[i][2])
for n, i in enumerate(order):
    f.dot(f"d{i}", 160 + 21 * (n - 4.5), 20, 9, fill="good" if DAYS[i][2] else "miss", text="+" if DAYS[i][2] else "–", size=14)
f.text("g", 160, 46, f"Gini {num(start)}", ink="soft", size=12)
f.snap(f"10 din: 6 din stall khoob chala, 4 din nahi. Sab mile-jule hain, Gini {num(start)}. Kaunsa sawaal inhe saaf alag karega?")


def split(feature, question, no, yes):
    sides = [[i for i in range(10) if DAYS[i][feature] == v] for v in (1, 0)]
    avg = 0
    for s, days in enumerate(sides):
        cx = 84 + 152 * s
        f.box(f"k{s}", cx - 70, 66, 140, 34, fill="page", edge="edge")
        f.line(f"b{s}", 160, 30, cx, 64, color="edge")
        f.text(f"w{s}", 88 + 144 * s, 44, (yes, no)[s], size=12, ink="soft")
        g = gini([DAYS[i][2] for i in days])
        avg += g * len(days) / 10
        f.text(f"g{s}", cx, 110, f"Gini {num(g, 3)}", size=12, ink="soft")
        for n, i in enumerate(sorted(days, key=lambda i: -DAYS[i][2])):
            f.set(f"d{i}", x=cx + 21 * (n - (len(days) - 1) / 2), y=83)
            f.top(f"d{i}")
    f.drop("g")
    f.set("root", x=90, y=4, w=140, h=26, fill="violetSoft", text=question)
    f.top("root")
    f.text("r", 160, 132, f"average {num(avg, 3)}   →   Gain {num(start - avg, 3)}", size=14, ink="violet")
    return avg


split(1, "weekend hai?", "nahi", "haan")
f.snap("Weekend se baanto: dono taraf 3 achhe, 2 kharab. Mila-julapan wahi ka wahi, Gain 0. Bekaar sawaal.")
f.drop("k*", "b*", "w*", "g*", "r")
f.set("root", x=50, y=4, w=220, h=32, text="", fill="page")
f.stage = {"root": f.stage.pop("root"), **f.stage}
for n, i in enumerate(order):
    f.set(f"d{i}", x=160 + 21 * (n - 4.5), y=20)
f.text("g", 160, 46, f"Gini {num(start)}", ink="soft", size=12)
f.snap("Sabko wapas ek jagah lao. Ab doosra sawaal aazmao.")
split(0, "baarish thi?", "nahi", "haan")
f.snap("Baarish se baanto: ek taraf zyadatar –, doosri taraf zyadatar +. Gain 0.163, yaani groups saaf hue.")
f.set("root", fill="violet", ink="white")
f.set(["k0", "k1"], edge="violet", thick=2.5)
f.snap("Baarish jeeti, toh root par yahi sawaal. Ab har dabbe ke andar phir yahi khel: agla sabse achha sawaal dhoondho.")

# Where to cut a column of numbers.
H, R = [1, 2, 3, 5, 6, 8], "FFFPFP"
f = Film("had-khiske", "Ghante par had kahan lagayein?", "Number wale column par sawaal", 2, h=196)
x = lambda v: 26 + 268 * v / 9
f.box("zl", x(0), 30, x(9) - x(0), 46, fill="page")
f.box("zr", x(9), 30, 0, 46, fill="page")
f.line("ax", x(0), 76, x(9), 76, color="edge")
for h, r in zip(H, R):
    f.dot(f"p{h}", x(h), 53, 11, fill="accent" if r == "P" else "brand", text=r)
    f.text(f"t{h}", x(h), 88, h, ink="soft", size=12)
f.text("axn", 310, 101, "ghante", ink="soft", size=12, align="right")
f.snap("6 students, ghanton ke hisaab se line mein. F = fail, P = pass. Ek had lagani hai jo dono ko saaf kaate.")
res = {}
for n, c in enumerate((2.5, 4, 7)):
    left, right = [r for h, r in zip(H, R) if h <= c], [r for h, r in zip(H, R) if h > c]
    avg = (gini(left) * len(left) + gini(right) * len(right)) / 6
    res[c] = avg
    if n == 0:
        f.line("c", x(c), 24, x(c), 80, color="violet", thick=3)
        f.text("cn", x(c), 13, "")
        f.text("rn", 10, 118, "average Gini (kam = saaf)", ink="soft", size=12, align="left")
    f.set("c", x=x(c), w=x(c))
    f.set("cn", x=x(c), text=f"had {num(c)}", ink="violet")
    f.set("zl", w=x(c) - x(0), fill="brandSoft")
    f.set("zr", x=x(c), w=x(9) - x(c), fill="accentSoft")
    y = 130 + 21 * n
    f.text(f"bl{n}", 62, y + 8, f"had {num(c)}", size=12, align="right")
    f.box(f"b{n}", 70, y, 560 * avg, 16, fill="violet")
    f.text(f"bv{n}", 76 + 560 * avg, y + 8, num(avg, 3), size=12, align="left")
    f.snap([f"Had 2.5: baayein sirf F, saaf. Daayein do F aur do P, aadha-aadha. Average Gini {num(avg, 3)}.",
            f"Had 4: baayein teeno F, daayein do P aur ek F. Average {num(avg, 3)}, aur kam.",
            f"Had 7: daayein ek P akela, par baayein 4 F ke saath ek P. Average phir badh kar {num(avg, 3)}."][n])
best = min(res, key=res.get)
f.set("c", x=x(best), w=x(best))
f.set("cn", x=x(best), text=f"ghante <= {num(best)} ?")
f.set("zl", w=x(best) - x(0))
f.set("zr", x=x(best), w=x(9) - x(best))
for n, c in enumerate(res):
    f.set(f"b{n}", fill="good" if c == best else "edge")
f.snap("Sabse kam Gini had 4 par, toh ped ka sawaal yahi bana. Har column par ped aise hi sab had aazmata hai.")

# Rooms of a tree that grows; the lesson's students, but only two of their features.
rng = np.random.default_rng(7)
hours, attendance, sleep = rng.uniform(0, 10, 60), rng.uniform(40, 100, 60), rng.uniform(4, 9, 60)
score = 6 * hours + 0.4 * attendance + 2 * sleep + rng.normal(scale=6, size=60)
A, y = np.column_stack([hours, attendance]), (score > 65).astype(int)
a1, a2, y1, y2 = train_test_split(A, y, test_size=0.3, random_state=0)
f = Film("kamre", "Ped data ko kamron mein kaat-ta hai", "Ratna, aur kab ped mat lagao", 0, h=220)
ax = Axes(f, 0, 10, 40, 100, "ghante", "attendance", left=12, right=312, top=40)
f.set("axyl", y=30)
f.drop("axx", "axy")
f.box("m0", ax.left, ax.top, ax.right - ax.left, ax.bottom - ax.top, fill="page")
for i, p in enumerate(a1):
    f.dot(f"p{i}", *ax.at(*p), 4.5, fill=GROUP[y1[i]], edge="white", thick=1)
f.dot("l0", 16, 10, 5, fill=GROUP[0])
f.text("l0t", 25, 10, "fail", ink=GROUP[0], size=12, align="left")
f.dot("l1", 62, 10, 5, fill=GROUP[1])
f.text("l1t", 71, 10, "pass", ink=GROUP[1], size=12, align="left")
f.snap("42 students: kitne ghante padhe aur kitni attendance. Ped is jagah ko seedhi lakeeron se kaatega.")


def rooms(depth):
    """The leaves of a tree as (left, top, width, height, group), in order."""
    m = DecisionTreeClassifier(max_depth=depth, random_state=0).fit(a1, y1)
    t, out = m.tree_, []

    def go(n, x0, x1, b0, b1):
        if t.children_left[n] < 0:
            out.append((ax.px(x0), ax.py(b1), ax.px(x1) - ax.px(x0), ax.py(b0) - ax.py(b1), int(t.value[n][0].argmax())))
        elif t.feature[n] == 0:
            go(t.children_left[n], x0, t.threshold[n], b0, b1)
            go(t.children_right[n], t.threshold[n], x1, b0, b1)
        else:
            go(t.children_left[n], x0, x1, b0, t.threshold[n])
            go(t.children_right[n], x0, x1, t.threshold[n], b1)

    go(0, 0, 10, 40, 100)
    return out, m.score(a1, y1), m.score(a2, y2)


f.drop("m0")
f.text("s", 312, 10, "", size=13, align="right")
for n, (depth, say) in enumerate([(1, "1 sawaal: ghante. Baayein kamra fail, daayein pass. Ek hi seedhi deewar."), (3, "Gehrai 3: kamron ke andar aur deewarein. Ab {n} kamre, test score bhi badha."),
                                  (None, "Koi rok nahi: {n} kamre. Ek-do students ke liye bhi alag patla kamra. Train 1, par test gir gaya. Yahi ratna hai.")]):
    got, tr, te = rooms(depth)
    f.drop("m*") if n else None
    for k, (rx, ry, rw, rh, g) in enumerate(got):
        f.box(f"m{n}_{k}", rx, ry, rw, rh, fill=PALE[GROUP[g]], edge="white", thick=1.5)
    f.top(*[k for k in f.stage if k[0] == "p"])
    f.set("s", text=f"train {num(tr)}   test {num(te)}", ink="miss" if depth is None else "text")
    f.snap(say.format(n=len(got)))
