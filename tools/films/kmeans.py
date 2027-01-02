from kit import GROUP, PALE, Axes, Film, num

# The six ages of the lesson, two starting centres, worked out as K-Means does.
AGES = [20, 25, 30, 60, 65, 70]
f = Film("umar", "6 umar, 2 centre: dekho group kaise bante hain", "Haath se: 6 logon ki umar", 0, h=150)
ax = Axes(f, 15, 75, 0, 1, xlabel="umar", left=20, right=300, bottom=112, top=112)
for i, a in enumerate(AGES):
    f.dot(f"p{i}", ax.px(a), 98, 9, fill="edge", text=a, ink="text", size=11)
f.snap("6 logon ki umar. Abhi kisi ka koi group nahi, isliye sab grey hain.")
centres = [20.0, 25.0]
for k, c in enumerate(centres):
    f.box(f"c{k}", ax.px(c) - 15, 28 + 24 * k, 30, 19, num(c), fill=GROUP[k], ink="white", size=12)
    f.line(f"s{k}", ax.px(c), 47 + 24 * k, ax.px(c), 86, color=GROUP[k], thick=1.5, dashed=True)
f.snap("K = 2. Dono centre ek hi kone mein rakh diye: 20 aur 25. Kharab shuruaat hai, dekhte hain kya hota hai.")
old = None
for turn in range(1, 4):
    group = [min((0, 1), key=lambda k: abs(a - centres[k])) for a in AGES]
    if group == old:
        f.snap("Phir se naapa: ab koi umar apna group nahi badalti. Kaam khatam!")
        break
    moved = [] if old is None else [str(a) for a, x, y in zip(AGES, old, group) if x != y]
    old = group
    for i, k in enumerate(group):
        f.set(f"p{i}", fill=GROUP[k], ink="white")
    f.snap(f"Baari {turn}, judna: har umar apne paas wale centre ka rang le leti hai." + (f" {' aur '.join(moved)} ne group badla." if moved else ""))
    centres = [sum(a for a, g in zip(AGES, group) if g == k) / group.count(k) for k in (0, 1)]
    inertia = sum((a - centres[g]) ** 2 for a, g in zip(AGES, group))
    for k, c in enumerate(centres):
        f.set(f"c{k}", x=ax.px(c) - 15, text=num(c))
        f.set(f"s{k}", x=ax.px(c), w=ax.px(c))
    if turn == 1:
        f.text("i", 310, 12, "", align="right", ink="soft")
    f.set("i", text=f"inertia {num(inertia)}")
    f.snap(f"Baari {turn}, khisakna: har centre apne group ke average par gaya, {num(centres[0])} aur {num(centres[1])}. Inertia {num(inertia)}.")

# An outlier pulls the centre.
f = Film("outlier", "Ek galat number centre ko kaise kheenchta hai", "Kab theek nahi chalta", 1, h=130)
good, wrong = [20, 25, 30, 35, 40], [20, 25, 30, 35, 390]
ax = Axes(f, 0, 400, 0, 1, xlabel="umar", left=16, right=304, bottom=92, top=92)
for i, a in enumerate(good):
    f.dot(f"p{i}", ax.px(a), 80, 5)
for v in (0, 100, 200, 300, 400):
    ax.tick(f"t{v}", x=v) if v < 400 else None
mean = sum(good) / 5
f.box("c", ax.px(mean) - 24, 24, 48, 20, f"avg {num(mean)}", fill="accent", ink="white", size=11)
f.line("s", ax.px(mean), 44, ax.px(mean), 74, color="accent", dashed=True)
f.snap("5 umar: 20 se 40. Centre beech mein hai, 30 par. Sab theek.")
f.set("p4", x=ax.px(390), fill="miss")
f.text("o", ax.px(390) - 2, 62, "390", ink="miss", size=12)
f.snap("Ab kisi ne galti se 40 ki jagah 390 likh diya.")
mean = sum(wrong) / 5
f.set("c", x=ax.px(mean) - 27, w=54, text=f"avg {num(mean)}")
f.set("s", x=ax.px(mean), w=ax.px(mean))
f.snap(f"Centre kheench kar {num(mean)} par chala gaya, jahan koi insaan hai hi nahi. Isliye outlier pehle dekho.")
