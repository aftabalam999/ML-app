#!/bin/sh
# Publishes the version in gradle.properties as an update for apps already on phones that came from GitHub.
# The Play version is built and sent separately (README, "Two versions").
# Usage: tools/release.sh "what is new, in one or two lines for learners"
#
# It runs the tests, builds the release APK, puts it in a GitHub release, and then writes update.json on main, which is
# what installed apps read. Raise appVersionCode and appVersionName in gradle.properties first.
# Android installs an update only if it is signed with the same key as the app on the phone, so this refuses to
# publish an APK signed with any key other than the one in tools/signing-cert.sha256.
set -e
cd "$(dirname "$0")/.."
notes=$1
[ -n "$notes" ] || { echo "Give the notes for learners: tools/release.sh \"...\""; exit 1; }
[ "$(git branch --show-current)" = main ] || { echo "Switch to main first."; exit 1; }
[ -z "$(git status --porcelain)" ] || { echo "Commit or stash your changes first."; exit 1; }
git pull -q --ff-only
code=$(grep '^appVersionCode=' gradle.properties | cut -d= -f2)
name=$(grep '^appVersionName=' gradle.properties | cut -d= -f2)
repo=$(gh repo view --json nameWithOwner --jq .nameWithOwner)
if gh release view "v$code" >/dev/null 2>&1; then echo "Version $code is already released. Raise appVersionCode."; exit 1; fi

videos=$(python3 -I -c 'import json; print(json.load(open("app/src/main/assets/videos.json"))["baseUrl"].split("/")[-2])')
[ "$(gh release view "$videos" --json assets --jq '.assets | length')" -ge "$(python3 -I -c 'import json; print(len(json.load(open("app/src/main/assets/videos.json"))["videos"]))')" ] || { echo "The lesson videos are not public yet: tools/videos.py upload"; exit 1; }

tools/check_all.sh
./gradlew testDirectDebugUnitTest assembleDirectRelease lintDirectRelease --console=plain -q
apk="app/build/ML-Lab-$name.apk"
cp app/build/outputs/apk/direct/release/app-direct-release.apk "$apk"
tools=$(ls -d "${ANDROID_HOME:-$HOME/Library/Android/sdk}"/build-tools/* | tail -1)
cert=$("$tools/apksigner" verify --print-certs "$apk" | grep 'SHA-256' | awk '{print $NF}')
[ "$cert" = "$(cat tools/signing-cert.sha256)" ] || { echo "This APK is signed with another key ($cert). Phones would refuse it."; exit 1; }
built=$("$tools/aapt" dump badging "$apk" | sed -n "s/.*versionCode='\([0-9]*\)'.*/\1/p" | head -1)
[ "$built" = "$code" ] || { echo "The APK is version $built, gradle.properties says $code."; exit 1; }

gh release create "v$code" "$apk" --title "ML Lab $name" --notes "$notes"
NOTES="$notes" python3 -I - "$code" "$name" "https://github.com/$repo/releases/download/v$code/ML-Lab-$name.apk" "$apk" <<'PY'
import hashlib, json, os, sys
code, name, url, apk = sys.argv[1:]
data = open(apk, "rb").read()
update = {"versionCode": int(code), "versionName": name, "apk": url, "sha256": hashlib.sha256(data).hexdigest(), "size": len(data), "notes": os.environ["NOTES"]}
# Set PLAY_PAGE to the app's address on Google Play once it is there: the app then tells learners how to move.
play = os.environ.get("PLAY_PAGE") or json.load(open("update.json")).get("play")  # once set, it stays
if play: update["play"] = play
open("update.json", "w").write(json.dumps(update, indent=2, ensure_ascii=False) + "\n")
PY
git add update.json
git commit -q -m "Release $name: tell installed apps about the update"
git push -q
echo "Released $name (version $code). Learners get it with \"Update check karo\" on the home screen."
# The release is out either way, so a slow mirror must not look like a failed release.
tools/refresh_mirror.sh "$repo" || true
