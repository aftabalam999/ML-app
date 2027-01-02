import math

from kit import Film, num


def softmax(s):
    e = [math.exp(v) for v in s]
    return [v / sum(e) for v in e]


# The example of the lesson: what "woh" takes from the others.
WORDS, SCORE, COLOR = ["Asha", "chai", "pi"], [2, 1, 0], ["brand", "accent", "good"]
p = softmax(SCORE)
f = Film("woh-ka-vector", "\"woh\" apna matlab kahan se laata hai", "Attention: kaun kisko dekhe", 3, h=205)
X = [20, 92, 164]
for i, t in enumerate(WORDS):
    f.box(f"k{i}", X[i], 24, 60, 28, t, fill=COLOR[i] + "Soft", ink=COLOR[i], size=14)
f.box("q", 246, 24, 60, 28, "woh", fill="violet", ink="white", size=14)
f.snap("\"woh\" akela kuch nahi batata. Uska Query poochhta hai: main kiski baat kar raha hoon?")
mid = lambda i: X[i] + 30
for i, s in enumerate(SCORE):
    a, b = 276, mid(i)
    low = 78 + 16 * (2 - i)
    f.curve(f"c{i}", [(a + (b - a) * u / 20, 54 + (low - 54) * 4 * (u / 20) * (1 - u / 20)) for u in range(21)], color="violet", thick=2)
    f.box(f"s{i}", X[i], 118, 60, 24, f"score {s}", fill="page", size=12)
f.snap("Query har shabd ki Key se mila. Score aaye: Asha 2, chai 1, pi 0.")
for i in range(3):
    f.set(f"c{i}", thick=1 + 9 * p[i])
    f.set(f"s{i}", text=num(p[i]), fill="violetSoft", ink="violet", size=14)
f.snap("Softmax ne score ko dhyaan banaya, jod 1. Lakeer jitni moti, dhyaan utna zyada.")
f.text("n", 20, 160, "naya \"woh\"", ink="violet", align="left")
left = 20
for i in range(3):
    f.box(f"v{i}", X[i], 24, 60, 28, "", fill=COLOR[i], alpha=0)
for i in range(3):
    wide = 286 * p[i]
    f.set(f"v{i}", x=left, y=172, w=wide, h=26, alpha=1, text=f"{WORDS[i]} {round(p[i] * 100)}%" if i < 2 else "9%", ink="white", size=13 if i < 2 else 11)
    left += wide
f.snap("Har shabd ne dhyaan ke hisaab se apni Value di. Naya \"woh\" sabse zyada Asha se bana. (Score namoona hain.)")

# The causal mask, with invented scores.
LINE = ["chai", "kaise", "banti", "hai"]
S = [[1, 2, 0, 1], [1, 1, 2, 0], [2, 1, 1, 2], [1, 0, 2, 1]]
f = Film("mask", "Aage wala shabd chhupana kyun zaroori hai", "Causal mask aur teen parivaar", 1, h=205)
L, T, CW, CH = 62, 38, 62, 32
for i, t in enumerate(LINE):
    f.text(f"c{i}", L + CW * i + 29, 27, t, size=13)
    f.text(f"r{i}", L - 8, T + CH * i + 14, t, size=13, align="right")
f.text("h", L + 2 * CW, 9, "kisko dekh raha hai", ink="soft", size=11)


def cells(rows, **v):
    for i in range(4):
        for j in range(4):
            name = f"g{i}_{j}"
            if name not in f.stage:
                f.box(name, L + CW * j, T + CH * i, CW - 4, CH - 4, "", fill="page")
            f.set(name, text=rows[i][j], **v)


cells(S)
f.text("n", 160, 184, "score (namoona)", ink="soft", size=12)
f.snap("Har row ek token hai, aur woh baaki tokens ko score deta hai. Training mein poori line saamne hoti hai.")
for j in (2, 3):
    f.set(f"g1_{j}", edge="miss")
f.set("r1", ink="miss")
f.snap("Dikkat: \"kaise\" ko batana hai ki agla shabd kya hai. Par \"banti\" toh saamne hi likha hai. Nakal ho jaayegi!")
f.set("r1", ink="text")
for i in range(4):
    for j in range(i + 1, 4):
        f.set(f"g{i}_{j}", text="-inf", fill="missSoft", ink="miss", edge="none")
f.set("n", text="aage ke score = minus infinity")
f.snap("Causal mask aage wale har score ko minus infinity kar deta hai. Seedhi jaisa kona band ho gaya.")
P = [softmax(row[: i + 1]) + [0] * (3 - i) for i, row in enumerate(S)]
for i in range(4):
    for j in range(4):
        on = j <= i
        f.set(f"g{i}_{j}", text=num(P[i][j]), fill=("violet" if P[i][j] > 0.45 else "violetSoft") if on else "page", ink=("white" if P[i][j] > 0.45 else "violet") if on else "soft")
f.set("n", text="dhyaan: har row ka jod 1")
f.snap("Softmax ke baad aage ka dhyaan 0 hai. \"chai\" sirf khud ko dekhta hai, \"hai\" sabko.")
f.set("n", text="4 row = 4 sawaal, ek hi baar mein", ink="good", size=13)
for i in range(4):
    f.set(f"r{i}", ink="good")
f.snap("Fayda: ek hi line se har jagah ka sawaal saath mein train hota hai, aur kisi ko apna jawab nahi dikhta.")

# A photo becomes a line of tokens.
SKY, SUN, HILL, GRASS, HOUSE = "brandSoft", "accent", "violetSoft", "good", "miss"
PIC = [[SKY, SKY, SKY, SUN], [SKY, HOUSE, SKY, SKY], [HILL, HOUSE, HOUSE, SKY], [GRASS, GRASS, GRASS, GRASS]]
f = Film("photo-ke-tukde", "Photo tokens ki line kaise banti hai", "Photo token kaise banti hai", 2, h=190)
f.box("bg", 95, 20, 128.5, 128.5, "", fill="brandSoft")
for r in range(4):
    for c in range(4):
        f.box(f"p{r}{c}", 95 + 32 * c, 20 + 32 * r, 32.5, 32.5, "", fill=PIC[r][c])
f.snap("Ek chhoti photo: aasmaan, suraj, ghar aur ghaas. Transformer ko photo nahi, tokens ki line chahiye.")
f.drop("bg")
for r in range(4):
    for c in range(4):
        f.set(f"p{r}{c}", x=82 + 41 * c, y=8 + 41 * r, w=32, h=32)
f.snap("Toh photo ko barabar chaukor tukdon (patch) mein kaato. Yahan 4 x 4 = 16 tukde.")
for r in range(4):
    for c in range(4):
        k = 4 * r + c
        f.set(f"p{r}{c}", x=4 + 19.6 * k, y=30, w=17.5, h=17.5)
f.snap("Ab pehli row, phir doosri, phir teesri: sabko ek line mein rakh do. Har tukda ek token banega.")
for k in range(16):
    x = 4 + 19.6 * k
    f.box(f"v{k}", x, 84, 17.5, 40, "", fill="violetSoft")
    f.text(f"n{k}", x + 8.75, 136, k + 1, size=11, ink="violet")
f.arrow("a", 160, 52, 160, 80, color="violet")
f.text("l", 172, 66, "Linear layer", ink="violet", align="left")
f.text("pos", 160, 154, "position: kaunsa tukda kahan tha", ink="violet", size=12)
f.snap("Linear layer har tukde ke numbers se ek vector banati hai. Saath mein position judti hai, warna suraj neeche bhi ho sakta tha.")
f.drop("*")
side = 224 // 16


def cuts(n):
    f.box("ph", 20, 20, 140, 140, "", fill="brandSoft", edge="brand")
    for i in range(1, n):
        f.line(f"h{i}", 20, 20 + 140 * i / n, 160, 20 + 140 * i / n, color="brand", thick=1)
        f.line(f"u{i}", 20 + 140 * i / n, 20, 20 + 140 * i / n, 160, color="brand", thick=1)


cuts(side)
f.text("s", 90, 174, "224 x 224", ink="soft", size=12)
f.text("m", 240, 64, f"{side} x {side}", size=15)
f.text("k", 240, 90, f"{side * side} tokens", size=18, ink="violet")
f.snap(f"Asli size: 224 ki photo, 16 ka patch. Ek side par {side} tukde, kul {side} x {side} = {side * side} tokens.")
f.drop("h*", "u*", "ph")
cuts(2 * side)
f.set("s", text="448 x 448")
f.set("m", text=f"{2 * side} x {2 * side}")
f.set("k", text=f"{4 * side * side} tokens", ink="miss")
f.snap(f"Photo ki side double ki toh tokens {4 * side * side}, yaani 4 guna. Isliye badi photo zyada time aur context leti hai.")
