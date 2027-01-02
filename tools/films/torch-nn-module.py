import random

from kit import Film, num

# nn.Linear(3, 2) on the numbers of the example.
X = [2, 4, 1]
W = [[1, 0.5, -2], [0, -1, 3]]
B = [0.5, 1]
f = Film("linear-andar", "nn.Linear(3, 2) ke andar", "Linear layer ke andar", 1, h=226)
IN = [(44, 30), (44, 88), (44, 146)]
OUT = [(246, 56), (246, 122)]
for j, (ox, oy) in enumerate(OUT):
    for i, (ix, iy) in enumerate(IN):
        f.line(f"l{j}{i}", ix, iy, ox, oy, color="edge")
for i, (ix, iy) in enumerate(IN):
    f.dot(f"x{i}", ix, iy, 17, fill="brand", text=X[i], size=15)
for j, (ox, oy) in enumerate(OUT):
    f.dot(f"y{j}", ox, oy, 19, fill="page", edge="edge", ink="white", size=14)
    f.text(f"yn{j}", ox, oy + (-28 if j == 0 else 29), f"neuron {j + 1}", ink="soft", size=12)
f.text("t", 160, 200, "3 andar, 2 bahar", ink="soft", size=14)
f.snap("3 number andar, 2 neurons bahar. Har input har neuron se juda hai, toh 3 x 2 = 6 lines.")
for j in (0, 1):
    for jj in (0, 1):
        for i in range(3):
            f.set(f"l{jj}{i}", edge="edge", thick=2)
    f.drop(*[k for k in list(f.stage) if k.startswith("w")])
    for i, ((ix, iy), v) in enumerate(zip(IN, W[j])):
        ox, oy = OUT[j]
        f.set(f"l{j}{i}", edge="good" if v > 0 else "miss" if v < 0 else "soft", thick=1 + 1.5 * abs(v))
        t = 0.42
        f.box(f"w{i}", ix + (ox - ix) * t - 13, iy + (oy - iy) * t - 9, 26, 18, num(v), fill="white", ink="good" if v > 0 else "miss" if v < 0 else "soft", size=13)
    out = sum(a * b for a, b in zip(X, W[j])) + B[j]
    f.set(f"y{j}", fill="violet", edge="none", text=num(out))
    show = lambda v: f"({num(v)})" if v < 0 else num(v)
    f.set("t", text=" + ".join(f"{a} x {show(v)}" for a, v in zip(X, W[j])) + f" + {num(B[j])} = {num(out)}", ink="text", size=14)
    f.snap("Neuron 1: har input apne weight se guna, sab jodo, phir bias 0.5 milao. Jawab 2.5. Laal line minus weight hai." if j == 0 else
           "Neuron 2 ke paas wahi inputs hain, par weights apne. Uska jawab 0 aaya.")
f.drop("w*")
for j in (0, 1):
    for i in range(3):
        f.set(f"l{j}{i}", edge="violet", thick=2)
f.set("t", text="6 weights + 2 bias = 8", ink="violet", size=16)
f.snap("Seekhne wale number: 6 lines ke 6 weights, aur har neuron ka ek bias. Kul 8 parameters.")

# Layers in a plain list are not seen.
EACH = 4 * 4 + 4
f = Film("list-mein-chhupi", "Python list mein layer kyun nahi seekhti", "Aam galtiyan", 1, h=204)
for k, (name, color) in enumerate([("nn.ModuleList([...])", "good"), ("normal list [...]", "miss")]):
    top = 8 + 100 * k
    f.box(f"m{k}", 6, top, 168, 88, fill="page", edge="edge")
    f.text(f"n{k}", 90, top + 16, name, size=13, ink=color)
    for i in (0, 1):
        f.box(f"l{k}{i}", 16 + 76 * i, top + 34, 72, 42, "Linear\n(4, 4)", fill="edge", size=13)
f.snap(f"Do model, dono mein do layers. Har layer mein 4 x 4 + 4 = {EACH} number hain. Farq sirf unhe rakhne ke tareeke ka hai.")
for k in (0, 1):
    top = 8 + 100 * k
    f.arrow(f"a{k}", 178, top + 44, 212, top + 44, color=("good", "miss")[k], thick=3, dashed=bool(k))
    f.text(f"p{k}", 266, top + 24, "parameters()", ink="soft", size=12)
    f.text(f"c{k}", 266, top + 50, (2 * EACH, 0)[k], ink=("good", "miss")[k], size=24)
f.snap(f"`model.parameters()` poochho. Upar {2 * EACH} number mile. Neeche 0, kyunki nn.Module normal list ke andar nahi dekhta.")
for i in (0, 1):
    f.set(f"l0{i}", fill="good", ink="white")
    f.text(f"s{i}", 266, 8 + 100 * i + 76, ("weights badle", "kuch nahi badla")[i], ink=("good", "miss")[i], size=12)
f.snap("Optimizer sirf `parameters()` wale number badalta hai. Upar ki layers seekhti hain, neeche wali random hi padi rehti hain.")

# Dropout: another choice each time in training, nothing in eval.
f = Film("dropout", "Dropout: train mein alag, eval mein alag", "Train mode, eval mode, freeze", 1, h=176)
N, S, G = 8, 32, 6
left = (320 - N * (S + G) + G) / 2
for i in range(N):
    f.box(f"i{i}", left + i * (S + G), 44, S, 28, 1, fill="brandSoft", size=15)
    f.box(f"o{i}", left + i * (S + G), 116, S, 28, "", fill="page", edge="edge", size=15)
f.text("m", 160, 14, "nn.Dropout(0.5)", ink="violet", size=15)
f.text("il", left, 34, "andar", ink="soft", size=12, align="left")
f.text("ol", left, 158, "bahar", ink="soft", size=12, align="left")
f.snap("8 number Dropout mein ja rahe hain, sab 1. Dekho bahar kya nikalta hai.")
rnd = random.Random(1)
masks = [[1, 0, 0, 0, 1, 1, 1, 1]]  # the one of the example
while len(masks) < 3:
    m = [int(rnd.random() < 0.5) for _ in range(N)]
    if m not in masks and 3 <= sum(m) <= 5:
        masks.append(m)
for n, m in enumerate(masks):
    f.set("m", text=f"model.train(), packet {n + 1}")
    for i, keep in enumerate(m):
        if f"x{i}" in f.stage:
            f.drop(f"x{i}")
        if f"a{i}" in f.stage:
            f.drop(f"a{i}")
        cx = left + i * (S + G) + S / 2
        if keep:
            f.arrow(f"a{i}", cx, 76, cx, 112, color="good")
        else:
            f.cross(f"x{i}", cx, 94, 12)
        f.set(f"o{i}", text=2 * keep, fill="goodSoft" if keep else "missSoft", edge="none", ink="good" if keep else "miss")
    f.snap([f"Train mode: {N - sum(m)} number 0 ho gaye. Jo bache unhe 2 se guna kiya, taaki ausat mein total lagbhag utna hi rahe.",
            "Agla packet: ab doosre number band hue. Kaun band hoga, yeh har baar kismat se tay hota hai.",
            "Phir naye. Network kisi ek neuron ke bharose nahi baith sakta, isliye ratna kam hota hai."][n])
f.drop("x*", "a*")
for i in range(N):
    cx = left + i * (S + G) + S / 2
    f.arrow(f"a{i}", cx, 76, cx, 112, color="good")
    f.set(f"o{i}", text=1, fill="goodSoft", ink="good")
f.set("m", text="model.eval()")
f.snap("Eval mode: Dropout kuch nahi karta. Sab waisa hi nikla, aur jawab har baar ek jaisa aayega.")
