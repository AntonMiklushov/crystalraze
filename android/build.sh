#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-only
# Builds Crystalraze.apk, a test build signed with a debug key: index.html in a full-screen WebView.
# Needs ANDROID_HOME (platform android-37.1, build-tools 37.0.0 unless told otherwise) and a JDK on PATH.
set -eu
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Point ANDROID_HOME at the Android SDK}"
sdk=${ANDROID_JAR:-"$ANDROID_HOME/platforms/android-37.1/android.jar"}
key=${CRYSTALRAZE_KEYSTORE:-"$HOME/.android/debug.keystore"}
export PATH="$ANDROID_HOME/build-tools/${BUILD_TOOLS:-37.0.0}:$PATH"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir "$tmp/assets" "$tmp/classes" "$tmp/gen"
cp index.html LICENSE "$tmp/assets"
aapt2 compile --dir android/res -o "$tmp/res.zip"
aapt2 link -I "$sdk" --manifest android/AndroidManifest.xml -A "$tmp/assets" --java "$tmp/gen" \
    -o "$tmp/game.apk" "$tmp/res.zip"
javac --release 8 -Xlint:-options -encoding UTF-8 -cp "$sdk" -d "$tmp/classes" \
    android/MainActivity.java "$tmp/gen/com/miklushov/crystalraze/R.java"
d8 --release --min-api 26 --lib "$sdk" --output "$tmp" "$tmp"/classes/com/miklushov/crystalraze/*.class
(cd "$tmp" && zip -q game.apk classes.dex)
zipalign -f 4 "$tmp/game.apk" "$tmp/aligned.apk"
apksigner sign --ks "$key" --ks-pass pass:android --v4-signing-enabled false \
    --out "$tmp/signed.apk" "$tmp/aligned.apk"
apksigner verify --verbose "$tmp/signed.apk"
zipalign -c 4 "$tmp/signed.apk"
cp "$tmp/signed.apk" Crystalraze.apk
