#!/data/data/com.termux/files/usr/bin/sh
set -eu

PROJECT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
ANDROID_JAR="$HOME/android-sdk/android-34/android.jar"
TOOLS="$HOME/android-sdk/build-tools/36.0.0/lib"
umask 077
BUILD_DIR="$PROJECT_DIR/build"
RES_ZIP="$BUILD_DIR/resources.zip"
UNSIGNED_APK="$BUILD_DIR/wifi-band-switcher-unsigned.apk"
SIGNED_APK="$BUILD_DIR/wifi-band-switcher.apk"
KEYSTORE="$PROJECT_DIR/dev-release.jks"

rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/compiled" "$BUILD_DIR/generated" "$BUILD_DIR/classes" "$BUILD_DIR/dex"

aapt2 compile --dir "$PROJECT_DIR/app/src/main/res" -o "$RES_ZIP"
aapt2 link -o "$UNSIGNED_APK" \
    -I "$ANDROID_JAR" \
    --manifest "$PROJECT_DIR/app/src/main/AndroidManifest.xml" \
    --java "$BUILD_DIR/generated" \
    --min-sdk-version 26 \
    --target-sdk-version 33 \
    --version-code 8 \
    --version-name 3.1 \
    "$RES_ZIP"

find "$PROJECT_DIR/app/src/main/java" "$BUILD_DIR/generated" -name '*.java' -print \
    | sed 's/^/"/; s/$/"/' > "$BUILD_DIR/sources.list"
javac --release 8 -encoding UTF-8 -classpath "$ANDROID_JAR" -d "$BUILD_DIR/classes" @"$BUILD_DIR/sources.list"
jar --create --file "$BUILD_DIR/classes.jar" -C "$BUILD_DIR/classes" .
java -cp "$TOOLS/d8.jar" com.android.tools.r8.D8 --lib "$ANDROID_JAR" --min-api 26 --output "$BUILD_DIR/dex" "$BUILD_DIR/classes.jar"
(cd "$BUILD_DIR/dex" && zip -q -u "$UNSIGNED_APK" classes.dex)

mkdir -p "$BUILD_DIR/lib/arm64-v8a"
clang -Oz -s "$PROJECT_DIR/radio.c" -o "$BUILD_DIR/lib/arm64-v8a/libradio.so"
(cd "$BUILD_DIR" && zip -q "$UNSIGNED_APK" lib/arm64-v8a/libradio.so)
if [ ! -f "$KEYSTORE" ]; then
    keytool -genkeypair -keystore "$KEYSTORE" -storepass android -keypass android \
        -alias release -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=Wi-Fi Band Switcher, O=Local, C=CA" >/dev/null 2>&1
fi
java -jar "$TOOLS/apksigner.jar" sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android \
    --out "$SIGNED_APK" "$UNSIGNED_APK"
java -jar "$TOOLS/apksigner.jar" verify --verbose "$SIGNED_APK"
echo "$SIGNED_APK"
