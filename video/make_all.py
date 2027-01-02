"""Makes every video that is missing or older than its script: one process speaks, one draws, side by side.

    ~/models/chalk-video/venv/bin/python video/make_all.py <kit folder> [slug ...]      (all of series.json when none is given)

Safe to stop and start again: finished clips and videos are kept. What a person must listen to is in video/out/listen.txt.
"""
import json
import os
import pathlib
import subprocess
import sys
import threading
import time

HERE = pathlib.Path(__file__).resolve().parent
kit = sys.argv[1]
names = sys.argv[2:] or [v["topic"] for v in json.loads((HERE / "series.json").read_text(encoding="utf-8"))["videos"]]
names = [n for n in names if (HERE / f"scripts/{n}.json").is_file()]
spoken, failed = set(), {}
env = {**os.environ, "PYTHONWARNINGS": "ignore"}


def run(name, *more):
    r = subprocess.run([sys.executable, str(HERE / "make.py"), kit, str(HERE / f"scripts/{name}.json"), *more], capture_output=True, text=True, env=env, cwd=HERE.parent)
    if r.returncode:
        failed[name] = (r.stdout + r.stderr).strip()[-400:]
        print(f"FAILED {name}: {failed[name]}", flush=True)
    return r.returncode == 0


def fresh(name):
    video, script, voice = (HERE / p for p in (f"out/{name}/{name}.mp4", f"scripts/{name}.json", f"out/{name}/voice/heard.json"))
    return video.is_file() and voice.is_file() and video.stat().st_mtime > max(script.stat().st_mtime, voice.stat().st_mtime, (HERE / "chalk_films.py").stat().st_mtime)


def speak():
    for n in names:
        if run(n, "--voice-only"):
            spoken.add(n)
        print(f"voice {n}", flush=True)


talker = threading.Thread(target=speak)
talker.start()
for n in names:
    while n not in spoken and n not in failed:
        time.sleep(1)
    if n in failed or fresh(n):
        continue
    began = time.time()
    if run(n):
        subprocess.run([sys.executable, f"{kit}/series.py", "check", str(HERE / f"scripts/{n}.json")], capture_output=True, cwd=HERE.parent, env=env)
        print(f"video {n} in {time.time() - began:.0f} s", flush=True)
talker.join()
with open(HERE / "out/listen.txt", "w", encoding="utf-8") as f:
    for n in names:
        notes = HERE / f"out/{n}/voice/heard.json"
        if notes.is_file():
            count = len(json.loads((HERE / f"scripts/{n}.json").read_text(encoding="utf-8"))["scenes"])
            for k, v in json.loads(notes.read_text(encoding="utf-8")).items():
                if v["listen"] and int(k) <= count:
                    f.write(f"{n} scene {k} (words {v['words']}, numbers {v['numbers']})\n  say:   {v['say']}\n  heard: {v['heard']}\n")
print(f"{sum(fresh(n) for n in names)} of {len(names)} videos are ready. Failed: {', '.join(failed) or 'none'}")
