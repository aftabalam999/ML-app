import math

from kit import Film, num

# The decoder looks at other patches for each word. The shares are invented.
f = Film("nazar", "Har shabd likhte waqt nazar kahan jaati hai", "Andar kya hota hai", 1, h=215)
X0, Y0, S = 84, 8, 38
f.box("sky", X0, Y0, 4 * S, 4 * S, "", fill="brandSoft")
f.box("grass", X0, Y0 + 2.6 * S, 4 * S, 1.4 * S, "", fill="goodSoft")
f.box("body", X0 + 1.1 * S, Y0 + 1.75 * S, 1.35 * S, 0.75 * S, "", fill="accent")
f.dot("head", X0 + 2.5 * S, Y0 + 1.55 * S, 0.34 * S, fill="accent")
f.line("tail", X0 + 1.15 * S, Y0 + 1.95 * S, X0 + 0.8 * S, Y0 + 1.5 * S, color="accent", thick=5)
f.line("ear", X0 + 2.35 * S, Y0 + 1.35 * S, X0 + 2.15 * S, Y0 + 1.75 * S, color="text", thick=4)
f.dot("eye", X0 + 2.58 * S, Y0 + 1.5 * S, 2, fill="text")
for k, lx in enumerate((1.25, 1.5, 2.0, 2.25)):
    f.line(f"leg{k}", X0 + lx * S, Y0 + 2.45 * S, X0 + lx * S, Y0 + 2.95 * S, color="accent", thick=5)
f.snap("Photo mein kutta ghaas par khada hai. Isse ek line banani hai.")
for r in range(4):
    for c in range(4):
        f.box(f"g{r}{c}", X0 + S * c + 1, Y0 + S * r + 1, S - 2, S - 2, "", edge="soft", fill="none", thick=1.2)
f.snap("Encoder photo ko tukdon mein baant kar har tukde ka vector banata hai. Ab decoder inhe dekh sakta hai.")
DOG = {(1, 1): .2, (1, 2): .35, (2, 1): .2, (2, 2): .2}
GRASS = {(3, 0): .25, (3, 1): .25, (3, 2): .25, (3, 3): .2}
ON = {(2, 1): .3, (2, 2): .3, (3, 1): .15, (3, 2): .15}
STEPS = [("ek", {}, None), ("kutta", DOG, "\"kutta\" likhte waqt dhyaan kutte wale tukdon par gaya. Query decoder se aayi, Key aur Value photo se."),
         ("ghaas", GRASS, "Agla shabd \"ghaas\": dhyaan neeche khisak gaya. Photo wahi hai, nazar badal gayi."),
         ("par", ON, "\"par\" ke liye dono ka rishta chahiye, toh nazar wahan jahan kutta aur ghaas milte hain. (Yeh dhyaan samjhane ke liye banaya hai.)"),
         ("hai", {}, "Har naya shabd pichhle shabdon ko bhi dekhta hai. `<end>` aaya toh line khatam.")]
x = 30
WIDE = {"ek": 34, "kutta": 56, "ghaas": 58, "par": 42, "hai": 42}
for n, (word, look, say) in enumerate(STEPS):
    if n:
        f.set(f"w{n - 1}", fill="violetSoft", ink="text")
    f.box(f"w{n}", x, 176, WIDE[word], 30, word, fill="violet", ink="white", size=14)
    x += WIDE[word] + 6
    for r in range(4):
        for c in range(4):
            s = look.get((r, c), 0)
            f.set(f"g{r}{c}", edge="violet" if s else "soft", thick=1.2 + 11 * s)
    f.top(*[f"g{r}{c}" for r, c in look])
    if say:
        f.snap(say)

# The tree of the lesson: greedy takes the widest road, beam keeps two.
NEXT = {"ek": {"kutta": .6, "billi": .4}, "kutta": {"hai": .3, "daudta": .25, "sota": .25, "khaata": .2}, "billi": {"soyi": .9, "hai": .1}, "do": {"bachche": 1.0}}
START = {"ek": .9, "do": .1}
f = Film("do-raaste", "Greedy fans gaya, beam ne behtar line dhoondi", "Beam search", 2, h=226)
AT = {"<s>": (4, 112, 32), "ek": (62, 78, 34), "do": (62, 186, 34), "ek kutta": (130, 50, 52), "ek billi": (130, 138, 52), "do bachche": (130, 186, 60),
      "ek kutta hai": (222, 8, 56), "ek kutta daudta": (222, 36, 56), "ek kutta sota": (222, 64, 56), "ek kutta khaata": (222, 92, 56), "ek billi soyi": (222, 128, 56), "ek billi hai": (222, 156, 56)}
H = 24


def node(path, **v):
    x, yy, w = AT[path]
    f.box("n " + path, x, yy, w, H, path.split()[-1], **{"fill": "page", "size": 13, **v})


def road(path, p, color="edge"):
    parent = " ".join(path.split()[:-1]) or "<s>"
    (x, yy, w), (x2, y2, w2) = AT[parent], AT[path]
    f.line("l " + path, x + w, yy + 12, x2, y2 + 12, color=color, thick=1 + 7 * p)


def score(path, text, **v):
    x, yy, w = AT[path]
    f.text("s " + path, x + w / 2 if x < 200 else x + w + 4, yy + 33 if x < 200 else yy + 12, text, **{"size": 11 if x >= 200 else 12, "ink": "soft", "align": "center" if x < 200 else "left", **v})


P = {"ek": .9, "do": .1}
CHANCE = dict(START)
for a in ("ek kutta", "ek billi", "do bachche"):
    first, second = a.split()
    CHANCE[a] = NEXT[first][second]
    P[a] = P[first] * CHANCE[a]
for a in list(AT):
    if len(a.split()) == 3:
        CHANCE[a] = NEXT[a.split()[1]][a.split()[2]]
        P[a] = P[" ".join(a.split()[:2])] * CHANCE[a]
node("<s>", fill="edge")
for a in ("ek", "do"):
    road(a, CHANCE[a])
    node(a)
    score(a, num(CHANCE[a]))
f.snap("Pehla shabd: \"ek\" ki chance 0.9, \"do\" ki 0.1. Lakeer jitni moti, chance utni zyada.")
for a in ("ek kutta", "ek billi"):
    road(a, CHANCE[a])
    node(a)
    score(a, num(CHANCE[a]))
for a in ("ek", "ek kutta"):
    f.set("l " + a, edge="accent")
    f.set("n " + a, fill="accentSoft")
f.snap("Greedy sirf sabse moti sadak leta hai: \"ek\", phir \"kutta\" 0.6. \"billi\" 0.4 ko usne chhod diya.")
for a in ("hai", "daudta", "sota", "khaata"):
    a = "ek kutta " + a
    road(a, CHANCE[a])
    node(a)
    score(a, num(CHANCE[a]))
f.set("l ek kutta hai", edge="accent")
f.set("n ek kutta hai", fill="accent", ink="white")
f.text("g", 20, 20, f"greedy: {num(P['ek kutta hai'], 3)}", ink="accent", size=14, align="left")
f.snap(f"Aage jam mila: kutta ke baad koi shabd pakka nahi. Greedy ki line 0.9 x 0.6 x 0.3 = {num(P['ek kutta hai'], 3)}.")
f.drop("l ek kutta *", "n ek kutta *", "s ek kutta *")
road("do bachche", 1)
node("do bachche")
for a in ("ek", "do", "ek kutta", "ek billi", "do bachche"):
    f.set("l " + a, edge="good")
    f.set("n " + a, fill="goodSoft")
f.set("s ek kutta", text=num(P["ek kutta"]), ink="good")
f.set("s ek billi", text=num(P["ek billi"]), ink="good")
f.text("s do bachche", 196, 198, num(P["do bachche"]), ink="good", size=12, align="left")
f.snap("Ab beam, k = 2: do raaste saath rakho. Number ab poore raaste ka guna hai: 0.54, 0.36 aur 0.1.")
for a in ("do", "do bachche"):
    f.set("l " + a, edge="miss", alpha=0.4)
    f.set("n " + a, fill="missSoft", alpha=0.5)
f.set("s do bachche", ink="miss")
f.cross("x", 236, 198, 14)
f.snap("Upar ke 2 rakho, teesra kaat do. \"kutta\" aur \"billi\" dono zinda hain.")
f.drop("x")
for a in AT:
    if len(a.split()) == 3:
        road(a, CHANCE[a])
        node(a)
        score(a, num(P[a], 3))
win = max((a for a in AT if len(a.split()) == 3), key=P.get)
f.snap("Dono ko har shabd se aage badhao aur poora guna dekho. Billi ke baad \"soyi\" 0.9 tha, sadak ekdum khuli.")
f.set("l " + win, edge="good")
f.set("n " + win, fill="good", ink="white")
f.set("s " + win, ink="good")
f.set("l ek kutta", edge="edge")
f.set("n ek kutta", fill="page")
f.text("b", 20, 38, f"beam: {num(P[win], 3)}", ink="good", size=14, align="left")
f.snap(f"\"{win}\" ka guna {num(P[win], 3)}, greedy se dugna. Beam aksar behtar line deta hai, par guarantee nahi.")
