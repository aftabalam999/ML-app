from itertools import combinations

from kit import GROUP, PALE, Axes, Film, num

AGES = [20, 25, 30, 60, 65, 70]


def split(k):
    """The best way to cut the sorted ages into k groups: (inertia, groups)."""
    best = None
    for cut in combinations(range(1, 6), k - 1):
        edge = [0, *cut, 6]
        groups = [AGES[a:b] for a, b in zip(edge, edge[1:])]
        v = sum((a - sum(g) / len(g)) ** 2 for g in groups for a in g)
        if best is None or v < best[0] - 1e-9:
            best = v, groups
    return best


f = Film("kohni", "K badhao aur dekho kitna bikhraav bacha", "Elbow: haath se dekho", 1, h=250)
top = Axes(f, 15, 75, 0, 1, left=10, right=310, top=40, bottom=40, id="t")
f.drop("tx", "ty")
g = Axes(f, 0.6, 6.4, 0, 2600, "K", "inertia", left=40, right=310, top=100, bottom=224)
COL = ["brand", "accent", "good", "violet", "pink", "brandDeep"]
for v in (0, 1000, 2000):
    g.tick(f"y{v}", y=v)
for k in range(1, 7):
    g.tick(f"x{k}", x=k)
for k in range(6):
    f.box(f"s{k}", 160, 24, 1, 32, fill="white", alpha=0)
for i, a in enumerate(AGES):
    f.dot(f"p{i}", top.px(a), 40, 11, text=a, size=12)
old = None
SAY = {1: "K = 1: sab ek group mein, centre {c}. Dabba lamba hai, yaani bikhraav bahut: inertia {v}.",
       2: "K = 2: do chhote dabbe, centre {c}. Inertia seedha {v} par aa gaya. {d} ghata!",
       3: "K = 3: ek theek jhund bina wajah toot gaya. Inertia {v}, yaani sirf {d} ghata.",
       4: "K = 4: doosra jhund bhi toota. Inertia {v}. Line ab lagbhag seedhi hai.",
       6: "K = 6: har umar akeli, inertia {v}. Sabse kam, par kisi kaam ka nahi. Isliye sabse kam mat dhoondo."}
for k in range(1, 7):
    v, groups = split(k)
    n = 0
    for j in range(6):
        if j < k:
            a, b = top.px(groups[j][0]) - 15, top.px(groups[j][-1]) + 15
            f.set(f"s{j}", x=a, w=b - a, alpha=1, fill=PALE.get(COL[j], "edge"), edge=COL[j])
            for a in groups[j]:
                f.set(f"p{n}", fill=COL[j])
                n += 1
    if old:
        f.line(f"l{k}", *g.at(k - 1, old), *g.at(k, v), color="good", thick=3)
    f.dot(f"e{k}", *g.at(k, v), 5, fill="good")
    if k < 5:
        f.text(f"v{k}", g.px(k) + (8 if k == 1 else 12 if k == 2 else 0), g.py(v) + (0 if k == 1 else -12), num(v, 1), size=12, align="left" if k == 1 else "center")
    if k in SAY:
        c = " aur ".join(num(sum(x) / len(x), 1) for x in groups)
        f.snap(SAY[k].format(c=c, v=num(v, 1), d=num((old or 0) - v, 1)))
    old = v
v, groups = split(2)
for j in range(6):
    if j < 2:
        a, b = top.px(groups[j][0]) - 15, top.px(groups[j][-1]) + 15
        f.set(f"s{j}", x=a, w=b - a)
    else:
        f.set(f"s{j}", alpha=0)
for i in range(6):
    f.set(f"p{i}", fill=COL[i // 3])
f.dot("ring", *g.at(2, v), 11, fill="none", edge="miss", thick=3)
f.text("r", g.px(2) + 12, g.py(v) - 34, "kohni", ink="miss", size=14, align="left")
f.snap("Jahan line mudti hai, wahi kohni hai: K = 2. Uske baad naya group jodne se bahut kam fayda mila.")

# Silhouette of one point that walks from its group to the other.
OWN, OTHER = [25, 30], [60, 65, 70]
f = Film("silhouette", "Ek point ka silhouette score", "Silhouette: apno ke paas, doosron se door", 3, h=200)
ax = Axes(f, 15, 75, 0, 1, left=10, right=310, top=78, bottom=78)
f.drop("axx", "axy")
m = Axes(f, -1, 1, 0, 1, left=40, right=280, top=164, bottom=164, id="m")
f.drop("my")
f.set("mx", thick=4)


def arc(a, b, lift):
    x, x2 = ax.px(a), ax.px(b)
    return [c for t in range(13) for c in (x + (x2 - x) * t / 12, 78 - lift * 4 * (t / 12) * (1 - t / 12))]


def place(p):
    a = [abs(p - q) for q in OWN]
    b = [abs(p - q) for q in OTHER]
    return sum(a) / len(a), sum(b) / len(b)


for i, q in enumerate(OTHER):
    f.put(f"b{i}", "curve", path=arc(20, q, 24 + 14 * i), edge="accent", thick=2, alpha=0)
for i, q in enumerate(OWN):
    f.put(f"a{i}", "curve", path=arc(20, q, -16 - 10 * i), edge="brand", thick=2, alpha=0)
for q in OWN + OTHER:
    f.dot(f"q{q}", ax.px(q), 78, 10, fill="brand" if q in OWN else "accent", text=q, size=12)
f.dot("p", ax.px(20), 78, 11, fill="brand", text=20, edge="text", size=12, thick=3)
for v, t in ((-1, "-1 galat"), (0, "0 had par"), (1, "1 sahi")):
    f.text(f"m{v}", m.px(v), 184, t, ink="soft", size=12)
    f.line(f"k{v}", m.px(v), 158, m.px(v), 170, color="line")
f.snap("Point 20 ko jaanchte hain (kaala ghera). Woh neele group mein hai, doosra group naarangi hai.")
a, b = place(20)
f.set(["a0", "a1"], alpha=1)
f.text("ta", 10, 122, f"a = {num(a, 1)}", ink="brand", size=14, align="left")
f.snap(f"Apne group se average doori: (5 + 10) / 2 = {num(a, 1)}. Isko a kehte hain.")
f.set(["b0", "b1", "b2"], alpha=1)
f.text("tb", 92, 122, f"b = {num(b, 1)}", ink="accent", size=14, align="left")
f.snap(f"Sabse paas ke doosre group se average doori: (40 + 45 + 50) / 3 = {num(b, 1)}. Yeh b hai.")
s = lambda a, b: (b - a) / max(a, b)
f.dot("s", m.px(s(a, b)), 164, 8, fill="good")
f.text("ts", 310, 122, f"s = {num(s(a, b))}", ink="good", size=15, align="right")
f.snap(f"s = ({num(b)} - {num(a, 1)}) / {num(b)} = {num(s(a, b))}. 1 ke paas hai, yaani point apni sahi jagah par hai.")


def move(p, color):
    a, b = place(p)
    f.set("p", x=ax.px(p), text=p)
    for i, q in enumerate(OTHER):
        f.set(f"b{i}", path=arc(p, q, 24 + 14 * i))
    for i, q in enumerate(OWN):
        f.set(f"a{i}", path=arc(p, q, -16 - 10 * i))
    f.set("ta", text=f"a = {num(a, 1)}")
    f.set("tb", text=f"b = {num(b, 1)}")
    f.set("s", x=m.px(s(a, b)), fill=color)
    f.set("ts", text=f"s = {num(s(a, b))}", ink=color)
    return a, b


a, b = move(46, "violet")
f.snap(f"Maano yeh point 46 par hota. Dono group lagbhag barabar door, toh score {num(s(a, b))}. Yeh do group ki had par khada hai.")
a, b = move(55, "miss")
f.snap(f"Aur 55 par? Doosra group zyada paas hai, score {num(s(a, b))}. 0 se kam matlab shayad galat group mein hai.")
