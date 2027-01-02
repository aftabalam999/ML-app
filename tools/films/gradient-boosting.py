import math

from kit import GROUP, PALE, Axes, Film, num

# AdaBoost on eight made-up rows; the first stump misses one, as in the worked example.
P = [(2, 6), (5, 1), (1, 5), (3, 4), (4, 8), (7, 2), (6, 3), (8, 7)]
Y = [1, 1, 1, 1, -1, -1, -1, -1]


def stumps():
    for k in (0, 1):
        for c in range(1, 8):
            for s in (1, -1):
                yield k, c + 0.5, s, [s if p[k] < c + 0.5 else -s for p in P]


f = Film("wazan-badhe", "Galat row ka wazan badhta jaata hai", "AdaBoost haath se: 8 rows", 1, h=220)
SIDE = 172
at = lambda x, y: (10 + SIDE * x / 9, 24 + SIDE * (9 - y) / 9)
size = lambda w: 4 + 24 * math.sqrt(w) * 0.9
f.box("z0", 10, 24, SIDE, SIDE, fill="page")
f.box("z1", 10 + SIDE, 24, 0, SIDE, fill="page")
w = [1 / 8] * 8
for i, p in enumerate(P):
    f.dot(f"p{i}", *at(*p), size(w[i]), fill="brand" if Y[i] > 0 else "accent", text="+" if Y[i] > 0 else "–", size=14)
f.text("h", 256, 14, "stump ki say", ink="soft", size=12)
f.text("wn", 96, 208, "gola bada = wazan zyada", ink="soft", size=12)
f.snap("8 rows (banaya hua data), do group: + aur –. Shuru mein sabka wazan barabar, 1/8 = 0.125.")
total = [0.0] * 8
says = []
WORDS = ["ek + galat taraf reh gaya", "ek – galat hua", "do – galat hue"]
for n in range(3):
    k, c, s, guess = min(stumps(), key=lambda q: round(sum(v for v, g, y in zip(w, q[3], Y) if g != y), 9))
    wrong = [i for i in range(8) if guess[i] != Y[i]]
    te = sum(w[i] for i in wrong)
    say = 0.5 * math.log((1 - te) / te)
    says.append((k, c, s, say))
    low, high = ("brandSoft", "accentSoft") if s > 0 else ("accentSoft", "brandSoft")
    if k == 0:
        edge = at(c, 0)[0]
        f.set("z0", x=10, y=24, w=edge - 10, h=SIDE, fill=low)
        f.set("z1", x=edge, y=24, w=10 + SIDE - edge, h=SIDE, fill=high)
    else:
        edge = at(0, c)[1]
        f.set("z0", x=10, y=edge, w=SIDE, h=24 + SIDE - edge, fill=low)
        f.set("z1", x=10, y=24, w=SIDE, h=edge - 24, fill=high)
    for i in range(8):
        f.set(f"p{i}", edge="miss" if i in wrong else "none", thick=3)
    f.box(f"r{n}", 200, 28 + 32 * n, 112, 26, f"stump {n + 1}:  {num(say)}", fill="violetSoft", ink="violet", size=13)
    f.snap(f"Stump {n + 1}: " + [f"ek seedhi lakeer. Laal ghere wala + galat hua. TE {num(te, 3)}, toh iski say {num(say, 2)}.",
                                "usi bade gole ko sahi karne ke liye lakeer khiski. Ab ek – galat hua, par uska wazan chhota tha, isliye say badi.",
                                "pichhla galat – bada ho gaya tha, toh ab lakeer usko sahi karti hai. Do chhote gole galat."][n])
    total = [t + say * g for t, g in zip(total, guess)]
    w = [v * math.exp(say if i in wrong else -say) for i, v in enumerate(w)]
    w = [v / sum(w) for v in w]
    if n == 0:
        for i in range(8):
            f.set(f"p{i}", w=size(w[i]), edge="none")
        f.snap(f"Galat row ka wazan {num(max(w), 2)} ho gaya, baaki sabka {num(min(w), 3)}. Agla stump is bade gole par sabse zyada dhyaan dega.")
    elif n == 1:
        for i in range(8):
            f.set(f"p{i}", w=size(w[i]))
assert all(t * y > 0 for t, y in zip(total, Y))
f.drop("z0", "z1")
f.set("wn", text="teeno ka milaya faisla")
cells = [(0, 3.5), (3.5, 5.5), (5.5, 9)], [(0, 6.5), (6.5, 9)]
back = []
for a, (x0, x1) in enumerate(cells[0]):
    for b, (y0, y1) in enumerate(cells[1]):
        v = sum(say * (s if ((x0 + x1) / 2, (y0 + y1) / 2)[k] < c else -s) for k, c, s, say in says)
        x, y = at(x0, y1)
        back.append(f.box(f"m{a}{b}", x, y, SIDE * (x1 - x0) / 9, SIDE * (y1 - y0) / 9, fill="brandSoft" if v > 0 else "accentSoft"))
f.stage = {**{k: f.stage.pop(k) for k in back}, **f.stage}
for i in range(8):
    f.set(f"p{i}", w=10, edge="none")
for n in range(3):
    f.set(f"r{n}", fill="violet", ink="white")
f.text("j", 256, 140, "say jodo", ink="violet", size=13)
f.text("j2", 256, 164, "8 mein 8 sahi", ink="good", size=14)
f.snap("Teeno ki say jodo. Akele har ek kahin galat tha, milkar aathon rows sahi. Rang dikhata hai kahan kaunsa group jeeta.")

# Gradient boosting on four rooms, as in the worked example.
X, R = [1, 2, 5, 6], [20, 24, 40, 44]
f = Film("bachi-galti", "Har ped bachi galti ko thoda ghatata hai", "Gradient boosting: bachi galti par ped", 3, h=220)
ax = Axes(f, 0, 7, 14, 50, "kamre", "kiraya (sau mein)", left=30, right=312)
for v in (20, 30, 40):
    ax.tick(f"y{v}", y=v)
for v in X:
    ax.tick(f"x{v}", x=v)
guess = [sum(R) / 4] * 4
trees = []


# a stump may cut at 1.5, 3.5 or 5.5: on the picture 3.5 has to lie on a step, so the steps are halves
def shape():
    """The answer at every x as a staircase; always the same number of points."""
    pts = []
    for j in range(14):
        v = sum(R) / 4 + sum(0.5 * (lo if j / 2 + 0.25 < c else hi) for c, lo, hi in trees)
        pts += [(j / 2, v), (j / 2 + 0.5, v)]
    return [ax.at(*p) for p in pts]


def mse():
    return sum((a - b) ** 2 for a, b in zip(R, guess)) / 4


for i in range(4):
    f.line(f"m{i}", *ax.at(X[i], R[i]), *ax.at(X[i], guess[i]), color="miss", thick=3)
f.curve("s", shape(), color="good")
for i in range(4):
    f.dot(f"p{i}", *ax.at(X[i], R[i]), 6)
    d = R[i] - guess[i]
    f.text(f"d{i}", ax.px(X[i]), ax.py(R[i]) + (-14 if d > 0 else 14), f"{d:+g}", ink="miss", size=12)
f.text("e", 312, 10, f"MSE {num(mse())}", ink="miss", size=14, align="right")
f.snap("4 ghar ka kiraya. Pehla andaza sabke liye average, 32. Laal lakeer bachi galti hai.")
for n in range(1, 11):
    res = [a - b for a, b in zip(R, guess)]
    best = None
    for c in (3.5, 1.5, 5.5):
        L, H = [r for r, x in zip(res, X) if x < c], [r for r, x in zip(res, X) if x > c]
        lo, hi = sum(L) / len(L), sum(H) / len(H)
        sse = sum((r - lo) ** 2 for r in L) + sum((r - hi) ** 2 for r in H)
        if best is None or sse < best[0] - 1e-9:
            best = sse, c, lo, hi
    trees.append(best[1:])
    guess = [g + 0.5 * (best[2] if x < best[1] else best[3]) for g, x in zip(guess, X)]
    if n in (1, 2, 3, 10):
        f.set("s", path=[c for p in shape() for c in p])
        for i in range(4):
            d = R[i] - guess[i]
            f.set(f"m{i}", h=ax.py(guess[i]))
            f.set(f"d{i}", y=ax.py(R[i]) + (-14 if d > 0 else 14), text=f"{round(d, 1):+g}" if abs(d) >= 0.05 else "0")
        f.set("e", text=f"MSE {num(mse())}")
        f.snap({1: "Ped 1 ne bachi galti dekhi: baayein -10, daayein +10. Uska aadha hi joda (rate 0.5). Andaza do hisson mein bant gaya.",
                2: "Ped 2 ne nayi bachi galti dekhi: -5 aur +5. Phir aadha joda. Laal lakeerein aur chhoti.",
                3: "Ped 3 ne doosri jagah kaata: sirf 1 kamre wale ko alag kiya, kyunki ab wahan galti badi thi.",
                10: "10 ped baad seedhiyan data ke bahut paas hain. Har ped chhota tha, milkar poora pattern pakad liya."}[n])
