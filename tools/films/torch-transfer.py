from kit import Axes, Film, num

# The ResNet-18 of the lesson: 512 features, 4 diseases.
NEW = 512 * 4 + 4
assert NEW == 2052
f = Film("neev-chhat", "Neev jamao, nayi chhat lagao", "Tareeka 1: feature extraction", 4, h=196)
NAMES = ["kinare,\nrang", "aakaar,\ntexture", "poori\ncheezein"]
f.icon("in", 20, 98, "tree", 30)
for i, n in enumerate(NAMES):
    f.box(f"b{i}", 44 + 66 * i, 66, 58, 64, n, fill="brandSoft", edge="brand", size=12)
f.line("j", 38, 98, 43, 98, color="edge")
f.text("nn", 139, 50, "neev", ink="brand", size=14)
f.text("nc", 280, 50, "chhat", ink="accent", size=14)
f.box("old", 246, 66, 68, 64, "1000\npurani\nclass", fill="accentSoft", edge="accent", size=12)
f.snap("ResNet-18 lakhon photos par seekh chuka hai. Neev photo se features nikaalti hai, chhat unse class chunti hai.")
for i in range(3):
    f.set(f"b{i}", fill="edge", edge="soft")
    f.icon(f"k{i}", 73 + 66 * i, 150, "lock", 22, ink="soft")
f.set("nn", text="neev jam gayi", ink="soft")
f.snap("Neev ko freeze karo: uske weights ab badlenge nahi. Kinare aur aakaar pehchanna aam ke patte par bhi kaam aayega.")
f.set("old", y=8, h=30, text="1000 class", alpha=0.5)
f.cross("x", 230, 23, 16)
f.set("nc", alpha=0)
f.snap("Purani chhat hata do. Uski 1000 class mein tumhari bimari hai hi nahi.")
f.drop("old", "x")
f.set("nc", alpha=1, text="nayi chhat")
f.box("new", 246, 66, 68, 64, "4\nbimari", fill="accent", ink="white", size=14)
f.snap("Apni 4 class ki nayi chhat lagao. Iske weights abhi random hain.")
f.arrow("g", 312, 176, 250, 176, color="miss", thick=4)
f.text("gt", 240, 176, "gradient yahin tak", ink="miss", size=12, align="right")
f.text("n", 160, 20, "seekhne hain: sirf 2,052 numbers", ink="accent", size=14)
f.snap("Ab train karo. Sirf chhat badalti hai: 1 crore 17 lakh ki jagah 2,052 numbers. 200 photos se yeh ho sakta hai.")
f.set("b2", fill="brandSoft", edge="brand")
f.drop("k2")
f.set("g", w=180)
f.set("gt", x=172, text="aur thoda peeche")
f.set("nn", text="thodi khuli")
f.set("n", text="chhat: lr 0.001    aakhri block: lr 0.00001", size=13)
f.snap("Data zyada ho toh agla kadam fine-tuning hai: aakhri block bhi kholo, par uski learning rate bahut chhoti rakho.")

# A play valley, loss = w * w. Learnt weights start near the bottom, random ones far up.
f = Film("achhi-jagah", "Chhota kadam kyun? Seekha hua bigde na", "Tareeka 2: fine-tuning", 3, h=200)
ax = Axes(f, -3, 3, 0, 9, "weight", "loss", left=20, right=304, top=24)
f.curve("c", ax.path(lambda w: w * w), color="edge")
far, near = -2.8, -0.9


def ball(id, w, color):
    f.set(id, x=ax.px(w), y=ax.py(w * w)) if id in f.stage else f.dot(id, *ax.at(w, w * w), 9, fill=color)


ball("r", far, "soft")
ball("t", near, "brand")
f.text("rn", ax.px(far) + 14, ax.py(far * far) + 2, "random shuruaat", ink="soft", size=12, align="left")
f.text("tn", 164, 128, "trained model", ink="brand", size=12)
f.snap("Socho loss ek ghaati hai (samajhne ke liye banayi hui). Trained model ke weights pehle se neeche ke paas hain, random wale bahut upar.")


def walk(w, rate, steps, id, color):
    for i in range(steps):
        new = w - rate * 2 * w
        f.line(f"{id}{i}", *ax.at(w, w * w), *ax.at(new, new * new), color=color, thick=2, alpha=0.6)
        w = new
    f.top(*(k for k in ("r", "t") if k in f.stage))
    return w


RATE, STEPS = 0.1, 6
a, b = walk(far, RATE, STEPS, "ra", "soft"), walk(near, RATE, STEPS, "ta", "brand")
ball("r", a, "")
ball("t", b, "")
f.set("rn", text=f"random: loss {num(a * a)}", x=162, y=92, align="center", size=13)
f.set("tn", text=f"trained: loss {num(b * b)}", x=162, y=116, size=13)
f.snap(f"Dono ne {STEPS} chhote kadam liye. Trained model lagbhag tale mein hai, random wala abhi peeche hai.")
f.drop("ra*", "ta*", "r", "rn")
ball("t", near, "")
f.set("tn", text="badi learning rate", x=162, y=116)
f.snap("Ab trained model ko wapas wahin rakho, aur is baar learning rate badi kar do.")
b = walk(near, 1.15, 3, "tb", "miss")
ball("t", b, "")
f.set("t", fill="miss")
f.set("tn", text=f"loss {num(near * near)} se {num(b * b)}", x=162, y=72, ink="miss")
f.snap("Sirf 3 bade kadam, aur har kadam ghaati ke paar kooda. Loss badh gaya, seekha hua bigad gaya. Isliye neev ki lr chhoti rakho.")
