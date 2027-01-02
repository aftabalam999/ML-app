import math

from kit import Axes, Film, num

# A mistake as a bar (L1) and as a square (MSE).
E = [2, 1, 3, 20]
K, BASE = 7.5, 186
LEFT = [14, 48, 78, 156]
f = Film("jaam-ka-din", "Ek badi galti MSE ko kaise bhar deti hai", "Number batana ho: MSE, L1, Huber", 1, h=210)
f.line("g", 6, BASE, 314, BASE, color="edge")
for i, (e, x) in enumerate(zip(E, LEFT)):
    last = i == 3
    f.box(f"e{i}", x, BASE - e * K, 6, e * K, fill="miss" if last else "brand")
    f.text(f"l{i}", x + (12 if last else 3), BASE + 12, f"{e} min" if last else e, size=12, ink="miss" if last else "soft")
f.text("t", 8, 18, "galti, minute mein", ink="soft", size=14, align="left")
f.snap("4 din khaana kitne minute galat time par aaya: 2, 1, 3, aur jaam wale din 20.")
l1 = sum(E) / 4
f.set("t", text=f"L1 = 26 / 4 = {num(l1)}", ink="brand", size=16)
f.snap(f"L1 lambai dekhta hai: sabki lambai jodo, 4 se bhaag do. {num(l1)} minute.")
for i, e in enumerate(E):
    f.set(f"l{i}", x=LEFT[i] + e * K / 2)
    f.set(f"e{i}", w=e * K, fill="missSoft" if i == 3 else "brandSoft", edge="miss" if i == 3 else "brand", text=e * e if i == 3 else "", ink="miss", size=26)
    if i < 3:
        f.text(f"a{i}", LEFT[i] + e * K / 2, BASE - e * K - 10, e * e, ink="brand", size=13)
f.set("t", text="MSE: galti x galti")
f.snap("MSE har galti ka square leta hai, toh har lakeer ek chaukor ban gayi. 20 minute ka chaukor 400 ka hai.")
mse = sum(e * e for e in E) / 4
f.set("t", text=f"MSE = {sum(e * e for e in E)} / 4 = {num(mse)}")
f.set("e3", fill="miss", ink="white")
f.snap(f"MSE {num(mse)} aaya, aur uska {100 * 400 / sum(e * e for e in E):.0f}% akele jaam wale din se. Model usi ek din ke peeche bhaagega.")
for i in range(3):
    f.set(f"e{i}", fill="brand")
f.set("e3", fill="white", edge="edge", text="", thick=1.5)
f.set("l3", text="hataya", ink="soft")
f.set("t", text=f"L1 = {num(sum(E[:3]) / 3)}    MSE = {num(sum(e * e for e in E[:3]) / 3)}")
f.snap(f"Woh din hatao: L1 {num(l1)} se {num(sum(E[:3]) / 3)} hua, par MSE {num(mse)} se seedha {num(sum(e * e for e in E[:3]) / 3)}. Ajeeb points se L1 kam hilta hai.")

# -ln(p): the price of being sure and wrong.
f = Film("bharosa", "Galat hokar pakka bharosa: kitna mehnga", "Haan ya naa: BCE", 1, h=206)
ax = Axes(f, 0, 1, 0, 5, "p: model ka bharosa ki spam hai", "loss", left=30, right=308, top=26, bottom=168)
f.set("axxl", x=170, y=198, align="center")
for v in (0, 0.5, 1):
    ax.tick(f"x{v}", x=v)
for v in (0, 2, 4):
    ax.tick(f"y{v}", y=v)
f.curve("c", [ax.at(p, -math.log(p)) for p in [math.exp(-4.95 * (1 - i / 40)) for i in range(41)]], color="edge", thick=3)
f.text("s", 308, 14, "sach: spam hai (y = 1)", ink="good", size=13, align="right")


def ball(p, say, color):
    l = -math.log(p)
    x, y = ax.at(p, l)
    if "b" not in f.stage:
        f.line("d", x, ax.py(0), x, y, color=color, thick=3)
        f.dot("b", x, y, 7, fill=color)
        f.text("v", 0, 0, "", size=17)
    f.set("d", x=x, w=x, h=y, edge=color)
    f.set("b", x=x, y=y, fill=color)
    f.set("v", x=max(x + 34, 90) if p < 0.8 else x - 6, y=y - 8 if p < 0.8 else y - 22, text=num(l, 3), ink=color)
    f.snap(say.format(num(l, 3)))


ball(0.9, "Mail sach mein spam hai. Model ne 0.9 bharose se spam bola: loss sirf {}.", "good")
ball(0.5, "Model 0.5 bole, yaani pata nahi: loss {}.", "brand")
ball(0.1, "0.1 bole, yaani galat taraf jhuka: loss {}. Dekho line kitni tez chadhne lagi.", "accent")
ball(0.01, "0.01 bole, yaani galat aur poora bharosa: loss {}. Isi se model seekhta hai ki bina wajah pakka mat bolo.", "miss")

# Scores to softmax to the loss.
NAME, S = ["billi", "kutta", "gaay"], [2.0, 0.5, -1.0]
COLOR = ["brand", "accent", "violet"]
ex = [math.exp(s) for s in S]
pr = [e / sum(ex) for e in ex]
f = Film("score-se-loss", "Score se probability, probability se loss", "Kai class mein se ek: CrossEntropy", 2, h=176)
Z, U = 130, 50
ROW = [46, 80, 114]
f.text("t", 160, 14, "score", ink="soft", size=15)
for i, n in enumerate(NAME):
    f.text(f"n{i}", 8, ROW[i], n, ink=COLOR[i], size=14, align="left")
    f.box(f"b{i}", Z + min(0, S[i]) * U, ROW[i] - 12, abs(S[i]) * U, 24, fill=COLOR[i])
    f.text(f"v{i}", Z + max(0, S[i]) * U + 8, ROW[i], f"{S[i]}", size=14, align="left")
f.line("z", Z, 28, Z, 132, color="soft", thick=1.5)
f.snap("Network ne teen score diye. Score minus bhi ho sakta hai, isliye yeh abhi probability nahi hai.")
f.drop("z")
for i in range(3):
    f.set(f"b{i}", x=60, w=ex[i] * 27)
    f.set(f"v{i}", x=68 + ex[i] * 27, text=num(ex[i]))
f.set("t", text="e ki power score")
f.text("j", 160, 158, f"jod {num(sum(ex))}", ink="soft", size=14)
f.snap("e ki power lagao: sab plus ho gaye, aur bada score aur bhi aage nikal gaya.")
at = 10
for i in range(3):
    f.set(f"b{i}", x=at, w=300 * pr[i], y=52, h=40)
    mid = at + 150 * pr[i]
    f.set(f"n{i}", x=(mid, mid - 19, 314)[i], y=38, align=("center", "center", "right")[i])
    f.set(f"v{i}", x=(mid, mid - 19, 314)[i], y=108, text=num(pr[i], 3), align=("center", "center", "right")[i])
    at += 300 * pr[i]
f.set("t", text="softmax")
f.set("j", text=f"{' + '.join(num(p, 3) for p in pr)} = 1")
f.snap("Har ek ko jod se bhaag do: yahi softmax hai. Teeno milkar poori patti, yaani 1, bana dete hain.")
for right, say in ((0, "Sahi jawab billi ho: uska hissa bada hai, toh loss sirf {}. Loss baaki hisson ko seedha nahi dekhta."), (2, "Sahi jawab gaay hota: uska hissa bahut chhota tha, toh loss {}. Jitna chhota hissa, utna bada loss.")):
    for i in range(3):
        f.set(f"b{i}", alpha=1 if i == right else 0.25)
        f.set([f"n{i}", f"v{i}"], alpha=1 if i == right else 0.35)
    loss = -math.log(pr[right])
    f.set("t", text=f"sahi jawab: {NAME[right]}", ink=COLOR[right])
    f.set("j", text=f"loss = -ln({num(pr[right], 3)}) = {num(loss)}", ink="good" if right == 0 else "miss", size=18, y=148)
    f.snap(say.format(num(loss)))
