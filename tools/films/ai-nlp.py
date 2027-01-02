import math
import re

from kit import Film, num

# One message through cleaning, tokens and counting. The same rules as the code of the lesson.
RAW = ["Chai", "garam", "hai!", "https://a.in"]
f = Film("safar", "Ek message text se number tak", "Poora raasta", 1, h=162)
X, W = [8, 62, 128, 184], [50, 62, 52, 128]
for i, t in enumerate(RAW):
    f.box(f"w{i}", X[i], 30, W[i], 30, t, fill="edge", size=14)
f.text("t", 8, 12, "jaisa aaya", ink="soft", align="left")
f.snap("Message aisa aaya: bada C, chipka hua nishaan aur ek link. Model ko isme se kuch samajh nahi aata.")
f.set("w0", text=RAW[0].lower(), fill="brandSoft", edge="brand")
f.set("t", text="1. lowercase")
f.snap("Pehle sab chhote akshar. Ab \"Chai\" aur \"chai\" ek hi shabd ginenge.")
f.set("w0", edge="none")
f.set("w3", fill="missSoft", ink="miss")
f.cross("x", X[3] + W[3] / 2, 45, 22)
f.set("t", text="2. link hatao")
f.snap("Yahan link se kuch nahi seekhna, toh hata do. Kaam alag ho toh safai bhi alag hogi.")
f.drop("x", "w3")
tokens = re.findall(r"\w+|[^\w\s]", " ".join(RAW[:3]).lower())
f.set("w0", x=40, w=54)
f.set("w1", x=104, w=66, fill="brandSoft")
f.set("w2", x=180, w=46, text=tokens[2], fill="brandSoft")
f.box("w4", 236, 30, 30, 30, tokens[3], fill="accentSoft", size=14)
f.set("t", text="3. tokens")
f.snap(f"\"hai!\" se nishaan alag hua. Ab {len(tokens)} tokens hain, har dabba ek token.")
VOCAB = ["bus", "chai", "garam", "hai", "!", "thandi"]
for i, v in enumerate(VOCAB):
    f.text(f"v{i}", 34 + 50 * i, 106, v, ink="soft", size=12)
    f.box(f"n{i}", 14 + 50 * i, 118, 40, 28, "0", fill="page", ink="soft", size=15)
f.set("t", text="4. ginti")
f.snap("Model ki list mein har shabd ki apni jagah hai. Yeh 6 shabd ki chhoti list humne banayi hai.")
for i, t in enumerate(tokens):
    k = VOCAB.index(t)
    b = f.stage[["w0", "w1", "w2", "w4"][i]]
    f.arrow(f"a{i}", b["x"] + b["w"] / 2, 62, 34 + 50 * k, 97, color="brand", thick=1.5)
    f.set(f"n{k}", text=tokens.count(t), fill="brand", ink="white")
f.snap(f"Jo shabd aaya uske neeche 1, baaki par 0. Text ab vector hai: [{', '.join(str(tokens.count(v)) for v in VOCAB)}]. Yeh model padh sakta hai.")

# Meaning as an angle, with the lesson's three vectors.
V = {"chai": (1, 4), "kaafi": (1.4, 4.3), "bus": (4, 1)}
COLOR = {"chai": "brand", "kaafi": "accent", "bus": "violet"}
cos = lambda a, b: sum(p * q for p, q in zip(a, b)) / math.hypot(*a) / math.hypot(*b)
angle = lambda a, b: math.degrees(math.acos(cos(a, b)))
f = Film("kona", "Matlab paas hai toh kona chhota", "Vector se embedding tak", 4, h=215)
O, U = (24, 200), 38
at = lambda v, k=1: (O[0] + U * v[0] * k, O[1] - U * v[1] * k)
f.line("ax", *O, 220, O[1], color="edge")
f.line("ay", *O, O[0], 12, color="edge")


def arrow(name, **v):
    f.arrow(name, *O, *at(V[name]), color=COLOR[name], thick=3)
    x, y = at(V[name])
    f.text(name + "t", v["x"], v["y"], f"{name} ({num(V[name][0])}, {num(V[name][1])})", ink=COLOR[name], align="left")


def arc(a, b, r):
    p, q = (math.atan2(V[n][1], V[n][0]) for n in (a, b))
    return [(O[0] + r * math.cos(p + (q - p) * t / 16), O[1] - r * math.sin(p + (q - p) * t / 16)) for t in range(17)]


arrow("chai", x=6, y=32)
f.set("chait", x=32, y=24)
f.snap("\"chai\" ka vector (1, 4) ek teer hai: 1 daayein, 4 upar. Yeh chhote numbers namoona hain, asli mein sainkdon hote hain.")
arrow("kaafi", x=84, y=42)
f.snap("\"kaafi\" ka teer lagbhag usi taraf jaata hai. Dono shabdon ke saathi ek jaise hain: garam, piyo.")
f.curve("arc", arc("chai", "kaafi", 92), color="good", thick=4)
f.text("c1", 196, 74, f"kona {num(angle(V['chai'], V['kaafi']), 0)} degree", ink="good", align="left")
f.text("c2", 196, 92, f"cosine {num(cos(V['chai'], V['kaafi']), 3)}", ink="good", align="left", size=14)
f.snap(f"Dono ke beech ka kona bahut chhota hai. Cosine {num(cos(V['chai'], V['kaafi']), 3)}, yaani 1 ke paas: matlab milta-julta.")
arrow("bus", x=182, y=150)
f.set("arc", path=[c for p in arc("chai", "bus", 92) for c in p], edge="miss")
f.set("c1", text=f"kona {num(angle(V['chai'], V['bus']), 0)} degree", ink="miss")
f.set("c2", text=f"cosine {num(cos(V['chai'], V['bus']))}", ink="miss")
f.snap(f"\"bus\" alag taraf jaata hai. Chai se kona bada, cosine sirf {num(cos(V['chai'], V['bus']))}. Matlab door hai.")
x, y = at(V["bus"], 0.5)
f.set("bus", w=x, h=y)
f.set("bust", x=124, y=182, text=f"bus ({num(V['bus'][0] / 2)}, {num(V['bus'][1] / 2)})")
f.snap("Bus ka teer aadha kar do. Kona wahi, cosine bhi wahi! Cosine lambai nahi, sirf disha dekhta hai.")
