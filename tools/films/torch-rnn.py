import math

from kit import Axes, Film, num

# One number of memory: W1 = 0.5, W2 = 0.8, b = 0. First input 1, then only 0.
XS = [1, 0, 0, 0]
H = [0.0]
for x in XS:
    H.append(math.tanh(0.5 * x + 0.8 * H[-1]))
assert [round(h, 3) for h in H[1:]] == [0.462, 0.354, 0.276, 0.217]
f = Film("yaad-fade", "Ek hi cell, har step par nayi yaad", "Haath se: yaad fade hoti hui", 2, h=232)
col = lambda t: 42 + 72 * (t - 1) + 20
for t, x in enumerate(XS, 1):
    f.dot(f"x{t}", col(t), 22, 13, fill="brandSoft", edge="brand", text=x, ink="brand", size=14)
    f.text(f"s{t}", col(t), 207, f"step {t}", ink="soft", size=12)
f.text("xn", 4, 22, "input", ink="soft", size=12, align="left")
f.line("base", 36, 196, 312, 196, color="edge")
f.text("hn", 4, 184, "yaad", ink="violet", size=12, align="left")
f.box("cell", col(1) - 30, 56, 60, 38, "RNN\ncell", fill="accent", ink="white", size=13)
f.text("calc", 172, 225, "", size=13)
f.snap("Chaar step ki line: pehla input 1, baaki 0. Cell ek hi hai, aur uski yaad abhi 0 hai.")
SAY = ["Step 1: cell ne 1 padha. 0.5 se guna, phir tanh. Yaad {h} bani.",
       "Wahi cell, wahi weights, agla step. Naya input 0 hai, par pichhli yaad {p} bhi andar aati hai. Nayi yaad {h}.",
       "Phir se: 0.8 x {p}, phir tanh. Yaad {h} reh gayi.",
       "Step 4: yaad {h}. Naya kuch nahi aaya, phir bhi pehli baat fade ho rahi hai. Yahi RNN ki kamzori hai."]
for t, x in enumerate(XS, 1):
    f.set("cell", x=col(t) - 30)
    for k in range(1, 5):
        f.set(f"x{k}", fill="brand" if k == t else "brandSoft", ink="white" if k == t else "brand")
    f.drop("i*", "p*")
    f.arrow("in", col(t), 37, col(t), 54, color="brand", thick=2.5)
    high = 150 * H[t]
    f.box(f"h{t}", col(t) - 20, 196 - high, 40, high, num(H[t], 3), fill="violet", ink="white", size=12)
    if t > 1:
        f.arrow("prev", col(t - 1) - 2, 194 - 150 * H[t - 1], col(t) - 33, 84, color="violet", thick=2.5)
        f.set(f"h{t - 1}", fill="violetSoft", ink="violet")
    f.set("calc", text=f"tanh(0.5 x {x} + 0.8 x {num(H[t - 1], 3)}) = {num(H[t], 3)}")
    f.snap(SAY[t - 1].format(h=num(H[t], 3), p=num(H[t - 1], 3)))

# The gradient on its way back through 10 steps.
f = Film("gradient-peeche", "Galti ka sandesh 10 step peeche", "Kamzori: vanishing aur exploding gradient", 2, h=186)
N = 10
bar = lambda k: 8 + 31 * k
for k in range(N):
    f.box(f"g{k}", bar(k), 150, 25, 0, fill="brand")
    f.text(f"s{k}", bar(k) + 12.5, 160, k + 1, ink="soft", size=11)
f.text("first", 8, 176, "pehla shabd", ink="soft", size=11, align="left")
f.text("last", 312, 176, "galti yahan nikli", ink="miss", size=11, align="right")
f.text("t", 8, 12, "", size=14, align="left")
f.text("a", bar(0), 60, "", size=14, align="left")


def back(factor, top, color, digits, scale=1.0):
    for k in range(N):
        v = factor ** (N - 1 - k) * scale
        f.set(f"g{k}", y=150 - 112 * v / top, h=112 * v / top, fill=color)
    v = factor ** (N - 1) * scale
    f.set("a", text=num(v, digits), y=150 - 112 * v / top - 10)


back(0.9, 1, "brand", 2)
f.set("t", text="har step par x 0.9")
f.snap("Galti aakhri step se peeche chalti hai, har step par guna hokar. 0.9 se guna ho toh pehle shabd tak 0.39 pahunchta hai.")
back(0.5, 1, "brand", 3)
f.set("a", ink="miss")
f.set("t", text="har step par x 0.5")
f.snap("0.5 se guna ho toh pehle shabd tak sirf 0.002. Usko sudhaar ka sandesh mila hi nahi: vanishing gradient.")
back(1.5, 40, "miss", 1)
f.set("t", text="har step par x 1.5   (graph ka scale 40 guna)")
f.snap("1.5 se guna ho toh 1 badhkar 38.4 ho gaya. Yeh exploding gradient hai: loss uchhalta hai ya `nan` aata hai.")
back(1.5, 40, "good", 1, scale=5 / 1.5 ** (N - 1))
f.set("a", ink="good")
f.set("t", text="clipping ke baad   (wahi scale)")
f.snap("Gradient clipping: gradient had se bada ho toh poore ko ek saath chhota kar do. Yeh exploding ka ilaaj hai, vanishing ka nahi.")
