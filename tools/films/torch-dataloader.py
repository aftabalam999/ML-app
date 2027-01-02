import random

from kit import Film

# Five rows, batch_size 2.
f = Film("packet-banao", "DataLoader packet kaise banata hai", "DataLoader packet kaise banata hai", 1, h=212)
ROWS = [[12, 3, 0], [20, 5, 1], [35, 1, 0], [28, 4, 1], [16, 2, 0]]  # two numbers of X, then y; made up
H = 26


def put(i, y, x=46, split=0):
    f.set(f"i{i}", y=y + H / 2)
    for c in range(3):
        f.set(f"v{i}{c}", y=y, x=x + 42 * c + (8 + split if c == 2 else 0))


for i, r in enumerate(ROWS):
    f.dot(f"i{i}", 20, 0, 12, fill="violet", text=i, size=13)
    for c, t in enumerate(r):
        f.box(f"v{i}{c}", 0, 0, 38, H, t, fill="accentSoft" if c == 2 else "brandSoft", size=14)
    put(i, 30 + 31 * i)
f.text("xh", 87, 14, "X", ink="brand", size=14)
f.text("yh", 157, 14, "y", ink="accent", size=14)
f.text("ih", 20, 14, "i", ink="violet", size=14)
f.snap("5 rows, har row mein 2 number ka X aur ek y. Gol number us row ka pata hai, jisse `dataset[i]` chalta hai.")
order = [3, 0, 4, 1, 2]
for place, i in enumerate(order):
    put(i, 30 + 31 * place)
f.snap("`shuffle=True`: pate mil gaye. Dekho, poori row saath chali, isliye X aur y ka jod nahi toota.")
TOPS = [26, 54, 96, 124, 166]
packets = [order[:2], order[2:4], order[4:]]
f.drop("xh", "yh", "ih")
for place, i in enumerate(order):
    put(i, TOPS[place])
for k, p in enumerate(packets):
    top = TOPS[2 * k]
    f.box(f"b{k}", 4, top - 5, 180, len(p) * 28 + 8, fill="none", edge="soft", thick=1.5)
    f.text(f"n{k}", 194, top + len(p) * 14 - 1, f"packet {k + 1}", size=14, align="left")
f.snap("`batch_size=2`: list ko 2-2 ke tukdon mein kaata. 5 mein se aakhri akela bach gaya, toh 3 packets.")
for k, p in enumerate(packets):
    top = TOPS[2 * k]
    f.drop(f"b{k}")
    f.box(f"x{k}", 42, top - 4, 88, len(p) * 28 + 6, fill="none", edge="brand")
    f.box(f"y{k}", 158, top - 4, 46, len(p) * 28 + 6, fill="none", edge="accent")
    f.set(f"n{k}", x=216, text=f"X ({len(p)}, 2)\ny ({len(p)},)" if len(p) > 1 else f"X ({len(p)}, 2), y ({len(p)},)", size=13 if len(p) > 1 else 12)
for place, i in enumerate(order):
    put(i, TOPS[place], split=24)
f.snap("Collate: har packet ke saare X ek tensor mein, saare y doosre mein. Model ko yahi milta hai.")
last = packets[2][0]
f.set([f"i{last}", "x2", "y2"] + [f"v{last}{c}" for c in range(3)], alpha=0.25)
f.set("n2", text="chhod diya", ink="miss", size=13)
f.snap("`drop_last=True` lagao toh adhoora packet chhoot jaata hai. Agle epoch mein order naya hoga, toh aksar koi aur chhootega.")

# Cats first, dogs later: which way each packet pulls.
f = Film("billi-kutta", "Bina shuffle ke model idhar-udhar kyun khinchta hai", "Shuffle kab, kab nahi", 1, h=194)
N, S, G = 16, 26, 4
ANIMAL = ["B"] * 8 + ["K"] * 8
MID = 228


def place(slot):
    return 10 + slot % 4 * (S + G), 36 + slot // 4 * 38


for i, a in enumerate(ANIMAL):
    f.box(f"a{i}", *place(i), S, S, a, fill="brand" if a == "B" else "accent", ink="white", size=14)
f.text("t", 10, 14, "shuffle=False", ink="miss", size=14, align="left")
f.snap("8 billi (B), phir 8 kutte (K). Data aksar aise hi tarteeb se rakha hota hai. Har row ek packet hai.")


def pull(order, first):
    for k in range(4):
        got = [ANIMAL[order[4 * k + j]] for j in range(4)]
        diff = got.count("K") - got.count("B")
        y = place(4 * k)[1] + S / 2
        end = MID + diff * 17
        color = "brand" if diff < 0 else "accent" if diff > 0 else "good"
        v = dict(x=MID, y=y, w=end, h=y)
        if first:
            f.arrow(f"p{k}", MID, y, end, y, color=color, thick=5)
        else:
            f.set(f"p{k}", edge=color, **v)
        if diff == 0:
            f.set(f"p{k}", alpha=0)
            f.dot(f"d{k}", MID, y, 6, fill="good")


f.line("mid", MID, 28, MID, 184, color="edge")
f.text("bn", 160, 14, "billi bolo", ink="brand", size=12, align="left")
f.text("kn", 312, 14, "kutta bolo", ink="accent", size=12, align="right")
pull(list(range(N)), True)
f.snap("Pehle do packets mein sirf billi: model ko har baar \"billi bolo\" sikhaya. Phir do packets ne poora ulta kheencha.")
rnd = random.Random(5)
while True:
    order = list(range(N))
    rnd.shuffle(order)
    counts = [sum(ANIMAL[i] == "B" for i in order[4 * k:4 * k + 4]) for k in range(4)]
    if sorted(counts) == [1, 2, 2, 3]:
        break
for slot, i in enumerate(order):
    x, y = place(slot)
    f.set(f"a{i}", x=x, y=y)
f.set("t", text="shuffle=True", ink="good")
f.drop("p*")
f.snap("Ab shuffle karo. Jaanwar wahi 16 hain, sirf order badla. Lagbhag har packet mein dono hain.")
pull(order, True)
f.snap("Khinchaav bahut kam ho gaya. Har packet poore data ka chhota namoona hai. Arrow samjhane ke liye hain, asli gradient nahi.")
