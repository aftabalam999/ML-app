import math

from kit import Film, num

WORDS = ["Asha", "chai", "peeti"]
X = [[1, 0], [0, 1], [1, -1]]
mul = lambda x, W: [sum(a * r[j] for a, r in zip(x, W)) for j in (0, 1)]
Q = [mul(x, [[1, 1], [-1, 0]]) for x in X]
V = [mul(x, [[1, 2], [2, 0]]) for x in X]
SCORE = [[sum(a * b for a, b in zip(q, k)) for k in X] for q in Q]
SCALED = [[v / math.sqrt(2) for v in r] for r in SCORE]


def soft(r):
    e = [0 if v is None else math.exp(v) for v in r]
    return [v / sum(e) for v in e]


W = [soft(r) for r in SCALED]
new = [sum(w * v[j] for w, v in zip(W[2], V)) for j in (0, 1)]
new = [round(v * 4) / 4 for v in new]  # the text goes on with weights 0.50, 0.25, 0.25
assert new == [0.75, 1.5]

# Two hands for a place: slow and fast (d = 4).
f = Film("ghadi", "Do sui se har jagah ka alag nishaan", "Embedding aur positional encoding", 4, h=196)
R = 52
C = [(84, 80), (236, 80)]
for k, (x, y) in enumerate(C):
    f.dot(f"c{k}", x, y, R, fill="page", edge="edge")
    f.line(f"z{k}", x, y - R, x, y - R + 8, color="soft", thick=2)
    f.line(f"s{k}", x, y, x, y - R + 12, color=("brand", "accent")[k], thick=5)
    f.dot(f"m{k}", x, y, 4, fill="text")
f.text("n0", 84, 12, "joda 1: tez", ink="brand", size=13)
f.text("n1", 236, 12, "joda 2: dheere", ink="accent", size=13)
f.box("p", 110, 144, 100, 24, "", fill="violetSoft", ink="violet", size=13)
f.text("v", 160, 183, "", size=14)


def place(pos, say):
    pe = []
    for k, (x, y) in enumerate(C):
        a = pos / 10000 ** (2 * k / 4)
        f.set(f"s{k}", w=x + (R - 12) * math.sin(a), h=y - (R - 12) * math.cos(a))
        pe += [math.sin(a), math.cos(a)]
    f.set("p", text=f"jagah {pos}")
    f.set("v", text="[" + ", ".join(num(v) for v in pe) + "]")
    f.snap(say)


place(0, "Jagah 0: dono sui seedhi upar. Neeche ke chaar numbers inhi do sui ki jagah hain (sin, cos).")
place(1, "Jagah 1: tez sui ghoom gayi. Dheeri sui itni kam hili ki dikhti nahi.")
place(2, "Jagah 2: tez sui aur aage. Har shabd ki jagah ka apna nishaan, jo embedding mein jud jaata hai.")
place(6, "Jagah 6: tez sui ghoom kar lagbhag wapas upar. Akeli sui se yeh jagah 0 jaisi lagegi.")
place(100, "Jagah 100: ab dheeri sui bhi saaf hil chuki hai. Isliye tez aur dheeri, dono sui chahiye.")

# Three tokens through one block.
f = Film("block", "Ek block ke andar teen shabdon ka safar", "Feed-forward: har shabd akela sochta hai", 2, h=258)
XS = [66, 146, 226]
LANES = [("at", 50, 58, "violetSoft"), ("n1", 120, 24, "page"), ("ff", 156, 52, "goodSoft"), ("n2", 220, 24, "page")]
for id, y, h, fill in LANES:
    f.box(id, 30, y, 232, h, fill=fill, edge="edge", thick=1.5)
NAMES = {"at": ("atn", "attention", 79, "violet"), "n1": ("n1n", "jodo,\nnormalize", 132, "soft"), "ff": ("ffn", "FFN", 182, "good"), "n2": ("n2n", "jodo,\nnormalize", 232, "soft")}
for id, text, y, ink in NAMES.values():
    f.text(id, 318, y, text, ink=ink, size=11, align="right")
for i, w in enumerate(WORDS):
    f.dot(f"t{i}", XS[i], 22, 20, fill="brand", text=w, size=12)
f.snap("Teen shabd block mein jaane ko taiyaar hain. Embedding mein jagah ka nishaan pehle hi jud chuka hai.")
for i in range(3):
    for j in range(3):
        if i != j:
            a, b = XS[i], XS[j]
            up = -26 if i < j else 26
            f.curve(f"l{i}{j}", [(a + (b - a) * t / 12, 79 + up * 4 * (t / 12) * (1 - t / 12) * (0.75 if abs(i - j) == 1 else 1)) for t in range(13)], color="violet", thick=1 + 7 * W[i][j], alpha=0.75)
    f.set(f"t{i}", y=79)
f.top("t0", "t1", "t2")
f.snap("Attention: yahan shabd aapas mein baat karte hain. \"peeti\" ne aadha dhyaan Asha par diya. Uska naya vector: [0.75, 1.5].")
f.drop("l*")
for i in range(3):
    f.set(f"t{i}", y=132)
    f.curve(f"r{i}", [(XS[i] - 22, 24), (XS[i] - 30, 40), (XS[i] - 32, 78), (XS[i] - 30, 116), (XS[i] - 21, 128)], color="accent", thick=2.5)
total = [a + b for a, b in zip(X[2], new)]
f.snap(f"Residual: orange raaste se purana x bhi aakar jud gaya. \"peeti\": [1, -1] + [0.75, 1.5] = [{num(total[0])}, {num(total[1])}]. Phir LayerNorm.")
f.drop("r*")
for i in range(3):
    f.box(f"b{i}", XS[i] - 34, 160, 68, 44, fill="white", edge="good", thick=2)
    f.set(f"t{i}", y=182, fill="good")
f.top("t0", "t1", "t2")
f.snap("FFN: ab har shabd apne kamre mein akela guzarta hai. Koi baat-cheet nahi, par teeno ke liye weights wahi hain.")
f.drop("b*")
for i in range(3):
    f.set(f"t{i}", y=232, fill="brandDeep")
    f.curve(f"r{i}", [(XS[i] - 21, 136), (XS[i] - 31, 150), (XS[i] - 33, 182), (XS[i] - 31, 214), (XS[i] - 21, 228)], color="accent", thick=2.5)
f.snap("Phir se jodo aur normalize. Ek block poora: pehle sabki baat suni, phir akele socha.")
f.drop("r*")
for i in range(3):
    f.set(f"t{i}", y=22)
f.curve("up", [(20, 232), (10, 226), (8, 200), (8, 60), (10, 32), (18, 22)], color="brandDeep", thick=3)
f.arrow("up2", 18, 22, 42, 22, color="brandDeep", thick=3)
f.box("x6", 276, 10, 40, 24, "x 6", fill="brandDeep", ink="white", size=13)
f.snap("Yahi nateeja agle block ka input hai. Paper mein aise 6 block the: dhaancha wahi, par har block ke weights apne.")

# The mask on the same scores.
f = Film("mask", "Mask: aage ke shabd mat dekho", "Decoder: mask aur cross-attention", 3, h=196)
f.text("h", 6, 12, "score (√2 ke baad)", ink="soft", size=12, align="left")
for i, w in enumerate(WORDS):
    f.text(f"c{i}", 120 + 80 * i, 34, w, size=13)
    f.text(f"r{i}", 6, 68 + 44 * i, w, size=13, align="left")
    for j in range(3):
        f.box(f"m{i}{j}", 83 + 80 * j, 49 + 44 * i, 74, 38, num(SCALED[i][j]), fill="violetSoft", size=14)
f.text("s", 200, 186, "", ink="soft", size=12)
f.snap("Har row ek shabd hai jo dhyaan de raha hai. Column batata hai kis par. Yeh decoder ke score hain.")


def fill(rows, name):
    f.set("h", text=name)
    for i, r in enumerate(rows):
        for j, v in enumerate(r):
            f.set(f"m{i}{j}", text=num(v), fill="violet" if v > 0.4 else "violetSoft" if v > 0 else "page", ink="white" if v > 0.4 else "text" if v > 0 else "soft", edge="none")


fill(W, "dhyaan, bina mask")
f.set(["m01", "m02", "m12"], edge="miss", thick=3)
f.snap("Bina mask: \"Asha\" ki row aage ke \"chai\" aur \"peeti\" ko bhi dekh rahi hai. Agla shabd batana tha, yeh toh nakal hui.")
masked = [[v if j <= i else None for j, v in enumerate(r)] for i, r in enumerate(SCALED)]
f.set("h", text="score, mask ke baad")
for i, r in enumerate(masked):
    for j, v in enumerate(r):
        f.set(f"m{i}{j}", text="-inf" if v is None else num(v), fill="missSoft" if v is None else "violetSoft", ink="miss" if v is None else "text", edge="none")
f.snap("Ilaaj: softmax se PEHLE aage wale khaane minus infinity kar do. Score ka upar wala tikona band.")
fill([soft(r) for r in masked], "dhyaan, mask ke baad")
f.set("s", text="har row ka jod 1")
f.snap("Ab softmax lagao: aage ka dhyaan 0 ho gaya, aur har row ka jod phir bhi 1. Har shabd sirf khud ko aur peeche dekhta hai.")
