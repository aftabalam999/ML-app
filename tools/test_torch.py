"""Checks runner/torch.py: gradients against ones measured by nudging each number, and results against real PyTorch's.
Usage: python3 tools/test_torch.py   (needs only NumPy)"""
import math
import os
import sys
import tempfile

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "../app/src/main/assets/runner"))
import numpy as np
import torch
import torch.nn as nn
import torch.nn.functional as F
from torch.utils.data import DataLoader, Dataset, TensorDataset

assert "mini" in torch.__version__, "this must test the app's own torch"
done = 0


def same(got, want, name, tol=1e-4):
    global done
    got = got.detach().data if isinstance(got, torch.Tensor) else got
    assert np.allclose(got, want, atol=tol), f"{name}: got {got}, want {want}"
    done += 1


def slope(f, *tensors):
    """The gradient of f(...).sum() by nudging, against the one from backward()."""
    global done
    ts = [torch.tensor(np.array(t, dtype=np.float64), requires_grad=True) for t in tensors]
    mix = None

    def total():
        nonlocal mix
        y = f(*ts)
        if mix is None:
            mix = np.random.default_rng(1).normal(size=y.data.shape)
        return (y * torch.Tensor(mix)).sum()
    total().backward()
    for t in ts:
        near = np.zeros_like(t.data)
        for i in np.ndindex(*t.data.shape):
            old = t.data[i]
            t.data[i] = old + 1e-5; up = total().item()
            t.data[i] = old - 1e-5; down = total().item()
            t.data[i] = old
            near[i] = (up - down) / 2e-5
        assert np.allclose(t.grad.data, near, atol=1e-5), f"{f}: {t.grad.data} is not {near}"
    done += 1


def fails(f, kind, words):
    global done
    try:
        f()
    except kind as e:
        assert words in str(e), str(e)
        done += 1
        return
    raise AssertionError(f"no {kind.__name__} with '{words}'")


r = np.random.default_rng(0)
A, B, V, W = r.normal(size=(3, 4)), r.normal(size=(4, 2)), r.normal(size=4), np.abs(r.normal(size=(3, 4))) + 0.5
for f, *a in [
    (lambda a, b: a + b, A, V), (lambda a, b: a - b, A, V), (lambda a, b: a * b, A, V), (lambda a, b: a / b, A, W),
    (lambda a, b: a / b, V, W), (lambda a: 2 - a, A), (lambda a: 1 / a, W), (lambda a: a ** 3, A), (lambda a: a.sqrt(), W),
    (lambda a, b: a @ b, A, B), (lambda a, b: a @ b, A, V), (lambda a, b: a @ b, V, B), (lambda a, b: a @ b, V, V),
    (lambda a, b: a @ b, r.normal(size=(2, 3, 4)), B), (lambda a, b: a @ b, r.normal(size=(2, 3, 4)), r.normal(size=(2, 4, 2))),
    (lambda a: a.exp(), A), (lambda a: a.log(), W), (lambda a: a.relu(), A), (lambda a: a.sigmoid(), A), (lambda a: a.tanh(), A),
    (lambda a: a.abs(), A), (lambda a: a.clamp(-0.5, 0.5), A), (lambda a: F.gelu(a), A),
    (lambda a: a.sum(1), A), (lambda a: a.mean(0, True), A), (lambda a: a.std(1), A), (lambda a: a.var(), A),
    (lambda a: a.max(1)[0], A), (lambda a: a.max(), A), (lambda a: a.min(0, True).values, A),
    (lambda a: a.view(2, 6), A), (lambda a: a.T, A), (lambda a: a.unsqueeze(1).expand(-1, 2, -1), A), (lambda a: a[1:, ::2], A),
    (lambda a: a[torch.tensor([0, 0, 2])], A), (lambda a, b: torch.cat([a, b], 1), A, W), (lambda a, b: torch.stack([a, b], 1), A, W),
    (lambda a, b: torch.where(torch.tensor([True, False, True, False]), a, b), A, W), (lambda a: torch.tril(a), A),
    (lambda a: a.sin() + a.cos(), A), (lambda a: a.cumsum(1), A), (lambda a: 2 ** a, A), (lambda a, b: torch.max(a, b), A, W), (lambda a: F.leaky_relu(a), A),
    (lambda a: F.binary_cross_entropy(a.sigmoid(), torch.Tensor((W > 1).astype(float))), A), (lambda a: a.sum(axis=0), A),
    (lambda a: a.masked_fill(torch.tensor([True, False, True, False]), 9.0), A),
    (lambda a: torch.softmax(a, 0), A), (lambda a: F.log_softmax(a, 1), A),
    (lambda a: F.cross_entropy(a, torch.tensor([1, 0, 3])), A), (lambda a: F.mse_loss(a, torch.Tensor(W)), A),
    (lambda a: F.binary_cross_entropy_with_logits(a, torch.Tensor((W > 1).astype(float))), A),
    (lambda x, w, b: F.conv2d(x, w, b, stride=2, padding=1), r.normal(size=(2, 2, 5, 5)), r.normal(size=(3, 2, 3, 3)), r.normal(size=3)),
    (lambda x, w: F.conv2d(x, w), r.normal(size=(1, 1, 5, 4)), r.normal(size=(2, 1, 3, 2))),
    (lambda x: F.max_pool2d(x, 2), r.normal(size=(1, 2, 5, 4))), (lambda x: F.avg_pool2d(x, 2), r.normal(size=(1, 2, 4, 4))),
]:
    slope(f, *a)


def layer(make, *shape):
    """Every weight of a layer, checked by nudging."""
    m = make()
    for p in m.parameters():
        p.data = p.data.astype(np.float64)
    out = lambda x: (lambda y: y[0] if isinstance(y, tuple) else y)(m(x))
    names = [n for n, _ in m.named_parameters()]

    def f(x, *ws):
        for n, w in zip(names, ws):
            *path, last = n.split(".")
            box = m
            for k in path:
                box = getattr(box, k)
            box._parameters[last] = w
        return out(x)
    slope(f, r.normal(size=shape), *[p.data.copy() for p in m.parameters()])


layer(lambda: nn.Linear(3, 2), 4, 3)
layer(lambda: nn.BatchNorm1d(3), 4, 3)
layer(lambda: nn.BatchNorm2d(2), 2, 2, 3, 3)
layer(lambda: nn.LayerNorm(3), 4, 3)
layer(lambda: nn.RNN(3, 2, batch_first=True), 2, 3, 3)
layer(lambda: nn.LSTM(3, 2, batch_first=True), 2, 3, 3)
layer(lambda: nn.GRU(3, 2, batch_first=True), 2, 3, 3)
layer(lambda: nn.LSTM(3, 2, num_layers=2, batch_first=True, bidirectional=True), 2, 3, 3)
layer(lambda: nn.GRU(3, 2, bidirectional=True), 3, 2, 3)
layer(lambda: nn.TransformerEncoderLayer(4, 2, 5, 0.0, batch_first=True), 2, 3, 4)

# Numbers printed by real PyTorch (2.14), from the handbook the PyTorch lessons follow.
x, w, b = (torch.tensor(v, requires_grad=True) for v in (2.0, 3.0, 1.0))
loss = (w * x + b) ** 2
loss.backward()
same([loss.item(), x.grad.item(), w.grad.item(), b.grad.item()], [49, 42, 28, 14], "autograd")
photo = torch.tensor([[[[1., 1, 1, 0, 0], [1, 1, 0, 0, 0], [1, 0, 0, 0, 0], [0] * 5, [0] * 5]]])
same(F.conv2d(photo, torch.tensor([[[[1., 0, -1]] * 3]])).squeeze(), [[2, 2, 1], [2, 1, 0], [1, 0, 0]], "conv2d")
same(nn.BCEWithLogitsLoss()(torch.tensor([0.8, -0.5]), torch.tensor([1.0, 0.0])), 0.4226, "bce")
p, t = torch.tensor([2.0, 3.0]), torch.tensor([2.5, 2.5])
same([nn.MSELoss()(p, t).item(), nn.L1Loss()(p, t).item()], [0.25, 0.5], "mse and l1")
pool = torch.tensor([[[[1., 3], [2, 0]]]])
same([nn.MaxPool2d(2)(pool).item(), nn.AvgPool2d(2)(pool).item()], [3, 1.5], "pools")
E2 = torch.eye(2)
same(torch.softmax(E2 @ E2.T / 2 ** 0.5, -1) @ torch.tensor([[10., 0], [0, 20]]), [[6.7, 6.6], [3.3, 13.4]], "attention", 0.05)
net = nn.Sequential(nn.Linear(784, 128), nn.ReLU(), nn.Linear(128, 10))
assert sum(p.numel() for p in net.parameters()) == 101770 and net(torch.randn(4, 784)).shape == (4, 10)
z = torch.randn(4, 5, 10)
for m, n in ((nn.RNN, 1), (nn.LSTM, 2), (nn.GRU, 1)):
    out, h = m(10, 20, batch_first=True)(z)
    assert out.shape == (4, 5, 20) and (h if n == 1 else h[1]).shape == (1, 4, 20)
    same(out[:, -1], (h if n == 1 else h[0])[0].data, "the last output is the last memory")
assert sum(p.numel() for p in nn.LSTM(10, 20).parameters()) == 2560 and sum(p.numel() for p in nn.GRU(10, 20).parameters()) == 1920
assert nn.Conv2d(3, 16, 3, padding=1)(torch.randn(1, 3, 32, 32)).shape == (1, 16, 32, 32)
text = repr(torch.tensor([1, 2, 3])), repr(torch.zeros(2, 3)), repr(torch.tensor([0.5, 2])), repr(torch.tensor(5)), repr(z.shape), repr(torch.tensor(2.0, requires_grad=True))
assert text == ("tensor([1, 2, 3])", "tensor([[0., 0., 0.],\n        [0., 0., 0.]])", "tensor([0.5000, 2.0000])", "tensor(5)", "torch.Size([4, 5, 10])", "tensor(2., requires_grad=True)"), text
assert torch.tensor([1, 2]).dtype is torch.int64 and torch.tensor([1.0]).dtype is torch.float32 and (torch.tensor([1, 2]) * 0.5).dtype is torch.float32
assert (torch.tensor([1, 2]) / 2).dtype is torch.float32 and nn.Linear(2, 2)(torch.randn(1, 2)).dtype is torch.float32
for whole in (torch.tensor([1, 2]).sum(), torch.randn(3).argmax(), torch.randn(3, 2).max(1).indices, torch.randint(0, 5, (3,)), torch.randperm(3), torch.arange(3)):
    assert whole.dtype is torch.int64
same(torch.tensor([1.0, 2, 3, 4]).std(), 1.2910, "std divides by n - 1")

# Training really learns, with each optimizer.
for make in (lambda p: torch.optim.SGD(p, lr=0.1), lambda p: torch.optim.SGD(p, lr=0.05, momentum=0.9), lambda p: torch.optim.Adam(p, lr=0.1),
             lambda p: torch.optim.AdamW(p, lr=0.1, weight_decay=1e-4), lambda p: torch.optim.RMSprop(p, lr=0.02), lambda p: torch.optim.Adagrad(p, lr=0.5)):
    torch.manual_seed(0)
    X = torch.randn(200, 1); Y = 3 * X + 2
    m = nn.Linear(1, 1); o = make(m.parameters())
    for _ in range(300):
        o.zero_grad(); nn.MSELoss()(m(X), Y).backward(); o.step()
    same([m.weight.item(), m.bias.item()], [3, 2], type(o).__name__, 0.05)
first = nn.Parameter(torch.tensor([1.0])); o = torch.optim.Adam([first], lr=0.1); (first * 5).sum().backward(); o.step()
same(first, [0.9], "Adam's first step is lr, whatever the size of the gradient")

# Habits the lessons teach.
q = torch.tensor(1.0, requires_grad=True); (q * 2).backward(); (q * 2).backward(); same(q.grad, 4, "gradients pile up")
with torch.no_grad(): assert not (q * 2).requires_grad
assert not (q * 2).detach().requires_grad and (q * 2).requires_grad
d = nn.Dropout(0.5); d.eval(); same(d(p), p.data, "eval() turns dropout off"); d.train()
torch.manual_seed(3); a = torch.randn(3); torch.manual_seed(3); same(a, torch.randn(3).data, "seed")
bn = nn.BatchNorm1d(2); bn(torch.randn(50, 2) * 3 + 5); assert bn.running_mean.data.min() > 0.3
path = os.path.join(tempfile.mkdtemp(), "m.pth"); torch.save(net.state_dict(), path); other = nn.Sequential(nn.Linear(784, 128), nn.ReLU(), nn.Linear(128, 10))
other.load_state_dict(torch.load(path)); one = torch.randn(1, 784); same(net(one), other(one).data, "save and load")


class Rows(Dataset):
    def __len__(self): return 10
    def __getitem__(self, i): return torch.tensor([float(i)]), i


sizes = [len(y) for _, y in DataLoader(Rows(), batch_size=4, shuffle=True)]; assert sizes == [4, 4, 2]
assert sorted(i for _, y in DataLoader(TensorDataset(z[:, 0], torch.arange(4)), batch_size=3, shuffle=True) for i in y.tolist()) == [0, 1, 2, 3]
f = nn.Linear(2, 2)
for p in f.parameters(): p.requires_grad = False
head = nn.Linear(2, 1); torch.nn.MSELoss()(head(f(torch.randn(3, 2))), torch.zeros(3, 1)).backward(); assert f.weight.grad is None and head.weight.grad is not None

w = torch.tensor([1.0, 2.0], requires_grad=True); (w ** 2).sum().backward()
with torch.no_grad(): w -= 0.1 * w.grad
assert w.requires_grad and w.grad is not None; w.grad.zero_(); same(w, [0.8, 1.6], "a step written by hand")
fails(lambda: w.add_(1), RuntimeError, "in-place")
one = torch.zeros(2); two = one; one += 1; same(two, [1, 1], "+= changes the same numbers")
same(torch.arange(6).view(2, 3)[:, 0].view(-1, 1), [[0], [3]], "view of a column"); assert torch.Tensor([1, 2]).dtype is torch.float32
live = net.state_dict(); first = next(net.parameters()); first.data += 1; same(live["0.weight"], first.data, "state_dict is live")
opt = torch.optim.Adam([{"params": f.parameters()}, {"params": head.parameters(), "lr": 0.5}], lr=0.1); opt.zero_grad(); assert opt.param_groups[1]["lr"] == 0.5
torch.save({"model": net.state_dict(), "epoch": 3, "opt": opt.state_dict()}, path); back = torch.load(path); assert back["epoch"] == 3; other.load_state_dict(back["model"])
(head(torch.ones(1, 2)) ** 2).sum().backward(); opt.step(); state = opt.state_dict(); opt.load_state_dict(state); (head(torch.ones(1, 2)) ** 2).sum().backward(); opt.step()
sch = torch.optim.lr_scheduler.StepLR(opt, 2, 0.1); sch.step(); sch.step(); assert abs(sch.get_last_lr()[1] - 0.05) < 1e-9
out, (h, c) = nn.LSTM(3, 5, num_layers=2, bidirectional=True, batch_first=True)(torch.randn(4, 6, 3)); assert out.shape == (4, 6, 10) and h.shape == (4, 4, 5)
same(out[:, -1, :5], h[2].data, "last layer, forwards"); same(out[:, 0, 5:], h[3].data, "last layer, backwards")
assert repr(torch.relu(torch.tensor([-1., 2.]))) == "tensor([0., 2.])" and (~torch.tensor([True, False]) | torch.tensor([True, False])).all()
assert [len(s) for s in torch.utils.data.random_split(Rows(), [0.7, 0.3])] == [7, 3]
fails(lambda: nn.Conv3d(1, 1, 1), AttributeError, "asli PyTorch"); assert not hasattr(torch, "__path__")
fails(lambda: torch.randn(2, 3) @ torch.randn(2, 3), RuntimeError, "mat1 and mat2 shapes cannot be multiplied (2x3 and 2x3)")
fails(lambda: torch.randn(2, 3) + torch.randn(2, 4), RuntimeError, "must match the size of tensor b (4) at non-singleton dimension 1")
fails(lambda: torch.randn(2, 3).view(4, 2), RuntimeError, "is invalid for input of size 6")
fails(lambda: torch.randn(2, 3).T.view(6), RuntimeError, "view size is not compatible")
fails(lambda: torch.device("cuda"), RuntimeError, "cpu")
fails(lambda: q.numpy(), RuntimeError, "Can't call numpy()")
fails(lambda: torch.randn(3, requires_grad=True).backward(), RuntimeError, "only for scalar outputs")
fails(lambda: nn.CrossEntropyLoss()(torch.randn(2, 3), torch.tensor([0, 3])), IndexError, "out of bounds")
fails(lambda: (lambda y: (y.backward(), y.backward()))(q * q), RuntimeError, "second time")
print(f"torch: all {done} checks pass")
