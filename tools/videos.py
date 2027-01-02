#!/usr/bin/env python3
"""The lesson videos and the app: names the made videos for the app, and puts them where phones download them from.

    tools/videos.py list      writes app/src/main/assets/videos.json from video/out/<topic>/<topic>.mp4
    tools/videos.py upload    puts the files of videos.json in the GitHub release it names, and checks what is public

Apps already on phones keep asking for the files of their own videos.json, so files of a release are never changed or removed:
after making videos again, raise RELEASE below, then list and upload.
"""
import hashlib
import json
import pathlib
import subprocess
import sys
import urllib.request
from concurrent.futures import ThreadPoolExecutor

RELEASE = "videos-1"
ROOT = pathlib.Path(__file__).resolve().parent.parent
LIST = ROOT / "app/src/main/assets/videos.json"
BASE = f"https://github.com/aftabalam999/ML-app/releases/download/{RELEASE}/"


def made(slug):
    return ROOT / f"video/out/{slug}/{slug}.mp4"


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def write_list():
    videos = {}
    for slug in (v["topic"] for v in json.loads((ROOT / "video/series.json").read_text(encoding="utf-8"))["videos"]):
        file = made(slug)
        assert (ROOT / f"app/src/main/assets/details/{slug}.json").is_file(), f"{slug} is not a lesson with an explanation"
        seconds = float(subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(file)], capture_output=True, text=True, check=True).stdout)
        videos[slug] = {"size": file.stat().st_size, "sha256": sha(file), "seconds": round(seconds)}
    rows = ",\n".join(f"  {json.dumps(k)}: {json.dumps(v)}" for k, v in videos.items())
    LIST.write_text(f'{{"baseUrl": "{BASE}", "videos": {{\n{rows}\n}}}}\n', encoding="utf-8")
    print(f"{len(videos)} videos, {sum(v['size'] for v in videos.values()) / 1e6:.0f} MB")


def upload():
    data = json.loads(LIST.read_text(encoding="utf-8"))
    assert data["baseUrl"] == BASE, "run 'list' first"
    for slug, v in data["videos"].items():
        assert sha(made(slug)) == v["sha256"], f"{slug} was made again: run 'list' first, with a new RELEASE if this one is public"
    gh = lambda *a: subprocess.run(["gh", "release", *a], capture_output=True, text=True, cwd=ROOT)
    if gh("view", RELEASE).returncode:
        r = gh("create", RELEASE, "--title", "Lesson videos", "--latest=false", "--notes", "The videos of the lessons in ML Lab. The app downloads them from here, one at a time. The voice is made with AI.")
        assert r.returncode == 0, r.stderr
    there = {a["name"] for a in json.loads(gh("view", RELEASE, "--json", "assets").stdout)["assets"] if a["state"] == "uploaded"}
    missing = [s for s in data["videos"] if f"{s}.mp4" not in there]

    def send(slug):
        # GitHub drops an upload that stalls, and keeps an empty place for it: --clobber clears that.
        for _ in range(6):
            r = gh("upload", RELEASE, str(made(slug)), "--clobber")
            if r.returncode == 0:
                print(f"uploaded {slug}", flush=True)
                return
        raise SystemExit(f"{slug}: {r.stderr}")
    with ThreadPoolExecutor(2) as pool:  # more at once stall each other on a slow line
        list(pool.map(send, missing))

    def check(item):
        slug, v = item
        with urllib.request.urlopen(BASE + slug + ".mp4") as r:
            return slug if hashlib.sha256(r.read()).hexdigest() != v["sha256"] else None
    with ThreadPoolExecutor(6) as pool:
        bad = [s for s in pool.map(check, data["videos"].items()) if s]
    print(f"{len(data['videos']) - len(bad)} public files are the ones in videos.json. Wrong: {', '.join(bad) or 'none'}")
    sys.exit(bool(bad))


if __name__ == "__main__":
    {"list": write_list, "upload": upload}[sys.argv[1]]()
