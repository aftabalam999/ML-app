import math

from kit import Axes, Film, num

# loss = (w - 3)^2 from both sides.
LR = 0.1
loss = lambda w: (w - 3) ** 2
slope = lambda w: 2 * (w - 3)
f = Film("minus-ka-nishaan", "Gradient se kadam kaise banta hai", "Gradient mil gaya, ab kya", 2, h=214)
ax = Axes(f, -0.6, 6.6, 0, 11, xlabel="w", left=14, right=306, top=40, bottom=178)
f.drop("axy")
f.text("l", 160, 62, "loss ki ghaati", ink="soft", size=12)
for v in range(7):
    ax.tick(f"x{v}", x=v)
f.curve("c", ax.path(loss, x0=-0.3, x1=6.3), color="edge")


def tangent(w, color):
    """A piece of the slope's line at w, about 76 wide on the stage."""
    k = (ax.py(loss(w) + slope(w)) - ax.py(loss(w))) / (ax.px(w + 1) - ax.px(w))
    dx = 38 / math.hypot(1, k)
    x, y = ax.at(w, loss(w))
    v = dict(x=x - dx, y=y - dx * k, w=x + dx, h=y + dx * k)
    if "t" in f.stage:
        f.set("t", edge=color, **v)
    else:
        f.line("t", v["x"], v["y"], v["w"], v["h"], color=color, thick=3)


w = 0.0
tangent(w, "miss")
f.dot("b", *ax.at(w, loss(w)), 7, fill="brand")
f.text("m", 168, 16, f"w = 0,  gradient {num(slope(w))}", size=15)
f.snap("Sahi w 3 hai, par optimizer ko yeh nahi pata. Usko sirf pair ke neeche ki dhalaan dikhti hai: -6.")
for n in range(1, 4):
    g, old = slope(w), w
    w = w - LR * g
    f.line(f"s{n}", ax.px(old), ax.py(0) - 8, ax.px(w), ax.py(0) - 8, color=("brand", "violet", "good")[n - 1], thick=6)
    f.set("b", x=ax.px(w), y=ax.py(loss(w)))
    f.top("b")
    tangent(w, "miss")
    f.top("b")
    f.set("m", text=f"{num(old)} - 0.1 x ({num(g)}) = {num(w, 3)}")
    f.snap({1: "Minus aur minus milkar plus: w badha, 0 se 0.6. Neeche ki patti is kadam ki lambai hai.",
            2: "Dhalaan thodi halki hui, -4.8. Kadam bhi chhota hua.", 3: "Har kadam pichhle se chhota hai. lr wahi 0.1 hai, dhalaan kam ho rahi hai."}[n])
f.drop("s*")
w, old = 6 - LR * slope(6), 6
f.set("b", x=ax.px(6), y=ax.py(loss(6)), fill="accent")
tangent(6, "miss")
f.set("m", text=f"w = 6,  gradient {num(slope(6))}")
f.snap("Ab doosri taraf se shuru karo, w = 6. Yahan dhalaan ulti hai, gradient plus 6.")
f.line("s1", ax.px(6), ax.py(0) - 8, ax.px(w), ax.py(0) - 8, color="accent", thick=6)
f.set("b", x=ax.px(w), y=ax.py(loss(w)))
tangent(w, "miss")
f.top("b")
f.set("m", text=f"6 - 0.1 x {num(slope(6))} = {num(w)}")
f.snap("Is baar w ghata, 5.4 ho gaya. Ek hi formula, aur minus ka nishaan dono taraf se sahi disha deta hai.")

# A small pit on the way: plain steps stay in it, momentum carries on. The valley is made up.
fn = lambda v: 0.08 * (v - 8) ** 2 + 0.9 * math.exp(-(((v - 5) / 0.6) ** 2))
d = lambda v: (fn(v + 1e-5) - fn(v - 1e-5)) / 2e-5
f = Film("chhota-gaddha", "Momentum chhote gaddhe se kaise nikla", "Momentum: pichhla josh", 2, h=214)
ROWS = [("SGD, bina momentum", "brand", 6), ("SGD + momentum 0.9", "accent", 112)]
axes, at, v = [], [0.5, 0.5], 0.0
for k, (name, color, top) in enumerate(ROWS):
    a = Axes(f, 0, 11, 0, 5.2, left=8, right=312, top=top, bottom=top + 92, id=f"a{k}")
    f.drop(f"a{k}y")
    axes.append(a)
    f.curve(f"c{k}", a.path(fn, n=66), color="edge")
    f.text(f"n{k}", 312, top + 8, name, ink=color, size=13, align="right")
    f.dot(f"b{k}", a.px(0.5), a.py(fn(0.5)) - 7, 7, fill=color)
f.snap("Ek banayi hui ghaati, dono gend ek jagah. Beech mein chhota gaddha hai, asli neeche wali jagah uske aage hai.")
SAY = {8: "8 kadam. Dhalaan ek hi taraf hai, toh momentum wali ki speed badhti gayi. Upar wali dheere-dheere utar rahi hai.",
       10: "10 kadam. Neeche wali purane josh se gaddhe ke kinaare par chadh gayi.", 14: "14 kadam. Woh nikal gayi aur asli ghaati mein pahunch gayi.",
       20: "20 kadam. Josh mein thoda aage bhi nikal gayi. Momentum mein aksar aisa hota hai.",
       200: "200 kadam. Upar wali chhote gaddhe mein ruki hai, neeche wali sahi jagah. Par har gaddhe se nikalna pakka nahi hota."}
for n in range(1, 201):
    at[0] -= LR * d(at[0])
    v = 0.9 * v + d(at[1])
    at[1] -= LR * v
    if n in SAY:
        for k in (0, 1):
            f.set(f"b{k}", x=axes[k].px(at[k]), y=axes[k].py(fn(at[k])) - 7)
        f.snap(SAY[n])

# The same gradient, 4, every time: Adagrad tires, Adam does not.
f = Film("adagrad-thakta", "Adagrad thakta hai, Adam nahi", "Har weight ka apna kadam: Adagrad se Adam", 2, h=170)
G, COLOR = 4, ("accent", "good")
run, total, m, sq = [0.0, 0.0], 0.0, 0.0, 0.0
PX = lambda s: 16 + s * 56
for k, name in enumerate(("Adagrad", "Adam")):
    y = 50 + 72 * k
    f.line(f"g{k}", 16, y, 310, y, color="edge")
    f.text(f"n{k}", 10, y - 30, name, ink=COLOR[k], size=14, align="left")
    f.text(f"s{k}", 310, y - 30, "", size=13, align="right")
    f.line(f"t{k}", 16, y, 16, y, color=COLOR[k], thick=5)
    f.dot(f"b{k}", 16, y, 9, fill=COLOR[k])
    f.set(f"s{k}", text="kadam: abhi nahi")
f.text("k", 160, 158, "gradient har baar 4, lr 0.1", ink="soft", size=13)
f.snap("Do weights, dono ko har baar same gradient 4 milta hai. Dekho kaun kitna chalta hai.")
SAY = {1: "Kadam 1: dono 0.1 chale. Gradient 4 tha, phir bhi kadam lr jitna hi bana.", 3: "Kadam 3: Adagrad ka kadam ghatkar {a} ho gaya, kyunki purane squares ka jod badhta ja raha hai.",
       20: "Kadam 20: Adagrad {a} par aa gaya. Adam jod nahi, haal ka ausat dekhta hai, isliye abhi bhi {b}.",
       50: "Kadam 50: Adagrad lagbhag ruk sa gaya, Adam ussi speed se chal raha hai."}
for n in range(1, 51):
    total += G * G
    m, sq = 0.9 * m + 0.1 * G, 0.999 * sq + 0.001 * G * G
    steps = (LR * G / math.sqrt(total), LR * (m / (1 - 0.9 ** n)) / math.sqrt(sq / (1 - 0.999 ** n)))
    for k in (0, 1):
        run[k] += steps[k]
    if n in SAY:
        for k in (0, 1):
            f.set(f"b{k}", x=PX(run[k]))
            f.set(f"t{k}", w=PX(run[k]))
            f.set(f"s{k}", text=f"kadam {n}: {num(steps[k], 3)}")
        f.snap(SAY[n].format(a=num(steps[0], 3), b=num(steps[1], 3)).replace("ussi", "usi"))
