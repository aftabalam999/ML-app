#!/bin/sh
# Tests the Play version and builds the signed bundle to upload to Google Play.
# The upload key stays outside the repo, by default in ~/keys/ml-lab, and its password in this Mac's Keychain.
# Raise appVersionCode in gradle.properties first: Play accepts each number once.
set -e
cd "$(dirname "$0")/.."
export PLAY_KEYSTORE="${PLAY_KEYSTORE:-$HOME/keys/ml-lab/play-upload.jks}"
[ -f "$PLAY_KEYSTORE" ] || { echo "No upload key at $PLAY_KEYSTORE"; exit 1; }
export PLAY_KEY_ALIAS="${PLAY_KEY_ALIAS:-upload}"
export PLAY_KEYSTORE_PASSWORD="${PLAY_KEYSTORE_PASSWORD:-$(security find-generic-password -s ml-lab-play-upload -w)}"
export PLAY_KEY_PASSWORD="${PLAY_KEY_PASSWORD:-$PLAY_KEYSTORE_PASSWORD}"
name=$(grep '^appVersionName=' gradle.properties | cut -d= -f2)

tools/check_all.sh
./gradlew testPlayDebugUnitTest lintPlayRelease bundlePlayRelease --no-configuration-cache --console=plain -q
aab="app/build/ML-Lab-$name-play.aab"
cp app/build/outputs/bundle/playRelease/app-play-release.aab "$aab"
want=$("$JAVA_HOME/bin/keytool" -list -v -keystore "$PLAY_KEYSTORE" -alias "$PLAY_KEY_ALIAS" -storepass:env PLAY_KEYSTORE_PASSWORD | grep 'SHA256:')
got=$("$JAVA_HOME/bin/keytool" -printcert -jarfile "$aab" | grep 'SHA256:')
[ "$want" = "$got" ] || { echo "The bundle is not signed with the upload key."; exit 1; }
echo "Ready for Google Play: $aab"
