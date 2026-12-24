"""Runs one notebook cell and gives lessons the `mllab` module, which draws on the app's graph."""
import builtins
import json
import math
import warnings
import sys
import types

from js import mllabDraw
from pyodide.code import eval_code

# A library warning about itself, printed the first time scikit-learn makes clusters. It says nothing to a learner.
warnings.filterwarnings("ignore", category=RuntimeWarning, module="threadpoolctl")

_globals = {"__name__": "__main__"}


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


def setup(lesson_json):
    """Called when Python starts and each time a lesson opens: a clean notebook with that lesson's data."""
    lesson = json.loads(lesson_json)
    _globals.clear()
    _globals["__name__"] = "__main__"
    module = types.ModuleType("mllab")
    module.__doc__ = "Is app ka chhota helper: lesson ka data aur graph."
    for name, values in (lesson.get("data") or {}).items():
        setattr(module, name, values)
    module.show_line = _show_line
    sys.modules["mllab"] = module
    builtins.input = _no_input


def _watched(names):
    values = {}
    for name in names:
        try:
            value = _globals[name]
            # A model's predict() gives an array; accept an array holding one number.
            while hasattr(value, "__len__") and not isinstance(value, str) and len(value) == 1:
                value = value[0]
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
