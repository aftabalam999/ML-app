import math
from collections import Counter

from kit import Film, num


def softmax(s, t=1.0):
    e = [math.exp(v / t) for v in s]
    return [v / sum(e) for v in e]


# The bigram model of the lesson: count what comes after each letter.
TEXT = "hello world"
PAIRS = list(zip(TEXT, TEXT[1:]))
after = lambda c: Counter(b for a, b in PAIRS if a == c)
f = Film("jode", "\"hello world\" se agla akshar kaise seekha", "Bigram ka hisaab", 2, h=200)
W = 28
x = lambda i: 7 + W * i
for i, c in enumerate(TEXT):
    f.box(f"c{i}", x(i), 24, W - 3, 32, "_" if c == " " else c, fill="page", size=16)
f.snap(f"Yeh hai poora training data. Har akshar ke liye sawaal: iske baad kya aaya? Kul {len(PAIRS)} jode. (_ matlab khaali jagah.)")


def show(ch, color):
    for i in range(len(TEXT)):
        f.set(f"c{i}", fill="page", ink="text")
    for i, (a, b) in enumerate(PAIRS):
        if a == ch:
            f.set(f"c{i}", fill="violet", ink="white")
    for n, i in enumerate([i for i, (a, b) in enumerate(PAIRS) if a == ch]):
        f.curve(f"h{n}", [(x(i) + 12 + W * t / 12, 22 - 14 * 4 * (t / 12) * (1 - t / 12)) for t in range(13)], color=color, thick=3)


def bars(ch):
    got = after(ch)
    for n, (b, k) in enumerate(got.items()):
        p = k / sum(got.values())
        f.text(f"bn{n}", 78, 92 + 28 * n, "_" if b == " " else b, size=16)
        f.box(f"bb{n}", 94, 82 + 28 * n, 150 * p, 20, "", fill="brand")
        f.text(f"bv{n}", 94 + 150 * p + 8, 92 + 28 * n, f"{k}/{sum(got.values())}", align="left")
    f.text("bt", 8, 92, f"{ch} ke baad", ink="violet", size=12, align="left") if "bt" not in f.stage else f.set("bt", text=f"{ch} ke baad")
    return -sum(k / sum(got.values()) * math.log(k / sum(got.values())) for k in got.values())


show("l", "violet")
f.snap("\"l\" 3 baar aaya. Uske baad ek baar l, ek baar o, ek baar d.")
loss = bars("l")
f.text("ls", 306, 180, f"loss {num(loss, 2)}0" if num(loss, 2) == "1.1" else f"loss {num(loss)}", ink="miss", size=14, align="right")
f.snap("Toh l dekh kar teeno ki chance 1/3. Model isse zyada pakka ho hi nahi sakta: -log(1/3) = 1.10.")
f.drop("h*", "b*")
show("o", "violet")
loss = bars("o")
f.set("ls", text=f"loss {num(loss)}")
f.snap("\"o\" 2 baar aaya: ek baar khaali jagah, ek baar r. Aadhi-aadhi chance, loss 0.69.")
f.drop("h*", "b*")
show("w", "violet")
loss = bars("w")
f.set("ls", text=f"loss {num(loss)}", ink="good")
f.snap("\"w\" ke baad hamesha o hi aaya. Chance 1, loss 0. Is data mein baaki akshar bhi aise hi hain.")
f.drop("h*", "b*")
for i in range(len(TEXT)):
    f.set(f"c{i}", fill="page", ink="text")
cost = [-math.log(after(a)[b] / sum(after(a).values())) for a, b in PAIRS]
for i, c in enumerate(cost):
    f.text(f"v{i}", x(i) + 12, 166 - 60 * c - 10, f"{c:.1f}" if c else "0", size=12, ink="miss" if c else "good")
    f.box(f"bar{i}", x(i) + 2, 166 - 60 * c, W - 7, 60 * c, "", fill="miss")
f.line("z", 4, 166, 290, 166, color="edge")
avg = sum(cost) / len(cost)
f.set("ls", text=f"average loss {num(avg)}", y=186, ink="text")
f.snap(f"Har jode ka loss. Average {num(avg)}, isse neeche yeh model nahi jaata. Loss ghatana ho toh ek se zyada akshar peeche dekho.")

# Temperature on the three scores of the lesson.
SCORE, WORDS = [2, 1, 0], ["piyo", "do", "hai"]
f = Film("temperature", "Temperature ka knob ghumao", "Score se token tak: temperature, top-k, top-p", 2, h=205)
f.line("kn", 64, 190, 256, 190, color="edge", thick=5)
knob = lambda t: 64 + 192 * (t - 0.2) / 1.8
f.text("kl", 44, 190, "thanda", ink="brand", size=12, align="right")
f.text("kr", 276, 190, "garam", ink="miss", size=12, align="left")
f.dot("kd", knob(1), 190, 9, fill="violet")
f.bars("b", softmax(SCORE), WORDS, 56, 142, 56, 110, top=1, gap=20)
f.text("t", 312, 10, "T = 1", ink="violet", size=15, align="right")


def turn(t):
    for i, p in enumerate(softmax(SCORE, t)):
        f.set_bar("b", i, p)
    f.set("kd", x=knob(t))
    f.set("t", text=f"T = {num(t)}")


f.snap("Score 2, 1, 0 (shabd namoona hain). T = 1 par chance 0.67, 0.24, 0.09. Ab neeche wala knob ghumate hain.")
turn(0.5)
f.snap("T = 0.5: score ko 0.5 se bhaag diya, farq dugna ho gaya. Bada aur bada hua. Jawab pakka, lagbhag ek jaisa.")
turn(0.2)
f.snap("T = 0.2: lagbhag hamesha pehla hi token niklega. Yeh greedy jaisa ho gaya.")
turn(2)
f.snap("T = 2: sab kareeb aa gaye. Ab \"hai\" bhi kabhi nikal sakta hai. Jawab naya, par kabhi bekaar.")
turn(1)
f.snap("Dhyaan do: kram kabhi nahi badla, \"piyo\" har baar sabse upar. Temperature ne sirf farq badhaya ya ghataya.")

# Top-k cuts by count, top-p by sum.
SURE, LOST = [0.50, 0.20, 0.15, 0.10, 0.05], [0.90, 0.05, 0.03, 0.01, 0.01]


def keep(p, top):
    total = 0
    for n, v in enumerate(p, 1):
        total += v
        if total >= top - 1e-9:
            return n, total


f = Film("top-p", "Top-p kitne token rakhega?", "Score se token tak: temperature, top-k, top-p", 5, h=190)
BAR = 296
f.bars("b", SURE, ["A", "B", "C", "D", "E"], 24, 110, 42, 78, top=1, gap=16)
f.snap("5 token aur unki chance, bade se chhote. Neeche wale kam chance ke hain, kabhi nikal aaye toh line bigad sakti hai.")
f.box("rail", 12, 142, BAR, 24, "", fill="page", edge="edge", thick=1.5)
f.line("pl", 12 + BAR * 0.8, 130, 12 + BAR * 0.8, 141, color="violet", thick=3)
f.line("pm", 12 + BAR * 0.8, 167, 12 + BAR * 0.8, 174, color="violet", thick=3)
f.text("pt", 12 + BAR * 0.8, 182, "p = 0.8", ink="violet", size=12)


def fill(p, upto):
    left = 12
    for i in range(upto):
        wide = BAR * p[i]
        if f"r{i}" not in f.stage:
            f.box(f"r{i}", left, 142, wide, 24, "ABCDE"[i], fill="good", ink="white", size=12)
        else:
            f.set(f"r{i}", x=left, w=wide)
        left += wide
        f.set(f"b{i}", fill="good")
    f.top("pl")


fill(SURE, 2)
f.snap(f"Top-p, p = 0.8: upar se jodte jaao. A aur B mila kar {num(sum(SURE[:2]))}, abhi 0.8 tak nahi pahunche.")
n, total = keep(SURE, 0.8)
fill(SURE, n)
for i in range(n, 5):
    f.set(f"b{i}", fill="edge")
    f.cross(f"x{i}", 24 + 58 * i + 21, 84 - 78 * SURE[i], 12)
f.snap(f"C joda toh {num(total)}, seema paar. Bas, {n} token rakhe. D aur E bahar. Ab inhi {n} mein se ek chunenge.")
f.drop("x*", "r*")
for i, v in enumerate(LOST):
    f.set_bar("b", i, v, fill="brand")
n2, total2 = keep(LOST, 0.8)
fill(LOST, n2)
for i in range(n2, 5):
    f.set(f"b{i}", fill="edge")
f.snap(f"Ab model ko pakka pata hai: A akela {num(LOST[0])}. Top-p ne sirf {n2} token rakha.")
for i in range(3):
    f.set(f"b{i}", fill="accent")
f.drop("r*", "pl", "pm", "pt")
f.line("k", 24, 142, 24 + 58 * 2 + 42, 142, color="accent", thick=4)
f.text("kt", 103, 158, "top-k, k = 3: hamesha 3", ink="accent")
f.snap("Top-k = 3 yahan bhi 3 hi rakhta, B aur C bhi, jinki chance na ke barabar hai. Yahi dono ka farq hai.")
