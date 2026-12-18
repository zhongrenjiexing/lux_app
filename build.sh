#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
sdk="${ANDROID_SDK_ROOT:-$HOME/.cache/lux-sdk}"
tools="$sdk/build-tools/34.0.0"
android="$sdk/platforms/android-34/android.jar"
out=build
mkdir -p "$out"
tmp=$(mktemp -d "$out"/tmp.XXXXXXXX)
trap 'rm -rf "$tmp"' EXIT
mkdir "$tmp"/{classes,dex}
"$tools/aapt2" compile --dir res -o "$tmp/res.zip"
"$tools/aapt2" link --manifest AndroidManifest.xml -I "$android" --java "$tmp" -o "$tmp/base.apk" "$tmp/res.zip"
javac -encoding UTF-8 --release 8 -Xlint:-options -classpath "$android" -d "$tmp/classes" "$tmp/cn/cjsg/lux/R.java" src/cn/cjsg/lux/*.java
"$tools/d8" --lib "$android" --min-api 26 --output "$tmp/dex" "$tmp"/classes/cn/cjsg/lux/*.class
(cd "$tmp/dex"; zip -q ../base.apk classes.dex)
"$tools/zipalign" -f 4 "$tmp/base.apk" "$tmp/aligned.apk"
keydir="${XDG_DATA_HOME:-$HOME/.local/share}/leaflux"
mkdir -p -m 700 "$keydir"
if [[ ! -f "$keydir/local.p12" ]]; then
    (umask 077; keytool -genkeypair -keystore "$keydir/local.p12" -alias leaflux -keyalg RSA -keysize 3072 -validity 10000 -storepass android -dname "CN=LeafLux Local")
fi
"$tools/apksigner" sign --ks "$keydir/local.p12" --ks-pass pass:android --out "$out/LeafLux.apk" "$tmp/aligned.apk"
"$tools/apksigner" verify "$out/LeafLux.apk"
echo "Built $out/LeafLux.apk"
