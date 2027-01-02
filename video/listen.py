"""Writes video/out/listen.txt: the lines of all videos in which the speech recogniser heard other numbers or words than the script has."""
import json
import pathlib
import sys

HERE = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import difflib  # noqa: E402

import make  # noqa: E402

lines = total = 0
with open(HERE / "out/listen.txt", "w", encoding="utf-8") as f:
    for name in [v["topic"] for v in json.loads((HERE / "series.json").read_text(encoding="utf-8"))["videos"]]:
        scenes = len(json.loads((HERE / f"scripts/{name}.json").read_text(encoding="utf-8"))["scenes"])
        for k, v in json.loads((HERE / f"out/{name}/voice/heard.json").read_text(encoding="utf-8")).items():
            if int(k) > scenes:
                continue
            total += 1
            said, heard = make.digits(v["say"]), make.digits(make.respell(v["heard"], v["say"]))
            numbers = difflib.SequenceMatcher(None, said, heard, autojunk=False).ratio() if len(said) > 1 or heard else 1
            if numbers < 1 or v["words"] < make.GOOD:
                lines += 1
                f.write(f"{name} scene {k}\n  say:   {v['say']}\n  heard: {v['heard']}\n")
print(f"{lines} of {total} lines")
