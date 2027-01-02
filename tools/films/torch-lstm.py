import math

from kit import Axes, Film, num

# The worked example: Patna goes, Gaya comes.
c, fg, g, i, o = 0.9, 0.1, -0.7, 0.8, 0.6
kept, added = fg * c, i * g
new = kept + added
h = o * math.tanh(new)
assert (round(new, 2), round(h, 3)) == (-0.47, -0.263)
f = Film("diary", "Diary mein Patna ki jagah Gaya", "Haath se: Patna ki jagah Gaya", 2, h=224)
Y, U = 84, 56
f.line("lane", 6, Y, 314, Y, color="edge", thick=3)
f.text("zero", 314, Y - 9, "0", ink="soft", size=11, align="right")
f.text("dn", 314, 10, "diary (c)", ink="violet", size=13, align="right")


def bar(id, x, v, fill, text, ink="text", **kw):
    """A number as a bar up or down from the lane, with its value beyond the end."""
    at = dict(x=x - 17, y=Y - max(v, 0) * U, w=34, h=abs(v) * U, fill=fill)
    lab = dict(x=x, y=Y - v * U + (-10 if v > 0 else 11), text=text, ink=ink)
    if id in f.stage:
        f.set(id, **at, **kw)
        f.set(id + "t", **lab)
    else:
        f.box(id, **at, **kw)
        f.text(id + "t", size=13, **lab)


bar("c", 30, c, "violet", num(c), "violet")
f.box("w", 60, 190, 200, 28, "\"ab main Gaya mein rehta hoon\"", fill="brandSoft", ink="brand", size=12)
f.snap("Diary ka ek number sheher yaad rakhta hai: 0.9 matlab Patna (maan lo). Ab nayi baat aayi: Gaya.")
bar("old", 30, c, "violetSoft", num(c), "soft")
f.top("c", "ct")
f.box("gf", 74, 140, 70, 36, f"forget\nf = {fg}", fill="missSoft", ink="miss", size=12)
f.arrow("af", 109, 138, 109, Y + 6, color="miss")
bar("c", 109, kept, "violet", num(kept), "violet")
f.snap("Forget gate 0.1: purani baat ka sirf 10% rakho. 0.9 ghatkar 0.09 reh gaya. Patna lagbhag mit gaya.")
f.box("gi", 154, 140, 78, 36, f"input\ni = {i}", fill="goodSoft", ink="good", size=12)
f.arrow("ai", 193, 138, 193, Y + 64, color="good", alpha=0)
bar("n", 193, added, "good", num(added), "good")
f.set("gi", y=146, h=34)
f.snap("Nayi baat g = -0.7. Input gate 0.8 kehta hai ki uska 80% likho: 0.8 x (-0.7) = -0.56.")
f.drop("n", "nt", "ai", "af")
bar("c", 193, new, "violet", num(new), "violet")
f.snap("Dono jodo: 0.09 - 0.56 = -0.47. Yahi nayi diary hai. Thoda mitaya, thoda joda.")
bar("c2", 193, new, "violetSoft", num(new), "soft")
f.top("c", "ct")
f.box("go", 240, 146, 74, 34, f"output\no = {o}", fill="accentSoft", ink="accent", size=12)
bar("c", 277, h, "accent", "h = " + num(h, 3), "accent")
f.snap("Output gate 0.6: diary mein se abhi kitna batana hai. 0.6 x tanh(-0.47) = -0.263, yahi nayi h hai.")
f.drop("g*", "old*")
bar("c", 109, h, "accent", "h = " + num(h, 3), "accent")
bar("c2", 290, new, "violet", num(new), "violet")
f.arrow("on", 150, Y, 262, Y, color="violet", thick=3)
f.set("w", text="aage sheher ki baat nahi:  f = 1,  i = 0", x=40, w=240)
f.snap("Aage sheher ki baat na ho, toh f 1 ke paas aur i 0 ke paas reh sakta hai. Diary bina badle aage chalti hai.")

# How much is left after n steps.
f = Film("kitna-bacha", "50 step baad kitni yaad bachi", "Lambi yaad tikti kyun hai", 2, h=196)
ax = Axes(f, 0, 50, 0, 1, "step", "kitna bacha", left=30, right=208)
for v in (0, 0.5, 1):
    ax.tick(f"y{v}", y=v)
for v in (0, 10, 25):
    ax.tick(f"x{v}", x=v)
KINDS = [("r", 0.8, "miss", "RNN 0.8"), ("m", 0.9, "accent", "f 0.9"), ("k", 0.99, "good", "f 0.99")]
for id, k, color, name in KINDS:
    f.curve(id, ax.path(lambda n: k ** n, x1=0.01), color=color)
    f.dot(id + "d", *ax.at(0, 1), 5, fill=color)
    f.text(id + "n", 0, 0, "", ink=color, size=12, align="left")


def upto(n, say, gap=()):
    for j, (id, k, color, name) in enumerate(KINDS):
        f.set(id, path=ax.flat(lambda t: k ** t, x1=n))
        f.set(id + "d", x=ax.px(n), y=ax.py(k ** n))
        f.set(id + "n", x=ax.px(n) + 9, y=ax.py(k ** n) + dict(gap).get(id, 0), text=f"{name} → {num(k ** n, 3 if k ** n < 0.01 else 2)}" if k ** n > 0.001 else "RNN ≈ 0")
    f.snap(say)


upto(10, "Teen yaadein 10 step tak. Maan lo RNN mein har step 0.8 se guna hota hai. LSTM mein guna forget gate f se hota hai.")
upto(25, "25 step: RNN ki yaad lagbhag khatam. f = 0.9 wali bhi kam ho gayi. f = 0.99 wali abhi tik rahi hai.", [("r", -6), ("m", -12)])
upto(50, "50 step: f = 0.99 par 0.61 bacha, f = 0.9 par sirf 0.005. Yaad tabhi tikti hai jab forget gate khula rehna seekh le.", [("m", -22), ("r", -6)])

# GRU: z slides between the old memory and the new thing.
f = Film("gru-z", "z ek slider hai: purani ya nayi", "GRU: do gate, ek yaad", 3, h=168)
old, fresh = 0.9, -0.7
ax = Axes(f, -1, 1, 0, 1, left=20, right=300, top=104, bottom=104)
f.drop("axy")
for v in (-1, 0, 1):
    ax.tick(f"x{v}", x=v)
f.dot("o", ax.px(old), 104, 9, fill="violet")
f.text("on", ax.px(old), 84, "purani 0.9", ink="violet", size=12)
f.dot("n", ax.px(fresh), 104, 9, fill="accent")
f.text("nn", ax.px(fresh), 84, "nayi -0.7", ink="accent", size=12)
f.snap("GRU ke paas do cheezein hain: purani yaad 0.9 aur nayi baat -0.7. Nayi yaad in dono ke beech kahin banegi.")


def slide(z, say):
    v = z * old + (1 - z) * fresh
    left = 280 * z
    if "zo" not in f.stage:
        f.box("zo", 20, 16, left, 26, fill="violetSoft", ink="violet", size=12)
        f.box("zn", 20 + left, 16, 280 - left, 26, fill="accentSoft", ink="accent", size=12)
        f.line("st", ax.px(v), 128, ax.px(v), 106, color="good", thick=3)
        f.box("v", ax.px(v) - 44, 130, 88, 26, fill="good", ink="white", size=13)
    f.set("zo", w=left, text=f"purani {num(100 * z, 0)}%" if z > 0.25 else f"{num(100 * z, 0)}%")
    f.set("zn", x=20 + left, w=280 - left, text=f"nayi {num(100 - 100 * z, 0)}%" if z < 0.75 else f"{num(100 - 100 * z, 0)}%")
    f.set("st", x=ax.px(v), w=ax.px(v))
    f.set("v", x=min(ax.px(v) - 44, 228), text=f"h = {num(v)}")
    f.text("z", 160, 60, "", size=14) if "z" not in f.stage else None
    f.set("z", text=f"z = {num(z)}")
    f.snap(say)


slide(0.9, "z = 0.9: purani yaad ka 90% aur nayi baat ka 10%. Nayi yaad 0.74, yaani purani ke paas.")
slide(0.5, "z = 0.5: aadha-aadha. Nayi yaad theek beech mein aa gayi, 0.1 par.")
slide(0.2, "z = 0.2: nayi baat jeet gayi, yaad -0.38. PyTorch mein bada z purani yaad rakhta hai, chhota z nayi baat laata hai.")
