from kit import Film, num

# 200 people, 40 ill: a dot stands for five of them.
CELL = {"TN": (140, 0, 0), "FP": (20, 1, 0), "FN": (10, 0, 1), "TP": (30, 1, 1)}
f = Film("chaar-khaane", "200 log chaar khaanon mein kaise jaate hain", "Haath se ek hisaab", 1, h=226)
X0, Y0, WIDE, HIGH = 66, 32, 122, 84
spot = lambda c, r: (X0 + c * (WIDE + 6), Y0 + r * (HIGH + 6))
dots = []
for name, (n, c, r) in CELL.items():
    for i in range(n // 5):
        dots.append((f"d{name}{i}", name, i))
healthy = [d for d in dots if d[1] in ("TN", "FP")]
ill = [d for d in dots if d[1] in ("TP", "FN")]
for n, (id, *_ ) in enumerate(healthy):
    f.dot(id, 32 + 18 * (n % 8), 70 + 18 * (n // 8), 7, fill="brand")
for n, (id, *_ ) in enumerate(ill):
    f.dot(id, 226 + 18 * (n % 4), 70 + 18 * (n // 4), 7, fill="accent")
f.text("a", 95, 44, "160 theek", ink="brand", size=14)
f.text("b", 253, 44, "40 beemar", ink="accent", size=14)
f.text("k", 160, 214, "1 gola = 5 log", ink="soft", size=12)
f.snap("200 log jaanch ke liye aaye. Sach mein 40 beemar hain, 160 theek.")
f.drop("a", "b", "k")
f.text("c0", X0 + WIDE / 2, 11, "model: theek", size=12)
f.text("c1", X0 + WIDE * 1.5 + 6, 11, "model: beemar", size=12)
f.text("r0", 4, Y0 + HIGH / 2, "asli\ntheek", size=12, ink="brand", align="left")
f.text("r1", 4, Y0 + HIGH * 1.5 + 6, "asli\nbeemar", size=12, ink="accent", align="left")
for name, (n, c, r) in CELL.items():
    x, y = spot(c, r)
    f.box(f"q{name}", x, y, WIDE, HIGH, fill="goodSoft" if name[0] == "T" else "missSoft", edge="none", thick=3)
    f.text(f"t{name}", x + 8, y + 12, f"{name} = {n}", size=13, align="left", ink="good" if name[0] == "T" else "miss")
for id, name, i in dots:
    x, y = spot(*CELL[name][1:])
    f.set(id, x=x + 13 + 16 * (i % 7), y=y + 30 + 14.5 * (i // 7), w=6)
    f.top(id)
f.snap("Model ne har ek par faisla diya. Hara khaana = sahi, laal = galat. 50 ko beemar bola, unmein 30 hi sach mein the.")
f.text("s", 160, 217, "", size=14)


def light(names, text, say):
    for n in CELL:
        on = n in names
        f.set(f"q{n}", edge="text" if on else "none", alpha=1 if on else 0.35)
        f.set([f"t{n}"] + [d[0] for d in dots if d[1] == n], alpha=1 if on else 0.2)
    f.set("s", text=text)
    f.snap(say)


TN, FP, FN, TP = (CELL[k][0] for k in ("TN", "FP", "FN", "TP"))
light(["TN", "TP"], f"accuracy = (30 + 140) / 200 = {num((TP + TN) / 200)}", "Accuracy dono hare khaane jodti hai. 0.85 achha lagta hai, par dekho kitna bada hissa sirf TN ka hai.")
light(["FP", "TP"], f"precision = 30 / 50 = {num(TP / (TP + FP))}", "Precision sirf daayan column dekhti hai: jinhe beemar bola, unmein kitne sach mein the. Har 10 alarm mein 4 jhoothe.")
light(["FN", "TP"], f"recall = 30 / 40 = {num(TP / (TP + FN))}", "Recall sirf neeche wali row dekhta hai: jo beemar the, unmein kitne pakde. Har 4 mein 1 chhoot gaya.")

# The threshold slides; twelve people with made-up scores, at 0.5 the counts of the lesson's code.
ILL, WELL = [0.92, 0.74, 0.43, 0.28], [0.05, 0.1, 0.15, 0.21, 0.33, 0.37, 0.47, 0.61]
f = Film("had-ka-sauda", "Had khiskao: aksar ek badhe, doosra ghate", "Kaunsa naap kab", 2, h=188)
x = lambda v: 14 + 292 * v
f.box("z", x(0.5), 24, x(1) - x(0.5), 74, fill="accentSoft")
f.line("ax", x(0), 98, x(1), 98, color="edge")
for i, v in enumerate(ILL):
    f.dot(f"i{i}", x(v), 46, 9, fill="accent", text="B", size=12)
for i, v in enumerate(WELL):
    f.dot(f"w{i}", x(v), 77, 7, fill="brand", text="t", size=11)
f.text("k0", x(0), 110, "score 0", ink="soft", size=12, align="left")
f.text("k1", x(1), 110, "1", ink="soft", size=12, align="right")
f.line("c", x(0.5), 20, x(0.5), 102, color="text", thick=3)
f.text("cn", x(0.5), 10, "", size=13)
for n, name in enumerate(["precision", "recall"]):
    y = 128 + 32 * n
    f.text(f"n{n}", 76, y + 11, name, size=13, align="right")
    f.box(f"g{n}", 84, y, 180, 22, fill="page")
    f.box(f"b{n}", 84, y, 0, 22, fill=["violet", "good"][n])
    f.text(f"v{n}", 312, y + 11, "", size=15, align="right")
for had, say in [(0.5, "12 log, B = beemar, t = theek (score banaye hue). Had 0.5 ke daayein sabko beemar bola: 2 B pakde, 2 chhoote, 1 jhootha alarm."),
                 (0.4, "Had neeche laao: ek aur B pakda gaya, recall badha. Par ek aur t bhi phans gaya, precision ghati."),
                 (0.25, "Aur neeche: chaaron B pakde, recall 1. Par ab har doosra alarm jhootha hai."),
                 (0.8, "Ab had bahut upar: jo ek pakda woh sahi, precision 1. Par 4 mein 3 beemar chhoot gaye."),]:
    tp, fp = sum(v >= had for v in ILL), sum(v >= had for v in WELL)
    f.set("z", x=x(had), w=x(1) - x(had))
    f.set("c", x=x(had), w=x(had))
    f.set("cn", x=x(had), text=f"had {num(had)}")
    for n, v in enumerate((tp / (tp + fp), tp / 4)):
        f.set(f"b{n}", w=180 * v)
        f.set(f"v{n}", text=num(v))
    for i, v in enumerate(ILL):
        f.set(f"i{i}", edge="none" if v >= had else "miss", thick=3)
    f.snap(say)
