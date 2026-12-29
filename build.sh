#!/bin/bash
# Build SceneFasScxPatch.apk on Debian/Ubuntu arm64 (no Android Studio needed).
# Requires: openjdk-17-jdk-headless, android-sdk-platform-23, android-sdk-build-tools, apksigner, zipalign
set -euo pipefail
cd "$(dirname "$0")"
SDK=${ANDROID_SDK_ROOT:-/usr/lib/android-sdk}
ANDROID_JAR="$SDK/platforms/android-23/android.jar"
if [ ! -f r8.jar ]; then
  curl -sL -o r8.jar https://dl.google.com/dl/android/maven2/com/android/tools/r8/8.2.42/r8-8.2.42.jar
fi
rm -rf build && mkdir -p build/api build/classes build/apk
find stubs -name '*.java' > stubs.txt
javac -source 8 -target 8 -classpath "$ANDROID_JAR" -d build/api @stubs.txt
javac -source 8 -target 8 -classpath "build/api:$ANDROID_JAR" -d build/classes src/com/dsh/scenfaspatch/Hook.java
java -cp r8.jar com.android.tools.r8.D8 --release --min-api 24 --lib "$ANDROID_JAR" --output build $(find build/classes -name '*.class')
aapt package -f -M AndroidManifest.xml -S res -A assets -I "$ANDROID_JAR" -F build/base.apk
cp build/base.apk build/unsigned.apk
(cd build && zip -q -j unsigned.apk classes.dex && zipalign -f -p 4 unsigned.apk aligned.apk)
if [ ! -f debug.keystore ]; then
  keytool -genkeypair -keystore debug.keystore -alias scenefaspatch -keyalg RSA -keysize 2048 -validity 10000 -storepass android -keypass android -dname 'CN=SceneFasScxPatch'
fi
apksigner sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android --out SceneFasScxPatch.apk build/aligned.apk
apksigner verify --verbose SceneFasScxPatch.apk
