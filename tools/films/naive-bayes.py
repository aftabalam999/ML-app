import math

import numpy as np
from sklearn.naive_bayes import GaussianNB

from kit import Axes, Film, num

# 50 messages: 20 spam, 30 aam.
SPAM, AAM = 20, 30
STEPS = [("kitne message", SPAM / 50, AAM / 50, f"{SPAM}/50", f"{AAM}/50"), ("'free'", 12 / 20, 3 / 30, "12/20", "3/30"), ("link", 10 / 20, 6 / 30, "10/20", "6/30")]

f = Film("suraag-jodo", "Har suraag ke saath shak kaise badalta hai", "Haath se ek hisaab", 1, h=220)
f.bars("b", [STEPS[0][1], STEPS[0][2]], ["spam", "aam"], 24, 190, 50, 140, top=0.62, gap=22, digits=3, colors=["miss", "good"])
f.text("h", 84, 12, "score", ink="soft", size=12)


def clue(k, y):
    name, s, a, ts, ta = STEPS[k]
    f.text(f"n{k}", 232, y - 19, name, size=12, ink="soft")
    f.box(f"s{k}", 170, y - 9, 58, 22, ts if k == 0 else f"x {ts}", fill="missSoft", size=12)
    f.box(f"a{k}", 236, y - 9, 58, 22, ta if k == 0 else f"x {ta}", fill="goodSoft", size=12)


def dim(k):
    f.set([f"s{k}", f"a{k}", f"n{k}"], alpha=0.45)


clue(0, 34)
f.snap("50 purane message: 20 spam, 30 aam. Kuch padhne se pehle 'aam' hi aage hai.")
s, a = STEPS[0][1], STEPS[0][2]
for k, say in [(1, "Naye message mein 'free' dikha. Spam mein yeh 20 mein 12 baar tha, aam mein 30 mein 3 baar. Aam ka score ekdum gira!"),
               (2, "Link bhi dikha. Spam 0.5 se guna, aam 0.2 se. Dono ghate, par aam bahut zyada.")]:
    dim(k - 1)
    clue(k, 34 + 54 * k)
    s, a = s * STEPS[k][1], a * STEPS[k][2]
    f.set_bar("b", 0, s)
    f.set_bar("b", 1, a)
    f.snap(say)
dim(2)
f.set("h", text="chance (jod 1)")
for i, v in enumerate((s, a)):
    f.set(f"b{i}", y=190 - 140 * v / (s + a), h=140 * v / (s + a))
    f.set(f"b{i}v", y=190 - 140 * v / (s + a) - 9, text=num(v / (s + a)))
f.text("r", 232, 190, f"{num(s, 3)} / ({num(s, 3)} + {num(a, 3)})", size=12)
f.snap(f"Dono ko total se divide karo taaki jod 1 ho: spam {num(s / (s + a))}. Jawab spam.")

# One word never seen makes everything zero; smoothing saves it.
f = Film("zero-ka-jaal", "Ek zero sab mita deta hai", "Haath se ek hisaab", 3, h=164)
NAMES = ["prior", "'free'", "link", "'mummy'"]
plain = [0.4, 12 / 20, 10 / 20, 0 / 20]
smooth = [0.4, 13 / 22, 11 / 22, 1 / 22]
W = 66
for k in range(3):
    f.text(f"n{k}", 8 + 79 * k + W / 2, 14, NAMES[k], ink="soft", size=12)
    f.box(f"c{k}", 8 + 79 * k, 26, W, 32, ["20/50", "12/20", "10/20"][k], size=14, fill="missSoft")
    if k:
        f.text(f"x{k}", 8 + 79 * k - 6.5, 42, "×", size=14)
bar = lambda v: 300 * v / 0.13
f.text("sn", 10, 86, "spam ka score", ink="soft", size=12, align="left")
v = math.prod(plain[:3])
f.box("b", 10, 98, bar(v), 24, fill="miss")
f.text("v", 310, 86, num(v, 3), size=15, align="right")
f.snap("Spam ka score ab tak 0.12 hai. Har suraag ke saath guna hota gaya.")
f.text("n3", 8 + 79 * 3 + W / 2, 14, NAMES[3], ink="soft", size=12)
f.box("c3", 8 + 79 * 3, 26, W, 32, "0/20", size=14, fill="accentSoft", edge="accent")
f.text("x3", 8 + 79 * 3 - 6.5, 42, "×", size=14)
f.snap("Message mein 'mummy' bhi hai. Yeh 20 purane spam mein ek baar bhi nahi aaya tha: 0/20.")
f.set("b", w=0.1)
f.set("v", text="0", ink="miss")
f.snap("0 se guna, aur poora score 0! 'free' aur link ki baat bhi mit gayi. Ek shabd itna bada faisla kyun kare?")
v = math.prod(smooth)
for k, t in enumerate(["20/50", "13/22", "11/22", "1/22"]):
    f.set(f"c{k}", text=t, **({"fill": "goodSoft"} if k else {}))
f.set("c3", edge="good")
f.set("b", w=bar(v), fill="good")
f.set("v", text=num(v, 4), ink="good")
f.text("note", 10, 146, "+1 upar, +2 neeche", ink="good", size=13, align="left")
f.snap("Laplace smoothing: har ginti mein upar 1 jodo, neeche 2. Score chhota hai par zero nahi, baaki suraag phir bol sakte hain.")

# GaussianNB: two hills, a new number climbs them.
X = [[0, 0], [1, 0], [0, 1], [0, 0], [1, 1], [1, 0], [3, 2], [4, 3], [2, 2], [5, 1], [3, 4], [4, 2]]
g = GaussianNB().fit(X, [0] * 6 + [1] * 6)
hill = lambda c, x: math.exp(-(x - g.theta_[c][0]) ** 2 / 2 / g.var_[c][0]) / math.sqrt(2 * math.pi * g.var_[c][0])
f = Film("do-pahaadi", "Number kis pahaadi par chadha?", "Numbers ho toh: GaussianNB", 1, h=212)
ax = Axes(f, -1.2, 6.5, 0, 0.85, "'free' kitni baar", left=12, right=312, top=12, bottom=176)
f.drop("axy")
for v in range(0, 7):
    ax.tick(f"t{v}", x=v)
f.set("axxl", y=203)
COL = ["good", "miss"]
for c, r in ((0, [r[0] for r in X[:6]]), (1, [r[0] for r in X[6:]])):
    seen = {}
    for i, v in enumerate(r):
        seen[v] = seen.get(v, 0) + 1
        f.dot(f"d{c}{i}", ax.px(v), ax.bottom - 7 - 13 * (seen[v] - 1), 5.5, fill=COL[c])
f.text("n0", ax.px(-0.55), 56, "aam", ink="good")
f.text("n1", ax.px(3.5), 78, "spam", ink="miss")
f.snap("12 purane message. Har gola batata hai ki us message mein 'free' kitni baar tha. Aam baayein, spam daayein.")
for c in (0, 1):
    f.curve(f"h{c}", ax.path(lambda x: hill(c, x), n=50), color=COL[c])
f.set([k for k in f.stage if k[0] == "d"], alpha=0.25)
f.snap("GaussianNB har group ki ek pahaadi banata hai: beech mein average, chaudai mein failaav.")
for n, (x, say) in enumerate([(1, "Naya message, 'free' 1 baar. Lakeer aam ki pahaadi ko oonchi jagah kaat-ti hai, spam ko bahut neeche. Aam lagta hai."),
                              (2, "Ab 'free' 2 baar. Aam ki pahaadi yahan lagbhag khatam, spam ki uth rahi hai. Yeh suraag spam ki taraf hai.")]):
    if n == 0:
        f.line("x", ax.px(x), 12, ax.px(x), ax.bottom, color="text", dashed=True)
        for c in (0, 1):
            f.dot(f"q{c}", ax.px(x), ax.py(hill(c, x)), 6, fill=COL[c], edge="text", thick=1.5)
            f.text(f"v{c}", 308, 24 + 20 * c, "", ink=COL[c], size=14, align="right")
    f.set("x", x=ax.px(x), w=ax.px(x))
    for c in (0, 1):
        f.set(f"q{c}", x=ax.px(x), y=ax.py(hill(c, x)))
        f.set(f"v{c}", text=f"{['aam', 'spam'][c]} {num(hill(c, x), 3 if hill(c, x) > 0.01 else 4)}")
    f.snap(say)
both = []
for c in (0, 1):
    other = math.exp(-(1 - g.theta_[c][1]) ** 2 / 2 / g.var_[c][1]) / math.sqrt(2 * math.pi * g.var_[c][1])
    both.append(hill(c, 2) * other * 0.5)
    f.set(f"v{c}", text=f"{['aam', 'spam'][c]} {num(both[c], 4)}")
f.snap(f"Ismein 1 link bhi hai: uski pahaadi ki oonchai aur prior 0.5 se guna karo. Spam ka chance {num(both[1] / sum(both))}.")
