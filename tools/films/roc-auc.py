from kit import Film, num

ILL, WELL = [0.95, 0.85, 0.7, 0.45, 0.3], [0.8, 0.5, 0.35, 0.2, 0.1]
LINE = sorted([(s, 1) for s in ILL] + [(s, 0) for s in WELL], reverse=True)
POINTS = [(0, 0)]
for s, sick in LINE:
    a, b = POINTS[-1]
    POINTS.append((a, b + 1) if sick else (a + 1, b))


class Square:
    """The unit square of a ROC curve; counts of five on each side."""

    def __init__(self, f, left, top, side):
        self.left, self.top, self.side = left, top, side
        f.box("sq", left, top, side, side, fill="page")

    def at(self, a, b):
        return self.left + self.side * a / 5, self.top + self.side * (1 - b / 5)

    def curve(self, upto=10):
        """Always 11 points, the later ones wait at the last."""
        return [self.at(*POINTS[min(i, upto)]) for i in range(11)]


f = Film("curve-bane", "Ek-ek insaan se curve banta hai", "Curve haath se banao", 2, h=228)
q = Square(f, 130, 20, 176)
Y = lambda n: 18 + 21 * n
for n, (s, sick) in enumerate(LINE):
    f.dot(f"p{n}", 20, Y(n), 9, fill="accent" if sick else "brand", text="B" if sick else "t", size=12)
    f.text(f"s{n}", 36, Y(n), num(s), size=12, align="left")
f.text("yl", 98, 64, "TPR\n(pakde\nbeemar)", ink="soft", size=11)
f.text("xl", 306, 210, "FPR (jhoothe alarm) →", ink="soft", size=12, align="right")
f.text("o", 122, 204, "0", ink="soft", size=12)
f.text("one", 122, 22, "1", ink="soft", size=12)
f.line("h", 4, 5, 74, 5, color="text", thick=3)
f.curve("c", q.curve(0), color="good", thick=4)
f.dot("e", *q.at(0, 0), 6, fill="good", edge="white")
f.snap("10 log, score bade se chhota. B = beemar, t = theek. Kaali lakeer had hai, abhi sabse upar: kisi ko beemar nahi bola.")
for upto, say in [(2, "Had do kadam neeche: dono B nikle. Har B par curve ek kadam upar. 5 B hain, toh ek kadam 0.2."),
                  (3, "Agla 0.8 wala t hai, yaani jhootha alarm. Har t par curve daayein jaata hai."),
                  (6, "Phir B, t, B: upar, daayein, upar. Had 0.45 tak 4 beemar pakde, 2 jhoothe alarm."),
                  (8, "Had 0.3 par paanchon beemar pakde gaye, TPR 1. Keemat: 3 jhoothe alarm, FPR 0.6."),
                  (10, "Bache do t hain, toh seedha daayein. Aakhri kone (1, 1) par sabko beemar bol diya.")]:
    f.set("h", y=Y(upto) - 10.5, h=Y(upto) - 10.5)
    f.set("c", path=[v for p in q.curve(upto) for v in p])
    f.set("e", x=q.at(*POINTS[upto])[0], y=q.at(*POINTS[upto])[1])
    for n in range(10):
        f.set([f"p{n}", f"s{n}"], alpha=1 if n < upto else 0.35)
    f.snap(say)
f.line("d", *q.at(0, 0), *q.at(5, 5), color="soft", dashed=True)
f.text("dn", *q.at(3.6, 1.6), "sikka uchhalne\nwala model", ink="soft", size=12)
f.top("c", "e")
f.snap("Tirchhi line bina kuch jaane wala model hai. Curve jitna uske upar, baayein kone ki taraf, utna achha.")

# The area under it is a count of pairs.
f = Film("area-jode", "AUC: wahi jagah, wahi jode", "AUC: 2 tarah se nikaalo", 2, h=232)
q = Square(f, 96, 10, 180)
CELL = 36
for i in range(5):
    f.text(f"x{i}", 96 + CELL * (i + 0.5), 202, num(WELL[i]), size=12, ink="brand")
    f.text(f"y{i}", 90, 190 - CELL * (i + 0.5), num(ILL[i]), size=12, ink="accent", align="right")
f.text("xl", 186, 220, "theek log ke score", ink="brand", size=12)
f.text("yl", 32, 100, "beemar\nke score", ink="accent", size=12)
f.curve("c", q.curve(), color="good", thick=4)
f.snap("Wahi curve. Neeche 5 theek log, baayein 5 beemar, dono bade score se chhote ki taraf.")
under = [sum(s > w for s in ILL) for w in WELL]
area = [0.2 * u / 5 for u in under]
for i, u in enumerate(under):
    f.box(f"a{i}", 96 + CELL * i, 190 - CELL * u, CELL, CELL * u, num(area[i]), fill="goodSoft", edge="white", size=12)
f.top("c")
f.snap(f"Tareeka 1, jagah: har daayein kadam par ek patti. {' + '.join(num(a) for a in area)} = {num(sum(area))}.")
f.drop("a*")
for i in range(5):
    for j in range(5):
        win = ILL[j] > WELL[i]
        f.box(f"g{i}{j}", 96 + CELL * i + 1, 190 - CELL * (j + 1) + 1, CELL - 2, CELL - 2, fill="goodSoft" if win else "missSoft", text="" if win else "×", ink="miss", size=14)
f.top("c")
f.snap("Ab usi dabbe ko 25 khaanon mein kaato. Har khaana ek jodi hai: ek beemar, ek theek.")
for i in range(5):
    for j in range(5):
        f.set(f"g{i}{j}", alpha=0.35)
f.set("g12", alpha=1, fill="good", text="jeeta", ink="white", size=12)
f.set("g03", alpha=1, fill="miss", text="haara", ink="white", size=11)
f.set(["x1", "y2", "x0", "y3"], size=15)
f.snap("Beemar 0.7, theek 0.5: beemar aage, jodi jeeti. Beemar 0.45, theek 0.8: theek aage nikal gaya, jodi haari.")
f.set(["x1", "y2", "x0", "y3"], size=12)
for i in range(5):
    for j in range(5):
        win = ILL[j] > WELL[i]
        f.set(f"g{i}{j}", alpha=1, fill="good" if win else "missSoft", text="" if win else "×", ink="miss", size=14)
wins = sum(under)
f.snap(f"Tareeka 2, jode: 25 mein {wins} jeete, sab curve ke neeche. {wins} / 25 = {num(wins / 25)}. Jagah aur jode ka jawab ek hi.")
