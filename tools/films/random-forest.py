import random

from kit import Film, num

# Three bootstrap samples of ten students.
f = Film("parchi", "Har ped ko alag data kaise milta hai", "Bagging: har ped ka apna data", 3, h=220)
r = random.Random(12)
samples = [[r.randrange(10) for _ in range(10)] for _ in range(3)]
X = lambda i: 54 + 27 * i
f.text("sn", 4, 22, "data", ink="soft", size=12, align="left")
for i in range(10):
    f.box(f"s{i}", X(i) - 12, 10, 24, 24, i + 1, fill="brand", ink="white")
f.snap("10 students, 10 parchiyan. Har ped ke liye inmein se 10 baar parchi nikalegi, aur har baar parchi wapas daal di jaayegi.")
NAMES = ["Ped 1", "Ped 2", "Ped 3"]
for t, s in enumerate(samples):
    top = 50 + 50 * t
    f.text(f"t{t}", 4, top + 19, NAMES[t], size=12, align="left")
    for i in range(10):
        c = s.count(i)
        if c == 0:
            f.box(f"q{t}_{i}", X(i) - 12, top + 7, 24, 24, fill="none", edge="edge", thick=1.5)
        for k in range(c):
            f.box(f"c{t}_{i}_{k}", X(i) - 12 + 3 * k, top + 7 - 4 * k, 24, 24, i + 1 if k == c - 1 else "", fill=["good", "violet", "accent"][t], edge="white", thick=1, ink="white")
    many = [f"{i + 1}" for i in range(10) if s.count(i) > 1]
    none = [f"{i + 1}" for i in range(10) if s.count(i) == 0]
    if t == 0:
        f.snap(f"Ped 1 ka data. Number {' aur '.join(many) if len(many) < 3 else ', '.join(many)} ek se zyada baar aaye, khaali dabbe wale {len(none)} students aaye hi nahi.")
f.snap("Ped 2 aur Ped 3 ke liye phir se nikaala. Har ped ka data thoda alag, isliye ped bhi alag banenge.")
i = max(range(10), key=lambda i: sum(s.count(i) == 0 for s in samples) if any(s.count(i) for s in samples) else -1)
out = [t for t in range(3) if samples[t].count(i) == 0]
for j in range(10):
    if j != i:
        f.set([k for k in f.stage if k == f"s{j}" or k.startswith((f"q0_{j}", f"q1_{j}", f"q2_{j}", f"c0_{j}_", f"c1_{j}_", f"c2_{j}_"))], alpha=0.2)
for t in out:
    f.set(f"q{t}_{i}", edge="accent", thick=3, text="?", ink="accent")
f.text("o", 160, 209, f"OOB: student {i + 1} ki jaanch {' aur '.join(NAMES[t] for t in out)} se", ink="accent", size=13)
f.snap(f"Student {i + 1} ko {' aur '.join(NAMES[t] for t in out)} ne dekha hi nahi. Toh uski jaanch inhi se karo. Muft ka test data!")

# Five trees, ten questions: each is right 7 times.
f = Film("vote-bachaye", "Alag galtiyan vote mein dab jaati hain", "Vote se fayda kitna: hisaab", 1, h=216)
N, K = 5, 10


def vote(wrong):
    return [sum(i in w for w in wrong) < 3 for i in range(K)]


r = random.Random(0)
while True:
    alag = [sorted(r.sample(range(K), 3)) for _ in range(N)]
    if sum(vote(alag)) == 9:
        break
X = lambda i: 62 + 24 * i
Y = lambda t: 32 + 27 * t
f.text("h", X(4.5), 10, "10 sawaal", ink="soft", size=12)


def cells(wrong):
    for t in range(N):
        for i in range(K):
            bad = i in wrong[t]
            f.set(f"c{t}_{i}", fill="miss" if bad else "goodSoft", text="×" if bad else "", ink="white")


for t in range(N):
    f.text(f"t{t}", 4, Y(t), f"Ped {t + 1}", size=12, align="left")
    for i in range(K):
        f.box(f"c{t}_{i}", X(i) - 10.5, Y(t) - 11, 21, 22, fill="goodSoft", size=14)
    f.text(f"p{t}", 316, Y(t), "7/10", size=12, align="right")
cells(alag)
f.snap("5 ped, 10 sawaal (banaya hua example). Laal × matlab galat. Har ped 10 mein 7 sahi, par galtiyan alag jagah hain.")


def result(wrong):
    got = vote(wrong)
    for i in range(K):
        v = {"fill": "good" if got[i] else "miss", "text": "" if got[i] else "×"}
        if f"v{i}" in f.stage:
            f.set(f"v{i}", **v)
        else:
            f.box(f"v{i}", X(i) - 10.5, 172, 21, 26, ink="white", size=15, **v)
    if "vn" not in f.stage:
        f.text("vn", 4, 185, "Vote", size=14, align="left")
        f.text("vp", 316, 185, "", size=13, align="right")
    f.set("vp", text=f"{sum(got)}/10", ink="good" if sum(got) > 7 else "miss")


result(alag)
f.snap("Ab har sawaal par 5 pedon ka vote. Ek-do galat ho toh baaki unko dabaa dete hain: vote 10 mein 9 sahi!")
bad = vote(alag).index(False)
for t in range(N):
    for i in range(K):
        f.set(f"c{t}_{i}", alpha=1 if i == bad else 0.25)
for i in range(K):
    f.set(f"v{i}", alpha=1 if i == bad else 0.25)
f.snap(f"Vote wahin haara jahan 5 mein se {sum(bad in w for w in alag)} ped ek saath galat the.")
same = [[2, 5, 8]] * N
for t in range(N):
    for i in range(K):
        f.set(f"c{t}_{i}", alpha=1)
for i in range(K):
    f.set(f"v{i}", alpha=1)
cells(same)
result(same)
f.snap("Ab sab ped ek jaise, galtiyan bhi ek hi jagah. Vote phir 7/10, koi fayda nahi. Isliye forest pedon ko alag banata hai.")
