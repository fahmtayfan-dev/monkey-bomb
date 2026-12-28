#!/usr/bin/env bash
# CI build for the Monkey Bomb native APK: aapt2 + javac + d8 + zipalign + apksigner.
# No Gradle, no external libraries, no WebView. Paths come from the CI environment.
set -euo pipefail
BT="${ANDROID_HOME}/build-tools/34.0.0"
ANDROID_JAR="${ANDROID_HOME}/platforms/android-35/android.jar"
P="$(cd "$(dirname "$0")" && pwd)"
OUT="${P}/app/build/outputs/apk/release"
WORK=/tmp/mb-build
rm -rf "${WORK}"
mkdir -p "${WORK}/compiled" "${WORK}/gen" "${WORK}/classes" "${WORK}/dex" "${OUT}"

echo "== 1. aapt2 compile =="
"${BT}/aapt2" compile --dir "${P}/app/src/main/res" -o "${WORK}/compiled.zip"

echo "== 2. aapt2 link =="
"${BT}/aapt2" link -o "${WORK}/app-unsigned.apk" \
  --manifest "${P}/app/src/main/AndroidManifest.xml" \
  -I "${ANDROID_JAR}" --java "${WORK}/gen" \
  -A "${P}/app/src/main/assets" --auto-add-overlay "${WORK}/compiled.zip"

echo "== 3. javac =="
find "${WORK}/gen" -name "*.java" > "${WORK}/sources.txt"
find "${P}/app/src/main/java" -name "*.java" >> "${WORK}/sources.txt"
javac -encoding UTF-8 -source 11 -target 11 -nowarn -cp "${ANDROID_JAR}" -d "${WORK}/classes" @"${WORK}/sources.txt"

echo "== 4. d8 =="
# shellcheck disable=SC2046
"${BT}/d8" --release --min-api 29 --lib "${ANDROID_JAR}" --output "${WORK}/dex" \
  $(find "${WORK}/classes" -name "*.class")

echo "== 5. add classes.dex =="
python3 - "${WORK}/app-unsigned.apk" "${WORK}/dex/classes.dex" <<'PY'
import sys, zipfile
apk, dex = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(apk, 'a', zipfile.ZIP_DEFLATED) as z:
    z.write(dex, 'classes.dex')
print('dex added')
PY

echo "== 6. zipalign =="
"${BT}/zipalign" -f -p 4 "${WORK}/app-unsigned.apk" "${WORK}/app-aligned.apk"

echo "== 7. sign =="
"${BT}/apksigner" sign --ks "${KS_PATH}" --ks-key-alias "${KEY_ALIAS}" \
  --v2-signing-enabled true --v3-signing-enabled true \
  --ks-pass "pass:${KS_PASS}" --key-pass "pass:${KS_PASS}" \
  --out "${OUT}/monkey-bomb-native.apk" "${WORK}/app-aligned.apk"

echo "== 8. verify =="
"${BT}/apksigner" verify --print-certs "${OUT}/monkey-bomb-native.apk"
"${BT}/aapt2" dump badging "${OUT}/monkey-bomb-native.apk" | grep -E "package:|application-label|sdkVersion|targetSdkVersion|launchable-activity"
ls -lh "${OUT}/monkey-bomb-native.apk"
echo BUILD_DONE
