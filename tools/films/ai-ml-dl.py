from kit import Film, num

# The eight mails of the lesson: how many links, spam or not.
LINKS, SPAM = [0, 1, 1, 2, 3, 4, 5, 6], [0, 0, 0, 0, 1, 1, 1, 1]
right = lambda had: [int(n > had) == s for n, s in zip(LINKS, SPAM)]
f = Film("had-dhoondo", "Machine ne had khud kaise dhoondi", "Aam code aur ML mein asli farq", 3, h=225)
W = 39
place = lambda i: 4 + W * i
for i, (n, s) in enumerate(zip(LINKS, SPAM)):
    f.box(f"m{i}", place(i), 30, W - 4, 34, n, fill="missSoft" if s else "goodSoft", ink="miss" if s else "good", size=16)
    f.text(f"s{i}", place(i) + 17.5, 74, "spam" if s else "asli", ink="miss" if s else "good", size=11)
f.text("t", 4, 10, "har mail mein kitne link hain", ink="soft", size=12, align="left")
f.snap("8 mail, kam link se zyada link tak. Neeche likha hai kaunsi sach mein spam thi aur kaunsi asli.")


def at(had):  # the border stands after the last mail that has no more links than this
    return place(sum(n <= had for n in LINKS)) - 2


def show(had):
    f.set("b", x=at(had), w=at(had))
    f.set("bt", x=min(max(at(had), 64), 256), text=f"{had} se zyada = spam")
    for i, ok in enumerate(right(had)):
        f.set(f"m{i}", edge="none" if ok else "miss", thick=3)
        f.set(f"x{i}", alpha=0 if ok else 1)


for i in range(8):
    f.cross(f"x{i}", place(i) + 17.5, 92, 12, alpha=0)
f.line("b", at(4), 24, at(4), 100, color="violet", thick=3)
f.text("bt", at(4), 112, "", ink="violet")
show(4)
f.snap(f"Insaan ka andaza: 4 se zyada link toh spam. {sum(right(4))} sahi, par 3 aur 4 link wali spam nikal gayi.")
TRY = [0, 1, 2, 3, 4, 5]
BOTTOM = 208
f.text("sahi", 4, 132, "8 mein se kitni sahi", ink="soft", size=12, align="left")
for had in TRY:
    f.text(f"h{had}", 50 + 44 * had, BOTTOM + 9, f"> {had}", ink="soft", size=12)


def bar(had, fill="brandSoft"):
    n = sum(right(had))
    f.box(f"c{had}", 50 + 44 * had - 16, BOTTOM - 7 * n, 32, 7 * n, n, fill=fill, size=13)


show(0)
bar(0)
f.snap(f"Ab machine ki baari. Woh har had aazmati hai. 0 se zyada = spam rakha toh sirf {sum(right(0))} sahi.")
show(1)
bar(1)
f.snap(f"Had thodi aage khisakayi: 1 se zyada. Ab {sum(right(1))} sahi, sirf ek galti bachi.")
show(2)
bar(2)
f.snap(f"2 se zyada: poori {sum(right(2))} sahi! Par machine ruki nahi, aage bhi dekhegi.")
show(5)
for had in (3, 4, 5):
    bar(had)
f.snap("3, 4, 5 par galtiyan phir badhne lagi. Yaani sabse achhi had peeche reh gayi.")
show(2)
best = max(TRY, key=lambda h: sum(right(h)))
f.set(f"c{best}", fill="good", ink="white")
f.snap(f"Sabse unchi bar chuni: {best} se zyada. Yeh had kisi ne likhi nahi, data se nikli. Yahi seekhna hai.")

# One neuron, with the numbers of the example, and then a sum below 0.
f = Film("neuron", "Ek neuron ke andar", "Deep Learning andar se", 3, h=168)
x, weight, bias = [1, 2], [0.5, 0.4], -0.2
part = [a * c for a, c in zip(x, weight)]
z = sum(part) + bias
for i in (0, 1):
    f.line(f"l{i}", 40, 40 + 90 * i, 172, 85, color="brand", thick=10 * weight[i])
    f.dot(f"x{i}", 30, 40 + 90 * i, 19, text=x[i], size=16)
    f.box(f"w{i}", 64, 40 + 62 * i, 60, 22, f"x {num(weight[i])}", fill="brandSoft", ink="brandDeep")
f.dot("n", 178, 85, 28, fill="page", edge="brand", ink="text", size=15)
f.text("xn", 30, 12, "inputs", ink="soft", size=12)
f.snap("Do inputs aaye: 1 aur 2. Har raaste par ek weight hai, moti lakeer matlab bada weight.")
for i in (0, 1):
    f.set(f"w{i}", text=f"{x[i]} x {num(weight[i])} = {num(part[i])}", x=52, w=90, size=12)
f.snap(f"Har input ko uske weight se guna karo: {num(part[0])} aur {num(part[1])}.")
f.set("n", text=num(sum(part)))
f.snap(f"Neuron ke andar dono jud gaye: {num(part[0])} + {num(part[1])} = {num(sum(part))}.")
f.box("b", 140, 134, 76, 24, f"bias {num(bias)}", fill="violetSoft", ink="violet")
f.arrow("ba", 178, 133, 178, 115, color="violet")
f.set("n", text=num(z))
f.snap(f"Ab bias milao: {num(sum(part))} - 0.2 = {num(z)}. Weights aur bias, yahi numbers training mein seekhe jaate hain.")
f.arrow("a1", 207, 85, 220, 85)
f.box("r", 222, 70, 48, 30, "ReLU", fill="accentSoft", ink="accent")
f.arrow("a2", 271, 85, 284, 85)
f.dot("o", 302, 85, 16, fill="good", text=num(max(0, z)), size=13)
f.snap(f"ReLU ka rule chhota hai: 0 se upar wala number waise hi jaane do. {num(z)} bahar gaya.")
x = [1, -2]
z = sum(a * c for a, c in zip(x, weight)) + bias
f.set("x1", text=x[1])
for i in (0, 1):
    f.set(f"w{i}", text=f"{x[i]} x {num(weight[i])} = {num(x[i] * weight[i])}", size=11)
f.set("n", text=num(z))
f.set("o", text=num(max(0, z)), fill="soft")
f.snap(f"Doosra input -2 hota toh jod {num(z)} banta. 0 se neeche, toh ReLU 0 bhejta hai: neuron chup.")

# Where the 26 numbers of the small network sit.
f = Film("26-numbers", "26 numbers kahan chhupe hain", "Deep Learning andar se", 5, h=205)
at = f.net("n", [3, 4, 2], x0=34, x1=286, y0=22, y1=176, r=13)
for l, t in enumerate(("3 inputs", "4 neurons", "2 jawab")):
    f.text(f"t{l}", [34, 160, 286][l], 10, t, ink="soft", size=12)
f.snap("Lesson wala network. Har lakeer par ek weight baitha hai. Ginte hain ki seekhna kya-kya hai.")
for i in range(3):
    f.set(f"n0_{i}_0", edge="accent", thick=4)
f.set("n1_0", text="+1", size=13)
f.text("c", 160, 192, "3 weights + 1 bias = 4", size=14)
f.snap("Sirf upar wala neuron dekho. 3 lakeer andar aa rahi hain, yaani 3 weights, aur uska apna 1 bias.")
for i in range(3):
    for j in range(4):
        f.set(f"n0_{i}_{j}", edge="accent", thick=2.5)
for j in range(4):
    f.set(f"n1_{j}", text="+1", size=13)
first = (3 + 1) * 4
f.set("c", text=f"4 neurons x 4 = {first}")
f.snap(f"Aise 4 neurons hain: 4 x 4 = {first} numbers.")
for i in range(4):
    for j in range(2):
        f.set(f"n1_{i}_{j}", edge="good", thick=2.5)
for j in range(2):
    f.set(f"n2_{j}", text="+1", size=13)
last = (4 + 1) * 2
f.set("c", text=f"{first} + 2 x 5 = {first + last}")
f.snap(f"Har jawab ke paas 4 weights aur 1 bias: 2 x 5 = {last}. Kul {first + last} numbers, training mein yahi badalte hain.")
