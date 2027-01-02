import statistics

import numpy as np

from kit import Film, num

# The table of the code, washed step by step in the same order.
f = Film("table-dhona", "Ek gandi table ko dhote hain", "Code mein, sahi kram ke saath", 0, h=196)
ROWS = [("Pune", '"800"'), ("pune", '"1200"'), ("Delhi", "khaali"), ("Delhi", "khaali"), ("Jaipur", '"2000"')]
TOP, STEP = 40, 31
f.text("hc", 54, 24, "shehar", ink="soft")
f.text("hs", 146, 24, "size", ink="soft")
for r, (c, s) in enumerate(ROWS):
    f.box(f"c{r}", 10, TOP + STEP * r, 88, 27, c, fill="page")
    f.box(f"s{r}", 102, TOP + STEP * r, 88, 27, s, fill="page", ink="miss" if s == "khaali" else "text")
f.snap("5 rows ki gandi table. Dhoondo: kya do baar hai, kya khaali hai, aur kaunsi spelling alag hai?")
f.set(["c2", "s2", "c3", "s3"], edge="miss")
f.text("say", 204, TOP + STEP * 3, "do baar", ink="miss", align="left")
f.snap("Delhi wali row do baar hai, bilkul ek jaisi. Yahan yeh galti hai, toh ek hi rakhenge.")
f.drop("c3", "s3", "say")
f.set(["c2", "s2"], edge="none")
f.set(["c4", "s4"], y=TOP + STEP * 3)
f.set("c1", text="Pune", fill="goodSoft", edge="good")
f.text("say", 204, TOP + STEP + 13, "pune → Pune", ink="good", align="left")
f.snap("Row hat gayi. Ab pune ko Pune karo, warna model inko do alag shehar maan lega.")
f.set("c1", fill="page", edge="none")
for r, v in ((0, 800), (1, 1200), (4, 2000)):
    f.set(f"s{r}", text=v, fill="goodSoft", edge="good")
f.set("say", text="text → number")
f.snap("\"1200\" quotes mein tha, yaani text. Usko number banao, tabhi hisaab ho paayega.")
median = statistics.median([800, 1200, 2000])
f.set(["s0", "s1", "s4"], fill="page", edge="none")
f.set("s2", text=median, fill="goodSoft", edge="good", ink="text")
f.set("say", text=f"median {median}", y=TOP + STEP * 2 + 13)
f.snap(f"Khaali size mein median bharo. 800, 1200, 2000 ke beech wala {median} hai.")
f.drop("say", "hc")
f.set("s2", fill="page", edge="none")
f.set("hs", x=46)
CITY = ["Delhi", "Jaipur", "Pune"]
for r, c in ((0, "Pune"), (1, "Pune"), (2, "Delhi"), (4, "Jaipur")):
    row = TOP + STEP * (3 if r == 4 else r)
    f.set(f"s{r}", x=10, w=72)
    f.drop(f"c{r}")
    for k, name in enumerate(CITY):
        f.box(f"o{r}_{k}", 88 + 74 * k, row, 70, 27, int(name == c), fill="brand" if name == c else "page", ink="white" if name == c else "soft")
for k, name in enumerate(CITY):
    f.text(f"h{k}", 123 + 74 * k, 24, name, ink="brand")
f.snap("Aakhir mein shehar ke naam 0/1 columns ban gaye. Ab poori table numbers ki hai, model isko padh sakta hai.")

# Zeros that are really gaps.
f = Film("zero-khaali", "Yeh 0 asal mein khaali hai", "0 jo asal mein khaali hai", 2, h=196)
H = [150, 160, 0, 170, 0, 160]
BASE, UNIT = 168, 0.82
bar = lambda v: dict(y=BASE - v * UNIT, h=v * UNIT)
f.line("zero", 14, BASE, 306, BASE, color="edge")
for i, v in enumerate(H):
    at = bar(v)
    f.box(f"b{i}", 20 + 36 * i, at["y"], 28, at["h"], fill="brand" if v else "miss")
    f.text(f"t{i}", 34 + 36 * i, BASE + 13, v, size=12, ink="text" if v else "miss")
f.text("u", 234, BASE + 13, "height (cm)", ink="soft", size=12, align="left")
f.snap("6 logon ki height. Do logon ki 0 likhi hai. Zinda insaan 0 cm ka ho sakta hai kya?")
wrong = sum(H) / 6
f.line("m", 14, BASE - wrong * UNIT, 232, BASE - wrong * UNIT, color="miss", thick=3, dashed=True)
f.text("mt", 238, BASE - wrong * UNIT, f"{num(wrong)}", ink="miss", size=14, align="left")
f.snap(f"Seedha average lo toh {num(wrong)}. Dekho line kahan hai: kisi asli insaan ke aas-paas bhi nahi. 0 ne neeche kheench liya.")
for i in (2, 4):
    f.set(f"t{i}", text="khaali", size=11)
    f.box(f"q{i}", 20 + 36 * i, BASE - 60, 28, 60, "?", fill="page", edge="miss", ink="miss", size=16)
f.drop("m", "mt")
f.snap("Pehle sach likho: 0 ko khaali (NaN) banao. Abhi kuch bharo mat.")
good = [v for v in H if v]
mean = sum(good) / len(good)
f.line("m", 14, BASE - mean * UNIT, 232, BASE - mean * UNIT, color="good", thick=3, dashed=True)
f.text("mt", 238, BASE - mean * UNIT, num(mean), ink="good", size=14, align="left")
f.snap(f"Ab average sirf asli 4 logon ka: {num(sum(good))} / 4 = {num(mean)}. Line sahi jagah aa gayi.")
for i in (2, 4):
    f.set(f"q{i}", text="", fill="goodSoft", edge="good", **bar(mean))
    f.set(f"t{i}", text=num(mean), ink="good", size=12)
f.top("m")
f.snap(f"Ab khaali jagah {num(mean)} se bharo. Kram yaad rakho: pehle 0 hatao, phir average nikalo.")

# The fences of the IQR.
f = Film("iqr-had", "IQR ki deewar: kaun bahar hai?", "Bahut door ki values: outlier", 3, h=176)
V = np.array([12, 14, 15, 16, 18, 20, 95])
q1, q3 = np.percentile(V, [25, 75])
iqr = q3 - q1
low, top = q1 - 1.5 * iqr, q3 + 1.5 * iqr
p = lambda v: 12 + (v - 7) * 12.7
Y = 96
f.line("ax", 6, Y, 258, Y, color="edge")
f.line("ax2", 272, Y, 314, Y, color="edge")
f.text("br", 265, Y, "//", ink="soft", size=14)
for i, v in enumerate(V):
    x = 294 if v == 95 else p(v)
    f.dot(f"d{i}", x, Y, 5.5)
    f.text(f"t{i}", x, Y + 21, v, size=11)
f.snap("7 din ka chai kharch, chhote se bada. 95 bahut door hai, isliye patti beech mein kaat di hai.")
f.box("iqr", p(q1), Y - 12, p(q3) - p(q1), 24, fill="violetSoft", edge="violet")
f.top(*[f"d{i}" for i in range(7)])
f.text("q", (p(q1) + p(q3)) / 2, Y - 24, f"IQR {num(iqr)}", ink="violet")
f.text("q1", p(q1), Y + 38, f"Q1 {num(q1)}", ink="violet", size=12)
f.text("q3", p(q3) + 8, Y + 38, f"Q3 {num(q3)}", ink="violet", size=12)
f.snap(f"Beech ke 50% ka dabba: Q1 = {num(q1)} se Q3 = {num(q3)}. Iski chaudai IQR hai, {num(iqr)}.")
for id, v, q in (("l", low, q1), ("h", top, q3)):
    f.line(f"w{id}", p(v), 42, p(v), Y + 12, color="accent", thick=3)
    f.arrow(f"a{id}", p(q), 54, p(v) + (3 if id == "l" else -3), 54, color="accent", thick=1.5)
    f.text(f"n{id}", max(24, p(v)), 30, num(v), ink="accent")
f.text("step", 128, 12, f"dono taraf 1.5 x IQR = {num(1.5 * iqr)}", ink="accent", size=12)
f.snap(f"Dabbe se dono taraf {num(1.5 * iqr)} aage deewar khadi karo: {num(low)} aur {num(top)}.")
f.set("d6", fill="miss", w=8)
f.text("out", 312, Y - 20, "bahar!", ink="miss", align="right")
f.snap("6 din deewar ke andar, 95 bahar. Yeh outlier hai. Par galti hai ya party ka din, yeh tum jaancho.")
mean, std = V.mean(), V.std(ddof=1)
f.text("z", 160, 160, f"z-score: (95 - {num(mean, 1)}) / {num(std, 1)} = {num((95 - mean) / std)}, 3 se kam", size=12)
f.snap("z-score yahan dhokha khaata hai: 95 ne khud average aur failaav bada kar diya, isliye pakda nahi gaya.")
