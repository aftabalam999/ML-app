#!/bin/sh
# Runs every lesson, every bug and the small PyTorch in the same Python the app uses. Unit tests cannot see a mistake there,
# so tools/release.sh and tools/play_build.sh run this first. Needs Node and Python with NumPy. About a minute.
set -e
cd "$(dirname "$0")/.."
root=$(pwd)
version=$(python3 -I -c 'import json; print(json.load(open("app/src/main/assets/codelab.json"))["version"])')
home="$root/app/build/check"
mkdir -p "$home"
cd "$home"
[ -f "node_modules/pyodide/package.json" ] && grep -q "\"version\": \"$version\"" node_modules/pyodide/package.json || {
    [ -f package.json ] || npm init -y >/dev/null
    rm -f libraries-ready*
    npm i "pyodide@$version" --no-fund --no-audit --silent
}
python3 "$root/tools/test_torch.py"
python3 "$root/tools/check_details.py"
# Pyodide saves libraries in node_modules the first time. One process does that alone: five at once would read half-written files.
[ -f libraries-ready-2 ] || {
    node -e 'require("pyodide").loadPyodide().then((py) => py.loadPackage(["numpy", "scipy", "scikit-learn", "pandas"], { messageCallback() {} })).then(() => process.exit(0), (e) => { console.error(e); process.exit(1); })' ||
        { echo "The libraries did not load. Delete $home and try again."; exit 1; }
    touch libraries-ready-2
}
pids=
for i in 1 2 3 4; do node "$root/tools/check_lessons.mjs" --part=$i/4 > "lessons-$i.log" 2>&1 & pids="$pids $!"; done
node "$root/tools/check_bugs.mjs" > bugs.log 2>&1 & pids="$pids $!"
node "$root/tools/check_fresh.mjs" > fresh.log 2>&1 & pids="$pids $!"
node "$root/tools/check_host.mjs" > host.log 2>&1 & pids="$pids $!"
bad=0
for p in $pids; do wait "$p" || bad=1; done
grep -h "pass\|PROBLEMS" -A20 lessons-*.log bugs.log fresh.log host.log | grep -v "^ok\|^--" || true
[ $bad = 0 ] || { echo "Some lessons or bugs fail: see $home"; exit 1; }
