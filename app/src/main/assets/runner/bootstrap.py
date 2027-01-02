"""Runs one notebook cell and gives lessons the `mllab` module, which draws on the app's graph."""
import builtins
import json
import math
import os
import shutil
import sys
import types
import warnings

from js import mllabDraw
from pyodide.code import eval_code

# A library warning about itself, printed the first time scikit-learn makes clusters. It says nothing to a learner.
warnings.filterwarnings("ignore", category=RuntimeWarning, module="threadpoolctl")

_globals = {"__name__": "__main__"}
_files = []
_home = os.getcwd()


def _number(value, name):
    value = float(value)
    if not math.isfinite(value):
        raise ValueError(f"{name} ek normal number hona chahiye, mila: {value}")
    return value


def _show_line(slope, intercept):
    """Draw the line y = slope * x + intercept on the lesson's graph."""
    mllabDraw(json.dumps({"slope": _number(slope, "slope"), "intercept": _number(intercept, "intercept")}))


def _no_input(*_args):
    raise RuntimeError("input() yahan nahi chalta. Value seedha code mein likho, jaise size = 1200")


_MOVES = {"upar": (-1, 0), "neeche": (1, 0), "baayein": (0, -1), "daayein": (0, 1)}
_ARROWS = {"upar": "^", "neeche": "v", "baayein": "<", "daayein": ">"}


def _maze(module, naksha):
    """The little world of the reinforcement learning lessons. S start, G treasure (+10), X pit (-10, or `gaddha`), # wall; a step costs 1."""
    prize = {"G": 10, "X": getattr(module, "gaddha", -10)}
    rows, columns = len(naksha), len(naksha[0])

    def chalo(jagah, kaam):
        """Ek kadam: (nayi jagah, inaam, khatam?)"""
        r, c = jagah[0] + _MOVES[kaam][0], jagah[1] + _MOVES[kaam][1]
        if not (0 <= r < rows and 0 <= c < columns) or naksha[r][c] == "#":
            r, c = jagah
        return (r, c), prize.get(naksha[r][c], -1), naksha[r][c] in "GX"

    def dikhao(cheez):
        """Naksha chhaapo: har jagah ka number ya kaam."""
        for r in range(rows):
            line = []
            for c in range(columns):
                x = cheez.get((r, c))
                line.append(naksha[r][c] if naksha[r][c] in "GX#" else _ARROWS.get(x, "." if x is None else x if isinstance(x, str) else f"{x:.1f}"))
            print("".join(x.rjust(6) for x in line))

    cells = [(r, c) for r in range(rows) for c in range(columns)]
    module.chalo, module.dikhao, module.kaam_sab = chalo, dikhao, list(_MOVES)
    module.jagahein = [(r, c) for r, c in cells if naksha[r][c] not in "GX#"]
    module.shuru = next((r, c) for r, c in cells if naksha[r][c] == "S")


def setup(lesson_json):
    """Called when Python starts and each time a lesson opens: a clean notebook with that lesson's data."""
    lesson = json.loads(lesson_json)
    # What code of the lesson before may have turned: where print goes, and the open folder.
    sys.stdout, sys.stderr = sys.__stdout__, sys.__stderr__
    os.chdir(_home)
    _globals.clear()
    _globals["__name__"] = "__main__"
    module = types.ModuleType("mllab")
    module.__doc__ = "Is app ka chhota helper: lesson ka data aur graph."
    for name, values in (lesson.get("data") or {}).items():
        setattr(module, name, values)
    module.show_line = _show_line
    if hasattr(module, "naksha"):
        _maze(module, module.naksha)
    sys.modules["mllab"] = module
    # The lesson's own files, such as a CSV for pandas. Written anew: the learner's code may have changed them.
    while _files:
        if os.path.isdir(name := _files.pop()):
            shutil.rmtree(name, ignore_errors=True)
        elif os.path.exists(name):
            os.remove(name)
    for name, text in (lesson.get("files") or {}).items():
        with open(name, "w", encoding="utf-8") as file:
            file.write(text)
        _files.append(name)
    builtins.input = _no_input


def _watched(names):
    values = {}
    for name in names:
        try:
            value = _globals[name]
            # A model's predict() gives an array; accept an array holding one number.
            while hasattr(value, "__len__") and not isinstance(value, str) and getattr(value, "ndim", 1) and len(value) == 1:
                value = value[0]
            if isinstance(value, str):  # "60" is text, not the number asked for
                continue
            value = float(value)
            if math.isfinite(value):
                values[name] = value
        except (KeyError, TypeError, ValueError):
            pass
    return values


def run_cell(code, watch_json):
    try:
        value = eval_code(code, _globals, filename="<cell>")
        if value is not None:
            print(repr(value))
        sys.stdout.flush()
        return json.dumps({"ok": True, "values": _watched(json.loads(watch_json))})
    except BaseException as error:  # SystemExit and KeyboardInterrupt must not kill the runner either
        sys.stdout.flush()
        line = getattr(error, "lineno", 0) if isinstance(error, SyntaxError) else 0
        trace = error.__traceback__
        while trace is not None and not isinstance(error, SyntaxError):
            if trace.tb_frame.f_code.co_filename == "<cell>":
                line = trace.tb_lineno
            trace = trace.tb_next
        message = error.msg if isinstance(error, SyntaxError) else str(error)
        return json.dumps({"ok": False, "name": type(error).__name__, "message": message[:500], "line": line or 0})
