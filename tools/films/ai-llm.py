import math

from kit import Film, num


def softmax(s):
    e = [math.exp(v) for v in s]
    return [v / sum(e) for v in e]


# The loop: line in, one chance per token, one token joins the line.
f = Film("ek-token", "Jawab ek-ek token karke kaise banta hai", "Ek jawab kaise banta hai", 1, h=215)
f.text("lt", 6, 10, "ab tak ki line", ink="soft", size=12, align="left")
f.box("a", 6, 22, 58, 28, "garam", size=14)
f.box("b", 68, 22, 46, 28, "chai", size=14)
f.box("m", 120, 74, 80, 30, "model", fill="brandDeep", ink="white", size=14)
f.arrow("in", 62, 52, 116, 84, color="brand")
f.snap("Line abhi yahan tak hai: \"garam chai\". Model ko bas ek kaam karna hai: agla token batao.")
WORDS, SCORE = ["piyo", "do", "hai"], [2, 1, 0]
p = softmax(SCORE)
TOP = 142
for i, (t, s) in enumerate(zip(WORDS, SCORE)):
    f.text(f"w{i}", 54, TOP + 28 * i, t, size=14, align="right")
    f.box(f"s{i}", 62, TOP - 10 + 28 * i, 60 * s / 2 + 4, 20, fill="accent")
    f.text(f"v{i}", 62 + 60 * s / 2 + 12, TOP + 28 * i, f"score {s}", size=12, align="left")
f.arrow("out", 160, 105, 160, 126, color="brand")
f.snap("Model ne vocabulary ke har token ko score diya. Yahan sirf 3 token dikh rahe hain, asli mein hazaaron hote hain.")
for i in range(3):
    f.set(f"s{i}", w=170 * p[i], fill="brand")
    f.set(f"v{i}", x=62 + 170 * p[i] + 8, text=num(p[i]))
f.snap("Softmax ne score ko chance mein badla. Teeno ka jod 1 hai, aur \"piyo\" sabse aage hai.")
f.box("c", 62, TOP - 10, 170 * p[0], 20, "piyo", fill="good", ink="white", size=14)
f.snap("Ab chance ke hisaab se ek token chuno. Is baar \"piyo\" nikla. Kabhi-kabhi \"do\" bhi nikal sakta hai.")
f.set("c", x=118, y=22, w=52, h=28)
f.drop("s*", "v*", "w*", "out")
f.set("in", x=100)
f.snap("\"piyo\" line mein jud gaya. Ab yeh nayi, lambi line phir se poori model mein jaati hai.")
WORDS, p2 = ["<end>", "aur"], [0.8, 0.2]
for i, t in enumerate(WORDS):
    f.text(f"w{i}", 54, TOP + 28 * i, t, size=14, align="right")
    f.box(f"s{i}", 62, TOP - 10 + 28 * i, 170 * p2[i], 20, fill="brand" if i else "good")
    f.text(f"v{i}", 62 + 170 * p2[i] + 8, TOP + 28 * i, num(p2[i]), size=12, align="left")
f.arrow("out", 160, 105, 160, 126, color="brand")
f.snap("Phir wahi chakkar (yeh 2 chance humne banayi hain). Rukne wala token aaya toh jawab poora, warna ek aur token.")

# The desk of the code example: 5 words fit, whole messages fall off.
f = Film("mez", "Nayi baat aayi, purani gir gayi", "Context length: mez par kitna aayega", 4, h=215)
HAD = 5
MSG = [("mera naam Asha hai", "brandSoft"), ("mausam kaisa hai", "accentSoft"), ("chai banao", "goodSoft"), ("mera naam kya hai", "violetSoft")]
f.box("desk", 4, 84, 312, 122, fill="page", edge="brand", thick=2)
f.text("dt", 12, 97, "mez: model ko sirf yeh dikhta hai", ink="brandDeep", size=12, align="left")
f.text("gt", 12, 10, "bahar: model ke liye hai hi nahi", ink="soft", size=12, align="left")
f.text("n", 308, 97, "", size=13, align="right")


def put(k, x, y, **v):
    for i, _ in enumerate(MSG[k][0].split()):
        f.set(f"m{k}_{i}", x=x + 56 * i, y=y, **v)


on, out = [], 0
SAY = ["Is chhoti mez par sirf 5 shabd aate hain. Pehla message 4 shabd ka hai, aaram se aa gaya.",
       "3 shabd aur aaye. 4 + 3 = 7, had 5 hai. Toh sabse purana message mez se hat gaya.",
       "2 shabd aur aaye: 3 + 2 = 5. Theek utna hi jitni jagah hai, koi nahi gira.",
       "Ab poocho \"mera naam kya hai\". 4 shabd ki jagah banane mein baaki sab gir gaye. Asha wala message toh pehle hi bahar hai."]
for k, (t, color) in enumerate(MSG):
    for i, word in enumerate(t.split()):
        f.box(f"m{k}_{i}", 12 + 56 * i, 180, 53, 24, word, fill=color, size=12)
    on.append(k)
    while sum(len(MSG[j][0].split()) for j in on) > HAD:
        on.pop(0)
    for j in range(k + 1):
        if j not in on:
            put(j, 12, 20 + 20 * j, h=18, alpha=0.45)
    for r, j in enumerate(on):
        put(j, 12, 112 + 30 * r)
    f.set("n", text=f"{sum(len(MSG[j][0].split()) for j in on)} / {HAD}")
    f.snap(SAY[k])
f.box("r", 12, 150, 232, 28, "model: naam toh pata nahi", fill="missSoft", ink="miss", size=13)
f.snap("Model bhoola nahi, usko naam dikha hi nahi. Zaroori baat ho toh dobara likho ya summary saath rakho.")
