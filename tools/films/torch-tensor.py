from kit import GROUP, PALE, Film, num

# How many addresses a number needs.
f = Film("kitne-pate", "Ek number tak pahunchne ke kitne pate", "Dimension ginna", 1, h=212)
W, H, G = 38, 26, 4
X, Y = 82, 62
f.text("d", 8, 14, "0 dimension", size=15, ink="brand", align="left")
f.text("s", 312, 14, "shape ()", size=14, ink="soft", align="right")
VAL = lambda s, r, c: [[31, 33, 30, 34, 29, 32, 28, 35, 27, 36, 26, 37], [24, 22, 25, 23, 21, 20, 19, 22, 18, 26, 17, 27]][s][4 * r + c]
f.box("v0_0_0", X, Y, W, H, VAL(0, 0, 0), fill="brandSoft")
f.text("p", 160, 192, "pata: kuch nahi chahiye", ink="violet", size=14)
f.snap("Aaj ka taapmaan: ek akela number. Usko dhoondhne ke liye koi pata nahi chahiye.")
for c in range(1, 4):
    f.box(f"v0_0_{c}", X + c * (W + G), Y, W, H, VAL(0, 0, c), fill="brandSoft")
for c in range(4):
    f.text(f"c{c}", X + c * (W + G) + W / 2, Y - 12, c, ink="soft", size=12)
f.set("v0_0_0", fill="brandSoft")
f.set("v0_0_2", fill="violet", ink="white")
f.set("d", text="1 dimension")
f.set("s", text="shape (4,)")
f.set("p", text="pata: t[2]")
f.snap("4 din ek line mein. Ab ek pata chahiye: kaunsa din? Ginti 0 se shuru hoti hai.")
for r in (1, 2):
    for c in range(4):
        f.box(f"v0_{r}_{c}", X + c * (W + G), Y + r * (H + G), W, H, VAL(0, r, c), fill="brandSoft")
for r in range(3):
    f.text(f"r{r}", X - 12, Y + r * (H + G) + H / 2, r, ink="soft", size=12)
f.set("v0_0_2", fill="brandSoft", ink="text")
f.set("v0_1_2", fill="violet", ink="white")
f.set("d", text="2 dimension")
f.set("s", text="shape (3, 4)")
f.set("p", text="pata: t[1, 2]")
f.snap("3 shehar, har shehar ke 4 din: table ban gayi. Do pate chahiye: pehle row, phir column.")
front = [(r, c) for r in range(3) for c in range(4)]
BX, BY, DX, DY = 10, 42, 2 * (W + G), H + G
f.drop("c*", "r*")
for r, c in front:
    f.set(f"v0_{r}_{c}", x=BX + c * (W + G), y=BY + r * (H + G), fill="brandSoft", ink="text")
f.box("bg", BX + DX - 3, BY + DY - 3, 4 * (W + G) + 2, 3 * (H + G) + 2, fill="white")
for r, c in front:
    f.box(f"v1_{r}_{c}", BX + DX + c * (W + G), BY + DY + r * (H + G), W, H, VAL(1, r, c), fill="accentSoft")
f.set("v1_1_2", fill="violet", ink="white")
f.text("m0", 184, 55, "mahina 0", ink="brand", size=12, align="left")
f.text("m1", 265, 85, "mahina 1", ink="accent", size=12, align="left")
f.set("d", text="3 dimension")
f.set("s", text="shape (2, 3, 4)")
f.set("p", text="pata: t[1, 1, 2]")
f.snap("2 mahine, toh 2 table, ek ke peeche ek. Ab teen pate: kaunsi table, kaunsi row, kaunsa column. Jitne pate, utne dimension.")

# mean(dim): the dimension that is named goes away.
M = [[80, 60, 70], [50, 90, 40]]
f = Film("dim-gayab", "Jo dim likhoge, wahi gayab hoga", "Hisse nikaalna aur jodna", 2, h=164)
W, H, GX, GY = 50, 32, 6, 8
X, Y = 76, 42
cell = lambda r, c: (X + c * (W + GX), Y + r * (H + GY))


def table():
    for r in range(2):
        for c in range(3):
            f.box(f"m{r}{c}", *cell(r, c), W, H, M[r][c], fill=PALE[GROUP[r]], size=15)
        f.text(f"r{r}", 8, Y + r * (H + GY) + H / 2, f"student {r}", ink=GROUP[r], size=12, align="left")
    for c in range(3):
        f.text(f"c{c}", X + c * (W + GX) + W / 2, Y - 13, f"sub {c}", ink="soft", size=12)


table()
f.text("s", 160, 146, "shape (2, 3)", ink="violet", size=15)
f.snap("2 students, 3 subjects. Shape (2, 3): dim 0 mein 2 rows, dim 1 mein 3 columns.")
for r in range(2):
    f.arrow(f"a{r}", 76, Y + r * (H + GY) + H + 3.5, 238, Y + r * (H + GY) + H + 3.5, color="violet", thick=2.5)
f.set("s", text="mean(dim=1): daayein ki taraf milao")
f.snap("`marks.mean(dim=1)`: dim 1 yaani columns ko aapas mein milana hai. Har row andar se sikudegi.")
f.drop("a0", "a1", "c0", "c1", "c2")
for r in range(2):
    avg = sum(M[r]) / 3
    f.set([f"m{r}0", f"m{r}2"], x=cell(r, 1)[0])
    f.top(f"m{r}1")
    f.set(f"m{r}1", text=num(avg), fill=GROUP[r], ink="white")
f.set("s", text="(2, 3) → (2,)")
f.snap("3 columns gayab, 2 number bache: 70 aur 60. Yeh har student ka ausat hai.")
f.drop("m*", "r*")
table()
f.top("s")
for c in range(3):
    x = X + c * (W + GX) + W + 3
    f.arrow(f"a{c}", x, Y, x, Y + 2 * H + GY, color="violet", thick=2.5)
f.set("s", text="mean(dim=0): neeche ki taraf milao")
f.snap("Ab `marks.mean(dim=0)`: is baar dim 0 yaani rows ko aapas mein milana hai.")
f.drop("a0", "a1", "a2", "r0", "r1")
for c in range(3):
    f.set(f"m1{c}", y=Y + (H + GY) / 2)
    f.top(f"m0{c}")
    f.set(f"m0{c}", y=Y + (H + GY) / 2, text=num((M[0][c] + M[1][c]) / 2), fill="violet", ink="white")
f.set("s", text="(2, 3) → (3,)")
f.snap("2 rows gayab, 3 number bache: 65, 75, 55. Yeh har subject ka ausat hai.")

# The matrix product, one number after another.
P = [[1, 2], [3, 4]]
f = Film("matrix-guna", "p @ p ka har number kaise banta hai", "* aur @ alag hain", 1, h=176)
S, G = 38, 4
at = lambda left, r, c: (left + c * (S + G), 34 + r * (S + G))
for id, left, color in (("a", 12, "brand"), ("b", 120, "accent")):
    for r in range(2):
        for c in range(2):
            f.box(f"{id}{r}{c}", *at(left, r, c), S, S, P[r][c], fill=PALE[color], size=16)
for r in range(2):
    for c in range(2):
        f.box(f"o{r}{c}", *at(228, r, c), S, S, "", fill="page", edge="edge", size=16, ink="white")
f.text("op", 106, 74, "@", ink="violet", size=17)
f.text("eq", 214, 74, "=", ink="soft", size=17)
f.text("n0", 52, 18, "p", ink="brand")
f.text("n1", 160, 18, "p", ink="accent")
f.text("n2", 268, 18, "jawab", ink="good")
f.text("t", 160, 148, "pehle ki row x doosre ka column", ink="soft", size=14)
f.snap("`@` mein pehle matrix ki ek row, doosre ke ek column se milti hai. Dekho kaise.")
for r, c, say in [(0, 0, "Row 0 aur column 0: saamne wale guna karo, phir jod do. 1 aur 6 milkar 7."), (0, 1, "Row wahi, column agla. 2 aur 8 milkar 10."),
                  (1, 0, "Ab doosri row, phir se pehla column. 3 aur 12 milkar 15."), (1, 1, "Aakhri: row 1 aur column 1. Jawab mein 4 number, har ek ek row aur ek column se bana.")]:
    for i in range(2):
        for j in range(2):
            f.set(f"a{i}{j}", fill="brand" if i == r else "brandSoft", ink="white" if i == r else "text")
            f.set(f"b{i}{j}", fill="accent" if j == c else "accentSoft", ink="white" if j == c else "text")
            if f.stage[f"o{i}{j}"]["text"]:
                f.set(f"o{i}{j}", fill="goodSoft", edge="none", ink="good")
    v = sum(P[r][k] * P[k][c] for k in range(2))
    f.set(f"o{r}{c}", text=v, fill="good", edge="none", ink="white")
    f.set("t", text=f"{P[r][0]} x {P[0][c]}  +  {P[r][1]} x {P[1][c]}  =  {v}", ink="text", size=16)
    f.snap(say)
star = [[v * v for v in row] for row in P]
f.set("op", text="*")
f.set("n2", text="jawab")
for i in range(2):
    for j in range(2):
        color = ["brand", "accent", "violet", "pink"][2 * i + j]
        for id in "abo":
            f.set(f"{id}{i}{j}", fill=color, ink="white", edge="none")
        f.set(f"o{i}{j}", text=star[i][j])
f.set("t", text="*  :  bas apne saathi se guna", size=14, ink="soft")
f.snap("`*` bilkul alag hai: har number sirf apni jagah wale saathi se guna hota hai. 1, 4, 9, 16.")
