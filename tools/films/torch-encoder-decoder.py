import math

from kit import Film, num

HI, EN = ["Asha", "chai", "peeti", "hai"], ["Asha", "drinks", "tea", "<end>"]
col = lambda i: 8 + 78 * i

# Read all, then write word by word.
f = Film("padho-likho", "Pehle poora padho, phir ek-ek shabd likho", "Decoder: ek-ek shabd likho", 2, h=204)
for i, w in enumerate(HI):
    f.box(f"h{i}", col(i), 6, 70, 26, w, fill="page")
f.box("m", col(0), 52, 70, 30, "yaad: 0", fill="violetSoft", ink="violet", size=12)
f.snap("Andar 4 Hindi shabd hain. Encoder ke paas ek yaad hai, abhi khaali.")


def read(n):
    for i in range(n):
        f.set(f"h{i}", fill="brandSoft")
    f.set(f"h{n - 1}", fill="brand", ink="white")
    if n > 1:
        f.set([f"h{i}" for i in range(n - 1)], ink="text")
    f.set("m", x=col(n - 1), text=f"{n} shabd")
    f.drop("a*")
    f.arrow("a", col(n - 1) + 35, 33, col(n - 1) + 35, 50, color="brand")


read(1)
f.snap("Encoder ne \"Asha\" padha aur yaad badli. Woh abhi kuch likhta nahi, sirf padhta hai.")
read(4)
f.set("m", fill="violet", ink="white", text="context")
f.snap("Chaaron shabd padh liye. Aakhri yaad mein poori line ka nichod hai. Isi ko context vector kehte hain.")
f.drop("a*")
f.set([f"h{i}" for i in range(4)], fill="page", ink="soft")
f.set("m", x=col(0), y=126, text="yaad")
f.box("i0", col(0), 176, 70, 24, "<start>", fill="brandSoft", ink="brand", size=12)
f.box("o0", col(0), 84, 70, 26, EN[0], fill="good", ink="white")
f.arrow("u0", col(0) + 35, 175, col(0) + 35, 158, color="brand")
f.arrow("v0", col(0) + 35, 125, col(0) + 35, 112, color="good")
f.snap("Yahi yaad ab decoder ki shuruaat hai. `<start>` diya, toh usne pehla shabd likha: Asha.")
LINE = ["", "Ab apna likha \"Asha\" hi agla input bana. Nayi yaad se nikla: drinks.", "Phir \"drinks\" andar gaya aur \"tea\" nikla. Hindi mein chai pehle thi, yahan baad mein aayi.",
        "\"tea\" ke baad `<end>` nikla, toh ruk jao. Andar 4 shabd the, bahar 3. Lambai pehle se batani nahi padi."]
for k in (1, 2, 3):
    f.set(f"o{k - 1}", fill="goodSoft", ink="good")
    f.set("m", x=col(k))
    f.drop(f"u{k - 1}", f"v{k - 1}")
    f.box(f"i{k}", col(k), 176, 70, 24, EN[k - 1], fill="brandSoft", ink="brand", size=12)
    f.box(f"o{k}", col(k), 84, 70, 26, EN[k], fill="brandDeep" if k == 3 else "good", ink="white")
    f.arrow(f"u{k}", col(k) + 35, 175, col(k) + 35, 158, color="brand")
    f.arrow(f"v{k}", col(k) + 35, 125, col(k) + 35, 112, color="good")
    f.snap(LINE[k])

# One wrong word, with and without the right line as input. The wrong words are made up.
f = Film("teacher-forcing", "Ek galat shabd aage kitna phailta hai", "Teacher forcing", 3, h=186)
TRUE, OWN = EN, ["Dog", "runs", "fast", "<end>"]
ROW = {"t": 22, "o": 80, "i": 140}
for id, name, y in (("nt", "sahi jawab", 10), ("no", "model ne likha", 68), ("ni", "decoder ka input", 176)):
    f.text(id, 8, y, name, ink="soft", size=12, align="left")


def word(id, row, k, text, fill, ink="text"):
    v = dict(x=col(k), y=ROW[row], text=text, fill=fill, ink=ink)
    f.set(id, **v) if id in f.stage else f.box(id, w=70, h=26, **v)


for k in range(4):
    word(f"t{k}", "t", k, TRUE[k], "goodSoft")
word("i0", "i", 0, "<start>", "brandSoft")
word("o0", "o", 0, OWN[0], "miss", "white")
f.arrow("u0", col(0) + 35, 139, col(0) + 35, 109, color="soft")
word("c1", "o", 0, OWN[0], "miss", "white")
f.snap("Training ki shuruaat: likhna tha \"Asha\", model ne \"Dog\" likh diya. (Galat shabd banaye hue hain.)")
word("c1", "i", 1, OWN[0], "missSoft")
word("o1", "o", 1, OWN[1], "miss", "white")
f.arrow("u1", col(1) + 35, 139, col(1) + 35, 109, color="soft")
f.snap("Agar apna likha \"Dog\" hi agla input bane, toh aage ka shabd bhi galat nikalta hai.")
for k in (2, 3):
    word(f"c{k}", "i", k, OWN[k - 1], "missSoft")
    word(f"o{k}", "o", k, OWN[k], "miss" if k < 3 else "goodSoft", "white" if k < 3 else "text")
    f.arrow(f"u{k}", col(k) + 35, 139, col(k) + 35, 109, color="soft")
f.snap("Ek galti poori line mein phail gayi. Model samajh nahi paata ki asli galti kahan thi.")
for k in (1, 2, 3):
    word(f"c{k}", "t", k - 1, TRUE[k - 1], "goodSoft")
    f.set(f"c{k}", edge="good", thick=2.5)
    f.drop(f"o{k}", f"u{k}")
f.snap("Teacher forcing: agla input model ke likhe se nahi, upar wali SAHI line se lo.")
for k in (1, 2, 3):
    word(f"c{k}", "i", k, TRUE[k - 1], "goodSoft")
    word(f"o{k}", "o", k, TRUE[k], "goodSoft")
    f.arrow(f"u{k}", col(k) + 35, 139, col(k) + 35, 109, color="soft")
f.snap("Sahi shabd ek kadam khisak kar neeche aa gaye. \"Dog\" ki galti gini jaayegi, par aage nahi phailegi.")
f.drop("t0", "t1", "t2", "t3", "nt")
for k in (1, 2, 3):
    word(f"c{k}", "i", k, "?", "page", "soft")
    f.set(f"c{k}", edge="none")
    word(f"o{k}", "o", k, "?", "page", "soft")
f.snap("Par asli istemaal mein sahi line hoti hi nahi. Wahan model ko apni galti se khud sambhalna padta hai: exposure bias.")

# Attention: the worked example for "drinks", and the same sum for "tea".
KEYS = [[2, 0, 0], [0, 2, 0], [0, 0, 2], [0, 0, 1]]


def look(s):
    score = [sum(a * b for a, b in zip(s, k)) for k in KEYS]
    e = [math.exp(v) for v in score]
    w = [v / sum(e) for v in e]
    return score, w, [sum(a * k[i] for a, k in zip(w, KEYS)) for i in range(3)]


f = Film("dhyaan", "Har naye shabd par dhyaan kahin aur", "Attention: har shabd ka apna context", 4, h=220)
for k, w in enumerate(EN[:3]):
    f.box(f"e{k}", 46 + 79 * k, 8, 70, 28, w, fill="page", ink="soft")
mid = [col(i) + 35 for i in range(4)]
for i, w in enumerate(HI):
    f.line(f"l{i}", 160, 38, mid[i], 130, color="violet", thick=1.5, alpha=0)
for i, w in enumerate(HI):
    f.box(f"h{i}", col(i), 130, 70, 28, w, fill="brandSoft")
    f.text(f"k{i}", mid[i], 170, "[" + ", ".join(map(str, KEYS[i])) + "]", ink="soft", size=12)
f.text("c", 160, 204, "", size=14)
f.set("l3", x=160, alpha=1, thick=5)
f.set("h3", edge="violet")
f.snap("Bina attention: decoder ko encoder ki sirf aakhri yaad milti hai. Poori line usi mein thoosni padti hai.")
score, w, ctx = look([0, 0, 1])
f.set("h3", edge="none")
f.set("e1", fill="violet", ink="white")
for i in range(4):
    f.set(f"l{i}", alpha=1, thick=1.5)
    f.box(f"s{i}", mid[i] - 22, 92, 44, 20, score[i], fill="page", edge="violet", size=12, thick=1.5)
f.set("c", text="score = s aur h ka milaan,  s = [0, 0, 1]", size=13, ink="soft")
f.snap("Ab saari yaadein rakho. \"drinks\" likhte waqt decoder har Hindi shabd se milaan karta hai: score 0, 0, 2, 1.")


def weigh(w, ctx, say):
    for i, v in enumerate(w):
        f.set(f"l{i}", thick=1 + 14 * v, alpha=0.3 + 0.7 * v / max(w))
        f.set(f"s{i}", text=num(v), fill="violet" if v == max(w) else "violetSoft", ink="white" if v == max(w) else "violet", edge="none")
        f.set(f"h{i}", fill="violetSoft" if v == max(w) else "brandSoft", edge="violet" if v == max(w) else "none")
    f.set("c", text=f"context = [{', '.join(num(v) for v in ctx)}]", size=14, ink="violet")
    f.snap(say)


weigh(w, ctx, "Softmax ke baad dhyaan: sabse moti lakeer \"peeti\" par, 0.61. Inhi hisson se milkar \"drinks\" ka context bana.")
_, w, ctx = look([0, 1, 0])
f.set("e1", fill="page", ink="soft")
f.set("e2", fill="violet", ink="white")
for i in range(4):
    f.set(f"l{i}", x=46 + 79 * 2 + 35)
for i in range(4):
    f.set(f"s{i}", x=mid[i] + (239 - mid[i]) * 0.3 - 22)
weigh(w, ctx, f"Agla shabd \"tea\" (maan lo s = [0, 1, 0]). Dhyaan khisak kar \"chai\" par chala gaya, {num(max(w))}. Naya shabd, naya context.")
