import math

from kit import Axes, Film, num


def even(ring, n=48):
    """The outline as n points at even distances, with its corners kept."""
    ring = ring + ring[:1]
    far = [0]
    for p, q in zip(ring, ring[1:]):
        far.append(far[-1] + math.dist(p, q))
    spots = [far[-1] * i / n for i in range(n)]
    for d in far[1:-1]:
        spots[min(range(1, n), key=lambda i: abs(spots[i] - d))] = d
    points, k = [], 0
    for d in spots:
        while far[k + 1] < d:
            k += 1
        t = (d - far[k]) / ((far[k + 1] - far[k]) or 1)
        points.append([a + (c - a) * t for a, c in zip(ring[k], ring[k + 1])])
    return points


def side(ax, w, b):
    """The part of the graph where w.x + b > 0, from its top right corner on."""
    x0, x1, y0, y1 = ax.x0, ax.x1, ax.y0, ax.y1
    corners, out = [(x1, y1), (x1, y0), (x0, y0), (x0, y1)], []
    z = lambda p: w[0] * p[0] + w[1] * p[1] + b
    for p, q in zip(corners, corners[1:] + corners[:1]):
        if z(p) >= 0:
            out.append(p)
        if (z(p) > 0) != (z(q) > 0) and z(p) != z(q):
            t = z(p) / (z(p) - z(q))
            out.append((p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t))
    return even([ax.at(*p) for p in out])


def edge(ax, w, b):
    """Where the line w.x + b = 0 cuts the frame of the graph."""
    hits = []
    for x in (ax.x0, ax.x1):
        if w[1] and ax.y0 <= (y := -(w[0] * x + b) / w[1]) <= ax.y1:
            hits.append((x, y))
    for y in (ax.y0, ax.y1):
        if w[0] and ax.x0 <= (x := -(w[1] * y + b) / w[0]) <= ax.x1:
            hits.append((x, y))
    hits = sorted(set(hits))
    return (*ax.at(*hits[0]), *ax.at(*hits[-1]))


SPOTS = [(0, 0), (0, 1), (1, 0), (1, 1)]

# The perceptron rule on AND, from zero, in the order of the truth table.
f = Film("line-seekhe", "Chai ki line khud seekhi jaati hai", "Perceptron kaise seekhta hai", 3, h=210)
ax = Axes(f, -1.2, 1.6, -0.5, 1.5, "doodh", "patti", left=20, right=206, top=22, bottom=184)
path = lambda p: [c for xy in p for c in xy]
turns, w, b = [], [0, 0], 0
while not turns or turns[-1][0]:
    wrong = 0
    for x in SPOTS:
        miss = x[0] * x[1] - int(w[0] * x[0] + w[1] * x[1] + b > 0)
        wrong += miss != 0
        w, b = [w[0] + miss * x[0], w[1] + miss * x[1]], b + miss
    turns.append((wrong, list(w), b))
assert len(turns) == 6 and turns[-1] == (0, [2, 1], -2)
f.curve("yes", side(ax, [0, 0], 1), color="none", fill="goodSoft")
f.line("l", *edge(ax, *turns[0][1:]), color="good", thick=3.5, alpha=0)
for x in SPOTS:
    on = x[0] * x[1]
    f.dot("p%d%d" % x, *ax.at(*x), 12, fill="brand" if on else "edge", text=on, ink="white" if on else "text", size=13)
    f.cross("m%d%d" % x, ax.px(x[0]) + 18, ax.py(x[1]) - 12, size=11, alpha=0)
f.top("axx", "axy", "l", *(k for k in list(f.stage) if k[0] in "pm"))
f.set("yes", alpha=0)
f.text("t1", 264, 44, "sahi jawab", ink="soft", size=12)
f.text("t2", 264, 74, "1 = chai banegi\n0 = nahi", size=12)
f.snap("Chaar haalat hain. Chai sirf tab banegi jab doodh aur patti dono hon. Perceptron ko yeh khud seekhna hai.")
f.set("yes", alpha=1)
f.set("l", alpha=1)
f.box("n", 216, 104, 98, 62, "", fill="page", size=12)
say = ["Chakkar 1 ke baad: hara hissa yaani jawab 1. Chaaron dots hare mein hain, isliye teen jawab galat hain.",
       "Chakkar 2: galti hui toh weights khiske aur line andar aa gayi. Theek line par pada dot 0 gina jaata hai.",
       "Chakkar 3: bias aur neeche gaya. Hara hissa chhota hua, ab {bad} galat.",
       "Chakkar 4: doosra weight badha, line ghoom gayi. Ab akeli patti par bhi haan bol raha hai: {bad} galat.",
       "Chakkar 5: ab sirf dono wala dot hare hisse mein hai. Chakkar 6 mein ek bhi galti nahi hui, toh seekhna poora!"]
for i, (_, w, b) in enumerate(turns[:-1]):
    bad = 0
    for x in SPOTS:
        off = (w[0] * x[0] + w[1] * x[1] + b > 0) != bool(x[0] * x[1])
        bad += off
        f.set("m%d%d" % x, alpha=int(off))
    f.set("yes", path=path(side(ax, w, b)))
    e = edge(ax, w, b)
    f.set("l", x=e[0], y=e[1], w=e[2], h=e[3])
    f.set("n", text=f"w = ({w[0]}, {w[1]})\nb = {b}\ngalat: {bad}", fill="page" if bad else "goodSoft")
    f.snap(say[i].format(bad=bad))

# XOR: one line cannot, two can.
f = Film("xor", "Ek line haari, do lines jeeti", "Jahan perceptron haar jaata hai", 3, h=200)
ax = Axes(f, -0.4, 1.4, -0.4, 1.4, "switch 1", "switch 2", left=20, right=190, top=22, bottom=176)
strip = [(1.4, 0.1), (1.4, -0.4), (0.9, -0.4), (-0.4, 0.9), (-0.4, 1.4), (0.1, 1.4)]
f.curve("band", even([ax.at(*p) for p in strip]), color="none", fill="goodSoft", alpha=0)
f.line("l1", *edge(ax, [1, 1], -0.5), color="good", thick=3, alpha=0)
f.line("l2", *edge(ax, [1, 1], -1.5), color="violet", thick=3, alpha=0)
for x in SPOTS:
    on = x[0] ^ x[1]
    f.dot("p%d%d" % x, *ax.at(*x), 14, fill="accent" if on else "edge", text="on" if on else "off", ink="white" if on else "text", size=11)
    f.cross("m%d%d" % x, ax.px(x[0]) + 20, ax.py(x[1]) - 14, size=11, alpha=0)
f.snap("Seedhiyon ki light: ek hi switch daba ho toh on. Dono on wale dots aamne-saamne ke konon mein hain.")


def one(w, b, words):
    e = edge(ax, w, b)
    f.set("l1", x=e[0], y=e[1], w=e[2], h=e[3], alpha=1)
    bad = 0
    for x in SPOTS:
        off = (w[0] * x[0] + w[1] * x[1] + b > 0) != bool(x[0] ^ x[1])
        bad += off
        f.set("m%d%d" % x, alpha=int(off))
    f.set("band", path=path(side(ax, w, b)), alpha=1)
    f.set("r", text=f"{bad} galat")
    f.snap(words.format(bad=bad))


f.text("r", 256, 90, "", ink="miss", size=15)
one([1, 1], -0.5, "Ek line lagao: hara hissa yaani on. \"Dono dabe\" wala dot bhi on aa gaya: {bad} galat.")
one([1, 0], -0.5, "Line ghumao: ab {bad} galat. Kaise bhi rakho, ek line se chaaron kabhi sahi nahi honge.")
e = edge(ax, [1, 1], -0.5)
f.set("l1", x=e[0], y=e[1], w=e[2], h=e[3])
f.set("l2", alpha=1)
f.set("band", path=path(even([ax.at(*p) for p in strip])), alpha=0)
f.drop("m*", "r")
f.box("or", 206, 40, 106, 40, "neuron 1: OR\nkoi bhi daba?", fill="goodSoft", ink="good", size=12)
f.box("and", 206, 92, 106, 40, "neuron 2: AND\ndono dabe?", fill="violetSoft", ink="violet", size=12)
f.snap("Ab do neurons lo, yaani do lines. Hari line OR dekhti hai, violet line AND.")
f.set("band", alpha=1)
f.box("out", 206, 148, 106, 28, "OR haan, AND naa", fill="accent", ink="white", size=11)
f.arrow("oa", 259, 133, 259, 146, color="accent")
f.snap("Output kehta hai: OR haan aur AND naa ho tab on. Yaani dono lines ke beech ki patti. Chaaron sahi!")

# The small network of the worked example: there, back, and one step.
sig = lambda z: 1 / (1 + math.exp(-z))
X, W, V, B, C = [1, 2], [[0.5, 0.25], [-1, 0.5]], [1, -1], [0, 0], 0


def go(W, V, B, C):
    h = [sig(sum(a * x for a, x in zip(r, X)) + b) for r, b in zip(W, B)]
    return h, sig(sum(v * a for v, a in zip(V, h)) + C)


h, p = go(W, V, B, C)
err = p - 1
gv = [err * a for a in h]
back = [err * v * a * (1 - a) for v, a in zip(V, h)]
gw = [[d * x for x in X] for d in back]
f = Film("aage-peeche", "Aage jawab, peeche galti, phir ek kadam", "Ek kadam, aur asar", 2, h=188)
xs = {"x0": (26, 50), "x1": (26, 160), "h0": (162, 50), "h1": (162, 160), "p": (288, 105)}
link = [(f"w{j}{i}", f"x{i}", f"h{j}") for j in (0, 1) for i in (0, 1)] + [(f"v{j}", f"h{j}", "p") for j in (0, 1)]
val = {f"w{j}{i}": W[j][i] for j in (0, 1) for i in (0, 1)} | {f"v{j}": V[j] for j in (0, 1)}
for n, a, z in link:
    f.line("l" + n, *xs[a], *xs[z], color="edge", thick=2)
for n, a, z in link:
    t = 0.5 if n[0] == "v" or n in ("w00", "w11") else 0.34
    f.box("t" + n, xs[a][0] + (xs[z][0] - xs[a][0]) * t - 21, xs[a][1] + (xs[z][1] - xs[a][1]) * t - 9, 42, 18, num(val[n]), fill="page", size=12)
for n, (x, y) in xs.items():
    f.dot(n, x, y, 21, fill={"x": "brand", "h": "accent", "p": "good"}[n[0]], size=13)
f.set("x0", text="1")
f.set("x1", text="2")
for n, t, x, y in (("nx", "input", 26, 12), ("nh", "hidden", 162, 12), ("np", "jawab", 288, 66)):
    f.text(n, x, y, t, ink="soft", size=12)
f.text("loss", 314, 146, "sahi jawab 1", size=12, align="right")
f.snap("Inputs 1 aur 2 andar aaye. Har lakeer par uska weight likha hai. Sahi jawab 1 hona chahiye.")
hot = lambda names, c: f.set(["l" + n for n in names], edge=c)
hot([n for n, *_ in link[:4]], "brand")
for j in (0, 1):
    f.set(f"h{j}", text=num(h[j]))
f.snap(f"Aage: weight x input jodo, phir sigmoid lagao. Hidden neurons {num(h[0])} aur {num(h[1])} ban gaye.")
hot([n for n, *_ in link[:4]], "edge")
hot(["v0", "v1"], "accent")
f.set("p", text=num(p))
f.set("loss", text=f"loss {num(-math.log(p))}", ink="miss", size=14)
f.snap(f"Wahi kaam phir se: jawab {num(p)}, loss {num(-math.log(p))}. 1 se kaafi door hai.")
hot(["v0", "v1"], "miss")
f.set("p", fill="miss", text=num(err))
for j in (0, 1):
    f.set(f"tv{j}", text=num(gv[j]), fill="missSoft", ink="miss")
f.set("np", text="galti")
f.snap(f"Ab peeche: galti {num(err)}. Ise har neuron ke number se guna karo, toh output weights ke gradient mil gaye.")
hot(["v0", "v1"], "edge")
hot([n for n, *_ in link[:4]], "miss")
for j in (0, 1):
    f.set(f"h{j}", fill="miss", text=num(back[j]))
    for i in (0, 1):
        f.set(f"tw{j}{i}", text=num(gw[j][i]), fill="missSoft", ink="miss")
f.snap("Wahi galti aur peeche gayi: weight aur sigmoid ki dhalaan se guna hokar. Ab har weight ka gradient pata hai.")
W2 = [[a - 0.5 * g for a, g in zip(r, s)] for r, s in zip(W, gw)]
V2 = [a - 0.5 * g for a, g in zip(V, gv)]
h2, p2 = go(W2, V2, [-0.5 * d for d in back], -0.5 * err)
assert round(p2, 4) == 0.6802
new = {f"w{j}{i}": W2[j][i] for j in (0, 1) for i in (0, 1)} | {f"v{j}": V2[j] for j in (0, 1)}
hot([n for n, *_ in link], "good")
for n, v in new.items():
    f.set("t" + n, text=num(v), fill="goodSoft", ink="text")
for j in (0, 1):
    f.set(f"h{j}", fill="accent", text=num(h2[j]))
f.set("p", fill="good", text=num(p2))
f.set("np", text="jawab")
f.set("loss", text=f"loss {num(-math.log(p2))}", ink="good")
f.snap(f"Ek kadam: sab weights ek saath thode badle. Dobara aage chale toh jawab {num(p2)}, loss {num(-math.log(p2))}. Sudhaar!")
