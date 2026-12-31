#!/usr/bin/env bash
# 车机音乐 Android 4.2 (API 17) 极简命令行构建，不依赖 Gradle / Android Studio
set -e

TC="${CARMUSIC_TOOLCHAIN:-C:/Users/Administrator/.workbuddy/android-toolchain}"
JDK="${CARMUSIC_JDK:-$TC/jdk8/jdk8u514-b01/bin}"
SDK="${CARMUSIC_SDK:-$TC/sdk}"
ANDROID_JAR="${CARMUSIC_ANDROID_JAR:-$SDK/platforms/android-17/android.jar}"
BT="${CARMUSIC_BUILD_TOOLS:-$SDK/build-tools/21.1.2}"
ROOT="$(cd "$(dirname "$0")" && pwd)"
BUILD="$ROOT/build"
OUT="$ROOT/CarMusic-v1.0.apk"

cd "$ROOT"
mkdir -p "$BUILD/classes" "$BUILD/gen"

echo "[1/6] aapt: 编译资源与 Manifest，生成 R.java"
"$BT/aapt.exe" package -f -M AndroidManifest.xml -S res -I "$ANDROID_JAR" \
    -J "$BUILD/gen" -m -F "$BUILD/resources.ap_"

echo "[2/6] javac: 编译 Java 7 源码"
find src build/gen -name "*.java" > build/sources.txt
"$JDK/javac.exe" -source 1.7 -target 1.7 -encoding UTF-8 \
    -bootclasspath "$ANDROID_JAR" -d "$BUILD/classes" @build/sources.txt

echo "[3/6] dx: 生成 DEX"
"$JDK/java.exe" -cp "$BT/lib/dx.jar" com.android.dx.command.Main \
    --dex --output="$BUILD/classes.dex" "$BUILD/classes"

echo "[4/6] 打包未签名 APK"
cp "$BUILD/resources.ap_" "$BUILD/unsigned.apk"
(cd "$BUILD" && "$BT/aapt.exe" add unsigned.apk classes.dex)

echo "[5/6] jarsigner: v1 签名 (Android 4.2 兼容)"
KS="${CARMUSIC_KEYSTORE:-$BUILD/debug.keystore}"
KS_ALIAS="${CARMUSIC_KEY_ALIAS:-carmusic}"
KS_PASS="${CARMUSIC_KEY_PASS:-android}"
if [ ! -f "$KS" ]; then
    "$JDK/keytool.exe" -genkeypair -v -keystore "$KS" \
        -storepass "$KS_PASS" -keypass "$KS_PASS" -alias "$KS_ALIAS" \
        -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=CarMusic, OU=Personal, O=Personal, L=Beijing, ST=Beijing, C=CN" >/dev/null 2>&1
fi
cp "$BUILD/unsigned.apk" "$BUILD/signed.apk"
"$JDK/jarsigner.exe" -sigalg SHA1withRSA -digestalg SHA1 \
    -keystore "$KS" -storepass "$KS_PASS" -keypass "$KS_PASS" \
    "$BUILD/signed.apk" "$KS_ALIAS"

echo "[6/6] zipalign: 4 字节对齐"
"$BT/zipalign.exe" -f 4 "$BUILD/signed.apk" "$OUT"

echo "DONE: $OUT"
ls -lh "$OUT"
