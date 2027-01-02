from kit import Film, num

# The graph is made while the code runs; another x takes another way.
f = Film("naksha-banta-hai", "Code chalta hai, naksha saath-saath banta hai", "Superpower 1: autograd", 2, h=232)
CODE = ["a = w * x", "c = a + b", "if c > 0:", "  loss = c ** 2", "else:", "  loss = -c"]
for i, t in enumerate(CODE):
    f.box(f"l{i}", 6, 34 + 25 * i, 118, 23, "", fill="page")
    f.text(f"lt{i}", 14, 45.5 + 25 * i, t, size=12, align="left")
f.text("cn", 65, 16, "tumhara code", ink="soft", size=12)
f.text("gn", 230, 16, "PyTorch ka naksha", ink="soft", size=12)
w, x, b = 3, 2, 1


def light(*on):
    for i in range(len(CODE)):
        f.set(f"l{i}", fill="violetSoft" if i in on else "page")


def node(id, x, y, text, **v):
    f.box(id, x - 34, y - 13, 68, 26, text, **{"fill": "brandSoft", "size": 12, **v})


node("w", 180, 46, f"w = {w}", fill="brand", ink="white")
node("x", 274, 46, f"x = {x}", fill="page")
f.snap(f"Shuruaat mein w = {w}, x = {x}, b = {b} hai. Abhi code chala nahi, toh naksha bhi nahi bana.")
light(0)
a = w * x
node("a", 227, 102, f"a = {a}")
f.arrow("wa", 184, 60, 212, 87, color="soft")
f.arrow("xa", 270, 60, 242, 87, color="soft")
f.snap(f"Pehli line chali: a = {a}. PyTorch ne likh liya ki a, w aur x ke guna se bana.")
light(1)
c = a + b
node("b", 160, 102, f"b = {b}", fill="page")
f.set("b", x=140, w=44)
f.set("a", x=193)
node("c", 227, 158, f"c = {c}")
f.arrow("ac", 227, 116, 227, 143)
f.arrow("bc", 170, 116, 206, 143)
f.snap(f"Doosri line: c = {c}. Naksha ek kadam aur badha.")
light(2, 3)
loss = c ** 2
node("s", 227, 214, f"loss = {loss}", fill="missSoft", ink="miss")
f.arrow("cs", 227, 172, 227, 199)
f.text("how", 236, 185, "square", ink="soft", size=11, align="left")
f.snap(f"c, 0 se bada hai, toh `if` wala raasta chala: loss = {c} x {c} = {loss}.")
light()
grad_c = 2 * c
grad_w = grad_c * 1 * x
f.set("cs", x=227, y=199, w=227, h=172, edge="miss", thick=3)
f.set("ac", x=227, y=143, w=227, h=116, edge="miss", thick=3)
f.set("wa", x=212, y=87, w=184, h=60, edge="miss", thick=3)
f.text("g", 180, 78, f"grad {grad_w}", ink="miss", size=13)
f.set("g", x=158, y=77)
f.snap(f"`loss.backward()`: PyTorch wahi naksha ulta chalta hai aur w ka gradient {grad_w} nikaal deta hai.")
x = -2
a = w * x
c = a + b
loss = -c
f.drop("g")
for id, v in (("x", x), ("a", a), ("c", c), ("s", loss)):
    f.set(id, text=f"{'loss' if id == 's' else id} = {v}")
f.set("cs", x=227, y=172, w=227, h=199, edge="soft", thick=2)
f.set("ac", x=227, y=116, w=227, h=143, edge="soft", thick=2)
f.set("wa", x=184, y=60, w=212, h=87, edge="soft", thick=2)
f.set("how", text="minus", ink="miss")
light(4, 5)
f.snap(f"Ab x = {x} do. c = {c} hai, toh `else` chala aur naksha bhi naya bana. Isi ko dynamic graph kehte hain.")

# 64 pieces of work for 4 cores and for 32.
f = Film("cpu-gpu", "Ek-ek karke ya ek saath", "Superpower 2: GPU", 1, h=206)
SIDE, ALL = 16, 64
CORES = {"c": 4, "g": 32}
for k, (id, name, cores) in enumerate([("c", "CPU: 4 tez core", 4), ("g", "GPU: 32 chhote core", 32)]):
    left = 10 + 160 * k
    f.text(f"{id}n", left + 70, 12, name, size=13, ink="brand" if k == 0 else "accent")
    for i in range(ALL):
        f.box(f"{id}{i}", left + i % 8 * 17.5, 28 + i // 8 * 17.5, SIDE, SIDE, fill="edge")
    f.text(f"{id}t", left + 70, 184, f"0 / {ALL}", ink="soft", size=14)
f.snap("Har dabba ek guna hai, dono taraf 64. Ek guna ko doosre ka intezaar nahi karna padta.")
done = {"c": 0, "g": 0}
for turn in range(1, 17):
    for id, n in CORES.items():
        for i in range(done[id], min(ALL, done[id] + n)):
            f.set(f"{id}{i}", fill="brand" if id == "c" else "accent")
        done[id] = min(ALL, done[id] + n)
        f.set(f"{id}t", text=f"{done[id]} / {ALL}", ink="good" if done[id] == ALL else "soft")
    if turn in (1, 2, 4, 16):
        f.snap({1: "Baari 1: CPU ke 4 core ne 4 guna kiye, GPU ke 32 core ne 32.", 2: "Baari 2: GPU ka kaam khatam. CPU abhi 8 par hai.",
                4: f"Baari 4: CPU {done['c']} par pahuncha, GPU khaali baitha hai.",
                16: "Baari 16: ab CPU bhi pahuncha. Yeh ginti samjhane ke liye hai. Asli GPU mein hazaaron core hote hain, par CPU ka ek core zyada tez hota hai."}[turn])
