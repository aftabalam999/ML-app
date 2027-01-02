import math

from kit import Film, num

# The lesson's two words.
Q = K = [[1, 0], [0, 1]]
V = [[10, 0], [0, 20]]
score = [sum(a * b for a, b in zip(Q[0], k)) for k in K]
scaled = [s / math.sqrt(2) for s in score]
e = [math.exp(s) for s in scaled]
weight = [v / sum(e) for v in e]
new = [sum(w * v[i] for w, v in zip(weight, V)) for i in (0, 1)]
# as in the example, which goes on with weights of two digits
new = [round(weight[0], 2) * V[0][0], round(weight[1], 2) * V[1][1]]

f = Film("char-kadam", "Shabd 1 ka naya vector, kadam dar kadam", "Haath se: lesson wala example", 1, h=230)
f.box("q", 8, 20, 74, 34, "Q1 = [1, 0]", fill="violetSoft", ink="violet", size=12)
f.text("qn", 45, 10, "poochhne wala", ink="soft", size=11)
for i in (0, 1):
    y = 20 + 62 * i
    f.box(f"k{i}", 112, y, 84, 34, f"K{i + 1} = [{K[i][0]}, {K[i][1]}]", fill="accentSoft", ink="accent", size=12)
    f.box(f"v{i}", 222, y, 92, 34, f"V{i + 1} = [{V[i][0]}, {V[i][1]}]", fill="goodSoft", ink="good", size=12)
f.snap("Shabd 1 apna sawaal (Query) lekar aata hai. Dono shabdon ke paas apni Key aur Value hai.")
for i in (0, 1):
    f.arrow(f"a{i}", 82, 37, 110, 37 + 62 * i, color="violet")
    f.box(f"s{i}", 112, 20 + 62 * i + 36, 84, 20, f"score {score[i]}", fill="page", size=12)
f.snap("Kadam 1, score: Q1 ko har Key se dot product. Apni Key se 1 mila, doosri se 0.")
for i in (0, 1):
    f.set(f"s{i}", text=f"{num(scaled[i])}")
f.snap("Kadam 2, scale: har score ko √2 = 1.41 se bhaag do. Score chhote rehte hain toh softmax kisi ek par nahi atakta.")
for i in (0, 1):
    f.set(f"s{i}", text=f"dhyaan {num(weight[i])}", fill="brandSoft", ink="brandDeep")
    f.set(f"a{i}", thick=1 + 7 * weight[i])
f.snap("Kadam 3, softmax: ab yeh dhyaan hai, jod 1. Moti arrow matlab zyada dhyaan.")
for i in (0, 1):
    f.set(f"v{i}", edge="good", thick=0.5 + 5 * weight[i])
f.text("m", 160, 172, f"{num(weight[0])} x [10, 0]  +  {num(weight[1])} x [0, 20]", size=13)
f.snap("Kadam 4, milaan: har Value ko uske dhyaan se guna karo aur jod do.")
f.box("n", 95, 190, 130, 32, f"naya = [{num(new[0], 1)}, {num(new[1], 1)}]", fill="good", ink="white", size=14)
f.snap("Yahi shabd 1 ka naya vector hai. Apni baat zyada, doosre shabd ki baat thodi.")

# Who looks at whom: an invented but sensible share of attention for "woh".
f = Film("woh-kaun", "\"woh\" kaun hai? Dhyaan dekho", "Self-attention: line khud ko dekhti hai", 1, h=170)
words = ["Meena", "ne", "Farah", "ko", "chhaata", "diya", "woh", "bheeg", "rahi"]
share = [0.10, 0.02, 0.42, 0.02, 0.06, 0.03, 0.10, 0.22, 0.03]
size = [44, 22, 40, 22, 52, 30, 32, 42, 30]
x, mid = 3, []
for i, (w, s) in enumerate(zip(words, size)):
    f.box(f"w{i}", x, 120, s - 2, 26, w, size=11, fill="page")
    mid.append(x + s / 2 - 1)
    x += s
f.snap("Is line mein \"woh\" Meena hai ya Farah? RNN ko yeh yaad rakhna padta. Attention seedha dekh leta hai.")
f.set("w6", fill="violet", ink="white")
f.snap("\"woh\" har shabd se poochhta hai: tum mere kitne kaam ke ho?")
for i, s in enumerate(share):
    if i != 6:
        top = 118 - 26 - abs(mid[i] - mid[6]) * 0.34
        a, b = mid[6], mid[i]
        f.curve(f"c{i}", [(a + (b - a) * t / 16, 118 - (118 - top) * 4 * (t / 16) * (1 - t / 16)) for t in range(17)], color="violet", thick=1 + 12 * s, alpha=0.25 + 0.75 * min(1, s * 2.4))
f.snap("Jawab arrow ki motaai mein hai. Sabse moti lakeer \"Farah\" par, phir \"bheeg\" par.")
for i, s in enumerate(share):
    f.set(f"w{i}", fill="violet" if i == 6 else "violetSoft" if s > 0.15 else "page")
f.text("t", 160, 160, "woh  =  thoda khud + bahut saara Farah + bheeg", ink="violet", size=12)
f.snap("Ab \"woh\" ke naye vector mein Farah ki baat mil gayi. Yeh hisse samjhane ke liye banaye hain, asli model khud seekhta hai.")
