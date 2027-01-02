from kit import Axes, Film, num

# Forward and back through the graph of the example.
w, x, b = 3, 2, 1
p = w * x
y = p + b
L = y * y
f = Film("peeche-chalo", "Gradient peeche kaise chalta hai", "Peeche chalte waqt: chain rule", 1, h=196)
AT = {"w": (38, 30), "x": (38, 104), "p": (128, 67), "b": (128, 140), "y": (210, 67), "L": (286, 67)}


def node(id, text, **v):
    cx, cy = AT[id]
    f.box(id, cx - 30, cy - 15, 60, 30, text, **{"fill": "brandSoft", "size": 13, **v})


for id, text in (("w", f"w = {w}"), ("x", f"x = {x}"), ("b", f"b = {b}")):
    node(id, text, fill="brand", ink="white")
JOIN = {"wp": (68, 36, 97, 56), "xp": (68, 98, 97, 78), "py": (158, 67, 179, 67), "by": (150, 125, 186, 84), "yL": (240, 67, 255, 67)}


def go(id):
    f.arrow(id, *JOIN[id], color="soft")


def back(id):
    a, b_, c, d = JOIN[id]
    f.set(id, x=c, y=d, w=a, h=b_, edge="miss", thick=3)


def grad(id, text):
    cx, cy = AT[id]
    f.text(f"g{id}", cx, cy + 25, text, ink="miss", size=14)


f.snap("Teen number: w, x aur b. Pehle aage chalenge aur loss nikaalenge.")
go("wp"), go("xp"), go("py"), go("by")
node("p", f"w*x = {p}", size=12)
node("y", f"y = {y}")
f.snap(f"Aage: {w} x {x} = {p}, phir {p} + {b} = {y}. PyTorch har kadam likhta ja raha hai.")
go("yL")
node("L", f"L = {L}", fill="missSoft", ink="miss")
f.snap(f"Loss y ka square hai: {y} x {y} = {L}. Ab ulta chalo aur poochho: kiska kitna haath tha?")
gy = 2 * y
back("yL")
grad("y", f"{gy}")
f.text("rule", 222, 176, f"square: 2 x {y} = {gy}", ink="miss", size=14)
f.snap(f"Square ka derivative 2y hai, yaani {gy}. y zara sa badhe toh loss uska {gy} guna badhega.")
back("py"), back("by")
grad("p", f"{gy}")
grad("b", f"{gy}")
f.set("rule", text=f"jod: {gy} x 1 = {gy}", x=240)
f.snap(f"Jod ka derivative 1 hai. Isliye {gy} bina badle dono taraf chala gaya. b ka gradient {gy}.")
back("wp"), back("xp")
grad("w", f"{gy} x {x} = {gy * x}")
grad("x", f"{gy} x {w} = {gy * w}")
f.set("rule", text="guna: doosra number")
f.snap(f"Guna mein har ek ko doosra number milta hai: w ko x wala {x}, x ko w wala {w}. w ka gradient {gy * x}.")
new = (w + 0.001) * x + b
f.set("w", text="w = 3.001", fill="violet", size=12)
f.set("p", text=num((w + 0.001) * x, 3))
f.set("y", text=f"{num(new, 3)}")
f.set("L", text=num(new * new, 3))
f.set("rule", text=f"{num(new * new - L, 3)} / 0.001 = {num((new * new - L) / 0.001, 0)}", ink="violet")
f.snap(f"Jaanch lo: w ko 0.001 badhaya toh loss {num(new * new - L, 3)} badha, yaani {num((new * new - L) / 0.001, 0)} guna. Gradient sahi nikla.")

# .grad adds up when zero_grad is forgotten.
f = Film("jama-gradient", "zero_grad bhoole toh kya hota hai", "Saaf karna, rokna, kaatna", 1, h=212)
LR = 0.05
loss = lambda v: (2 * v + 1) ** 2
slope = lambda v: 4 * (2 * v + 1)
at, held, axes = [3.0, 3.0], [0.0, 0.0], []
COLOR = ("good", "miss")
for k, name in enumerate(("zero_grad ke saath", "zero_grad bhoole")):
    a = Axes(f, -4.5, 3.5, 0, 64, left=8 + 160 * k, right=152 + 160 * k, top=30, bottom=146, id=f"a{k}")
    f.drop(f"a{k}y")
    axes.append(a)
    f.curve(f"c{k}", a.path(loss), color="edge")
    f.text(f"n{k}", 80 + 160 * k, 14, name, ink=COLOR[k], size=13)
    f.dot(f"d{k}", *a.at(3, loss(3)), 7, fill=COLOR[k])
    f.text(f"gn{k}", 80 + 160 * k, 168, "w.grad", ink="soft", size=12)
    f.text(f"g{k}", 80 + 160 * k, 188, "khaali", size=14)
f.snap("Ek hi loss, ek hi shuruaat, w = 3. Farq sirf itna hai ki daayein wala `zero_grad()` bhool gaya.")
for n in range(1, 4):
    said = []
    for k in (0, 1):
        g = slope(at[k])
        old = held[k] if k else 0.0
        held[k] = old + g
        new = at[k] - LR * held[k]
        f.line(f"t{k}{n}", *axes[k].at(at[k], loss(at[k])), *axes[k].at(new, loss(new)), color=COLOR[k], thick=1.5, alpha=0.5)
        at[k] = new
        f.set(f"d{k}", x=axes[k].px(new), y=axes[k].py(loss(new)))
        f.top(f"d{k}")
        f.set(f"g{k}", text=f"{num(old)} {'+' if g >= 0 else '-'} {num(abs(g))} = {num(held[k])}" if old else num(g))
    f.snap({1: f"Kadam 1: dono ka gradient {num(held[0])}, kadam bhi same. Abhi koi farq nahi.",
            2: f"Kadam 2: baayein purana saaf hua, sirf naya {num(held[0])} laga. Daayein purana 28 bhi jud gaya, kadam bahut bada ho gaya.",
            3: f"Kadam 3: daayein naya gradient sirf {num(g)} tha, par purana jama gradient usko ghaati ke paar le gaya."}[n])
