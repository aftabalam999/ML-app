#!/bin/sh
# Makes the mirror of update.json (used by phones whose network blocks GitHub) show the version that is on main here.
# Usage: tools/refresh_mirror.sh [owner/repo]
#
# One request to forget the old copy is not enough: right after a push the mirror can fetch the old file again and keep
# it for hours, and phones there would be told they have the newest version. So ask, look, and repeat until it shows
# the right version three times in a row. Fails after about two minutes; it is safe to run again.
set -u
cd "$(dirname "$0")/.."
repo=${1:-aftabalam999/ML-app}
mirror=${MIRROR_URL:-https://cdn.jsdelivr.net/gh/$repo@main/update.json}
purge=${PURGE_URL:-https://purge.jsdelivr.net/gh/$repo@main/update.json}
tries=${TRIES:-20}
pause=${PAUSE:-5}

version() { python3 -I -c 'import json,sys
try: print(json.load(sys.stdin)["versionCode"])
except Exception: print("?")'; }
want=$(version < update.json)
[ "$want" != "?" ] || { echo "update.json here cannot be read."; exit 1; }

good=0
seen=?
i=0
while [ "$i" -lt "$tries" ]; do
    [ "$good" -gt 0 ] || curl -s -m 10 -o /dev/null "$purge"
    sleep "$pause"
    seen=$(curl -s -m 10 "$mirror" | version)
    if [ "$seen" = "$want" ]; then good=$((good + 1)); else good=0; fi
    [ "$good" -lt 3 ] || { echo "The mirror shows version $want."; exit 0; }
    i=$((i + 1))
done
echo "THE MIRROR STILL SHOWS VERSION $seen, NOT $want. Phones that cannot reach GitHub will not see the update."
echo "Run tools/refresh_mirror.sh again in a few minutes."
exit 1
