import math

from kit import Film, num

VOCAB = ["chai", "garam", "hai", "samosa", "thandi"]
DOCS = ["chai garam hai".split(), "chai thandi hai".split(), "samosa garam garam hai".split()]

# Words fall into the column of their own.
f = Film("ginti", "Shabd apne column mein girte hain", "Bag of words: gin lo", 2, h=206)
W = 54
cx = lambda w: 46 + VOCAB.index(w) * W
ry = lambda d: 78 + d * 32
for i, w in enumerate(VOCAB):
    f.text(f"h{i}", cx(w) + 25, 62, w, ink="soft", size=12)


def lay(d, words, name):
    """The words of a document wait above the table."""
    f.text("now", 8, 16, name, size=13, align="left", ink="brand")
    for i, w in enumerate(words):
        f.box(f"w{d}_{i}", 46 + i * 62, 4, 58, 25, w, fill="brand", ink="white")


def fall(d, words, name):
    f.text(f"r{d}", 8, ry(d) + 12, name, size=13, align="left")
    f.drop("now")
    seen = {}
    for i, w in enumerate(words):
        if w not in VOCAB:
            continue
        seen[w] = seen.get(w, 0) + 1
        f.set(f"w{d}_{i}", x=cx(w), y=ry(d), w=50, h=25, text=seen[w], fill="brandSoft" if words.count(w) == 1 else "violetSoft", ink="text", size=14)
        if seen[w] < words.count(w):
            f.set(f"w{d}_{i}", text="")
    for w in VOCAB:
        if w not in words:
            f.box(f"z{d}_{w}", cx(w), ry(d), 50, 25, 0, fill="page", ink="soft", size=14)


lay(0, DOCS[0], "D1")
f.snap("Neeche 5 columns hain, vocabulary ke har shabd ka ek. Upar D1 ke shabd khade hain.")
fall(0, DOCS[0], "D1")
f.snap("Har shabd apne column mein gaya. Aaya toh 1, nahi aaya toh 0. D1 ab 5 number ban gaya.")
lay(1, DOCS[1], "D2")
f.snap("Ab D2: chai thandi hai. Dekho kaun sa shabd kahan jaayega.")
fall(1, DOCS[1], "D2")
lay(2, DOCS[2], "D3")
f.snap("D2 bhi 5 number ban gaya. Ab D3, jismein `garam` do baar hai.")
fall(2, DOCS[2], "D3")
f.snap("Dono `garam` ek hi column mein gire, isliye wahan 2. Kaun pehle aaya tha, yeh kho gaya.")
new = "coffee garam hai".split()
lay(3, new, "naya")
f.snap("Naya message aaya: coffee garam hai. `coffee` ka column dhoondo.")
fall(3, new, "naya")
f.set("w3_0", fill="missSoft", ink="miss")
f.cross("x", 116, 16, 14)
f.snap("`coffee` ka column hai hi nahi, toh model ke liye woh gayab. Ise out-of-vocabulary kehte hain.")

# Pairs see what single words miss.
A, B = "service bahut achhi hai".split(), "service achhi nahi hai".split()
f = Film("jodi", "Jodi banao toh \"nahi\" pakda jaata hai", "N-grams: thoda kram bachao", 2, h=184)


def cosine(a, b):
    keys = sorted(set(a + b))
    u, v = ([t.count(k) for k in keys] for t in (a, b))
    return sum(p * q for p, q in zip(u, v)) / math.sqrt(sum(p * p for p in u) * sum(q * q for q in v))


f.text("ta", 8, 12, "A: tareef", ink="good", size=13, align="left")
f.text("tb", 8, 100, "B: shikayat", ink="miss", size=13, align="left")
for n, words, y in (("a", A, 24), ("b", B, 112)):
    for i, w in enumerate(words):
        f.box(f"{n}{i}", 8 + i * 77, y, 73, 28, w, fill="page", edge="edge")
f.snap("Ek tareef, ek shikayat. Matlab ulta hai. Kya ginti wala model yeh farq dekh paayega?")
both = [w for w in A if w in B]
for n, words in (("a", A), ("b", B)):
    for i, w in enumerate(words):
        if w in both:
            f.set(f"{n}{i}", fill="accentSoft", edge="accent")
f.text("s", 160, 166, f"ek-ek shabd: similarity {num(cosine(A, B))}", ink="accent", size=14)
f.snap(f"Akele shabd dekho: 4 mein se {len(both)} dono mein same hain (naarangi). Model ko yeh {num(100 * cosine(A, B), 0)}% ek jaise lagte hain.")
f.drop("s")
pairs = {n: [f"{p} {q}" for p, q in zip(w, w[1:])] for n, w in (("a", A), ("b", B))}
for n in "ab":
    for i in range(4):
        f.set(f"{n}{i}", fill="page", edge="edge")
    f.set([f"{n}0", f"{n}1"], fill="violetSoft", edge="violet")
    f.box(f"p{n}0", 8, 58 if n == "a" else 146, 99, 26, pairs[n][0], fill="violet", ink="white", size=12)
f.snap("Ab do-do shabd saath lo. Pehle do shabd milkar pehli jodi bani.")
for n in "ab":
    f.set([f"{n}{i}" for i in range(4)], fill="violetSoft", edge="violet")
    for i in (1, 2):
        f.box(f"p{n}{i}", 8 + i * 102, 58 if n == "a" else 146, 99, 26, pairs[n][i], fill="violet", ink="white", size=12)
f.snap("Khidki ek-ek shabd aage khiski. 4 shabd se 3 jodiyan. `achhi nahi` ab khud ek column hai.")
same = set(pairs["a"]) & set(pairs["b"])
assert not same and cosine(pairs["a"], pairs["b"]) == 0
f.set([f"pa{i}" for i in range(3)], fill="good")
f.set([f"pb{i}" for i in range(3)], fill="miss")
f.text("s", 312, 12, "jodi se similarity: 0", size=14, align="right")
f.snap("Upar aur neeche ki ek bhi jodi same nahi. Similarity 0. Ab model tareef aur shikayat alag kar sakta hai.")

# The weights of D3.
words = ["garam", "hai", "samosa"]
D3 = DOCS[2]
count = [D3.count(w) for w in words]
tf = [c / len(D3) for c in count]
df = [sum(w in d for d in DOCS) for w in words]
idf = [math.log(len(DOCS) / d) for d in df]
f = Film("wazan", "Khaas shabd ka wazan kaise badhta hai", "TF-IDF: khaas shabd ko wazan", 3, h=214)
f.bars("b", tf, words, 62, 126, 52, 92, top=0.5, gap=32, digits=3)
f.line("z", 50, 126, 300, 126, color="edge")
f.text("t", 160, 11, "TF = yahan kitna", size=14)
f.snap("D3: samosa garam garam hai. 4 mein se 2 shabd `garam`, isliye TF 0.5. Baaki dono 0.25.")
for i, w in enumerate(words):
    for d in range(3):
        on = w in DOCS[d]
        f.box(f"d{i}_{d}", 55 + i * 84 + d * 23, 148, 20, 20, f"D{d + 1}", fill="accentSoft" if on else "page", edge="accent" if on else "edge", ink="accent" if on else "soft", size=11, thick=1.5)
f.text("dl", 4, 158, "kahan", ink="soft", size=12, align="left")
f.snap("Ab dekho kaun sa shabd kitne documents mein hai. `hai` teeno mein, `samosa` sirf D3 mein.")
f.text("il", 4, 188, "IDF", ink="soft", size=12, align="left")
for i in range(3):
    f.box(f"i{i}", 62 + i * 84, 176, 52, 24, num(idf[i], 3), fill="violetSoft", ink="violet", size=13)
f.snap(f"IDF = ln(3 / kitne documents). Jitna kam jagah mila, utna bada. Har jagah milne wale `hai` ka IDF 0.")
f.set("t", text="TF x IDF = wazan", ink="good")
for i in range(3):
    f.set_bar("b", i, tf[i] * idf[i], fill="good")
f.snap(f"Ab TF ko IDF se guna karo. `hai` ki patti gayab, `garam` ghat kar {num(tf[0] * idf[0], 3)}, aur `samosa` {num(tf[2] * idf[2], 3)}.")
f.set("b2", fill="accent")
f.set("b2l", ink="accent")
f.snap("`samosa` ek hi baar aaya, phir bhi sabse bhaari. Kyunki woh sirf isi document ki pehchaan hai.")
