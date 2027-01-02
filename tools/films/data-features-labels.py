from kit import Film

HEAD = ["size", "kamre", "umar", "keemat"]
ROWS = [[800, 2, 10, 30], [1200, 3, 5, 52], [1500, 3, 2, 66], [2000, 4, 8, 80]]
W, GAP, TOP, STEP = 56, 3, 42, 28


def table(f, x0, top=TOP):
    for c, h in enumerate(HEAD):
        color = "accent" if c == 3 else "brand"
        f.text(f"h{c}", x0 + c * (W + GAP) + W / 2, top - 12, h, ink="soft")
        for r, row in enumerate(ROWS):
            f.box(f"c{r}_{c}", x0 + c * (W + GAP), top + STEP * r, W, 25, row[c], fill="page")


f = Film("x-aur-y", "Ek table se X aur y kaise bante hain", "X aur y: dono alag kyun?", 2, h=216)
table(f, 42)
f.snap("4 ghar ki table. Abhi yeh sirf numbers hain. Dekhte hain model ko kya dena hai aur kya poochhna hai.")
f.set([f"c1_{c}" for c in range(4)], edge="violet", fill="violetSoft")
f.snap("Ek row matlab ek poora ghar: 1200 sq ft, 3 kamre, 5 saal purana, keemat 52 lakh.")
f.set([f"c1_{c}" for c in range(4)], edge="none", fill="page")
f.set([f"c{r}_3" for r in range(4)], fill="accentSoft")
f.set("h3", ink="accent")
f.snap("Sawaal hai: keemat kitni? Toh keemat wala column label hai, yaani jo batana hai.")
for c in range(3):
    f.set(f"h{c}", ink="brand", x=12 + c * (W + GAP) + W / 2)
    for r in range(4):
        f.set(f"c{r}_{c}", fill="brandSoft", x=12 + c * (W + GAP))
f.set("h3", x=280)
f.set([f"c{r}_3" for r in range(4)], x=280 - W / 2)
f.text("X", 100, 10, "X: features (4, 3)", ink="brand", size=14)
f.text("y", 280, 10, "y: (4,)", ink="accent", size=14)
f.snap("Table do hisson mein khul gayi. Baayein X, 4 rows aur 3 features. Daayein y, 4 keematein. Kram wahi hai.")
for r in range(4):
    f.arrow(f"a{r}", 190, TOP + STEP * r + 12, 249, TOP + STEP * r + 12, color="good")
f.snap("Seekhte waqt model dono dekhta hai: is row ka jawab yeh, us row ka jawab woh. Aise hi rule banta hai.")
f.drop("a*")
f.set([f"c{r}_{c}" for r in range(4) for c in range(4)], alpha=0.35)
for c, v in enumerate((1000, 2, 6)):
    f.box(f"n{c}", 12 + c * (W + GAP), 176, W, 28, v, fill="brand", ink="white")
f.text("nt", 12, 164, "naya ghar", ink="brand", size=12, align="left")
f.arrow("na", 190, 190, 249, 190, color="good", thick=3)
f.box("nq", 252, 176, W, 28, "?", fill="accent", ink="white", size=16)
f.snap("Andaza lagate waqt sirf X milta hai. Naye ghar ki keemat kisi ko nahi pata, wahi model batayega.")

# Sorting only X breaks the pairs.
f = Film("kram-toota", "Sirf X ko sort kiya toh kya toota", "X aur y: dono alag kyun?", 4, h=170)
NAMES = ["brand", "violet", "good", "pink"]
order = sorted(range(4), key=lambda r: ROWS[r][2])  # by age
y = lambda n: 42 + 30 * n
f.text("X", 84, 24, "X: size, umar", ink="brand")
f.text("y", 276, 24, "y: keemat", ink="accent")
for r, row in enumerate(ROWS):
    f.line(f"l{r}", 156, y(r) + 13, 242, y(r) + 13, color=NAMES[r], thick=3)
    f.box(f"x{r}", 12, y(r), 144, 26, f"{row[0]} sq ft, {row[2]} saal", fill=NAMES[r], ink="white")
    f.box(f"y{r}", 242, y(r), 68, 26, f"{row[3]} lakh", fill="white", edge=NAMES[r])
f.snap("Har ghar apni keemat se juda hai. Ek rang, ek ghar.")
for n, r in enumerate(order):
    f.set(f"x{r}", y=y(n))
    f.set(f"l{r}", y=y(n) + 13)
f.snap("Ab kisi ne sirf X ko umar ke kram mein laga diya. y wahin ka wahin. Lakeerein ulajh gayi.")
f.set([f"l{r}" for r in range(4)], alpha=0.2)
for n in range(4):
    f.arrow(f"m{n}", 158, y(n) + 13, 239, y(n) + 13, color="miss")
first = ROWS[order[0]]
f.snap(f"Model ko lakeerein nahi dikhti, woh seedha saamne dekhta hai. {first[0]} wale {first[3]} lakh ke ghar ko {ROWS[0][3]} lakh ka samajh lega. Error bhi nahi aayega.")
f.drop("m*")
for n, r in enumerate(order):
    f.set(f"y{r}", y=y(n))
    f.set(f"l{r}", h=y(n) + 13, alpha=1)
f.snap("Sahi tareeka: sort karna ho toh poori table ko saath mein karo, X aur y baad mein alag karo.")
