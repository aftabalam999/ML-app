import numpy as np
from kit import Axes, Film, num
from sklearn.linear_model import LinearRegression

# The sweet shop of the lesson: 72 months, thousand rupees.
rng = np.random.default_rng(1)
t = np.arange(72)
noise = rng.normal(scale=6, size=72)
season = 25 * np.sin(2 * np.pi * (t - 6) / 12)
trend = 100 + 2 * t
sale = (trend + season + noise).round()
noise = sale - trend - season

f = Film("teen-hisse", "Ek line ke andar teen cheezein", "Ek line mein teen cheezein", 2, h=236)
U = 0.52  # one scale for all three, so that sizes can be compared
px = lambda m: 12 + m * 296 / 71
path = lambda v, zero: [(px(m), zero - v[m] * U) for m in range(72)]
flat = lambda v, zero: [c for p in path(v, zero) for c in p]
TOP = 172
f.curve("s", path(sale, TOP), color="soft", thick=2.5)
f.text("h", 12, 12, "72 mahine ki sale", size=13, align="left")
f.snap("Halwai ki 6 saal ki sale, humne banaya hua data. Line upar bhi ja rahi hai aur lehra bhi rahi hai.")
f.curve("t", path(trend, TOP), color="brand", thick=4)
f.text("tt", 12, 34, "trend: har mahine +2 hazaar", ink="brand", size=13, align="left")
f.snap("Pehla hissa, trend: lambe time ka rukh. Har mahine 2 hazaar badhna. Neeli line yahi hai.")
MID = 158
f.set("t", path=flat(trend - 50, 130))
f.set("s", path=flat(sale - trend, MID))
f.line("z1", 12, MID, 308, MID, color="edge", thick=1.5)
f.top("s")
f.set("h", text="")
f.set("tt", y=14)
f.text("st", 12, 128, "sale - trend", ink="soft", size=13, align="left")
f.snap("Trend ghata do. Jo bacha woh upar nahi jaata, bas apni jagah lehrata hai.")
f.curve("c", path(season, MID), color="accent", thick=4)
f.set("st", text="season: 12 mahine ki lehar", ink="accent")
f.snap("Doosra hissa, season: har 12 mahine mein wahi lehar. 25 hazaar upar, 25 hazaar neeche. 6 saal, 6 lehar.")
LOW = 214
f.set("s", path=flat(noise, LOW))
f.line("z2", 12, LOW, 308, LOW, color="edge", thick=1.5)
f.top("s")
f.text("nt", 12, 190, "shor: koi pattern nahi", ink="soft", size=13, align="left")
f.snap("Season bhi ghata do, toh shor bachta hai: kabhi plus, kabhi minus. Teeno jodo toh wahi sale wapas.")

# Lags become columns.
X = np.column_stack([sale[11:71], sale[:60]])
y = sale[12:]
model = LinearRegression().fit(X[:48], y[:48])
f = Film("lag", "Purani sale se agla andaza", "Lag se supervised data", 2, h=226)
W, BASE = 22.5, 138
left = lambda m, first: 15 + (m - first) * W
high = lambda v: v * 0.40


def bar(m, first, **v):
    s = sale[m - 1]
    f.box(f"b{m}", left(m, first), BASE - high(s), 19, high(s), **v)
    f.text(f"m{m}", left(m, first) + 9.5, BASE + 10, m, ink="soft", size=11)


for m in range(49, 61):
    bar(m, 49, fill="edge")
f.box("q", left(61, 49), BASE - 92, 19, 92, "?", fill="page", edge="soft", size=15)
f.text("m61", left(61, 49) + 9.5, BASE + 10, 61, size=11)
f.text("h", 160, 12, "mahina 49 se 61 (sale hazaar mein)", ink="soft", size=12)
f.snap("Mahina 61 ki sale batani hai. Hamare paas sirf purane mahine hain. Kaun se kaam aayenge?")


def choose(m, first):
    a, b = m - 1, m - 12
    f.set(f"b{a}", fill="brand")
    f.set(f"b{b}", fill="accent")
    f.text("va", left(a, first) + 9.5 - 4, BASE - high(sale[a - 1]) - 9, num(sale[a - 1]), ink="brand", size=12)
    f.text("vb", left(b, first) + 9.5, BASE - high(sale[b - 1]) - 9, num(sale[b - 1]), ink="accent", size=12)
    return sale[a - 1], sale[b - 1]


a, b = choose(61, 49)
f.snap(f"Do chuno: pichhla mahina (lag 1) = {num(a)}, aur pichhle saal yahi mahina (lag 12) = {num(b)}. Yahi features hain.")
wa, wb = model.coef_
c = model.intercept_


def line(a, b):
    return f"{num(wa * a, 1)}", f"{num(wb * b, 1)}", f"{num(c, 1)}", num(wa * a + wb * b + c, 1)


r = line(a, b)
f.box("fb", 14, 166, 76, 26, r[1], fill="accent", ink="white", size=13)
f.text("p1", 98, 179, "+", size=14)
f.box("fa", 106, 166, 60, 26, r[0], fill="brand", ink="white", size=13)
f.text("p2", 174, 179, "+", size=14)
f.box("fc", 182, 166, 46, 26, r[2], fill="edge", size=13)
f.text("p3", 237, 179, "=", size=14)
f.box("fs", 246, 166, 60, 26, r[3], fill="good", ink="white", size=14)
f.text("w", 160, 208, f"{num(wb, 3)} x lag 12  +  {num(wa, 3)} x lag 1  +  {num(c, 1)}", ink="soft", size=12)
f.snap(f"Model ne weights seekhe hain. Pichhle saal ka wazan {num(wb, 3)} hai, pichhle mahine ka sirf {num(wa, 3)}. Jod {r[3]}.")
guess = wa * a + wb * b + c
real = sale[60]
f.set("q", y=BASE - high(real), h=high(real), text="", fill="good", edge="none")
f.text("vq", 316, BASE - high(real) - 26, f"asli {num(real)}", ink="good", size=12, align="right")
f.snap(f"Andaza {r[3]}, asli sale {num(real)}. Galti {num(guess - real, 1)} hazaar.")
f.drop("vq", "b49", "m49", "va", "vb")
for m in range(50, 61):
    f.set(f"b{m}", x=left(m, 50), fill="edge")
    f.set(f"m{m}", x=left(m, 50) + 9.5)
f.set("q", x=left(61, 50))
f.set("m61", x=left(61, 50) + 9.5)
f.box("q62", left(62, 50), BASE - 92, 19, 92, "?", fill="page", edge="soft", size=15)
f.text("m62", left(62, 50) + 9.5, BASE + 10, 62, size=11)
f.set("q", fill="brand")
f.set("b50", fill="accent")
a, b = sale[60], sale[49]
f.text("va", left(61, 50) + 5, BASE - high(a) - 9, num(a), ink="brand", size=12)
f.text("vb", left(50, 50) + 9.5, BASE - high(b) - 9, num(b), ink="accent", size=12)
r = line(a, b)
for k, v in zip(("fa", "fb", "fs"), (r[0], r[1], r[3])):
    f.set(k, text=v)
f.set("h", text="mahina 50 se 62 (sale hazaar mein)")
f.snap(f"Ab khidki ek mahina aage khiski. Wahi weights, naye lag: {num(a)} aur {num(b)}. Mahina 62 ka andaza {r[3]}.")

# Shuffled against in order.
f = Film("batwara", "Data kaise baantein: phent kar ya time se", "Jaanch aur aalsi andaze", 1, h=196)
C = 4.9
x = lambda m: 13 + m * C
mixed = set(np.random.default_rng(5).permutation(60)[:10].tolist())
f.text("h", 13, 12, "60 mahine, purane se naye", ink="soft", size=12, align="left")
f.box("k1", 200, 5, 14, 14, fill="brand")
f.text("k1t", 218, 12, "train", size=12, align="left")
f.box("k2", 258, 5, 14, 14, fill="accent")
f.text("k2t", 276, 12, "test", size=12, align="left")
for m in range(60):
    f.box(f"c{m}", x(m), 30, C - 0.9, 26, fill="accent" if m in mixed else "brand")
f.text("n", 13, 72, "phent kar", ink="miss", size=13, align="left")
f.snap("Yahan 60 mahine phent kar baante. Naarangi test wale mahine train ke beech mein phanse hain.")
one = sorted(mixed)[4]
f.arrow("a1", x(one + 6), 92, x(one + 0.5), 60, color="miss", thick=2.5)
f.text("a1t", x(one + 6), 104, "iske baad wala mahina train mein hai", ink="miss", size=12)
assert one + 1 not in mixed
f.snap("Model ko aage ka mahina pehle se pata hai. Asli zindagi mein aisa nahi hota, toh score aksar asli se achha dikhta hai.")
f.drop("a1", "a1t", "n")
for m in range(60):
    f.set(f"c{m}", fill="brand" if m < 10 else "accent" if m < 20 else "edge")
f.snap("Ab time se baanto. Pehle 10 mahine se seekho, agle 10 par jaancho. Aage wale abhi chhupe hain.")


def rows(k):
    y = 30 + k * 32
    f.box(f"t{k}", x(0), y, 10 * (k + 1) * C - 0.9, 26, 10 * (k + 1), fill="brand", ink="white", size=12)
    f.box(f"e{k}", x(10 * (k + 1)), y, 10 * C - 0.9, 26, 10, fill="accent", ink="white", size=12)


f.drop("c*")
rows(0)
rows(1)
f.snap("Doosri baari: train badh kar 20 hua, test agle 10. Test hamesha train ke baad hi aata hai.")
for k in (2, 3, 4):
    rows(k)
f.snap("Aise 5 baari. Yahi `TimeSeriesSplit(5)` hai. Paanchon score ka average zyada bharose wala hai.")
