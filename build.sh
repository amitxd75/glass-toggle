#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-/home/amitxd/Android/Sdk}"
BT="$SDK/build-tools/36.0.0"
PLAT="$SDK/platforms/android-36/android.jar"
KS="${KEYSTORE:-$HOME/.android/debug.keystore}"
KS_PASS="${KEYSTORE_PASS:-android}"
MANIFEST_VER="$(grep -oE 'android:versionName="[^"]+"' AndroidManifest.xml | cut -d'"' -f2)"
VERSION="${VERSION:-$MANIFEST_VER}"
OUT_APK="GlassToggle-v${VERSION}.apk"

CP="$PLAT:libs/jars/libadb.jar:libs/jars/spake2.jar:libs/jars/conscrypt.jar:libs/jars/bcprov.jar"

rm -rf build
mkdir -p build/classes build/gen build/dex

"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/unsigned.apk --manifest AndroidManifest.xml --java build/gen -I "$PLAT" build/res.zip

mapfile -t JAVA_FILES < <(find src build/gen -name '*.java')
javac --release 11 -cp "$CP" -d build/classes "${JAVA_FILES[@]}"

mapfile -t CLASS_FILES < <(find build/classes -name '*.class')
"$BT/d8" --release --min-api 31 --lib "$PLAT" --output build/dex \
    "${CLASS_FILES[@]}" \
    libs/jars/libadb.jar \
    libs/jars/spake2.jar \
    libs/jars/conscrypt.jar \
    libs/jars/bcprov.jar

(cd build/dex && zip -qj ../unsigned.apk classes*.dex)
mkdir -p build/libwrap/lib
cp -r libs/jni/arm64-v8a build/libwrap/lib/
(cd build/libwrap && zip -q -r ../unsigned.apk lib/)

"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk
"$BT/apksigner" sign --ks "$KS" --ks-pass "pass:$KS_PASS" \
    --key-pass "pass:$KS_PASS" --out "$OUT_APK" build/aligned.apk

rm -rf build "${OUT_APK}.idsig"
ls -lh "$OUT_APK"
