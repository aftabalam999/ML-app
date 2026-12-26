"""A small PyTorch for learning, written with NumPy: the real one has no build that runs on the phone.

Names, shapes and results follow PyTorch, so the same code runs there. It covers what the lessons use, on the CPU only.
"""
import builtins
import copy
import math
import pickle
import sys
import types
import warnings

import numpy as np

__version__ = "mini (ML Lab)"
_rng = np.random.default_rng()
_grad_on = True


class dtype:
    def __init__(self, name, np_type):
        self.name, self.np = name, np_type

    def __repr__(self):
        return "torch." + self.name


float32, float64 = dtype("float32", np.float32), dtype("float64", np.float64)
int64, int32 = dtype("int64", np.int64), dtype("int32", np.int32)
bool = dtype("bool", np.bool_)
float, long, double, int = float32, int64, float64, int32
_TYPES = {np.dtype(t.np): t for t in (float32, float64, int64, int32, bool)}


class Size(tuple):
    def __repr__(self):
        return f"torch.Size({list(self)})"

    def numel(self):
        return math.prod(self)


class device:
    def __init__(self, name="cpu"):
        name = str(name)
        if name.split(":")[0] != "cpu":
            raise RuntimeError("Is phone ke mini torch mein sirf 'cpu' hai. Asli PyTorch mein 'cuda' (GPU) bhi hota hai.")
        self.type = "cpu"

    def __repr__(self):
        return "device(type='cpu')"

    def __str__(self):
        return "cpu"

    def __eq__(self, other):
        return str(self) == str(other)

    def __hash__(self):
        return hash("cpu")


def manual_seed(seed):
    global _rng
    _rng = np.random.default_rng(seed)


class _Mode:
    def __init__(self, on):
        self.on = on

    def __enter__(self):
        global _grad_on
        self.before, _grad_on = _grad_on, self.on

    def __exit__(self, *_):
        global _grad_on
        _grad_on = self.before

    def __call__(self, f):
        def inner(*a, **k):
            with _Mode(self.on):
                return f(*a, **k)
        return inner


def no_grad():
    return _Mode(False)


def enable_grad():
    return _Mode(True)


inference_mode = no_grad


def _whole(d):
    """PyTorch counts in int64; NumPy on a phone would use int32."""
    return np.asarray(d, dtype=np.int64)


def _array(x):
    return x.data if isinstance(x, Tensor) else np.asarray(x)


def _fit(g, shape):
    """Undo broadcasting: the gradient has the shape of the number it belongs to."""
    while g.ndim > len(shape):
        g = g.sum(0)
    for i, n in enumerate(shape):
        if n == 1 and g.shape[i] != 1:
            g = g.sum(i, keepdims=True)
    return g


def _dims(a):
    return tuple(a[0]) if len(a) == 1 and isinstance(a[0], (tuple, list)) else a


class Tensor:
    __array_priority__ = 100

    def __init__(self, data, requires_grad=False, _parents=(), _back=None, _name=""):
        # torch.Tensor([1, 2]) is always float32, unlike torch.tensor([1, 2])
        self.data = data if isinstance(data, np.ndarray) else np.asarray(data) if isinstance(data, np.generic) else np.asarray(data, np.float32)
        self.requires_grad, self.grad = requires_grad, None
        self._parents, self._back, self._name = _parents, _back, _name

    # what it is
    shape = property(lambda s: Size(s.data.shape))
    ndim = property(lambda s: s.data.ndim)
    dtype = property(lambda s: _TYPES[s.data.dtype])
    device = property(lambda s: device("cpu"))
    is_leaf = property(lambda s: s._back is None)
    T = property(lambda s: s.permute(*reversed(range(s.ndim))))

    @property
    def grad_fn(self):
        return f"<{self._name}Backward0>" if self._back else None

    def size(self, dim=None):
        return self.shape if dim is None else self.data.shape[dim]

    def dim(self):
        return self.data.ndim

    def numel(self):
        return self.data.size

    def item(self):
        if self.data.size != 1:
            raise RuntimeError(f"a Tensor with {self.data.size} elements cannot be converted to Scalar")
        return self.data.item()

    def tolist(self):
        return self.data.tolist()

    def numpy(self):
        if self.requires_grad:
            raise RuntimeError("Can't call numpy() on Tensor that requires grad. Use tensor.detach().numpy() instead.")
        return self.data

    def __len__(self):
        if not self.data.ndim:
            raise TypeError("len() of a 0-d tensor")
        return len(self.data)

    def __iter__(self):
        return (self[i] for i in range(len(self)))

    def __bool__(self):
        if self.data.size != 1:
            raise RuntimeError("Boolean value of Tensor with more than one value is ambiguous")
        return builtins.bool(self.data.item())

    def __float__(self):
        return builtins.float(self.item())

    def __int__(self):
        return builtins.int(self.item())

    __index__ = __int__

    def __format__(self, spec):
        return format(self.item() if self.data.ndim == 0 else str(self), spec)

    def __array__(self, dtype=None, copy=None):
        return self.data if dtype is None else self.data.astype(dtype)

    def __repr__(self):
        d = self.data
        if d.dtype.kind == "f":
            whole = d.size and np.all(np.isfinite(d)) and np.all(d == np.round(d))
            f = (lambda v: f"{v:.0f}.") if whole else (lambda v: f"{v:.4f}")
            text = np.array2string(d, separator=", ", formatter={"float_kind": f}, prefix="tensor(") if d.ndim else f(d.item())
        else:
            text = np.array2string(d, separator=", ", prefix="tensor(") if d.ndim else str(d.item())
        tail = f", grad_fn={self.grad_fn}" if self._back else ", requires_grad=True" if self.requires_grad else ""
        return f"tensor({text}{tail})"

    # autograd
    def backward(self, gradient=None, retain_graph=False):
        if not self.requires_grad:
            raise RuntimeError("element 0 of tensors does not require grad and does not have a grad_fn")
        if gradient is None:
            if self.data.size != 1:
                raise RuntimeError("grad can be implicitly created only for scalar outputs")
            gradient = np.ones_like(self.data)
        order, seen, stack_ = [], set(), [(self, False)]
        while stack_:
            t, done = stack_.pop()
            if done:
                order.append(t)
            elif id(t) not in seen:
                seen.add(id(t))
                stack_.append((t, True))
                stack_ += [(p, False) for p in t._parents if p.requires_grad]
        grads = {id(self): _array(gradient)}
        for t in reversed(order):
            g = grads.pop(id(t), None)
            if g is None:
                continue
            if t._back is None:
                g = np.array(g, dtype=t.data.dtype)
                t.grad = Tensor(g if t.grad is None else t.grad.data + g)
                continue
            if t._back == "used":
                raise RuntimeError("Trying to backward through the graph a second time")
            for p, gp in zip(t._parents, t._back(g)):
                if p.requires_grad and gp is not None:
                    grads[id(p)] = grads[id(p)] + gp if id(p) in grads else gp
        for t in () if retain_graph else order:
            if t._back is not None:
                t._back, t._parents = "used", ()

    def detach(self):
        return Tensor(self.data)

    def requires_grad_(self, on=True):
        self.requires_grad = on
        return self

    def zero_(self):
        self.data[...] = 0
        return self

    def clone(self):
        return _op(self.data.copy(), (self,), lambda g: (g,), "Clone")

    # type and place
    def to(self, *where, **_):
        out = self
        for w in where:
            if isinstance(w, dtype_):
                out = out._cast(w)
            else:
                device(w)
        return out

    def _cast(self, t):
        if self.data.dtype == t.np:
            return self
        d = self.data.astype(t.np)
        return _op(d, (self,), lambda g: (g.astype(self.data.dtype),), "ToCopy") if d.dtype.kind == "f" else Tensor(d)

    def float(self):
        return self._cast(float32)

    def double(self):
        return self._cast(float64)

    def long(self):
        return self._cast(int64)

    def int(self):
        return self._cast(int32)

    def bool(self):
        return self._cast(bool)

    def cpu(self):
        return self

    def cuda(self):
        device("cuda")

    # arithmetic
    def __add__(self, o):
        return _two(self, o, np.add, lambda g, a, b: (g, g), "Add")

    def __sub__(self, o):
        return _two(self, o, np.subtract, lambda g, a, b: (g, -g), "Sub")

    def __mul__(self, o):
        return _two(self, o, np.multiply, lambda g, a, b: (g * b, g * a), "Mul")

    def __truediv__(self, o):
        return _two(self, o, np.true_divide, lambda g, a, b: (g / b, -g * a / (b * b)), "Div")

    def __pow__(self, p):
        p = p.item() if isinstance(p, Tensor) else p
        a = self.data
        return _op(a ** p, (self,), lambda g: (g * p * a ** (p - 1),), "Pow")

    def __neg__(self):
        return self * -1

    __radd__, __rmul__ = __add__, __mul__

    def __rsub__(self, o):
        return -self + o

    def __rtruediv__(self, o):
        return _t(o, self) / self

    def _change(self, o, f):
        """x += 1 changes the same numbers in memory, as in PyTorch."""
        if _grad_on and self.requires_grad:
            if self._back is None:
                raise RuntimeError("a leaf Variable that requires grad is being used in an in-place operation.")
            return f(self, o)
        new = f(Tensor(self.data), o.detach() if isinstance(o, Tensor) else o).data
        if new.shape != self.data.shape:
            raise RuntimeError(f"output with shape {list(self.data.shape)} doesn't match the broadcast shape {list(new.shape)}")
        if new.dtype.kind == "f" and self.data.dtype.kind != "f":
            raise RuntimeError(f"result type Float can't be cast to the desired output type {'Long' if self.data.dtype == np.int64 else self.dtype}")
        self.data[...] = new
        return self

    def __iadd__(self, o):
        return self._change(o, Tensor.__add__)

    def __isub__(self, o):
        return self._change(o, Tensor.__sub__)

    def __imul__(self, o):
        return self._change(o, Tensor.__mul__)

    def __itruediv__(self, o):
        return self._change(o, Tensor.__truediv__)

    add_, sub_, mul_, div_ = __iadd__, __isub__, __imul__, __itruediv__

    def __rpow__(self, o):
        return (self * math.log(o)).exp()

    def pow(self, p):
        return self ** p

    def __invert__(self):
        return Tensor(~self.data)

    def __and__(self, o):
        return Tensor(self.data & _array(o))

    def __or__(self, o):
        return Tensor(self.data | _array(o))

    def all(self, dim=None):
        return Tensor(np.asarray(self.data.all(axis=dim)))

    def any(self, dim=None):
        return Tensor(np.asarray(self.data.any(axis=dim)))

    def isnan(self):
        return Tensor(np.asarray(np.isnan(self.data)))

    def sin(self):
        return _op(np.sin(self.data), (self,), lambda g: (g * np.cos(self.data),), "Sin")

    def cos(self):
        return _op(np.cos(self.data), (self,), lambda g: (-g * np.sin(self.data),), "Cos")

    def dot(self, o):
        return (self * o).sum()

    def cumsum(self, dim):
        return _op(self.data.cumsum(dim), (self,), lambda g: (np.flip(np.flip(g, dim).cumsum(dim), dim),), "Cumsum")

    def sort(self, dim=-1, descending=False):
        at = np.argsort(-self.data if descending else self.data, axis=dim, kind="stable")
        return _Best((Tensor(np.take_along_axis(self.data, at, dim)), Tensor(_whole(at))), "sort")

    def topk(self, k):
        return topk(self, k)

    def unique(self):
        return Tensor(np.unique(self.data))

    def type(self, t):
        return self._cast(t)

    def __floordiv__(self, o):
        return Tensor(self.data // _array(o))

    def __mod__(self, o):
        return Tensor(self.data % _array(o))

    def __matmul__(self, o):
        a, b = self.data, o.data
        if a.dtype != b.dtype:
            raise RuntimeError(f"expected m1 and m2 to have the same dtype, but got: {self.dtype} != {o.dtype}")
        if a.shape[-1] != b.shape[-2 if b.ndim > 1 else 0]:
            if a.ndim == 2 and b.ndim == 2:
                raise RuntimeError(f"mat1 and mat2 shapes cannot be multiplied ({a.shape[0]}x{a.shape[1]} and {b.shape[0]}x{b.shape[1]})")
            raise RuntimeError(f"size mismatch, got {list(a.shape)} and {list(b.shape)}")

        def back(g):
            x, y = a if a.ndim > 1 else a[None], b if b.ndim > 1 else b[:, None]
            g = g[..., None] if b.ndim == 1 else g
            g = g[..., None, :] if a.ndim == 1 else g
            return _fit(g @ np.swapaxes(y, -1, -2), x.shape).reshape(a.shape), _fit(np.swapaxes(x, -1, -2) @ g, y.shape).reshape(b.shape)
        return _op(np.asarray(a @ b), (self, o), back, "Mm")

    matmul = mm = __matmul__

    def __eq__(self, o):
        return Tensor(np.asarray(self.data == _array(o)))

    def __ne__(self, o):
        return Tensor(np.asarray(self.data != _array(o)))

    def __gt__(self, o):
        return Tensor(np.asarray(self.data > _array(o)))

    def __ge__(self, o):
        return Tensor(np.asarray(self.data >= _array(o)))

    def __lt__(self, o):
        return Tensor(np.asarray(self.data < _array(o)))

    def __le__(self, o):
        return Tensor(np.asarray(self.data <= _array(o)))

    __hash__ = object.__hash__

    # one number at a time
    def exp(self):
        y = np.exp(self.data)
        return _op(y, (self,), lambda g: (g * y,), "Exp")

    def log(self):
        return _op(np.log(self.data), (self,), lambda g: (g / self.data,), "Log")

    def sqrt(self):
        return self ** 0.5

    def abs(self):
        return _op(np.abs(self.data), (self,), lambda g: (g * np.sign(self.data),), "Abs")

    def relu(self):
        on = self.data > 0
        return _op(np.maximum(self.data, 0), (self,), lambda g: (g * on,), "Relu")

    def sigmoid(self):
        y = 1 / (1 + np.exp(-np.clip(_real(self).data, -60, 60)))
        return _op(y, (self,), lambda g: (g * y * (1 - y),), "Sigmoid")

    def tanh(self):
        y = np.tanh(self.data)
        return _op(y, (self,), lambda g: (g * (1 - y * y),), "Tanh")

    def round(self, decimals=0):
        return Tensor(np.round(self.data, decimals))

    def clamp(self, min=None, max=None):
        y = np.clip(self.data, min, max)
        return _op(y, (self,), lambda g: (g * (y == self.data),), "Clamp")

    # many numbers to fewer
    def sum(self, dim=None, keepdim=False):
        y = np.asarray(self.data.sum(axis=dim, keepdims=keepdim, dtype=np.int64 if self.data.dtype.kind in "ib" else None))
        return _op(y, (self,), lambda g: (np.broadcast_to(g if keepdim or dim is None else np.expand_dims(g, dim), self.data.shape),), "Sum")

    def mean(self, dim=None, keepdim=False):
        if self.data.dtype.kind != "f":
            raise RuntimeError(f"mean(): could not infer output dtype. Input dtype must be either a floating point or complex dtype. Got: {self.dtype}")
        total = self.sum(dim, keepdim)
        return total / (self.data.size / total.data.size)

    def var(self, dim=None, unbiased=True, keepdim=False):
        gap = (self - self.mean(dim, True)) ** 2 if dim is not None else (self - self.mean()) ** 2
        total = gap.sum(dim, keepdim)
        n = self.data.size / total.data.size
        return total / (n - 1 if unbiased else n)

    def std(self, dim=None, unbiased=True, keepdim=False):
        return self.var(dim, unbiased, keepdim) ** 0.5

    def _best(self, dim, keepdim, pick):
        if dim is None:
            i = np.unravel_index(pick(self.data), self.data.shape)
            return self[tuple(builtins.int(k) for k in i)]
        at = np.expand_dims(pick(self.data, axis=dim), dim)

        def back(g):
            full = np.zeros_like(self.data)
            np.put_along_axis(full, at, g if keepdim else np.expand_dims(g, dim), dim)
            return (full,)
        y = np.take_along_axis(self.data, at, dim)
        best = _op(y if keepdim else y.squeeze(dim), (self,), back, "Max")
        return _Best((best, Tensor(_whole(at if keepdim else at.squeeze(dim)))))

    def max(self, dim=None, keepdim=False):
        return self._best(dim, keepdim, np.argmax)

    def min(self, dim=None, keepdim=False):
        return self._best(dim, keepdim, np.argmin)

    def argmax(self, dim=None, keepdim=False):
        return Tensor(_whole(self.data.argmax(axis=dim, keepdims=keepdim)))

    def argmin(self, dim=None, keepdim=False):
        return Tensor(_whole(self.data.argmin(axis=dim, keepdims=keepdim)))

    def norm(self):
        return (self * self).sum() ** 0.5

    def softmax(self, dim):
        return softmax(self, dim)

    # shape
    def reshape(self, *shape):
        shape = _dims(shape)
        try:
            y = self.data.reshape(shape)
        except ValueError:
            raise RuntimeError(f"shape '{list(shape)}' is invalid for input of size {self.data.size}") from None
        return _op(y, (self,), lambda g: (g.reshape(self.data.shape),), "View")

    def view(self, *shape):
        out = self.reshape(*shape)
        if self.data.size and not np.shares_memory(out.data, self.data):
            raise RuntimeError("view size is not compatible with input tensor's size and stride (at least one dimension spans across two contiguous subspaces). Use .reshape(...) instead.")
        return out

    def contiguous(self):
        return _op(np.ascontiguousarray(self.data), (self,), lambda g: (g,), "Contiguous")

    def is_contiguous(self):
        return self.data.flags["C_CONTIGUOUS"]

    def flatten(self, start_dim=0):
        return self.reshape(*self.data.shape[:start_dim], -1)

    def unsqueeze(self, dim):
        dim = dim + self.ndim + 1 if dim < 0 else dim
        return self.reshape(*self.data.shape[:dim], 1, *self.data.shape[dim:])

    def squeeze(self, dim=None):
        s = self.data.shape
        dim = None if dim is None else dim % len(s)
        return self.reshape(tuple(n for i, n in enumerate(s) if n != 1 or (dim is not None and i != dim)))

    def permute(self, *order):
        order = _dims(order)
        return _op(self.data.transpose(order), (self,), lambda g: (g.transpose(np.argsort(order)),), "Permute")

    def transpose(self, a, b):
        order = list(range(self.ndim))
        order[a], order[b] = order[b], order[a]
        return self.permute(*order)

    def t(self):
        return self.T

    def expand(self, *shape):
        s = self.data.shape
        want = tuple(s[i - len(shape)] if n == -1 else n for i, n in enumerate(_dims(shape)))
        return _op(np.broadcast_to(self.data, want), (self,), lambda g: (_fit(g, s),), "Expand")

    def repeat(self, *times):
        return Tensor(np.tile(self.data, _dims(times)))

    def masked_fill(self, mask, value):
        m = _array(mask)
        return _op(np.where(m, np.asarray(value, self.data.dtype), self.data), (self,), lambda g: (_fit(np.where(m, 0, g), self.data.shape),), "MaskedFill")

    def __getitem__(self, i):
        i = tuple(_array(k) if isinstance(k, Tensor) else k for k in i) if isinstance(i, tuple) else _array(i) if isinstance(i, Tensor) else i

        def back(g):
            full = np.zeros_like(self.data)
            np.add.at(full, i, g)
            return (full,)
        return _op(np.asarray(self.data[i]), (self,), back, "Select")

    def __setitem__(self, i, value):
        if self.requires_grad and _grad_on:
            raise RuntimeError("a leaf Variable that requires grad is being used in an in-place operation.")
        i = tuple(_array(k) if isinstance(k, Tensor) else k for k in i) if isinstance(i, tuple) else _array(i) if isinstance(i, Tensor) else i
        self.data[i] = _array(value)


dtype_ = dtype


class _Best(tuple):
    name = "max"
    values, indices = property(lambda s: s[0]), property(lambda s: s[1])

    def __new__(cls, pair, name="max"):
        out = super().__new__(cls, pair)
        out.name = name
        return out

    def __repr__(self):
        return f"torch.return_types.{self.name}(\nvalues={self[0]},\nindices={self[1]})"


def _op(data, parents, back, name):
    on = _grad_on and builtins.any(p.requires_grad for p in parents)
    return Tensor(np.asarray(data), on, parents if on else (), back if on else None, name)


def _real(x):
    return x if x.data.dtype.kind == "f" else x.float()


def _t(x, like):
    if isinstance(x, Tensor):
        return x
    d = np.asarray(x)
    kind = like.data.dtype if like.data.dtype.kind == "f" or d.dtype.kind != "f" else np.float32
    return Tensor(d.astype(kind))


def _two(a, b, f, back, name):
    b = _t(b, a)
    x, y = a.data, b.data
    try:
        out = np.asarray(f(x, y))
    except ValueError:
        i = next((-k for k in range(1, builtins.min(x.ndim, y.ndim) + 1) if x.shape[-k] != y.shape[-k] and 1 not in (x.shape[-k], y.shape[-k])), -1)
        raise RuntimeError(f"The size of tensor a ({x.shape[i]}) must match the size of tensor b ({y.shape[i]}) at non-singleton dimension {builtins.max(x.ndim, y.ndim) + i}") from None
    if out.dtype == np.float64 and np.float64 not in (x.dtype, y.dtype):
        out = out.astype(np.float32)

    def both(g):
        ga, gb = back(g, x, y)
        return _fit(ga, x.shape), _fit(gb, y.shape)
    return _op(out, (a, b), both, name)


# making tensors
def tensor(data, dtype=None, requires_grad=False, device=None):
    if isinstance(data, (list, tuple)):
        data = _plain(data)
    d = np.array(data.data if isinstance(data, Tensor) else data)
    if d.dtype == object:
        raise ValueError("expected sequence of equal length: har line mein barabar numbers hone chahiye")
    if d.dtype.kind in "US":
        raise ValueError("too many dimensions 'str'")
    if dtype:
        d = d.astype(dtype.np)
    elif d.dtype == np.float64 and not isinstance(data, np.ndarray):
        d = d.astype(np.float32)
    elif d.dtype.kind == "i" and not isinstance(data, (np.ndarray, Tensor)):
        d = _whole(d)
    if requires_grad and d.dtype.kind != "f":
        raise RuntimeError("Only Tensors of floating point and complex dtype can require gradients")
    return Tensor(d, requires_grad)


def _plain(x):
    return [_plain(v) for v in x] if isinstance(x, (list, tuple)) else x.tolist() if isinstance(x, Tensor) else x


def from_numpy(a):
    return Tensor(a)


def _make(f):
    def make(*shape, dtype=float32, requires_grad=False, device=None):
        return Tensor(f(_dims(shape)).astype(dtype.np), requires_grad)
    return make


zeros, ones, empty = _make(np.zeros), _make(np.ones), _make(np.zeros)
randn, rand = _make(lambda s: _rng.standard_normal(s)), _make(lambda s: _rng.random(s))


def full(shape, value, dtype=None):
    return tensor(np.full(shape, value).tolist(), dtype)


def zeros_like(x):
    return Tensor(np.zeros_like(x.data))


def ones_like(x):
    return Tensor(np.ones_like(x.data))


def randn_like(x):
    return randn(*x.shape)


def randint(low, high=None, size=None):
    if size is None:
        low, high, size = 0, low, high
    return Tensor(_rng.integers(low, high, size, dtype=np.int64))


def randperm(n):
    return Tensor(_whole(_rng.permutation(n)))


def arange(*a, dtype=None):
    d = np.arange(*a)
    return Tensor(d.astype(dtype.np if dtype else np.float32 if d.dtype.kind == "f" else np.int64))


def linspace(a, b, steps):
    return Tensor(np.linspace(a, b, steps, dtype=np.float32))


def eye(n):
    return Tensor(np.eye(n, dtype=np.float32))


def tril(x):
    return _op(np.tril(x.data), (x,), lambda g: (np.tril(g),), "Tril")


def triu(x, diagonal=0):
    return _op(np.triu(x.data, diagonal), (x,), lambda g: (np.triu(g, diagonal),), "Triu")


# joining
def cat(tensors, dim=0):
    tensors = tuple(tensors)
    try:
        y = np.concatenate([t.data for t in tensors], dim)
    except ValueError:
        raise RuntimeError(f"Sizes of tensors must match except in dimension {dim}. Got {[list(t.shape) for t in tensors]}") from None
    cuts = np.cumsum([t.data.shape[dim] for t in tensors])[:-1]
    return _op(y, tensors, lambda g: np.split(g, cuts, dim), "Cat")


def stack(tensors, dim=0):
    tensors = tuple(tensors)
    if len({t.data.shape for t in tensors}) > 1:
        raise RuntimeError(f"stack expects each tensor to be equal size, but got {[list(t.shape) for t in tensors]}")
    y = np.stack([t.data for t in tensors], dim)
    return _op(y, tensors, lambda g: [np.take(g, i, dim) for i in range(len(tensors))], "Stack")


def where(test, a, b):
    m = _array(test)
    a = a if isinstance(a, Tensor) else _t(a, b)
    b = _t(b, a)
    return _op(np.where(m, a.data, b.data), (a, b), lambda g: (_fit(g * m, a.data.shape), _fit(g * ~m, b.data.shape)), "Where")


def softmax(x, dim=-1):
    x = _real(x)
    e = np.exp(x.data - x.data.max(axis=dim, keepdims=True))
    y = e / e.sum(axis=dim, keepdims=True)
    return _op(y, (x,), lambda g: (y * (g - (g * y).sum(axis=dim, keepdims=True)),), "Softmax")


def log_softmax(x, dim=-1):
    x = _real(x)
    m = x.data - x.data.max(axis=dim, keepdims=True)
    y = m - np.log(np.exp(m).sum(axis=dim, keepdims=True))
    return _op(y, (x,), lambda g: (g - np.exp(y) * g.sum(axis=dim, keepdims=True),), "LogSoftmax")


def _of(name):
    return lambda x, *a, **k: getattr(x, name)(*a, **k)


for _n in ("exp log sqrt abs relu sigmoid tanh round clamp sum mean var std max min argmax argmin norm reshape flatten "
           "squeeze unsqueeze permute transpose matmul mm masked_fill all any isnan sin cos dot cumsum sort unique pow").split():
    globals()[_n] = _of(_n)
_max, _min = max, min  # noqa: F821


def max(x, *a, **k):
    return where(x >= a[0], x, a[0]) if a and isinstance(a[0], Tensor) else _max(x, *a, **k)


def min(x, *a, **k):
    return where(x <= a[0], x, a[0]) if a and isinstance(a[0], Tensor) else _min(x, *a, **k)


def _both_names(f):
    """`axis=`, as in NumPy, means `dim=`."""
    def inner(self, *a, **k):
        if "axis" in k:
            k["dim"] = k.pop("axis")
        return f(self, *a, **k)
    return inner


for _n in ("sum", "mean", "var", "std", "max", "min", "argmax", "argmin", "all", "any"):
    setattr(Tensor, _n, _both_names(getattr(Tensor, _n)))


def allclose(a, b, atol=1e-6):
    return builtins.bool(np.allclose(a.data, b.data, atol=atol))


def equal(a, b):
    return np.array_equal(a.data, b.data)


def topk(x, k):
    at = np.argsort(-x.data, axis=-1, kind="stable")[..., :k]
    return _Best((Tensor(np.take_along_axis(x.data, at, -1)), Tensor(_whole(at))), "topk")


def multinomial(p, num_samples, replacement=False):
    w = p.data.astype(np.float64)
    one = lambda row: _rng.choice(len(row), num_samples, replace=replacement, p=row / row.sum())
    return Tensor(_whole(one(w) if w.ndim == 1 else np.stack([one(r) for r in w])))


def is_tensor(x):
    return isinstance(x, Tensor)


def _deep(x, kind, turn):
    if isinstance(x, kind):
        return turn(x)
    if isinstance(x, dict):
        return {k: _deep(v, kind, turn) for k, v in x.items()}
    return type(x)(_deep(v, kind, turn) for v in x) if type(x) in (list, tuple) else x


def save(obj, path):
    if isinstance(obj, Module):
        raise RuntimeError("Mini torch mein poora model save nahi hota. torch.save(model.state_dict(), path) likho: asli PyTorch mein bhi yahi salah di jaati hai.")
    with open(path, "wb") as f:
        pickle.dump(_deep(obj, Tensor, lambda v: v.data), f)


def load(path, weights_only=True, map_location=None):
    with open(path, "rb") as f:
        return _deep(pickle.load(f), np.ndarray, Tensor)


class cuda:
    @staticmethod
    def is_available():
        return False


# ---- torch.nn.functional
F = types.ModuleType("torch.nn.functional")
F.softmax, F.log_softmax, F.relu, F.sigmoid, F.tanh = softmax, log_softmax, relu, sigmoid, tanh  # noqa: F821


def one_hot(x, num_classes=-1):
    n = num_classes if num_classes > 0 else builtins.int(x.data.max()) + 1
    return Tensor(np.eye(n, dtype=np.int64)[x.data])


def _reduce(x, how):
    return x.mean() if how == "mean" else x.sum() if how == "sum" else x


def bce(p, y, reduction="mean"):
    if p.data.size and not (0 <= p.data.min() and p.data.max() <= 1):
        raise RuntimeError("all elements of input should be between 0 and 1")
    return _reduce(-(y * p.clamp(1e-12, 1).log() + (1 - y) * (1 - p).clamp(1e-12, 1).log()), reduction)


def cross_entropy(logits, target, reduction="mean"):
    if logits.ndim == 1 and target.ndim == 0:
        logits, target = logits.unsqueeze(0), target.reshape(1)
    if logits.ndim != 2 or target.data.ndim != 1 or len(logits) != len(target):
        raise ValueError(f"Expected input batch_size ({logits.shape[0]}) to match target batch_size ({target.numel()}).")
    if target.data.dtype.kind != "i":
        raise RuntimeError("expected scalar type Long but found Float: target mein class ke number (int) hone chahiye")
    if target.data.size and not 0 <= target.data.min() <= target.data.max() < logits.shape[1]:
        raise IndexError(f"Target {target.data.max()} is out of bounds.")
    return _reduce(-log_softmax(logits, 1)[Tensor(np.arange(len(target))), target], reduction)


def _same_size(a, b):
    if a.shape != b.shape:
        warnings.warn(f"Using a target size ({b.shape}) that is different to the input size ({a.shape}). This will likely lead to incorrect results due to broadcasting. Please ensure they have the same size.", stacklevel=5)


def mse_loss(a, b, reduction="mean"):
    _same_size(a, b)
    return _reduce((a - b) ** 2, reduction)


def l1_loss(a, b, reduction="mean"):
    _same_size(a, b)
    return _reduce((a - b).abs(), reduction)


def bce_with_logits(x, y, reduction="mean"):
    if x.shape != y.shape:
        raise ValueError(f"Target size ({y.shape}) must be the same as input size ({x.shape})")
    d, t = x.data, y.data
    loss = np.maximum(d, 0) - d * t + np.log1p(np.exp(-np.abs(d)))
    return _reduce(_op(loss.astype(d.dtype), (x,), lambda g: (g * (x.detach().sigmoid().data - t),), "BinaryCrossEntropyWithLogits"), reduction)


def cosine_similarity(a, b, dim=-1):
    return (a * b).sum(dim) / (((a * a).sum(dim) ** 0.5) * ((b * b).sum(dim) ** 0.5))


def _pair(x):
    return x if isinstance(x, tuple) else (x, x)


def _windows(x, k, s):
    return np.lib.stride_tricks.sliding_window_view(x, k, axis=(2, 3))[:, :, ::s[0], ::s[1]]


def conv2d(x, w, bias=None, stride=1, padding=0):
    if x.ndim == 3:
        return conv2d(x.unsqueeze(0), w, bias, stride, padding).squeeze(0)
    if padding == "same":
        padding = tuple((k - 1) // 2 for k in w.shape[2:])  # odd sizes, stride 1
    s, p = _pair(stride), _pair(padding)
    if x.ndim != 4:
        raise RuntimeError(f"Expected 3D (unbatched) or 4D (batched) input to conv2d, but got input of size: {list(x.shape)}. Order: (batch, channels, height, width)")
    if x.shape[1] != w.shape[1]:
        raise RuntimeError(f"Given weight of size {list(w.shape)}, expected input{list(x.shape)} to have {w.shape[1]} channels, but got {x.shape[1]} channels instead")
    big = np.pad(x.data, ((0, 0), (0, 0), (p[0], p[0]), (p[1], p[1])))
    k = w.data.shape[2:]
    if big.shape[2] < k[0] or big.shape[3] < k[1]:
        raise RuntimeError(f"Calculated padded input size per channel: ({big.shape[2]} x {big.shape[3]}). Kernel size: ({k[0]} x {k[1]}). Kernel size can't be greater than actual input size")
    win = _windows(big, k, s)
    y = np.tensordot(win, w.data, ((1, 4, 5), (1, 2, 3))).transpose(0, 3, 1, 2)

    def back(g):
        gw = np.tensordot(g, win, ((0, 2, 3), (0, 2, 3))) if w.requires_grad else None
        gx = None
        if x.requires_grad:
            full = np.zeros_like(big)
            for i in range(k[0]):
                for j in range(k[1]):
                    full[:, :, i:i + s[0] * g.shape[2]:s[0], j:j + s[1] * g.shape[3]:s[1]] += np.tensordot(g, w.data[:, :, i, j], (1, 0)).transpose(0, 3, 1, 2)
            gx = full[:, :, p[0]:full.shape[2] - p[0], p[1]:full.shape[3] - p[1]]
        return gx, gw
    out = _op(y, (x, w), back, "ConvolutionBackward")
    return out if bias is None else out + bias.reshape(1, -1, 1, 1)


def _pool(x, k, stride, best):
    k, s = _pair(k), _pair(stride or k)
    win = _windows(x.data, k, s)
    flat = win.reshape(*win.shape[:4], -1)
    at = flat.argmax(-1) if best else None
    y = np.take_along_axis(flat, at[..., None], -1)[..., 0] if best else flat.mean(-1)

    def back(g):
        full = np.zeros_like(x.data)
        for i in range(k[0]):
            for j in range(k[1]):
                part = g * (at == i * k[1] + j) if best else g / (k[0] * k[1])
                full[:, :, i:i + s[0] * g.shape[2]:s[0], j:j + s[1] * g.shape[3]:s[1]] += part
        return (full,)
    return _op(y.astype(x.data.dtype), (x,), back, "MaxPool2D" if best else "AvgPool2D")


def dropout(x, p=0.5, training=True):
    if not training or p == 0:
        return x
    keep = (_rng.random(x.data.shape) >= p) / (1 - p)
    return x * Tensor(keep.astype(x.data.dtype))


F.one_hot, F.cross_entropy, F.mse_loss, F.l1_loss, F.conv2d, F.dropout = one_hot, cross_entropy, mse_loss, l1_loss, conv2d, dropout
F.binary_cross_entropy_with_logits, F.binary_cross_entropy, F.cosine_similarity = bce_with_logits, bce, cosine_similarity
F.leaky_relu = lambda x, negative_slope=0.01: where(x > 0, x, x * negative_slope)
F.max_pool2d = lambda x, k, stride=None: _pool(x, k, stride, True)
F.avg_pool2d = lambda x, k, stride=None: _pool(x, k, stride, False)
F.gelu = lambda x: x * 0.5 * (1 + _erf(x))


def _erf(x):
    y = np.vectorize(math.erf, otypes=[np.float64])(x.data / math.sqrt(2)).astype(x.data.dtype)
    return _op(y, (x,), lambda g: (g * np.sqrt(2 / np.pi).astype(x.data.dtype) * np.exp(-x.data ** 2 / 2),), "Erf")


def scaled_dot_product_attention(q, k, v, attn_mask=None):
    scores = q @ k.transpose(-2, -1) / math.sqrt(q.shape[-1])
    if attn_mask is not None:
        scores = scores.masked_fill(~attn_mask.data, -math.inf)
    return softmax(scores, -1) @ v


F.scaled_dot_product_attention = scaled_dot_product_attention

# ---- torch.nn
nn = types.ModuleType("torch.nn")


class Parameter(Tensor):
    def __init__(self, data, requires_grad=True):
        super().__init__(data.data if isinstance(data, Tensor) else data, requires_grad)

    def __repr__(self):
        return "Parameter containing:\n" + super().__repr__()


class Module:
    def __init__(self):
        self.__dict__.update(_modules={}, _parameters={}, _buffers={}, training=True)

    def __setattr__(self, name, value):
        d = self.__dict__
        if isinstance(value, (Module, Parameter)) and "_modules" not in d:
            raise AttributeError("cannot assign module before Module.__init__() call")
        if "_modules" in d:
            for box in (d["_modules"], d["_parameters"], d["_buffers"]):
                box.pop(name, None)
            box = "_modules" if isinstance(value, Module) else "_parameters" if isinstance(value, Parameter) else None
            if box:
                d[box][name] = value
                return
        object.__setattr__(self, name, value)

    def __getattr__(self, name):
        for box in ("_modules", "_parameters", "_buffers"):
            if name in self.__dict__.get(box, ()):
                return self.__dict__[box][name]
        raise AttributeError(f"'{type(self).__name__}' object has no attribute '{name}'")

    def register_buffer(self, name, value):
        self._buffers[name] = value

    def __call__(self, *a, **k):
        return self.forward(*a, **k)

    def forward(self, *a):
        raise NotImplementedError(f'Module [{type(self).__name__}] is missing the required "forward" function')

    def children(self):
        return iter(self._modules.values())

    def named_children(self):
        return iter(self._modules.items())

    def modules(self):
        yield self
        for m in self._modules.values():
            yield from m.modules()

    def _named(self, box, before=""):
        for n, p in getattr(self, box).items():
            yield before + n, p
        for n, m in self._modules.items():
            yield from m._named(box, before + n + ".")

    def named_parameters(self):
        return self._named("_parameters")

    def parameters(self):
        return (p for _, p in self.named_parameters())

    def state_dict(self):
        return {n: Tensor(p.data) for box in ("_parameters", "_buffers") for n, p in self._named(box)}

    def load_state_dict(self, state):
        mine = {n: p for box in ("_parameters", "_buffers") for n, p in self._named(box)}
        if set(mine) != set(state):
            raise RuntimeError(f"Error(s) in loading state_dict for {type(self).__name__}: Missing key(s): {sorted(set(mine) - set(state))}, Unexpected key(s): {sorted(set(state) - set(mine))}")
        for n, p in mine.items():
            if p.data.shape != state[n].data.shape:
                raise RuntimeError(f"size mismatch for {n}: copying a param with shape {state[n].shape} from checkpoint, the shape in current model is {p.shape}.")
            p.data[...] = state[n].data
        return "<All keys matched successfully>"

    def zero_grad(self):
        for p in self.parameters():
            p.grad = None

    def train(self, mode=True):
        for m in self.modules():
            object.__setattr__(m, "training", mode)
        return self

    def eval(self):
        return self.train(False)

    def to(self, *where, **_):
        for w in where:
            if not isinstance(w, dtype_):
                device(w)
        return self

    def extra_repr(self):
        return ""

    def __repr__(self):
        if not self._modules:
            return f"{type(self).__name__}({self.extra_repr()})"
        return f"{type(self).__name__}(\n" + "".join(f"  ({n}): " + repr(m).replace("\n", "\n  ") + "\n" for n, m in self._modules.items()) + ")"


def _uniform(shape, limit):
    return Parameter(_rng.uniform(-limit, limit, shape).astype(np.float32))


class Linear(Module):
    def __init__(self, in_features, out_features, bias=True):
        super().__init__()
        self.in_features, self.out_features = in_features, out_features
        self.weight = _uniform((out_features, in_features), 1 / math.sqrt(in_features))
        self.bias = _uniform((out_features,), 1 / math.sqrt(in_features)) if bias else None

    def forward(self, x):
        y = x @ self.weight.T
        return y if self.bias is None else y + self.bias

    def extra_repr(self):
        return f"in_features={self.in_features}, out_features={self.out_features}, bias={self.bias is not None}"


class Conv2d(Module):
    def __init__(self, in_channels, out_channels, kernel_size, stride=1, padding=0, bias=True):
        super().__init__()
        k = _pair(kernel_size)
        self.about, self.stride, self.padding = (in_channels, out_channels, k), stride, padding
        limit = 1 / math.sqrt(in_channels * k[0] * k[1])
        self.weight = _uniform((out_channels, in_channels, *k), limit)
        self.bias = _uniform((out_channels,), limit) if bias else None

    def forward(self, x):
        return conv2d(x, self.weight, self.bias, self.stride, self.padding)

    def extra_repr(self):
        return f"{self.about[0]}, {self.about[1]}, kernel_size={self.about[2]}, stride={_pair(self.stride)}" + (f", padding={_pair(self.padding)}" if self.padding else "")


class _Simple(Module):
    """A layer with nothing to learn."""
    def __init__(self, *a, **k):
        super().__init__()
        self.a, self.k = a, k

    def extra_repr(self):
        return ", ".join([*map(repr, self.a), *(f"{n}={v!r}" for n, v in self.k.items())])


def _layer(name, f):
    return type(name, (_Simple,), {"forward": f})


ReLU = _layer("ReLU", lambda s, x: x.relu())
Sigmoid = _layer("Sigmoid", lambda s, x: x.sigmoid())
Tanh = _layer("Tanh", lambda s, x: x.tanh())
GELU = _layer("GELU", lambda s, x: F.gelu(x))
Identity = _layer("Identity", lambda s, x: x)
Softmax = _layer("Softmax", lambda s, x: softmax(x, *s.a, **s.k))
MaxPool2d = _layer("MaxPool2d", lambda s, x: F.max_pool2d(x, *s.a, **{n.replace("kernel_size", "k"): v for n, v in s.k.items()}))
AvgPool2d = _layer("AvgPool2d", lambda s, x: F.avg_pool2d(x, *s.a, **{n.replace("kernel_size", "k"): v for n, v in s.k.items()}))


LeakyReLU = _layer("LeakyReLU", lambda s, x: F.leaky_relu(x, *s.a, **s.k))


class AdaptiveAvgPool2d(Module):
    def __init__(self, output_size):
        super().__init__()
        if _pair(output_size) != (1, 1):
            raise NotImplementedError("Mini torch mein sirf AdaptiveAvgPool2d(1) hai.")

    def forward(self, x):
        return x.mean((-2, -1), True)


class Flatten(Module):
    def forward(self, x):
        return x.flatten(1)


class Dropout(Module):
    def __init__(self, p=0.5):
        super().__init__()
        self.p = p

    def forward(self, x):
        return dropout(x, self.p, self.training)

    def extra_repr(self):
        return f"p={self.p}"


class BatchNorm1d(Module):
    axes = (0,)

    def __init__(self, num_features, eps=1e-5, momentum=0.1):
        super().__init__()
        self.n, self.eps, self.momentum = num_features, eps, momentum
        self.weight, self.bias = Parameter(ones(num_features)), Parameter(zeros(num_features))
        self.register_buffer("running_mean", zeros(num_features))
        self.register_buffer("running_var", ones(num_features))

    def forward(self, x):
        shape = (1, -1) + (1,) * (x.ndim - 2)
        if self.training:
            if x.shape[0] == 1 and x.ndim == 2:
                raise ValueError(f"Expected more than 1 value per channel when training, got input size {x.shape}")
            m = x.mean(self.axes, True)
            v = ((x - m) ** 2).mean(self.axes, True)
            n = x.data.size / self.n
            for box, new in ((self.running_mean, m.data), (self.running_var, v.data * n / (n - 1))):
                box.data[...] = (1 - self.momentum) * box.data + self.momentum * new.reshape(-1)
        else:
            m, v = self.running_mean.reshape(*shape), self.running_var.reshape(*shape)
        return (x - m) / (v + self.eps) ** 0.5 * self.weight.reshape(*shape) + self.bias.reshape(*shape)

    def extra_repr(self):
        return f"{self.n}, eps={self.eps}, momentum={self.momentum}"


class BatchNorm2d(BatchNorm1d):
    axes = (0, 2, 3)


class LayerNorm(Module):
    def __init__(self, size, eps=1e-5):
        super().__init__()
        self.weight, self.bias, self.eps = Parameter(ones(size)), Parameter(zeros(size)), eps

    def forward(self, x):
        m = x.mean(-1, True)
        return (x - m) / (((x - m) ** 2).mean(-1, True) + self.eps) ** 0.5 * self.weight + self.bias


class Embedding(Module):
    def __init__(self, num_embeddings, embedding_dim):
        super().__init__()
        self.weight = Parameter(randn(num_embeddings, embedding_dim))

    def forward(self, x):
        if x.data.dtype.kind != "i":
            raise RuntimeError("Expected tensor for argument #1 'indices' to have one of the following scalar types: Long, Int")
        if x.data.size and not 0 <= x.data.min() <= x.data.max() < len(self.weight):
            raise IndexError("index out of range in self")
        return self.weight[x]

    def extra_repr(self):
        return f"{self.weight.shape[0]}, {self.weight.shape[1]}"


class Sequential(Module):
    def __init__(self, *layers):
        super().__init__()
        for i, m in enumerate(layers):
            self._modules[str(i)] = m

    def forward(self, x):
        for m in self._modules.values():
            x = m(x)
        return x

    def __getitem__(self, i):
        return list(self._modules.values())[i]

    def __len__(self):
        return len(self._modules)


class ModuleList(Sequential):
    def __init__(self, layers=()):
        super().__init__(*layers)

    def __iter__(self):
        return self.children()


class RNN(Module):
    gates = 1

    def __init__(self, input_size, hidden_size, num_layers=1, batch_first=False, dropout=0.0, bidirectional=False):
        super().__init__()
        self.input_size, self.hidden_size, self.num_layers = input_size, hidden_size, num_layers
        self.batch_first, self.dropout, self.bidirectional = batch_first, dropout, bidirectional
        limit, g = 1 / math.sqrt(hidden_size), self.gates * hidden_size
        for name, size in self._names(input_size):
            for kind, shape in (("weight_ih", (g, size)), ("weight_hh", (g, hidden_size)), ("bias_ih", (g,)), ("bias_hh", (g,))):
                setattr(self, kind + name, _uniform(shape, limit))

    def _names(self, size=0):
        for layer in range(self.num_layers):
            for side in ("", "_reverse") if self.bidirectional else ("",):
                yield f"_l{layer}{side}", size
            size = self.hidden_size * (2 if self.bidirectional else 1)

    def step(self, a, b, h):
        """One word: `a` comes from the input, `b` from the memory `h`."""
        return ((a + b).tanh(),)

    def forward(self, x, h=None):
        if x.ndim != 3 or x.shape[-1] != self.input_size:
            raise RuntimeError(f"input.size(-1) must be equal to input_size. Expected {self.input_size}, got {x.shape[-1]}")
        x = x.transpose(0, 1) if self.batch_first else x
        two = isinstance(self, LSTM)
        given = h if isinstance(h, tuple) else (h,)
        names = [n for n, _ in self._names()]
        last, sides = [], []
        for k, name in enumerate(names):
            wi, wh, bi, bh = (getattr(self, kind + name) for kind in ("weight_ih", "weight_hh", "bias_ih", "bias_hh"))
            m = tuple(zeros(x.shape[1], self.hidden_size, dtype=x.dtype) for _ in range(2 if two else 1)) if h is None else tuple(t[k] for t in given)
            out, back = [], name.endswith("reverse")
            for one in (reversed(list(x)) if back else x):
                m = self.step(one @ wi.T + bi, m[0] @ wh.T + bh, m)
                out.append(m[0])
            last.append(m)
            sides.append(stack(out[::-1] if back else out))
            if len(sides) == (2 if self.bidirectional else 1):
                x = cat(sides, -1) if self.bidirectional else sides[0]
                sides = []
                if k < len(names) - 1:
                    x = dropout(x, self.dropout, self.training)
        ends = tuple(stack(t) for t in zip(*last))
        return x.transpose(0, 1) if self.batch_first else x, ends if two else ends[0]

    def extra_repr(self):
        more = (("num_layers", 1), ("batch_first", False), ("dropout", 0.0), ("bidirectional", False))
        return f"{self.input_size}, {self.hidden_size}" + "".join(f", {n}={getattr(self, n)}" for n, usual in more if getattr(self, n) != usual)


class LSTM(RNN):
    gates = 4

    def step(self, a, b, h):
        n, a = self.hidden_size, a + b
        i, f, g, o = a[:, :n].sigmoid(), a[:, n:2 * n].sigmoid(), a[:, 2 * n:3 * n].tanh(), a[:, 3 * n:].sigmoid()
        c = f * h[1] + i * g
        return o * c.tanh(), c


class GRU(RNN):
    gates = 3

    def step(self, a, b, h):
        n = self.hidden_size
        r, z = (a + b)[:, :n].sigmoid(), (a + b)[:, n:2 * n].sigmoid()
        new = (a[:, 2 * n:] + r * b[:, 2 * n:]).tanh()
        return ((1 - z) * new + z * h[0],)


class MultiheadAttention(Module):
    def __init__(self, embed_dim, num_heads, dropout=0.0, batch_first=False):
        super().__init__()
        if embed_dim % num_heads:
            raise AssertionError("embed_dim must be divisible by num_heads")
        self.heads, self.batch_first = num_heads, batch_first
        self.q, self.k, self.v, self.out = (Linear(embed_dim, embed_dim) for _ in range(4))

    def forward(self, q, k, v, attn_mask=None):
        """`attn_mask`: True means "do not look here", as in PyTorch."""
        if not self.batch_first:
            q, k, v = (t.transpose(0, 1) for t in (q, k, v))
        b, n, d = q.shape
        cut = lambda t: t.reshape(b, -1, self.heads, d // self.heads).transpose(1, 2)
        q, k, v = cut(self.q(q)), cut(self.k(k)), cut(self.v(v))
        scores = q @ k.transpose(2, 3) / math.sqrt(d // self.heads)
        if attn_mask is not None:
            scores = scores.masked_fill(attn_mask, -math.inf)
        w = softmax(scores, -1)
        out = self.out((w @ v).transpose(1, 2).reshape(b, n, d))
        return out if self.batch_first else out.transpose(0, 1), w.mean(1)


class TransformerEncoderLayer(Module):
    def __init__(self, d_model, nhead, dim_feedforward=2048, dropout=0.1, batch_first=False):
        super().__init__()
        self.self_attn = MultiheadAttention(d_model, nhead, batch_first=batch_first)
        self.linear1, self.linear2 = Linear(d_model, dim_feedforward), Linear(dim_feedforward, d_model)
        self.norm1, self.norm2 = LayerNorm(d_model), LayerNorm(d_model)
        self.dropout = Dropout(dropout)

    def forward(self, x, src_mask=None):
        x = self.norm1(x + self.dropout(self.self_attn(x, x, x, src_mask)[0]))
        return self.norm2(x + self.dropout(self.linear2(self.dropout(self.linear1(x).relu()))))


class TransformerEncoder(Module):
    def __init__(self, encoder_layer, num_layers):
        super().__init__()
        self.layers = ModuleList([copy.deepcopy(encoder_layer) for _ in range(num_layers)])

    def forward(self, x, mask=None):
        for m in self.layers:
            x = m(x, mask)
        return x


def _loss(name, f):
    class Loss(Module):
        def __init__(self, reduction="mean"):
            super().__init__()
            self.reduction = reduction

        def forward(self, a, b):
            return f(a, b, self.reduction)
    Loss.__name__ = name
    return Loss


class CosineEmbeddingLoss(Module):
    def __init__(self, margin=0.0):
        super().__init__()
        self.margin = margin

    def forward(self, a, b, y):
        c = cosine_similarity(a, b)
        return where(y == 1, 1 - c, (c - self.margin).relu()).mean()


MSELoss, L1Loss, BCELoss = _loss("MSELoss", mse_loss), _loss("L1Loss", l1_loss), _loss("BCELoss", bce)
CrossEntropyLoss, BCEWithLogitsLoss = _loss("CrossEntropyLoss", cross_entropy), _loss("BCEWithLogitsLoss", bce_with_logits)
for _c in (Parameter, Module, Linear, Conv2d, ReLU, Sigmoid, Tanh, GELU, Identity, Softmax, MaxPool2d, AvgPool2d, Flatten, Dropout,
           BatchNorm1d, BatchNorm2d, LayerNorm, Embedding, Sequential, ModuleList, RNN, LSTM, GRU, MultiheadAttention,
           TransformerEncoderLayer, TransformerEncoder, MSELoss, L1Loss, CrossEntropyLoss, BCEWithLogitsLoss, BCELoss, CosineEmbeddingLoss, LeakyReLU, AdaptiveAvgPool2d):
    setattr(nn, _c.__name__, _c)
nn.functional = F

# ---- torch.optim
optim = types.ModuleType("torch.optim")


class Optimizer:
    def __init__(self, params, lr, weight_decay=0.0):
        params = list(params)
        if not params:
            raise ValueError("optimizer got an empty parameter list")
        groups = params if isinstance(params[0], dict) else [{"params": params}]
        self.param_groups = [{"lr": lr, "weight_decay": weight_decay, **g, "params": [g["params"]] if isinstance(g["params"], Tensor) else list(g["params"])} for g in groups]
        self.memory = {}

    def zero_grad(self):
        for g in self.param_groups:
            for p in g["params"]:
                p.grad = None

    def step(self):
        for group in self.param_groups:
            for p in group["params"]:
                if p.grad is None or not p.requires_grad:
                    continue
                g, decay = p.grad.data, group["weight_decay"]
                if decay and isinstance(self, AdamW):
                    p.data *= p.data.dtype.type(1 - group["lr"] * decay)
                elif decay:
                    g = g + decay * p.data
                p.data -= (group["lr"] * self.move(self.memory.setdefault(id(p), {}), g)).astype(p.data.dtype)

    def _params(self):
        return [p for g in self.param_groups for p in g["params"]]

    def state_dict(self):
        return {"state": {i: self.memory[id(p)] for i, p in enumerate(self._params()) if id(p) in self.memory},
                "param_groups": [{k: v for k, v in g.items() if k != "params"} for g in self.param_groups]}

    def load_state_dict(self, state):
        params = self._params()
        # A saved file gives arrays back as tensors.
        self.memory = {id(params[i]): {k: np.array(_array(v)) if isinstance(v, Tensor) else v for k, v in m.items()} for i, m in state["state"].items()}
        for g, new in zip(self.param_groups, state["param_groups"]):
            g.update(new)


class SGD(Optimizer):
    def __init__(self, params, lr=1e-3, momentum=0.0, weight_decay=0.0):
        super().__init__(params, lr, weight_decay)
        self.momentum = momentum

    def move(self, m, g):
        m["v"] = self.momentum * m["v"] + g if "v" in m else g
        return m["v"]


class Adam(Optimizer):
    def __init__(self, params, lr=1e-3, betas=(0.9, 0.999), eps=1e-8, weight_decay=0.0):
        super().__init__(params, lr, weight_decay)
        self.betas, self.eps = betas, eps

    def move(self, m, g):
        a, b = self.betas
        m["m"] = a * m.get("m", 0) + (1 - a) * g
        m["v"] = b * m.get("v", 0) + (1 - b) * g * g
        m["t"] = m.get("t", 0) + 1
        return m["m"] / (1 - a ** m["t"]) / (np.sqrt(m["v"] / (1 - b ** m["t"])) + self.eps)


class AdamW(Adam):
    def __init__(self, params, lr=1e-3, betas=(0.9, 0.999), eps=1e-8, weight_decay=0.01):
        super().__init__(params, lr, betas, eps, weight_decay)


class RMSprop(Optimizer):
    def __init__(self, params, lr=0.01, alpha=0.99, eps=1e-8, weight_decay=0.0):
        super().__init__(params, lr, weight_decay)
        self.alpha, self.eps = alpha, eps

    def move(self, m, g):
        m["v"] = self.alpha * m.get("v", 0) + (1 - self.alpha) * g * g
        return g / (np.sqrt(m["v"]) + self.eps)


class Adagrad(Optimizer):
    def __init__(self, params, lr=0.01, eps=1e-10, weight_decay=0.0):
        super().__init__(params, lr, weight_decay)
        self.eps = eps

    def move(self, m, g):
        m["v"] = m.get("v", 0) + g * g
        return g / (np.sqrt(m["v"]) + self.eps)


for _c in (Optimizer, SGD, Adam, AdamW, RMSprop, Adagrad):
    setattr(optim, _c.__name__, _c)



class StepLR:
    """Every `step_size` epochs the learning rate is multiplied by `gamma`."""
    def __init__(self, optimizer, step_size, gamma=0.1):
        self.optimizer, self.step_size, self.gamma, self.epoch = optimizer, step_size, gamma, 0

    def step(self):
        self.epoch += 1
        if self.epoch % self.step_size == 0:
            for g in self.optimizer.param_groups:
                g["lr"] *= self.gamma

    def get_last_lr(self):
        return [g["lr"] for g in self.optimizer.param_groups]


optim.lr_scheduler = types.ModuleType("torch.optim.lr_scheduler")
optim.lr_scheduler.StepLR = StepLR

# ---- torch.utils.data
utils, _data = types.ModuleType("torch.utils"), types.ModuleType("torch.utils.data")
utils.data = _data


class Dataset:
    pass


class TensorDataset(Dataset):
    def __init__(self, *tensors):
        self.tensors = tensors

    def __len__(self):
        return len(self.tensors[0])

    def __getitem__(self, i):
        return tuple(t[i] for t in self.tensors)


class Subset(Dataset):
    def __init__(self, dataset, indices):
        self.dataset, self.indices = dataset, indices

    def __len__(self):
        return len(self.indices)

    def __getitem__(self, i):
        return self.dataset[self.indices[i]]


def random_split(dataset, lengths):
    if all_(0 < n < 1 for n in lengths):  # parts of the whole, such as [0.8, 0.2]
        lengths = [math.floor(n * len(dataset)) for n in lengths]
        for i in range(len(dataset) - sum_(lengths)):
            lengths[i % len(lengths)] += 1
    if sum_(lengths) != len(dataset):
        raise ValueError("Sum of input lengths does not equal the length of the input dataset!")
    order, out = _rng.permutation(len(dataset)).tolist(), []
    for n in lengths:
        out.append(Subset(dataset, order[:n]))
        order = order[n:]
    return out


sum_, all_ = builtins.sum, builtins.all


class DataLoader:
    """`num_workers` and `pin_memory` are accepted, and change nothing on a phone."""
    def __init__(self, dataset, batch_size=1, shuffle=False, num_workers=0, pin_memory=False, drop_last=False):
        self.dataset, self.batch_size, self.shuffle, self.drop_last = dataset, batch_size, shuffle, drop_last

    def __len__(self):
        n = len(self.dataset)
        return n // self.batch_size if self.drop_last else -(-n // self.batch_size)

    def __iter__(self):
        n = len(self.dataset)
        order = (_rng.permutation(n) if self.shuffle else np.arange(n)).tolist()
        for i in range(len(self)):
            rows = [self.dataset[j] for j in order[i * self.batch_size:(i + 1) * self.batch_size]]
            join = lambda part: stack(part) if isinstance(part[0], Tensor) else tensor(list(part))
            yield [join(part) for part in zip(*rows)] if isinstance(rows[0], (tuple, list)) else join(rows)


for _c in (Dataset, TensorDataset, Subset, DataLoader, random_split):
    setattr(_data, _c.__name__, _c)



def _missing(module):
    """Tell a learner that their code is fine, and only this small PyTorch lacks the name."""
    def __getattr__(name):
        if name.startswith("__"):
            raise AttributeError(name)
        raise AttributeError(f"{module}.{name} is phone ke mini torch mein nahi hai. Naam sahi hai toh computer ke asli PyTorch mein chalega.")
    return __getattr__


__getattr__ = _missing("torch")
for _m in (nn, F, optim, optim.lr_scheduler, _data):
    _m.__getattr__ = _missing(_m.__name__)

sys.modules.update({"torch.optim.lr_scheduler": optim.lr_scheduler, "torch.nn": nn, "torch.nn.functional": F, "torch.optim": optim, "torch.utils": utils, "torch.utils.data": _data})
