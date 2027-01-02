from kit import Axes, Film, num

# loss = (3w - 9)^2 from w = 2, lr 0.01, as in the example.
loss = lambda w: (3 * w - 9) ** 2
grad = lambda w: 2 * (3 * w - 9) * 3
f = Film("loop", "Training loop ka ek chakkar", "Neev: tensor, autograd, training loop", 4, h=206)
ax = Axes(f, 1.6, 3.8, 0, 14, "w", "", left=150, right=312, top=34, bottom=180)
ax.tick("x2", x=2)
ax.tick("x3", x=3)
f.curve("c", ax.path(loss, x0=1.76), color="edge")
STEPS = ["zero_grad()", "model(X), loss", "backward()", "step()"]
for i, s in enumerate(STEPS):
    f.box(f"s{i}", 6, 30 + 40 * i, 118, 28, s, fill="page", ink="soft", size=13)
    if i:
        f.arrow(f"a{i}", 65, 19 + 40 * i, 65, 28 + 40 * i, color="edge")
w = 2.0
f.line("t", *ax.at(w, loss(w)), *ax.at(w, loss(w)), color="miss", thick=4, alpha=0)
f.dot("b", *ax.at(w, loss(w)), 8, fill="brand")
f.text("v", 312, 12, "w = 2", size=14, align="right")


def on(i):
    for k in range(4):
        f.set(f"s{k}", fill="brand" if k == i else "page", ink="white" if k == i else "soft")


on(0)
f.snap("Gend batati hai weight abhi kahan hai. Kadam 1: purane gradient saaf karo, warna naye unme jud jaayenge.")
on(1)
f.line("d", *ax.at(w, loss(w)), ax.px(w), ax.bottom, color="miss", thick=2, dashed=True)
f.top("b")
f.set("v", text=f"loss = {num(loss(w))}", ink="miss")
f.snap("Kadam 2: andaza lagao aur loss nikaalo. Gend jitni upar, galti utni badi. Abhi loss 9 hai.")
on(2)
f.drop("d")
run = 0.28
f.set("t", x=ax.px(w - run), y=ax.py(loss(w) - run * grad(w)), w=ax.px(w + run), h=ax.py(loss(w) + run * grad(w)), alpha=1)
f.set("v", text=f"gradient = {num(grad(w))}")
f.snap("Kadam 3: `backward()` ne dhalaan batayi, -18. Minus matlab w badhane se loss ghatega. Weight abhi hila nahi.")


def go(n):
    global w
    for _ in range(n):
        w -= 0.01 * grad(w)
    f.set("b", x=ax.px(w), y=ax.py(loss(w)))
    f.set("v", text=f"w = {num(w)}   loss = {num(loss(w), 2 if loss(w) > 0.01 else 3)}", ink="good")


on(3)
f.set("t", alpha=0)
go(1)
f.snap("Kadam 4: `step()` ne weight hilaya. 2 - 0.01 x (-18) = 2.18. Loss 9 se 6.05 ho gaya.")
for k in range(4):
    f.set(f"s{k}", fill="brandSoft", ink="brand")
f.curve("back", [(124, 164), (134, 160), (136, 150), (136, 60), (136, 44)], color="brand", thick=2.5)
f.arrow("back2", 136, 44, 126, 44, color="brand", thick=2.5)
go(4)
f.snap(f"Yahi chaar kadam baar-baar. 5 chakkar baad w = {num(w)}, loss = {num(loss(w))}.")
go(15)
f.snap(f"20 chakkar baad gend lagbhag tale mein hai: w = {num(w)}, aur sabse achha w = 3 hai. Bade model bhi aise hi seekhte hain.")

# Who sees whom in each network.
f = Film("kahani", "Linear se Transformer tak: kaun kisko dekhta hai", "Kaunsa network, kyun", 2, h=214)
N = 6
px = lambda i: 30 + 52 * i
LOW, TOP = 172, 84
for i in range(N):
    for j in range(N):
        f.line(f"l{i}{j}", px(i), LOW - 10, px(j), TOP + 10, color="soft", thick=1.2)
for i in range(N - 1):
    f.arrow(f"h{i}", px(i) + 12, TOP, px(i + 1) - 12, TOP, color="accent", thick=3, alpha=0)
f.arrow("diary", px(0) - 10, 56, px(N - 1) + 12, 56, color="good", thick=5, alpha=0)
for i in range(N):
    f.dot(f"i{i}", px(i), LOW, 10, fill="brand", text=i + 1, size=12)
    f.dot(f"o{i}", px(i), TOP, 10, fill="accent")
f.text("n", 160, 12, "", size=16)
f.text("w", 160, 32, "", size=12, ink="soft")
f.text("in", 160, 200, "input: pixel ya shabd", size=12, ink="soft")


def show(name, note, see, say, chain=False, diary=False):
    f.set("n", text=name)
    f.set("w", text=note)
    for i in range(N):
        for j in range(N):
            f.set(f"l{i}{j}", alpha=0, thick=1.2, edge="soft")
            if (i, j) in see:
                f.set(f"l{i}{j}", alpha=1, **see[i, j])
    f.set([f"h{i}" for i in range(N - 1)], alpha=int(chain))
    f.set("diary", alpha=int(diary))
    f.snap(say)


grid = [(i, j) for i in range(N) for j in range(N)]
show("Linear (MLP)", "har lakeer ka apna weight", {p: {} for p in grid}, "Linear layer mein sab sabse jude hain. Weights bahut, aur pados ka koi matlab nahi. Photo par yahi dikkat thi.")
kind = {-1: "brand", 0: "violet", 1: "good"}
show("CNN", "wahi 3 weights har jagah", {(i, j): dict(edge=kind[i - j], thick=3.5) for i, j in grid if abs(i - j) < 2}, "CNN: har neuron sirf apne pados ko dekhta hai. Ek rang matlab ek hi weight, jo har jagah kaam aata hai.")
one = {(i, i): dict(edge="brand", thick=3) for i in range(N)}
show("RNN", "ek ke baad ek, yaad aage jaati hai", one, "RNN: order ke liye yaad aage badhti hai. Par lambi line mein shuru ki baat fade hone lagti hai.", chain=True)
show("LSTM", "upar alag diary (cell state)", one, "LSTM: upar ek diary jud gayi, jisme gates sambhaal kar likhte-mitaate hain. Baat zyada door tak tikti hai.", chain=True, diary=True)
show("RNN + attention", "aakhri shabd seedha sabko dekhta hai", {**one, **{(i, N - 1): dict(edge="violet", thick=3) for i in range(N)}}, "Attention: ab seedha kisi bhi shabd ki yaad dekh lo. Par yaad ki chain abhi bhi ek-ek step chalti hai, isliye dheema.", chain=True)
show("Transformer", "violet: dhyaan, har input par naya", {p: dict(edge="violet", thick=1.8) for p in grid}, "Transformer ne chain hata di. Sab ek saath sabko dekhte hain. Linear jaisa dikhta hai, par yeh lakeerein har line ke liye nayi banti hain.")
