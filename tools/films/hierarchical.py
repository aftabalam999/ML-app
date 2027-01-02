from kit import GROUP, PALE, Axes, Film, num

# Five prices, average linkage, worked out as the algorithm does.
P = [10, 12, 20, 25, 40]


def average(a, b):
    return sum(abs(x - y) for x in a for y in b) / (len(a) * len(b))


groups, joins = [[p] for p in P], []
while len(groups) > 1:
    v, a, b = min((average(a, b), a, b) for i, a in enumerate(groups) for b in groups[i + 1:])
    groups = sorted([g for g in groups if g not in (a, b)] + [a + b])
    joins.append((v, a, b))


def tree(f, ax):
    """The four joins as paths: [(path, height, middle)]"""
    top = {(p,): (ax.px(p), 0) for p in P}
    out = []
    for v, a, b in joins:
        (x1, y1), (x2, y2) = top[tuple(a)], top[tuple(b)]
        out.append([x1, ax.py(y1), x1, ax.py(v), x2, ax.py(v), x2, ax.py(y2)])
        top[tuple(a + b)] = ((x1 + x2) / 2, v)
    return out


def flat(path, y):
    return [c if i % 2 == 0 else y for i, c in enumerate(path)]


def stage(name, title, part, at):
    f = Film(name, title, part, at, h=226)
    ax = Axes(f, 8, 42, 0, 26, "", "doori", left=34, right=310, bottom=190)
    for v in (0, 5, 10, 15, 20, 25):
        ax.tick(f"y{v}", y=v)
    f.text("xl", 310, 218, "daam (rupaye)", ink="soft", size=12, align="right")
    return f, ax


f, ax = stage("ped-banna", "5 daam se ped kaise banta hai", "Haath se poora ped", 2)
paths = tree(f, ax)
for i, p in enumerate(paths):
    f.put(f"j{i}", "curve", path=flat(p, 190 if i < 2 else p[1]), edge="brand", thick=3, alpha=0)
for p in P:
    f.dot(f"p{p}", ax.px(p), 200, 9, fill="soft", text=p, size=11)
f.snap("5 daam, 5 alag group. Har kadam par sirf ek kaam: sabse paas ke do group jodo.")


def join(i):
    v, a, b = joins[i]
    f.set([f"j{k}" for k in range(4)], edge="brand", thick=3)
    f.set(f"j{i}", path=paths[i], alpha=1, edge="good", thick=4)
    x = (paths[i][2] + paths[i][4]) / 2
    f.text(f"v{i}", x, paths[i][3] - 10, num(v), ink="good", size=13)
    f.set([f"p{p}" for p in P], fill="soft")
    f.set([f"p{p}" for p in a + b], fill="good")


join(0)
f.snap("Jod 1: 10 aur 12 sabse paas hain, doori 2. Unke beech ka pul 2 ki oonchai par banta hai.")
join(1)
f.snap("Jod 2: ab sabse paas 20 aur 25 hain, doori 5. Pul thoda upar bana.")
x = (paths[1][2] + paths[1][4]) / 2
y = ax.py(5)
a, b = (paths[0][2] + paths[0][4]) / 2, ax.px(40)
n1, n2 = joins[2][0], average([20, 25], [40])
f.set([f"p{p}" for p in P], fill="soft")
f.drop("v0", "v1")
f.set(["j0", "j1"], edge="brand", thick=3)
f.line("c1", a, ax.py(2) - 3, x, y - 3, color="good", thick=3, dashed=True)
f.line("c2", x, y - 3, b, 188, color="miss", thick=3, dashed=True)
f.text("t1", (a + x) / 2 - 8, 130, num(n1), ink="good", size=14)
f.text("t2", (b + x) / 2 + 14, 140, num(n2), ink="miss", size=14)
f.snap(f"Beech wala group kisse jude? Baayein se average doori {num(n1)}, 40 se {num(n2)}. Chhoti doori jeetegi.")
f.drop("c1", "c2", "t1", "t2")
join(2)
f.snap(f"Jod 3: {num(n1)} par dono jodiyan mil gayi. 40 ab bhi akela hai.")
join(3)
f.set("v2", x=f.stage["v2"]["x"] - 26)
f.snap(f"Jod 4: aakhir mein 40 bhi juda, {num(joins[3][0])} par. 5 points, 4 jod, ped poora. Upar milna matlab door hona.")

f, ax = stage("ped-kaatna", "Ped ko alag oonchai par kaato", "Dendrogram padhna aur kaatna", 2)
for i, p in enumerate(paths):
    f.put(f"j{i}", "curve", path=p, edge="soft", thick=3)
for p in P:
    f.dot(f"p{p}", ax.px(p), 200, 9, fill="soft", text=p, size=11)
f.snap("Yeh poora ped hai. Ab ek seedhi line se isko kaatenge. Line se neeche jo juda hai, woh ek group.")


def cut(v):
    left = [[p] for p in P]
    for h, a, b in joins:
        if h < v:
            left = sorted([g for g in left if g not in (a, b)] + [a + b])
    for k, g in enumerate(left):
        f.set([f"p{p}" for p in g], fill=GROUP[k])
        for i, (h, a, b) in enumerate(joins):
            if set(a + b) <= set(g):
                f.set(f"j{i}", edge=GROUP[k])
    for i, (h, a, b) in enumerate(joins):
        if h > v:
            f.set(f"j{i}", edge="edge")
    if "cut" not in f.stage:
        f.line("cut", 34, ax.py(v), 310, ax.py(v), color="miss", thick=3, dashed=True)
        f.text("n", 284, 0, "", ink="miss", size=14, align="right")
    f.set("cut", y=ax.py(v), h=ax.py(v))
    f.set("n", y=ax.py(v) - 11, text=f"{len(left)} group")
    return len(left)


n = cut(3)
f.snap(f"3 par kaato: sirf 10 aur 12 jude rahe, baaki akele. {n} group.")
n = cut(8)
f.snap(f"Line upar le jao, 8 par: ab 20 aur 25 bhi saath. {n} group.")
n = cut(15)
f.snap(f"15 par: pehle chaar saath, 40 alag. {n} group. Ped wahi, bas kaatne ki oonchai badli.")
hi, lo = joins[3][0], joins[2][0]
f.box("gap", 35, ax.py(hi), 274, ax.py(lo) - ax.py(hi), fill="goodSoft")
f.stage = {"gap": f.stage.pop("gap"), **f.stage}
f.text("g", 114, ax.py((lo + hi) / 2) - 12, f"{num(lo)} se {num(hi)}", ink="good", size=13, align="left")
f.snap("Kahan kaatein? Aksar wahan jahan do jod ke beech sabse lamba khaali faasla ho. Yahan woh 2 group bolta hai.")

# Linkage: two groups, four pairs.
A, B = [10, 12], [20, 25]
f = Film("linkage", "Do group ki doori: kiski kisse?", "Do group ki doori: linkage", 3, h=170)
ax = Axes(f, 9, 26, 0, 1, left=20, right=300, top=32, bottom=32)
f.drop("axx", "axy")
pairs = [(a, b) for a in A for b in B]
for i, (a, b) in enumerate(pairs):
    f.line(f"l{i}", ax.px(a), 64 + 22 * i, ax.px(b), 64 + 22 * i, color="soft", thick=3, alpha=0)
for p in A + B:
    f.line(f"g{p}", ax.px(p), 44, ax.px(p), 138, color="edge", thick=1.5, dashed=True, alpha=0)
    f.dot(f"p{p}", ax.px(p), 30, 12, fill="brand" if p in A else "accent", text=p)
f.text("n1", (ax.px(10) + ax.px(12)) / 2, 9, "group P", ink="brand", size=12)
f.text("n2", (ax.px(20) + ax.px(25)) / 2, 9, "group Q", ink="accent", size=12)
f.snap("P mein 2 points, Q mein 2. Do group ki doori kaunse points se naapein?")
f.set("l*" if 0 else [f"l{i}" for i in range(4)], alpha=1)
f.set([f"g{p}" for p in A + B], alpha=1)
for i, (a, b) in enumerate(pairs):
    f.box(f"v{i}", (ax.px(a) + ax.px(b)) / 2 - 14, 55 + 22 * i, 28, 18, b - a, fill="white", size=13)
f.snap("Chaar jodiyan banti hain, toh chaar dooriyan: 10, 15, 8, 13. Linkage batata hai kaunsi lein.")
f.text("r", 160, 156, "", size=15)
for name, value, pick, say in [
    ("single", min(b - a for a, b in pairs), min, "single: sabse paas wali jodi, 12 aur 20. Doori {v}. Ek paas ka point bhi kaafi hai, isliye zanjeer ban sakti hai."),
    ("complete", max(b - a for a, b in pairs), max, "complete: sabse door wali jodi, 10 aur 25. Doori {v}. Isse group chhote aur kase hue bante hain."),
    ("average", average(A, B), None, "average: chaaron ka average, (10 + 15 + 8 + 13) / 4 = {v}. Beech ka raasta.")]:
    for i, (a, b) in enumerate(pairs):
        on = pick is None or b - a == value
        f.set(f"l{i}", edge="good" if on else "edge", thick=4 if on else 2)
        f.set(f"v{i}", ink="good" if on else "soft")
    f.set("r", text=f"{name} = {num(value)}", ink="good")
    f.snap(say.format(v=num(value)))
