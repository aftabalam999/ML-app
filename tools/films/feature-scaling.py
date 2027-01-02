import numpy as np
from sklearn.preprocessing import MinMaxScaler, RobustScaler, StandardScaler

from kit import Film, num

HOUSES = np.array([[800, 2], [1200, 3], [1500, 3], [2000, 4], [2500, 5]], dtype=float)
NEW = np.array([1250.0, 5.0])
DEAR = [0, 0, 1, 1, 1]

# The map as KNN sees it: first with the real numbers, then scaled. One length on the stage is one length in both directions.
f = Film("paas-kaun", "Scaling se paas wala ghar hi badal gaya", "Bina scaling KNN kaise phisalta hai", 3, h=246)
scaler = StandardScaler().fit(HOUSES)
U, CX, CY = 62, 138, 126
x = lambda s: CX + (s - scaler.mean_[0]) / scaler.scale_[0] * U
raw_y = lambda k: CY - (k - scaler.mean_[1]) / scaler.scale_[0] * U  # the same step for 1 room as for 1 sq ft
new_y = lambda k: CY - (k - scaler.mean_[1]) / scaler.scale_[1] * U
far = lambda a, b: float(np.linalg.norm(a - b))
f.line("ax", 30, 222, 300, 222, color="edge")
f.text("axl", 306, 234, "size", ink="soft", size=12, align="right")
f.text("k1", 30, 234, "neela = sasta ilaaka", ink="brand", size=12, align="left")
f.text("k2", 150, 234, "narangi = mehenga", ink="accent", size=12, align="left")
for i, (s, k) in enumerate(HOUSES):
    f.dot(f"h{i}", x(s), raw_y(k), 7, fill="accent" if DEAR[i] else "brand")
    f.text(f"t{i}", x(s), raw_y(k) + 18, num(s), size=12)
f.dot("n", x(NEW[0]), raw_y(NEW[1]), 6, fill="white", edge="text", thick=2.5)
f.text("nt", x(NEW[0]), CY - 24, "naya: 1250", size=12)
f.snap("KNN bina scaling ke aisa dekhta hai. 2 kamre ya 5, size ke saamne farq itna chhota ki sab ek hi line par lagte hain.")
f.box("a", 30, 168, 190, 24, f"1200 wala: doori {num(far(HOUSES[1], NEW))}", fill="brandSoft", size=12)
f.set("n", fill="brand")
f.set("h1", edge="text", thick=2.5)
f.snap(f"Sabse paas 1200 wala: doori {num(far(HOUSES[1], NEW))}. 3 aur 5 kamron ka farq na ke barabar gina gaya. Jawab: sasta ilaaka.")
f.drop("a")
f.set("h1", edge="none")
for i, (s, k) in enumerate(HOUSES):
    f.set(f"h{i}", y=new_y(k))
    f.set(f"t{i}", y=new_y(k) + 18)
f.set("t0", x=x(800) + 12, y=new_y(2), align="left")
f.set("n", y=new_y(NEW[1]), fill="white")
f.set("nt", x=x(NEW[0]) + 12, y=new_y(NEW[1]), text="naya: 1250", align="left")
f.line("ay", 30, 20, 30, 222, color="edge")
f.text("ayl", 6, 8, "kamre", ink="soft", size=12, align="left")
for k in (2, 3, 4, 5):
    f.text(f"k{k}t", 24, new_y(k), k, ink="soft", size=12, align="right")
f.snap("Scaling ki: dono features ek jaisi naap par. Ab kamron ka farq bhi utna hi dikhta hai aur ghar upar-neeche phail gaye.")
z, zn = scaler.transform(HOUSES), scaler.transform([NEW])[0]
d1, d3 = far(z[1], zn), far(z[3], zn)
nx, ny = x(NEW[0]), new_y(NEW[1])
f.line("l1", nx, ny, x(1200), new_y(3), color="brand", thick=2, dashed=True)
f.line("l3", nx, ny, x(2000), new_y(4), color="accent", thick=3.5)
f.top("h1", "h3", "n")
f.set("n", fill="accent")
f.text("d1", nx - 8, (ny + new_y(3)) / 2 + 6, num(d1), ink="brand", align="right", size=14)
f.text("d3", (nx + x(2000)) / 2 + 10, (ny + new_y(4)) / 2 - 10, num(d3), ink="accent", align="left", size=14)
f.snap(f"Ab 2000 wala paas hai: {num(d3)}, jabki 1200 wala {num(d1)} door. Jawab badal kar mehenga ilaaka ho gaya. Data wahi, naap nayi.")

# Standardisation: the dots stay, the ruler changes.
f = Film("patti-badli", "z-score: dots wahi, patti nayi", "Standardisation: average 0, failaav 1", 3, h=136)
SIZES = HOUSES[:, 0]
mean, std = SIZES.mean(), SIZES.std()
p = lambda s: 30 + (s - 800) / 1700 * 258
f.line("ax", 10, 84, 310, 84, color="edge")
for i, s in enumerate(SIZES):
    f.dot(f"d{i}", p(s), 84, 7)
    f.text(f"t{i}", p(s), 106, num(s), size=12)
f.text("u", 310, 126, "sq ft", ink="soft", size=12, align="right")
f.snap("5 gharon ka size. Patti abhi sq ft mein hai: 800 se 2500.")
f.line("m", p(mean), 34, p(mean), 94, color="accent")
f.text("mt", p(mean), 24, f"average {num(mean)}", ink="accent")
f.top("d2", "d3")
f.snap(f"Pehle average nikalo: {num(mean)}. Yahi nayi patti ka 0 banega.")
for i, s in enumerate(SIZES):
    f.set(f"t{i}", text=f"{s - mean:+.0f}")
f.set("u", text="average se kitna door (sq ft)")
f.set("mt", text="0")
f.snap("Har value se average ghatao. 800 ab -800 hai, yaani average se 800 neeche. 2500 ab +900 hai.")
for k in (-1, 1):
    a, b = sorted((p(mean), p(mean + k * std)))
    f.box(f"s{k}", a + 1, 46, b - a - 2, 20, f"1 failaav = {num(std, 0)}" if k == 1 else "1 failaav", fill="violetSoft", ink="violet", size=11)
f.snap(f"Ab nayi naap lo: 1 failaav, yaani standard deviation, {num(std, 0)} sq ft. Dekho ek kadam kitna lamba hai.")
for i, s in enumerate(SIZES):
    f.set(f"t{i}", text=num((s - mean) / std))
f.set("u", text="z: kitne failaav door")
f.snap("Failaav se bhaag do: 800 ka z -1.34, 2500 ka 1.51. Ek bhi dot hila nahi, sirf patti badli.")

# One far value and three rulers.
f = Film("kone-mein", "Ek 400 ne sabko kone mein dhakel diya", "Kaunsa tareeka kab?", 2, h=136)
V = np.array([20, 25, 30, 35, 400.0])
LEFT, WIDE = 24, 272
f.line("ax", 10, 76, 310, 76, color="edge")
f.text("name", 10, 14, "MinMaxScaler: 0 se 1", align="left", size=14)
short = MinMaxScaler().fit_transform(V[:4, None]).ravel()
for i in range(4):
    f.dot(f"d{i}", LEFT + WIDE * short[i], 76, 7)
    f.text(f"v{i}", LEFT + WIDE * short[i], 56, num(V[i]), size=12)
    f.text(f"z{i}", LEFT + WIDE * short[i], 98, num(short[i]), size=12, ink="soft")
f.text("k", 10, 122, "upar asli value, neeche scaled", ink="soft", size=12, align="left")
f.snap("20, 25, 30, 35. Min-max sabse chhoti ko 0 aur sabse badi ko 1 banata hai. Sab achhe se phaile hain.")
full = MinMaxScaler().fit_transform(V[:, None]).ravel()
for i in range(4):
    f.set(f"d{i}", x=LEFT + WIDE * full[i])
f.drop("v*", "z*")
f.text("v", LEFT - 8, 56, "20 se 35", size=12, align="left")
f.text("z", LEFT - 8, 98, f"0 se {num(full[3])}", size=12, ink="soft", align="left")
f.dot("d4", LEFT + WIDE, 76, 7, fill="miss")
f.text("v4", LEFT + WIDE, 56, "400", size=12, ink="miss")
f.text("z4", LEFT + WIDE, 98, "1", size=12, ink="soft")
f.snap(f"Ab ek 400 aa gaya. Wahi 1 ban gaya aur baaki chaaron 0 se {num(full[3])} ke beech chipak gaye.")
rob = RobustScaler().fit_transform(V[:, None]).ravel()
f.set("name", text="RobustScaler: median aur IQR se")
f.drop("v", "z", "d4")
for i in range(4):
    at = LEFT + 130 * (rob[i] + 1)
    f.set(f"d{i}", x=at)
    f.text(f"v{i}", at, 56, num(V[i]), size=12)
    f.text(f"z{i}", at, 98, num(rob[i]), size=12, ink="soft")
f.arrow("d4a", 262, 76, 308, 76, color="miss", thick=3)
f.set("v4", x=288)
f.set("z4", x=288, text=num(rob[4]))
f.snap(f"RobustScaler median aur beech ke 50% se naapta hai. Chaaron phir phail gaye, aur 400 bahut door, {num(rob[4])} par, apni jagah raha.")
