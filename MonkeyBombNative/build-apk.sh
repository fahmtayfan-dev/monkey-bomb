#!/bin/bash
# Manual native APK build for قنبلة القرود (Monkey Bomb) — Java + framework Views.
# aapt2 + javac + d8 + zipalign + apksigner. No Gradle, no external libraries,
# no WebView, no HTML anywhere in the APK.
set -e
export JAVA_HOME=$HOME/jdk17
export PATH=$JAVA_HOME/bin:$PATH
SDK=$HOME/Android/sdk
BT=$SDK/build-tools/34.0.0
ANDROID_JAR=$SDK/platforms/android-35/android.jar
P=$HOME/workspace/monkey-bomb-native/MonkeyBombNative
OUT=$P/app/build/outputs/apk/release
KS=$HOME/workspace/monkey-bomb-apk/release.keystore
KS_PASS_FILE=$HOME/workspace/monkey-bomb-apk/keystore-password.txt
WORK=/tmp/monkeybomb-native-build
rm -rf $WORK && mkdir -p $WORK/compiled $WORK/gen $WORK/classes $WORK/dex $OUT

echo "== 1. aapt2 compile resources =="
$BT/aapt2 compile --dir $P/app/src/main/res -o $WORK/compiled.zip

echo "== 2. aapt2 link (manifest + resources + assets/fonts) =="
$BT/aapt2 link -o $WORK/app-unsigned.apk \
  --manifest $P/app/src/main/AndroidManifest.xml \
  -I $ANDROID_JAR \
  --java $WORK/gen \
  -A $P/app/src/main/assets \
  --auto-add-overlay \
  $WORK/compiled.zip

echo "== 3. javac MainActivity + R.java =="
find $WORK/gen -name "*.java" > $WORK/sources.txt
find $P/app/src/main/java -name "*.java" >> $WORK/sources.txt
javac -encoding UTF-8 -source 11 -target 11 -nowarn -cp $ANDROID_JAR -d $WORK/classes @${WORK}/sources.txt

echo "== 4. d8 -> classes.dex =="
$BT/d8 --release --min-api 29 --lib $ANDROID_JAR --output $WORK/dex $(find $WORK/classes -name "*.class")

echo "== 5. add classes.dex to APK =="
python3 - "$WORK/app-unsigned.apk" "$WORK/dex/classes.dex" <<'EOF'
import sys, zipfile
apk, dex = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(apk, 'a', zipfile.ZIP_DEFLATED) as z:
    z.write(dex, 'classes.dex')
print('dex added')
EOF

echo "== 6. zipalign =="
$BT/zipalign -f -p 4 $WORK/app-unsigned.apk $WORK/app-aligned.apk

echo "== 7. apksigner sign (game's release key) =="
KS_PASS=$(cat "$KS_PASS_FILE")
$BT/apksigner sign --ks "$KS" --ks-key-alias monkeybomb \
  --v2-signing-enabled true --v3-signing-enabled true \
  --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --out $OUT/monkey-bomb-native.apk $WORK/app-aligned.apk

echo "== 8. verify =="
$BT/apksigner verify --print-certs $OUT/monkey-bomb-native.apk
$BT/aapt2 dump badging $OUT/monkey-bomb-native.apk | grep -E "package:|application-label|sdkVersion|targetSdkVersion|launchable-activity|uses-permission"
ls -lh $OUT/monkey-bomb-native.apk
echo BUILD_DONE
