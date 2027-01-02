from kit import Film

# Six numbers, one line in memory, other trays.
f = Film("tray-badlo", "Wahi 6 number, alag-alag tray", "reshape: tray badlo", 1, h=196)
W, H, G = 40, 30, 4


def tray(cols, top=52):
    rows = -(-6 // cols)
    left = 160 - (cols * (W + G) - G) / 2
    return [(left + i % cols * (W + G), top + i // cols * (H + G)) for i in range(6)]


for i, (x, y) in enumerate(tray(6)):
    f.box(f"n{i}", x, y, W, H, i + 1, fill="brandSoft" if i < 3 else "accentSoft", size=15)
f.text("t", 160, 20, "memory: ek lambi line", ink="violet", size=15)
f.snap("Memory mein 6 number ek hi line mein rakhe hain. Shape sirf batati hai ki line kahan modni hai.")


def show(cols, title, say):
    for i, (x, y) in enumerate(tray(cols)):
        f.set(f"n{i}", x=x, y=y)
    f.set("t", text=title)
    f.snap(say)


show(3, "shape (2, 3)", "Har 3 number ke baad modo: 2 rows, 3 columns. Yeh shape (2, 3) hai.")
show(6, "row by row padho", "Ab `reshape(3, 2)` karna hai. PyTorch pehle number ko row by row padhta hai: 1, 2, 3, phir 4, 5, 6.")
show(2, "reshape(3, 2)", "Phir usi order mein nayi tray bharta hai, har 2 ke baad nayi row. Order nahi badla, sirf mod badla.")
for i in (6, 7):
    x, y = 160 - (2 * (W + G) - G) / 2 + i % 2 * (W + G), 52 + 3 * (H + G)
    f.box(f"e{i}", x, y, W, H, "", fill="missSoft", edge="miss")
    f.cross(f"x{i}", x + W / 2, y + H / 2, 13)
f.set("t", text="reshape(4, 2): error", ink="miss")
f.snap("`reshape(4, 2)` mein 8 jagah hain, par number sirf 6. Do jagah khaali rahengi, isliye PyTorch error deta hai.")

# Transpose and reshape: one shape, other places.
f = Film("ulta-ya-tray", "t.T aur reshape: shape ek, number alag jagah", "permute: reshape se alag cheez", 1, h=180)
W, H, G = 38, 28, 4
LEFT = (16, 186)
for k, left in enumerate(LEFT):
    f.text(f"n{k}", left + 59, 14, "t", ink="brand" if k == 0 else "accent", size=14)
    for i in range(6):
        f.box(f"b{k}{i}", left + i % 3 * (W + G), 32 + i // 3 * (H + G), W, H, i + 1, fill="brandSoft" if i < 3 else "accentSoft", size=15)
    f.text(f"s{k}", left + 59, 160, "(2, 3)", ink="soft", size=13)
f.line("mid", 160, 8, 160, 168, color="line", thick=1.5)
f.snap("Dono taraf ek hi t hai: pehli row 1 2 3, doosri row 4 5 6. Dono ko (3, 2) banana hai.")
for i in range(6):
    f.set(f"b0{i}", x=LEFT[0] + 21 + i // 3 * (W + G), y=32 + i % 3 * (H + G))
f.set("n0", text="t.T")
f.set("s0", text="(3, 2)")
f.snap("`t.T`: row khadi hokar column ban gayi. Pehli row 1 2 3 ab pehla column hai.")
for i in range(6):
    f.set(f"b1{i}", x=LEFT[1] + 21 + i % 2 * (W + G), y=32 + i // 2 * (H + G))
f.set("n1", text="t.reshape(3, 2)")
f.set("s1", text="(3, 2)")
f.snap("`reshape`: number 1 se 6 tak usi order mein hain, bas 2-2 karke nayi row bani.")
turned, again = [1, 4, 2, 5, 3, 6], [1, 2, 3, 4, 5, 6]
same = {a for a, b in zip(turned, again) if a == b}
for k in (0, 1):
    for i in range(6):
        if i + 1 not in same:
            f.set(f"b{k}{i}", edge="miss", thick=2)
f.snap(f"Shape dono ki (3, 2) hai, par {6 - len(same)} number alag jagah hain. Error nahi aata, isliye yeh galti aksar chhup jaati hai.")

# cat makes longer, stack makes a new dimension.
f = Film("cat-stack", "cat chipkata hai, stack upar rakhta hai", "Jodna: cat aur stack", 1, h=196)
W, H, G = 34, 24, 3


def put(name, left, top):
    for i in range(6):
        f.set(f"{name}{i}", x=left + i % 3 * (W + G), y=top + i // 3 * (H + G))


for name, color, start in (("a", "brandSoft", 1), ("b", "accentSoft", 7)):
    for i in range(6):
        f.box(f"{name}{i}", 0, 0, W, H, start + i, fill=color)
put("a", 32, 66)
put("b", 180, 66)
f.text("an", 86, 50, "a (2, 3)", ink="brand")
f.text("bn", 234, 50, "b (2, 3)", ink="accent")
f.text("t", 160, 16, "do tensor", size=15)
f.text("s", 160, 180, "", ink="violet", size=15)
f.drop("s")
f.snap("Do tensor, a aur b. Dono mein 2 rows aur 3 columns hain.")
f.drop("an", "bn")
f.text("s", 160, 180, "(4, 3)", ink="violet", size=16)
put("a", 106, 44)
put("b", 106, 44 + 2 * (H + G))
f.set("t", text="cat([a, b], dim=0)")
f.snap("`cat` dim 0 par: b, a ke neeche chipak gaya. Rows 2 + 2 = 4 ho gayi.")
put("a", 50, 66)
put("b", 50 + 3 * (W + G), 66)
f.set("t", text="cat([a, b], dim=1)")
f.set("s", text="(2, 6)")
f.snap("`cat` dim 1 par: b, a ke daayein chipka. Columns 3 + 3 = 6. Dimension ab bhi do hi hain.")
put("a", 70, 52)
put("b", 70 + 2 * (W + G), 52 + H + G)
for name, color, x, y, pos in (("a", "brand", 246, 64, "[0]"), ("b", "accent", 278, 91, "[1]")):
    f.text(f"{name}l", x - 46 if name == "a" else x - 4, y, pos, ink=color, size=14)
f.set("t", text="stack([a, b])")
f.set("s", text="(2, 2, 3)")
f.snap("`stack`: dono alag parat bane rahe, ek ke peeche ek. Aage naya dimension aaya: 0 par a, 1 par b.")
