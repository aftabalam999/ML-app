from kit import Film

# The worked example: dark above, light below, and a filter for a lying edge.
PHOTO = [[10] * 5] * 2 + [[200] * 5] * 3
FILTER = [[-1] * 3, [0] * 3, [1] * 3]
OUT = [[sum(PHOTO[r + a][c + b] * FILTER[a][b] for a in range(3) for b in range(3)) for c in range(3)] for r in range(3)]
assert OUT == [[570] * 3, [570] * 3, [0] * 3]
f = Film("khidki", "Khidki sarakti hai, feature map banta hai", "Haath se: leta hua kinara", 2, h=214)
f.text("tp", 81, 10, "photo 5 x 5", ink="soft", size=12)
for r, row in enumerate(PHOTO):
    for c, v in enumerate(row):
        f.box(f"p{r}_{c}", 6 + 30 * c, 22 + 30 * r, 28, 28, v, fill="soft" if v < 100 else "page", ink="white" if v < 100 else "text", size=12)
f.text("tf", 260, 10, "filter", ink="soft", size=12)
f.grid("f", FILTER, 211, 20, 32, h=22, gap=2, fill="violetSoft", ink="violet", size=12)
f.text("to", 260, 106, "feature map", ink="soft", size=12)
f.grid("o", [[""] * 3] * 3, 211, 116, 32, h=22, gap=2, fill="brandSoft", size=12)
f.snap("Photo mein upar andhera (10) hai, neeche roshni (200). Filter poochhta hai: neeche upar se kitna chamakdaar hai?")
f.box("win", 5, 21, 90, 90, fill="none", edge="violet", thick=3.5)
f.text("calc", 160, 200, "", size=14, ink="violet")


def stand(r, c, say, cells):
    f.set("win", x=5 + 30 * c, y=21 + 30 * r)
    f.set("calc", text=f"3 x {PHOTO[r + 2][c]} - 3 x {PHOTO[r][c]} = {OUT[r][c]}")
    for a, b in cells:
        v = OUT[a][b]
        f.set(f"o{a}_{b}", text=v, fill="good" if v else "page", ink="white" if v else "text")
    for a in range(3):
        for b in range(3):
            f.set(f"o{a}_{b}", edge="violet" if (a, b) == (r, c) else "none")
    f.snap(say)


stand(0, 0, "Khidki pehle kone par rakhi. Upar-neeche pade numbers guna karke jod do: 570. Map ka pehla khaana bhar gaya.", [(0, 0)])
stand(0, 1, "Khidki ek khaana daayein sarki. Filter wahi, hisaab wahi, naya khaana bhara.", [(0, 1)])
stand(1, 2, "Aise hi sarakte hue do rows bhar gayi. Dono jagah khidki ke upar andhera hai aur neeche roshni.", [(0, 2), (1, 0), (1, 1), (1, 2)])
stand(2, 2, "Aakhri row: khidki mein sab 200 hai. Plus aur minus kat gaye, jawab 0.", [(2, 0), (2, 1), (2, 2)])
f.drop("win", "calc")
f.set("o2_2", edge="none")
f.line("edge", 2, 81, 158, 81, color="good", thick=5)
f.text("m", 160, 196, "bada number = kinara yahan hai", ink="good", size=14)
f.snap("Map ke bade numbers bata rahe hain ki kinara kahan hai. Ek hi chhote filter ne poori photo dekh li.")

# How many windows see each pixel; padding and stride.
f = Film("padding-stride", "Padding aur stride se kya badalta hai", "Padding, stride aur output ka size", 5, h=212)
S = 24


def sees(n, pad):
    """For every pixel of an n x n photo: how many 3 x 3 windows it lies in."""
    one = [sum(1 for s in range(-pad, n + pad - 2) if s <= i <= s + 2) for i in range(n)]
    return [[a * b for b in one] for a in one]


X0, Y0 = 34, 40
for r in range(7):
    for c in range(7):
        if r in (0, 6) or c in (0, 6):
            f.box(f"z{r}_{c}", X0 + S * (c - 1), Y0 + S * (r - 1), S - 2, S - 2, "0", fill="page", ink="soft", size=11, alpha=0)
for r in range(5):
    for c in range(5):
        f.box(f"p{r}_{c}", X0 + S * c, Y0 + S * r, S - 2, S - 2, "", fill="brandSoft", size=12)
        f.box(f"o{r}_{c}", 214 + 18 * min(c, 2), 58 + 18 * min(r, 2), 16, 16, fill="good", alpha=int(r < 3 and c < 3))
f.box("win", X0 - 1, Y0 - 1, 3 * S, 3 * S, fill="none", edge="violet", thick=3.5)
f.text("tp", X0 + 2.5 * S - 1, 196, "photo 5 x 5", ink="soft", size=12)
f.text("to", 258, 196, "map 3 x 3", ink="good", size=14)
f.text("top", 160, 8, "padding 0, stride 1", size=13)
f.snap("5 x 5 photo par 3 x 3 khidki. Woh sirf 3 x 3 = 9 jagah baith sakti hai, isliye map chhota ho gaya.")


def count(pad):
    for r, row in enumerate(sees(5, pad)):
        for c, v in enumerate(row):
            f.set(f"p{r}_{c}", text=v, fill="violet" if v > 5 else "violetSoft", ink="white" if v > 5 else "text")
            if (r, c) in ((0, 0), (0, 4), (4, 0), (4, 4)):
                f.set(f"p{r}_{c}", edge="miss" if v == 1 else "good")


count(0)
f.set("win", alpha=0)
f.text("note", 258, 30, "kitni khidkiyon\nmein aaya", ink="violet", size=12)
f.snap("Number batata hai ki pixel kitni khidkiyon mein aaya. Beech wala 9 mein, kone wala sirf 1 mein. Kone ki baat dab jaati hai.")
f.set([k for k in f.stage if k[0] == "z"], alpha=1)
count(1)
for r in range(5):
    for c in range(5):
        f.set(f"o{r}_{c}", x=214 + 18 * c, y=58 + 18 * r, alpha=1)
f.set("to", text="map 5 x 5")
f.set("top", text="padding 1, stride 1")
f.set("win", x=X0 - S - 1, y=Y0 - S - 1, alpha=1)
f.snap("Padding 1: chaaron taraf 0 ki patti. Ab kona 4 khidkiyon mein aata hai, aur map 5 x 5 hi rehta hai.")
f.set([k for k in f.stage if k[0] == "z"], alpha=0)
f.drop("note")
for r in range(5):
    for c in range(5):
        f.set(f"p{r}_{c}", text="", fill="brandSoft", edge="none")
        f.set(f"o{r}_{c}", x=214 + 18 * min(c, 1), y=58 + 18 * min(r, 1), alpha=int(r < 2 and c < 2))
f.set("win", x=X0 - 1, y=Y0 - 1)
f.box("win2", X0 - 1 + 2 * S, Y0 - 1, 3 * S, 3 * S, fill="none", edge="accent", thick=3.5)
f.arrow("hop", X0 + 4, Y0 - 12, X0 + 4 + 2 * S, Y0 - 12, color="accent", thick=2.5)
f.set("to", text="map 2 x 2")
f.set("top", text="padding 0, stride 2")
f.snap("Stride 2: khidki ek nahi, do khaane sarakti hai. Isliye kam jagah baithti hai aur map 2 x 2 reh jaata hai.")

# Max pooling, and the same find one pixel away. The numbers of the map are made up.
f = Film("pool", "MaxPool: sabse bada number rakho", "ReLU, pooling aur flatten", 2, h=176)
MAP = [[9, 1, 0, 2], [3, 0, 1, 0], [0, 2, 4, 1], [1, 0, 0, 3]]


def pool(m):
    return [[max(m[2 * r + a][2 * c + b] for a in (0, 1) for b in (0, 1)) for c in (0, 1)] for r in (0, 1)]


P = ["brandSoft", "accentSoft", "goodSoft", "violetSoft"]
C = ["brand", "accent", "good", "violet"]
for r in range(4):
    for c in range(4):
        f.box(f"m{r}_{c}", 10 + 36 * c + 6 * (c // 2), 8 + 36 * r + 6 * (r // 2), 34, 34, "" if MAP[r][c] == 9 else MAP[r][c], fill=P[r // 2 * 2 + c // 2], size=14)
f.dot("nine", 27, 25, 14, fill="brandDeep", text="9", size=15)
f.arrow("go", 174, 81, 212, 81)
for r in (0, 1):
    for c in (0, 1):
        f.box(f"o{r}{c}", 222 + 44 * c, 37 + 44 * r, 42, 42, "", fill=P[r * 2 + c], edge=C[r * 2 + c], size=17)
f.snap("Yeh ek feature map hai (numbers banaye hue). 9 matlab pattern yahan pakka mila. Map ko 2 x 2 ke tukdon mein baanto.")
for r, row in enumerate(pool(MAP)):
    for c, v in enumerate(row):
        f.set(f"o{r}{c}", text=v)
f.snap("Har tukde ka sabse bada number rakho, baaki chhod do. 16 numbers se 4 bache, aur koi weight nahi laga.")
moved = [r[:] for r in MAP]
moved[0][0], moved[1][1] = 0, 9
f.set("m0_0", text=0)
f.set("m1_1", text="")
f.set("nine", x=27 + 36, y=25 + 36)
assert pool(moved) == pool(MAP)
f.snap("Ab cheez photo mein ek pixel khisak gayi, 9 bhi khisak gaya. Nateeja phir bhi wahi: 9.")
far = [r[:] for r in MAP]
far[0][0], far[1][1], far[1][2] = 0, 0, 9
f.set("m1_1", text=0)
f.set("m1_2", text="")
f.set("nine", x=27 + 36 * 2 + 6)
for r, row in enumerate(pool(far)):
    for c, v in enumerate(row):
        f.set(f"o{r}{c}", text=v)
f.snap("Par 9 doosre tukde mein chala jaaye toh nateeja badal jaata hai. Pooling chhote khiskaav sambhaalti hai, bade nahi.")
