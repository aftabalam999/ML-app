from kit import Axes, Film, num

X, Y = [1, 2, 3, 4, 5, 6], [32, 41, 48, 62, 69, 81]
N = len(X)


def mse(w, b):
    return sum((w * x + b - y) ** 2 for x, y in zip(X, Y)) / N


def step(w, b, rate):
    miss = [w * x + b - y for x, y in zip(X, Y)]
    return w - rate * 2 * sum(m * x for m, x in zip(miss, X)) / N, b - rate * 2 * sum(miss) / N


# The line of the worked example, step by step.
f = Film("line-chale", "Har kadam par line kahan pahunchi", "Do step haath se", 2, h=220)
ax = Axes(f, 0, 7, 0, 90, "padhai (ghante)", "marks")
w = b = 0.0
for v in (0, 30, 60, 90):
    ax.tick(f"y{v}", y=v)
for i, (x, y) in enumerate(zip(X, Y)):
    f.line(f"m{i}", *ax.at(x, y), *ax.at(x, 0), color="miss", thick=1.5, alpha=0.6)
f.line("l", *ax.at(0, 0), *ax.at(7, 0), color="good", thick=3.5)
for i, (x, y) in enumerate(zip(X, Y)):
    f.dot(f"p{i}", *ax.at(x, y), 5)
f.text("e", 300, 12, f"MSE {num(mse(w, b), 1)}", ink="miss", size=14, align="right")
f.snap("Shuruaat w = 0, b = 0 se. Line zameen par padi hai. Laal lakeerein har andaze ki galti hain.")
done = 0
for upto, say in [(1, "Step 1: galti badi thi, toh kadam bhi bada. w = {w}, b = {b}."), (2, "Step 2: dhalaan halki hui, kadam apne aap chhota hua. w = {w}, b = {b}."),
                  (20, "Step 20: galti bahut ghat gayi. Ab b dheere-dheere badhega aur line baayein se uthegi."), (2000, "Bahut saare steps baad w = {w}, b = {b}. Galti ab isse kam nahi ho sakti.")]:
    while done < upto:
        w, b = step(w, b, 0.02)
        done += 1
    top = min(7, (90 - b) / w)
    f.set("l", y=ax.py(b), w=ax.px(top), h=ax.py(w * top + b))
    for i, x in enumerate(X):
        f.set(f"m{i}", h=ax.py(w * x + b))
    f.set("e", text=f"MSE {num(mse(w, b), 1 if upto < 2000 else 2)}")
    f.snap(say.format(w=num(w, 2 if upto < 2000 else 1), b=num(b, 2 if upto < 2000 else 1)))

# Three learning rates on one bowl: error = w * w, gradient 2w.
f = Film("teen-rate", "Chhota, theek aur bada kadam", "Learning rate aur rukna", 1, h=200)
NAMES = [("bahut chhota", 0.04, "violet"), ("theek", 0.3, "good"), ("bahut bada", 1.02, "miss")]
axes, at = [], [-1.0, -1.0, -1.0]
for k, (name, rate, color) in enumerate(NAMES):
    a = Axes(f, -1.5, 1.5, 0, 2.25, left=8 + 104 * k, right=104 + 104 * k, top=36, bottom=160, id=f"a{k}")
    f.drop(f"a{k}y")
    axes.append(a)
    f.curve(f"c{k}", a.path(lambda w: w * w), color="edge")
    f.text(f"n{k}", 56 + 104 * k, 14, name, ink=color, size=12)
    f.text(f"r{k}", 56 + 104 * k, 180, f"rate {num(rate)}", ink="soft", size=12)
    f.dot(f"b{k}", *a.at(-1, 1), 7, fill=color)
f.snap("Teen gend, ek jaisi ghaati, ek jagah se shuru. Farq sirf learning rate ka hai. Neeche pahunchna hai.")
for n in range(1, 9):
    for k, (_, rate, color) in enumerate(NAMES):
        new = at[k] - rate * 2 * at[k]
        f.line(f"t{k}_{n}", *axes[k].at(at[k], at[k] ** 2), *axes[k].at(new, new ** 2), color=color, thick=1.5, alpha=0.5)
        at[k] = new
        f.set(f"b{k}", x=axes[k].px(new), y=axes[k].py(new ** 2))
        f.top(f"b{k}")
    if n in (1, 2, 3, 5, 8):
        f.snap({1: "Kadam 1. Beech wali aadhe se zyada raasta tay kar gayi. Laal wali ghaati ke paar kood gayi.", 2: "Kadam 2. Chhote rate wali bas zara si khiski.",
                3: "Kadam 3. Beech wali lagbhag neeche hai. Laal wali idhar se udhar kood rahi hai.", 5: "Kadam 5. Laal wali har baar thoda aur upar ja rahi hai, yaani error badh raha hai.",
                8: "Kadam 8. Theek rate pahunch gaya, chhota abhi raaste mein hai, bada kabhi nahi pahunchega."}[n])

# Without scaling the valley is long and thin: error = 0.5 * (x*x + 12*y*y) next to a round one.
f = Film("ghaati", "Scaling ke bina raasta lamba kyun", "Scaling se raasta chhota", 1, h=190)
import math
for k, (name, steep, rate) in enumerate([("bina scaling", 12.0, 0.155), ("scaling ke baad", 1.0, 0.5)]):
    cx, cy, u = 80 + 160 * k, 100, 66
    f.text(f"n{k}", cx, 14, name, ink="miss" if k == 0 else "good")
    for j, r in enumerate((1.0, 0.66, 0.33)):
        f.curve(f"o{k}{j}", [(cx + u * r * math.cos(t * math.pi / 24), cy - u * r * math.sin(t * math.pi / 24) / math.sqrt(steep)) for t in range(49)], color="edge", thick=1.5)
    f.cross(f"g{k}", cx, cy, 10, color="text", thick=2)
balls = [[-0.92, 1 / math.sqrt(12) * 0.38, 12.0, 0.155, 80, "miss"], [-0.72, 0.66, 1.0, 0.5, 240, "good"]]
for k, (x, y, _, _, cx, color) in enumerate(balls):
    f.dot(f"b{k}", cx + 66 * x, 100 - 66 * y, 6, fill=color)
f.snap("Ghaati ko upar se dekho, map jaise. Ek ghere par error barabar hai, beech ka cross sabse neeche hai.")
for n in range(1, 7):
    for k, ball in enumerate(balls):
        x, y, steep, rate, cx, color = ball
        nx, ny = x - rate * x, y - rate * steep * y
        f.line(f"t{k}_{n}", cx + 66 * x, 100 - 66 * y, cx + 66 * nx, 100 - 66 * ny, color=color, thick=1.5)
        ball[:2] = nx, ny
        f.set(f"b{k}", x=cx + 66 * nx, y=100 - 66 * ny)
        f.top(f"b{k}")
    if n in (1, 3, 6):
        f.snap({1: "Pehla kadam. Patli khaai mein gend saamne jaane ke bajaye deewar ki taraf uchhalti hai.", 3: "3 kadam. Daayein wali seedha beech ki taraf ja rahi hai. Baayein wali upar-neeche takra rahi hai.",
                6: "6 kadam. Gol katori mein gend pahunch gayi. Lambi khaai mein abhi raasta baaki hai."}[n])
