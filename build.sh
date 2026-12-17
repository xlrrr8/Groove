#!/bin/bash
set -euo pipefail
B=${B:-$ANDROID_HOME/build-tools/35.0.0}
A=${A:-$ANDROID_HOME/platforms/android-35/android.jar}
rm -rf build
mkdir -p build/classes
"$B/aapt2" compile --dir res -o build/res.zip
extra=()
if [[ "${PREVIEW:-0}" == 1 ]]; then extra=(--rename-manifest-package in.xlrrr8.groove.dev); fi
"$B/aapt2" link "${extra[@]}" -I "$A" --manifest AndroidManifest.xml -A assets -o build/app.zip build/res.zip
if [[ -n "${ECJ:-}" ]]; then
 java -jar "$ECJ" -proc:none -1.8 -warn:none -bootclasspath "$A:$B/core-lambda-stubs.jar" -d build/classes src/*.java
else
 javac -source 8 -target 8 -bootclasspath "$A:$B/core-lambda-stubs.jar" -d build/classes src/*.java
fi
"$B/d8" --lib "$A" --min-api 29 --output build build/classes/in/xlrrr8/groove/*.class
(cd build && zip -q app.zip classes.dex)
"$B/zipalign" -f 4 build/app.zip build/aligned.apk
"$B/apksigner" sign --ks "$KEYSTORE" --ks-pass env:KS_PASS --out build/Groove.apk build/aligned.apk
"$B/apksigner" verify --verbose build/Groove.apk

# Refuse a production APK signed with an unexpected certificate.
if [[ "${PREVIEW:-0}" != 1 ]]; then
  expected=a7934500e457b1a3b3392da75b6e0812c21c5bc5a59149a561f9c7e7183382ce
  actual=$("$B/apksigner" verify --print-certs build/Groove.apk | awk '/certificate SHA-256 digest:/ {print $NF}')
  if [[ "$actual" != "$expected" ]]; then
    rm -f build/Groove.apk build/Groove.apk.idsig
    echo 'Unexpected Groove release certificate. Restore the original release keystore.' >&2
    exit 1
  fi
fi
