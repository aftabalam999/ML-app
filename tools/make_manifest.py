"""Writes app/src/main/assets/codelab.json: the exact files the Code Lab downloads, with sizes and SHA-256.

Usage: python tools/make_manifest.py <unpacked pyodide folder> <version>
"""
import hashlib
import json
import sys
from pathlib import Path

folder, version = Path(sys.argv[1]), sys.argv[2]
names = ["pyodide.mjs", "pyodide.asm.mjs", "pyodide-lock.json", "python_stdlib.zip", "pyodide.asm.wasm"]
packages = json.loads((folder / "pyodide-lock.json").read_text())["packages"]


def add(name):
    for dependency in packages[name]["depends"]:
        add(dependency)
    if packages[name]["file_name"] not in names:
        names.append(packages[name]["file_name"])


add("scikit-learn")
files = [{"name": n, "size": (folder / n).stat().st_size,
          "sha256": hashlib.sha256((folder / n).read_bytes()).hexdigest()} for n in names]
target = Path(__file__).parent.parent / "app/src/main/assets/codelab.json"
target.write_text(json.dumps({"version": version, "baseUrl": f"https://cdn.jsdelivr.net/pyodide/v{version}/full/",
                              "files": files}, indent=2) + "\n")
print(len(files), "files,", round(sum(f["size"] for f in files) / 1e6, 1), "MB")
